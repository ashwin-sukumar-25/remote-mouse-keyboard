# Cross-Platform Packaging & Distribution Guide

The **Remote Controller Server** is designed to run and package into native desktop applications for **Windows**, **macOS**, and **Linux**.

---

## Prerequisites

- **Java Development Kit (JDK) 17 or higher** (e.g. OpenJDK, Eclipse Temurin, Oracle JDK).
- The `javac`, `jar`, and `jpackage` tools are included by default in standard JDK 17+ installations.

---

## 1. Quick Run (All Platforms)

You can run the server directly using Java on any operating system:

### Linux / macOS
```bash
./run.sh         # Opens Modern Desktop GUI
./run.sh --cli   # Opens Headless Console Mode
```

### Windows
```cmd
run.bat          # Opens Modern Desktop GUI
run.bat --cli    # Opens Headless Console Mode
```

---

## 2. Compiling the Standalone JAR

To create a single portable executable `RemoteServer.jar`:

### Linux / macOS
```bash
chmod +x build.sh run.sh package.sh
./build.sh
```

### Windows
```cmd
build.bat
```

This compiles all classes into `bin/` and outputs a standalone executable `RemoteServer.jar`.

---

## 3. Creating Native Standalone Applications (`jpackage`)

Using JDK 17's built-in `jpackage`, you can package the application into a standalone executable that **bundles its own Java runtime**. End users do NOT need Java installed on their machine!

### Linux (`.deb` or Portable App Directory)

1. **Debian / Ubuntu Package (`.deb`)**:
   ```bash
   ./package.sh deb
   ```
   The `.deb` installer will be generated in `dist/`.
   To install:
   ```bash
   sudo dpkg -i dist/remoteserver_2.0.0-1_amd64.deb
   ```

2. **Portable Directory (`app-image`)**:
   ```bash
   ./package.sh app-image
   ```
   This generates a standalone directory in `dist/RemoteServer/` containing the binary and runtime. Users can run it directly:
   ```bash
   ./dist/RemoteServer/bin/RemoteServer
   ```

---

### Windows (`.msi`, `.exe`, or Portable Directory)

Run in Command Prompt or PowerShell:

1. **Windows Installer (`.msi`)**:
   *(Requires [WiX Toolset 3.x](https://wixtoolset.org/releases/) installed)*
   ```cmd
   package.bat msi
   ```
   Generates `RemoteServer-2.0.0.msi` in `dist\` with Start Menu shortcut and Desktop icon.

2. **Standalone Portable Directory (No WiX required)**:
   ```cmd
   package.bat app-image
   ```
   Generates a standalone folder `dist\RemoteServer\` containing `RemoteServer.exe` and a bundled Java runtime. You can zip this folder and share it with anyone!

---

### macOS (`.dmg`, `.pkg`, or `.app`)

Run on a Mac terminal:

1. **Apple Disk Image (`.dmg`)**:
   ```bash
   ./package.sh dmg
   ```
   Outputs `RemoteServer-2.0.0.dmg` in `dist/`. Users can drag and drop `RemoteServer.app` into `/Applications`.

2. **macOS App Bundle (`app-image`)**:
   ```bash
   ./package.sh app-image
   ```
   Outputs `RemoteServer.app` in `dist/`.

> **macOS Accessibility Note**:
> Because the server controls the mouse and keyboard via `java.awt.Robot`, macOS requires Accessibility permissions:
> Go to **System Settings > Privacy & Security > Accessibility** and allow `RemoteServer` or `Terminal`.

---

## 4. Summary of Output Formats

| OS | Format | Command | Description |
|---|---|---|---|
| **Any** | `.jar` | `./build.sh` or `build.bat` | Universal JAR runnable with `java -jar` |
| **Linux** | `.deb` | `./package.sh deb` | Native Debian/Ubuntu package |
| **Linux** | Directory | `./package.sh app-image` | Self-contained portable folder with JRE |
| **Windows** | `.msi` | `package.bat msi` | Native Windows installer |
| **Windows** | Directory | `package.bat app-image` | Portable folder with `RemoteServer.exe` + JRE |
| **macOS** | `.dmg` | `./package.sh dmg` | Native macOS installer |
| **macOS** | `.app` | `./package.sh app-image` | Native macOS application bundle |
