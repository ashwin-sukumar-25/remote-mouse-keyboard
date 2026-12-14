@echo off
setlocal
cd /d "%~dp0"

if not exist RemoteServer.jar (
    echo RemoteServer.jar not found. Building...
    call build.bat
)

start "" javaw -jar RemoteServer.jar %*
if %errorlevel% neq 0 (
    java -jar RemoteServer.jar %*
)
