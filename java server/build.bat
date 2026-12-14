@echo off
setlocal enabledelayedexpansion

echo ===============================================
echo  Building Remote Controller Server Application
echo ===============================================

if not exist bin mkdir bin

echo [1/3] Compiling Java source files...
javac -d bin -sourcepath src src\com\remote\server\RemoteServerApp.java RemoteServer.java
if %errorlevel% neq 0 (
    echo [ERROR] Compilation failed!
    exit /b %errorlevel%
)

echo [2/3] Creating Manifest...
echo Main-Class: com.remote.server.RemoteServerApp> manifest.txt

echo [3/3] Packaging executable RemoteServer.jar...
jar cfm RemoteServer.jar manifest.txt -C bin .
del manifest.txt

echo.
echo [SUCCESS] Build completed! Output: RemoteServer.jar
echo To run the application:
echo   run.bat         (Launches Desktop GUI)
echo   run.bat --cli   (Launches Headless CLI Mode)
echo ===============================================
