# LinkFlow — 多人实时聊天系统（Java Socket）

重庆大学《计算机网络》实验四 **Socket 编程——多人聊天系统** 完整实现。  
后端 100% 基于原生 `java.net.ServerSocket` / `Socket`（TCP）手写 HTTP 与 RFC 6455 WebSocket 协议，**零第三方依赖**，内置现代化 Web 聊天界面与服务端实时监控仪表盘。

## 实验要求对照

| 实验要求 | 本系统实现 |
| :--- | :--- |
| 基于 Socket 编程（Java Socket API） | 纯 JDK 标准库 `ServerSocket` / `Socket` + TCP 手写 WebSocket 帧编解码 |
| 基于服务器转发的多人数据交换 | 中心转发服务器 `WebSocketChatServer`，支持局域网与公网云端部署 |
| 文字、图片、文件交换 + 传输进度不卡死 | 64KB 原始二进制分片 + 背压异步传输，实时进度条与速率展示，支持拖拽与 `Ctrl+V` 粘贴、图片预览与复制 |
| 在线用户列表实时刷新 + 断网/关进程自动剔除 | 上下线实时推送；TCP 断连立即剔除 + 5s 心跳 / 15s 看门狗超时双保险 |
| 一对一私聊 & 群组通信（禁止全员广播冒充） | 私聊严格点对点转发；建群强制选 ≥ 2 名其他在线用户，群消息/文件仅向群成员转发 |
| 详细的应用协议设计与系统关系展示 | 见 [docs/应用协议与系统设计文档.md](docs/应用协议与系统设计文档.md) |
| 良好的可视化界面 | 浅色/深色双主题聊天前端（`web/index.html`）+ 服务端监控台（`web/monitor.html`） |

## 项目结构

```text
MultiUserChatSystem/
├── Dockerfile                         # 支持 Render / Railway / Docker 一键云端部署
├── build.bat                          # Windows 一键编译脚本
├── run_server.bat                     # Windows 一键启动服务器
├── docs/
│   └── 应用协议与系统设计文档.md        # 详细应用层协议、架构图与时序图
├── src/com/cqu/chat/web/
│   ├── WebSocketChatServer.java       # 纯 Java ServerSocket 中心转发服务器
│   ├── WsSession.java                 # RFC 6455 WebSocket 帧编解码与会话管理
│   ├── GroupInfo.java                 # 群组成员模型
│   └── SimpleJson.java                # 零依赖 JSON 工具
└── web/
    ├── index.html                     # 现代化多人聊天前端页面
    └── monitor.html                   # 服务端实时监控仪表盘
```

## 快速运行

### 本地运行（Windows）
1. 双击 `build.bat` 编译源码；
2. 双击 `run_server.bat` 启动服务端（默认监听 `8080` 端口）；
3. 浏览器打开：
   - 聊天页面：`http://localhost:8080`（多开标签页输入不同昵称即可演示多人聊天）
   - 监控仪表盘：`http://localhost:8080/monitor.html`

### Linux / 云服务器运行
```bash
mkdir -p out
find src -name "*.java" > sources.txt && javac -encoding UTF-8 -d out @sources.txt && rm sources.txt
java -cp out com.cqu.chat.web.WebSocketChatServer 8080 web
```

### Docker / Render / Railway 云端部署
仓库根目录已内置 `Dockerfile` 且自动读取 `PORT` 环境变量，推送到 GitHub 后在 Render / Railway 选择 **Docker** 导入即可一键部署为 24 小时在线的公网服务。
