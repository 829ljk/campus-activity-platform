@echo off
chcp 65001 >nul
cd /d "%~dp0..\backend"
set "SERVER_PORT=8081"
set "DB_URL=jdbc:mysql://127.0.0.1:3307/campus_activity?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false"
set "CORS_ORIGIN=http://localhost:5173"
echo [Campus] Starting Spring Boot on port 8081...
call mvnw.cmd spring-boot:run
echo.
echo [Campus] Backend stopped. Check messages above if it stopped unexpectedly.
pause
