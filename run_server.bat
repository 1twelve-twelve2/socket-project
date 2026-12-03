@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not exist out (
    echo 未检测到编译产物，正在自动编译...
    call build.bat
)
set "JAVA=java"
if exist "C:\Program Files\Java\jdk-26.0.1\bin\java.exe" set "JAVA=C:\Program Files\Java\jdk-26.0.1\bin\java.exe"
echo 正在启动多人聊天系统服务器（纯 Java Socket）...
echo 聊天页面:   http://localhost:8080
echo 监控仪表盘: http://localhost:8080/monitor.html
echo.
"%JAVA%" -cp out com.cqu.chat.web.WebSocketChatServer 8080 web
pause
