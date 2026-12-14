@echo off
setlocal enabledelayedexpansion

echo ==================================================
echo  Native Application Packager for Windows
echo ==================================================

where jpackage >nul 2>nul
if %errorlevel% neq 0 (
    echo [ERROR] 'jpackage' command not found!
    echo Ensure JDK 17+ is installed and jpackage is in your PATH.
    exit /b 1
)

if not exist RemoteServer.jar (
    echo Building RemoteServer.jar first...
    call build.bat
)

if exist build-input rd /s /q build-input
if not exist build-input mkdir build-input
if not exist dist mkdir dist
copy /y RemoteServer.jar build-input\ >nul

set PACKAGE_TYPE=%1
if "%PACKAGE_TYPE%"=="" set PACKAGE_TYPE=msi

echo Packaging native Windows installer (%PACKAGE_TYPE%)...
echo Output Directory: dist\

jpackage ^
  --input build-input ^
  --name "RemoteServer" ^
  --main-jar "RemoteServer.jar" ^
  --main-class "com.remote.server.RemoteServerApp" ^
  --type %PACKAGE_TYPE% ^
  --app-version "2.0.0" ^
  --vendor "RemoteControl" ^
  --description "Remote Mouse and Keyboard Desktop Server" ^
  --win-menu ^
  --win-shortcut ^
  --dest dist

rd /s /q build-input

if %errorlevel% equ 0 (
    echo.
    echo [SUCCESS] Windows native installer generated in .\dist\
) else (
    echo.
    echo [NOTE] If WiX toolset is missing for MSI creation, run:
    echo        package.bat app-image
    echo to generate a standalone portable directory bundle with embedded JRE.
)
echo ==================================================
