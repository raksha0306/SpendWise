@echo off
setlocal
cd /d "%~dp0"
set "DEBUG=false"
call "%~dp0setup.bat"
if errorlevel 1 exit /b 1
if not defined PORT set "PORT=8080"
echo Starting SpendWise on http://localhost:%PORT%
call "%~dp0mvnw.cmd" -ntp spring-boot:run
exit /b %errorlevel%
