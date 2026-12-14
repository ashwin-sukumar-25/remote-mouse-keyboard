# Remote Mouse & Keyboard Controller

A cross-platform system that lets you control your PC mouse and keyboard using your mobile phone over local Wi-Fi.

---

## Tech Stack
- **Flutter** – Mobile client app (Android / iOS)
- **Java 17+** – Desktop server application with interactive Dark GUI and native packaging for **Windows**, **Linux**, and **macOS**

---

## Features

### Mobile App (Flutter)
- **Automatic Landscape Keyboard**: Automatically switches to landscape orientation when opening the keyboard, ensuring full screen utilization.
- **5-Row Full Virtual Keyboard**: Includes number row, symbols, Caps Lock, Shift toggle, Tab, Esc, Backspace, Enter, arrow keys, and modifier keys (`Ctrl`, `Alt`, `Win`).
- **Function & Navigation View**: Instant toggle to access `F1`–`F12`, `Home`, `End`, `PgUp`, `PgDn`, and numpad.
- **Smooth Touchpad**: Touch gestures for mouse movements, tap-to-click, double-tap, right-click, and dedicated vertical scroll bar.
- **Auto-Discovery**: Automatically discovers your PC over UDP broadcast or connects via direct IP.

### Desktop Server (Java)
- **Modern Interactive Dark GUI**: Real-time status badge, start/stop toggle, and sleek dark styling.
- **Instant QR Code Pairing**: High-contrast on-screen QR code for instant mobile pairing without typing IPs.
- **Live Device Management**: See connected mobile devices, connection time, and total commands with a one-click disconnect option.
- **Live Activity Console**: Real-time streaming log with filters for mouse, keyboard, network, and error events.
- **Diagnostics & Testing**: Check Robot permissions, display resolution, and simulate inputs directly from the desktop UI.
- **System Tray Support**: Minimizes to background system tray with right-click menu.
- **Universal Cross-Platform Native Bundles**: Ready to package with `jpackage` into Windows `.exe`/`.msi`, Linux `.deb`/portable folder, and macOS `.dmg`/`.app`.

---

## Project Structure
- `flutter app/` → Mobile client Flutter application
- `java server/` → Java desktop server application and native packagers

---

## Quick Start

### 1. Launch Server on PC
```bash
cd "java server"

# Linux / macOS
./build.sh
./run.sh         # Opens Modern Desktop GUI
./run.sh --cli   # Or run in headless terminal mode

# Windows
build.bat
run.bat
```

### 2. Launch Mobile App
Open `flutter app/remote_mouse` in your Flutter environment or install on your phone, connect to the same Wi-Fi, tap your PC name, and start controlling!

---

## Documentation
- [Desktop Server Documentation & Packaging Guide](java%20server/PACKAGING_GUIDE.md)

---

## License
Apache License 2.0
