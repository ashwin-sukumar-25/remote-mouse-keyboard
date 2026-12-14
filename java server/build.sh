#!/usr/bin/env bash
set -e

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$DIR"

echo "==============================================="
echo " Building Remote Controller Server Application "
echo "==============================================="

mkdir -p bin

echo "[1/3] Compiling Java source files..."
javac -d bin -sourcepath src src/com/remote/server/RemoteServerApp.java RemoteServer.java

echo "[2/3] Creating Manifest..."
cat << 'EOF' > manifest.txt
Main-Class: com.remote.server.RemoteServerApp
EOF

echo "[3/3] Packaging executable RemoteServer.jar..."
jar cfm RemoteServer.jar manifest.txt -C bin .
rm -f manifest.txt

chmod +x RemoteServer.jar

echo ""
echo "✔ Build successful! Output: RemoteServer.jar"
echo "To run the application:"
echo "  ./run.sh         (Launches Desktop GUI)"
echo "  ./run.sh --cli   (Launches Headless CLI Mode)"
echo "==============================================="
