# RemoteServer – Desktop Controller Application

RemoteServer is the desktop server application of the Remote Mouse & Keyboard system.
It features a modern, interactive Dark Cyber GUI, live client manager, real-time activity log, on-screen QR code for instant mobile pairing, system tray support, and input simulation via `java.awt.Robot`.

It can be converted into standalone native desktop applications for **Windows**, **Linux**, and **macOS**.

---

## Features

- **Interactive Modern Dark GUI**: High-DPI anti-aliased desktop dashboard built with Java Swing.
- **Instant Connect QR Code**: On-screen QR code with network IP and port for one-tap mobile pairing.
- **Live Device Manager**: View connected mobile phones, IP addresses, connect timestamps, and disconnect clients with one click.
- **Real-Time Activity Console**: Color-coded live log with filters for mouse moves, clicks, keystrokes, and system events.
- **Hardware Diagnostics & Simulation**: Interactive test buttons (center cursor, test clicks, test typing), screen resolution detection, and OS permission guidance.
- **System Tray Integration**: Minimize to tray with status indicator and background execution.
- **Headless CLI Fallback**: Automatically runs in clean CLI mode when launched in headless environments or with `--cli`.
- **Cross-Platform**: Ready to package into native installers (`.exe`/`.msi` on Windows, `.deb` on Linux, `.dmg` on macOS) via `jpackage`.

---

## Architecture & Protocol

```
Mobile App (Flutter)
        |
        |  UDP Broadcast (Port 6000)  -> Auto-Discovery & Real-Time Movement
        |
        v
RemoteServer Engine
        ^
        |  TCP Socket (Port 5000)     -> Clicks, Scrolling & Keystrokes
        |
Mobile App (Flutter)
```

### Supported Commands

| Command | Category | Description |
|---|---|---|
| `MOVE dx dy` | Mouse | Moves cursor relative to current location |
| `LEFT_CLICK` | Mouse | Simulates left button click |
| `RIGHT_CLICK` | Mouse | Simulates right button click |
| `MIDDLE_CLICK` | Mouse | Simulates middle scroll button click |
| `DOUBLE_CLICK` | Mouse | Simulates double left click |
| `SCROLL dy` | Mouse | Simulates vertical scroll wheel |
| `KEY <char>` | Keyboard | Types single letter, digit, or symbol (`!@#$%^&*()...`) |
| `TYPE <text>` | Keyboard | Types text string or pastes via clipboard fallback |
| `BACKSPACE` / `DEL` | Keyboard | Deletes character |
| `ENTER` / `SPACE` / `TAB` | Keyboard | Standard whitespace and execution keys |
| `ESC` / `CAPS` | Keyboard | Escape and Caps Lock |
| `ARROW_UP` / `ARROW_DOWN` | Keyboard | Navigation arrow keys |
| `ARROW_LEFT` / `ARROW_RIGHT` | Keyboard | Navigation arrow keys |
| `HOME` / `END` / `PGUP` / `PGDN` | Keyboard | Navigation keys |
| `PRINTSCREEN` | Keyboard | Takes screenshot / Print Screen |
| `F1` – `F12` | Keyboard | Standard function keys |
| `KEY_CTRL` / `KEY_ALT` / `KEY_WIN` | Keyboard | Modifier keys |
| `DISCONNECT` | Session | Gracefully closes client connection |

---

## Quick Start

### Build Executable JAR
```bash
# Linux / macOS
chmod +x build.sh run.sh package.sh
./build.sh

# Windows
build.bat
```

### Run Application
```bash
# Linux / macOS
./run.sh         # GUI Mode
./run.sh --cli   # CLI Mode

# Windows
run.bat          # GUI Mode
run.bat --cli    # CLI Mode
```

---

## Cross-Platform Packaging (Windows, Linux, macOS)

See [PACKAGING_GUIDE.md](PACKAGING_GUIDE.md) for full instructions.

- **Linux**: `./package.sh deb` (generates Debian `.deb`) or `./package.sh app-image` (standalone portable directory).
- **Windows**: `package.bat msi` (generates Windows `.msi` installer) or `package.bat app-image` (standalone folder with `RemoteServer.exe`).
- **macOS**: `./package.sh dmg` (generates macOS `.dmg` installer) or `./package.sh app-image` (generates `RemoteServer.app`).

---

## License
Apache License 2.0
