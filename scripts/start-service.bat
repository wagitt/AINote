@echo off
REM ========================================
REM Local Notes — Windows 懒启动脚本
REM ========================================
setlocal

set JAR_PATH=%USERPROFILE%\.local-notes\local-notes.jar
set HEALTH_URL=http://localhost:8088/api/health
set LOG_DIR=%USERPROFILE%\.local-notes\logs

if not exist "%LOG_DIR%" mkdir "%LOG_DIR%"

REM Check if already running
curl -s %HEALTH_URL% >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    echo [LocalNotes] Service is already running.
    exit /b 0
)

REM Start service
echo [LocalNotes] Starting service...
start /B javaw -jar "%JAR_PATH%" > "%LOG_DIR%\service.log" 2>&1

REM Wait for startup (poll health endpoint)
set RETRIES=0
:wait_loop
timeout /t 1 /nobreak >nul
curl -s %HEALTH_URL% >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    echo [LocalNotes] Service started successfully!
    exit /b 0
)
set /a RETRIES+=1
if %RETRIES% LSS 15 (
    goto wait_loop
)

echo [LocalNotes] Warning: Service may still be starting. Proceeding anyway.
exit /b 0
