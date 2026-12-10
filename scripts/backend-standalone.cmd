@echo off
chcp 65001 >nul
cd /d "%~dp0..\backend"
set "SPRING_PROFILES_ACTIVE=standalone"
if not defined SERVER_PORT set "SERVER_PORT=8082"
set "CORS_ORIGIN=http://localhost:5173"
if not exist data mkdir data
echo [Campus] Starting backend with local database on port %SERVER_PORT%...
call mvnw.cmd spring-boot:run
echo.
echo [Campus] Backend stopped. Check messages above.
pause
