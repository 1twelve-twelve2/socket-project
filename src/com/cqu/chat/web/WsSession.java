package com.cqu.chat.web;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 基于原生 java.net.Socket 手写实现的 RFC 6455 WebSocket 会话。
 * 支持 Text 帧(0x1)、Binary 帧(0x2)、Close(0x8)、Ping(0x9)、Pong(0xA)。
 */
public class WsSession {
    public static final int OP_CONT = 0x0;
    public static final int OP_TEXT = 0x1;
    public static final int OP_BINARY = 0x2;
    public static final int OP_CLOSE = 0x8;
    public static final int OP_PING = 0x9;
    public static final int OP_PONG = 0xA;

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    public static class WsFrame {
        public final int opcode;
        public final byte[] payload;

        public WsFrame(int opcode, byte[] payload) {
            this.opcode = opcode;
            this.payload = payload;
        }

        public String asText() {
            return new String(payload, StandardCharsets.UTF_8);
        }
    }

    private final Socket socket;
    private final DataInputStream in;
    private final DataOutputStream out;
    private final Object writeLock = new Object();
    private final AtomicBoolean closed = new AtomicBoolean(false);

    private volatile String username;
    private volatile boolean isMonitor = false;
    private final long loginTimeMillis;
    private volatile long lastActiveTimeMillis;

    public WsSession(Socket socket, BufferedInputStream bis) throws IOException {
        this.socket = socket;
        this.in = new DataInputStream(bis);
        this.out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream(), 64 * 1024));
        this.loginTimeMillis = System.currentTimeMillis();
        this.lastActiveTimeMillis = this.loginTimeMillis;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public boolean isMonitor() {
        return isMonitor;
    }

    public void setMonitor(boolean monitor) {
        isMonitor = monitor;
    }

    public String getRemoteAddress() {
        return socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
    }

    public String getLoginTimeText() {
        return TIME_FMT.format(Instant.ofEpochMilli(loginTimeMillis));
    }

    public long getLastActiveTimeMillis() {
        return lastActiveTimeMillis;
    }

    public String getLastActiveTimeText() {
        return TIME_FMT.format(Instant.ofEpochMilli(lastActiveTimeMillis));
    }

    public void touchActive() {
        this.lastActiveTimeMillis = System.currentTimeMillis();
    }

    public boolean isClosed() {
        return closed.get() || socket.isClosed();
    }

    /**
     * 读取一个完整的 WebSocket 消息帧（自动处理分片续帧与客户端掩码解码）。
     */
    public WsFrame readFrame() throws IOException {
        ByteArrayOutputStream assembled = null;
        int messageOpcode = -1;

        while (true) {
            int b1 = in.read();
            if (b1 == -1) {
                throw new EOFException("WebSocket 连接已关闭");
            }
            int b2 = in.read();
            if (b2 == -1) {
                throw new EOFException("WebSocket 帧头不完整");
            }

            boolean fin = (b1 & 0x80) != 0;
            int opcode = b1 & 0x0F;
            boolean masked = (b2 & 0x80) != 0;
            long payloadLen = b2 & 0x7F;

            if (payloadLen == 126) {
                payloadLen = in.readUnsignedShort();
            } else if (payloadLen == 127) {
                payloadLen = in.readLong();
            }
            if (payloadLen < 0 || payloadLen > 16 * 1024 * 1024) {
                throw new IOException("WebSocket 载荷超出限制: " + payloadLen);
            }

            byte[] mask = null;
            if (masked) {
                mask = new byte[4];
                in.readFully(mask);
            }

            byte[] data = new byte[(int) payloadLen];
            if (payloadLen > 0) {
                in.readFully(data);
                if (masked) {
                    for (int i = 0; i < data.length; i++) {
                        data[i] = (byte) (data[i] ^ mask[i & 3]);
                    }
                }
            }

            // 控制帧直接返回（不允许分片）
            if (opcode >= 0x8) {
                return new WsFrame(opcode, data);
            }

            if (fin && assembled == null) {
                return new WsFrame(opcode, data);
            }

            if (assembled == null) {
                assembled = new ByteArrayOutputStream();
                messageOpcode = opcode;
            }
            assembled.write(data);
            if (fin) {
                return new WsFrame(messageOpcode, assembled.toByteArray());
            }
        }
    }

    public void sendText(String json) throws IOException {
        sendFrame(OP_TEXT, json.getBytes(StandardCharsets.UTF_8));
    }

    public void sendBinary(byte[] data) throws IOException {
        sendFrame(OP_BINARY, data);
    }

    public void sendPong(byte[] data) throws IOException {
        sendFrame(OP_PONG, data != null ? data : new byte[0]);
    }

    private void sendFrame(int opcode, byte[] payload) throws IOException {
        if (closed.get()) {
            throw new IOException("会话已关闭");
        }
        synchronized (writeLock) {
            out.writeByte(0x80 | (opcode & 0x0F));
            int len = payload.length;
            if (len < 126) {
                out.writeByte(len);
            } else if (len <= 65535) {
                out.writeByte(126);
                out.writeShort(len);
            } else {
                out.writeByte(127);
                out.writeLong(len);
            }
            if (len > 0) {
                out.write(payload);
            }
            out.flush();
        }
    }

    public void closeQuietly() {
        if (closed.compareAndSet(false, true)) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }
}
