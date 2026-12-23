@echo off
setlocal
cd /d "%~dp0"
set "DEBUG=false"
call "%~dp0mvnw.cmd" -B -ntp test
exit /b %errorlevel%
