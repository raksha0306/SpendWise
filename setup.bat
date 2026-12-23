@echo off
setlocal
cd /d "%~dp0"
set "DEBUG=false"
where java >nul || (echo Install JDK 17 or 21 and set JAVA_HOME. & exit /b 1)
where javac >nul || (echo Add the JDK bin folder to PATH. & exit /b 1)
java -version
call "%~dp0mvnw.cmd" -version
if errorlevel 1 exit /b 1
echo Local MySQL uses port 3317 and %%LOCALAPPDATA%%\SpendWise. See README for external database settings.
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0database\local.ps1"
exit /b %errorlevel%
