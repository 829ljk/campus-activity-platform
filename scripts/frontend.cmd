@echo off
chcp 65001 >nul
cd /d "%~dp0..\frontend"
if not defined BACKEND_PORT set "BACKEND_PORT=8081"
set "VITE_API_BASE=/api"
if not exist "node_modules\vite\package.json" (
  echo [Campus] Installing frontend dependencies...
  call npm ci
  if errorlevel 1 (
    echo [Campus] npm ci failed.
    pause
    exit /b 1
  )
)
echo [Campus] Starting frontend...
call npm run dev
echo.
echo [Campus] Frontend stopped. Check messages above if it stopped unexpectedly.
pause
