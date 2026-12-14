#!/usr/bin/env bash
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$DIR"

if [ ! -f "RemoteServer.jar" ]; then
    echo "RemoteServer.jar not found. Building..."
    ./build.sh
fi

java -jar RemoteServer.jar "$@"
