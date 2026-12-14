#!/usr/bin/env bash
set -e

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$DIR"

echo "=================================================="
echo " Native Application Packager (Windows/Linux/macOS)"
echo "=================================================="

# Check for jpackage
if ! command -v jpackage &> /dev/null; then
    echo "[ERROR] 'jpackage' command not found."
    echo "Please ensure you have OpenJDK 17 or higher with jpackage installed."
    exit 1
fi

# Ensure JAR is built
if [ ! -f "RemoteServer.jar" ]; then
    echo "Building RemoteServer.jar first..."
    ./build.sh
fi

# Isolate input JAR to avoid recursive packaging
rm -rf build-input dist
mkdir -p build-input dist
cp RemoteServer.jar build-input/

OS="$(uname -s)"
PACKAGE_TYPE="${1:-}"

if [ -z "$PACKAGE_TYPE" ]; then
    if [ "$OS" = "Linux" ]; then
        if command -v dpkg &> /dev/null; then
            PACKAGE_TYPE="deb"
        else
            PACKAGE_TYPE="app-image"
        fi
    elif [ "$OS" = "Darwin" ]; then
        PACKAGE_TYPE="dmg"
    else
        PACKAGE_TYPE="app-image"
    fi
fi

echo "Packaging native application for OS: $OS"
echo "Package Type: $PACKAGE_TYPE"
echo "Output Directory: ./dist"
echo ""

jpackage \
  --input build-input \
  --name "RemoteServer" \
  --main-jar "RemoteServer.jar" \
  --main-class "com.remote.server.RemoteServerApp" \
  --type "$PACKAGE_TYPE" \
  --app-version "2.0.0" \
  --vendor "RemoteControl" \
  --description "Remote Mouse and Keyboard Desktop Server" \
  --dest dist

# Clean up temporary input folder
rm -rf build-input

echo ""
echo "✔ Native packaging complete!"
echo "Generated package is available in: $DIR/dist"
echo "=================================================="
