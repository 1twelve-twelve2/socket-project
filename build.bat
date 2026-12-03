@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0"

if not exist out mkdir out
echo 正在编译多人聊天系统 (Java)...

dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d out @sources.txt
set ERR=%ERRORLEVEL%
del sources.txt

if %ERR% neq 0 (
    echo [失败] 编译出错，请检查 JDK 环境变量配置。
    pause
    exit /b %ERR%
)

echo [成功] 编译完成，字节码已输出至 out 目录。
pause
