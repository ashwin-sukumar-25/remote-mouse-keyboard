package com.remote.server.core;

import java.awt.*;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;

public class InputController {
    private Robot robot;
    private boolean available = false;
    private double sensitivity = 1.0;
    private double scrollSensitivity = 1.0;
    private Rectangle screenBounds;

    private static class KeyStrokeInfo {
        final int keyCode;
        final boolean shift;

        KeyStrokeInfo(int keyCode, boolean shift) {
            this.keyCode = keyCode;
            this.shift = shift;
        }
    }

    private static final Map<Character, KeyStrokeInfo> SYMBOL_MAP = new HashMap<>();

    static {
        // Numbers & Shifted Number symbols
        SYMBOL_MAP.put('1', new KeyStrokeInfo(KeyEvent.VK_1, false));
        SYMBOL_MAP.put('!', new KeyStrokeInfo(KeyEvent.VK_1, true));
        SYMBOL_MAP.put('2', new KeyStrokeInfo(KeyEvent.VK_2, false));
        SYMBOL_MAP.put('@', new KeyStrokeInfo(KeyEvent.VK_2, true));
        SYMBOL_MAP.put('3', new KeyStrokeInfo(KeyEvent.VK_3, false));
        SYMBOL_MAP.put('#', new KeyStrokeInfo(KeyEvent.VK_3, true));
        SYMBOL_MAP.put('4', new KeyStrokeInfo(KeyEvent.VK_4, false));
        SYMBOL_MAP.put('$', new KeyStrokeInfo(KeyEvent.VK_4, true));
        SYMBOL_MAP.put('5', new KeyStrokeInfo(KeyEvent.VK_5, false));
        SYMBOL_MAP.put('%', new KeyStrokeInfo(KeyEvent.VK_5, true));
        SYMBOL_MAP.put('6', new KeyStrokeInfo(KeyEvent.VK_6, false));
        SYMBOL_MAP.put('^', new KeyStrokeInfo(KeyEvent.VK_6, true));
        SYMBOL_MAP.put('7', new KeyStrokeInfo(KeyEvent.VK_7, false));
        SYMBOL_MAP.put('&', new KeyStrokeInfo(KeyEvent.VK_7, true));
        SYMBOL_MAP.put('8', new KeyStrokeInfo(KeyEvent.VK_8, false));
        SYMBOL_MAP.put('*', new KeyStrokeInfo(KeyEvent.VK_8, true));
        SYMBOL_MAP.put('9', new KeyStrokeInfo(KeyEvent.VK_9, false));
        SYMBOL_MAP.put('(', new KeyStrokeInfo(KeyEvent.VK_9, true));
        SYMBOL_MAP.put('0', new KeyStrokeInfo(KeyEvent.VK_0, false));
        SYMBOL_MAP.put(')', new KeyStrokeInfo(KeyEvent.VK_0, true));

        // Punctuation & Symbols
        SYMBOL_MAP.put('-', new KeyStrokeInfo(KeyEvent.VK_MINUS, false));
        SYMBOL_MAP.put('_', new KeyStrokeInfo(KeyEvent.VK_MINUS, true));
        SYMBOL_MAP.put('=', new KeyStrokeInfo(KeyEvent.VK_EQUALS, false));
        SYMBOL_MAP.put('+', new KeyStrokeInfo(KeyEvent.VK_EQUALS, true));
        SYMBOL_MAP.put('[', new KeyStrokeInfo(KeyEvent.VK_OPEN_BRACKET, false));
        SYMBOL_MAP.put('{', new KeyStrokeInfo(KeyEvent.VK_OPEN_BRACKET, true));
        SYMBOL_MAP.put(']', new KeyStrokeInfo(KeyEvent.VK_CLOSE_BRACKET, false));
        SYMBOL_MAP.put('}', new KeyStrokeInfo(KeyEvent.VK_CLOSE_BRACKET, true));
        SYMBOL_MAP.put('\\', new KeyStrokeInfo(KeyEvent.VK_BACK_SLASH, false));
        SYMBOL_MAP.put('|', new KeyStrokeInfo(KeyEvent.VK_BACK_SLASH, true));
        SYMBOL_MAP.put(';', new KeyStrokeInfo(KeyEvent.VK_SEMICOLON, false));
        SYMBOL_MAP.put(':', new KeyStrokeInfo(KeyEvent.VK_SEMICOLON, true));
        SYMBOL_MAP.put('\'', new KeyStrokeInfo(KeyEvent.VK_QUOTE, false));
        SYMBOL_MAP.put('"', new KeyStrokeInfo(KeyEvent.VK_QUOTE, true));
        SYMBOL_MAP.put(',', new KeyStrokeInfo(KeyEvent.VK_COMMA, false));
        SYMBOL_MAP.put('<', new KeyStrokeInfo(KeyEvent.VK_COMMA, true));
        SYMBOL_MAP.put('.', new KeyStrokeInfo(KeyEvent.VK_PERIOD, false));
        SYMBOL_MAP.put('>', new KeyStrokeInfo(KeyEvent.VK_PERIOD, true));
        SYMBOL_MAP.put('/', new KeyStrokeInfo(KeyEvent.VK_SLASH, false));
        SYMBOL_MAP.put('?', new KeyStrokeInfo(KeyEvent.VK_SLASH, true));
        SYMBOL_MAP.put('`', new KeyStrokeInfo(KeyEvent.VK_BACK_QUOTE, false));
        SYMBOL_MAP.put('~', new KeyStrokeInfo(KeyEvent.VK_BACK_QUOTE, true));
        SYMBOL_MAP.put(' ', new KeyStrokeInfo(KeyEvent.VK_SPACE, false));
    }

    public InputController() {
        initRobot();
    }

    private void initRobot() {
        try {
            if (!GraphicsEnvironment.isHeadless()) {
                robot = new Robot();
                available = true;
                refreshScreenBounds();
            } else {
                available = false;
            }
        } catch (Throwable t) {
            available = false;
            robot = null;
        }
    }

    public void refreshScreenBounds() {
        try {
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            GraphicsDevice gd = ge.getDefaultScreenDevice();
            screenBounds = gd.getDefaultConfiguration().getBounds();
        } catch (Throwable ignored) {
            screenBounds = new Rectangle(0, 0, 1920, 1080);
        }
    }

    public boolean isAvailable() {
        return available && robot != null;
    }

    public void setSensitivity(double sensitivity) {
        this.sensitivity = Math.max(0.2, Math.min(4.0, sensitivity));
    }

    public double getSensitivity() {
        return sensitivity;
    }

    public void setScrollSensitivity(double scrollSensitivity) {
        this.scrollSensitivity = Math.max(0.2, Math.min(4.0, scrollSensitivity));
    }

    public double getScrollSensitivity() {
        return scrollSensitivity;
    }

    public Rectangle getScreenBounds() {
        return screenBounds;
    }

    // ================= MOUSE CONTROLS =================

    public synchronized void moveMouse(int dx, int dy) {
        if (!isAvailable()) return;
        try {
            PointerInfo pointerInfo = MouseInfo.getPointerInfo();
            if (pointerInfo == null) return;

            Point cur = pointerInfo.getLocation();
            int newX = cur.x + (int) (dx * sensitivity);
            int newY = cur.y + (int) (dy * sensitivity);

            if (screenBounds != null) {
                newX = Math.max(screenBounds.x, Math.min(screenBounds.x + screenBounds.width - 1, newX));
                newY = Math.max(screenBounds.y, Math.min(screenBounds.y + screenBounds.height - 1, newY));
            }

            robot.mouseMove(newX, newY);
        } catch (Throwable ignored) {}
    }

    public synchronized void centerMouse() {
        if (!isAvailable()) return;
        try {
            if (screenBounds != null) {
                robot.mouseMove(screenBounds.x + screenBounds.width / 2, screenBounds.y + screenBounds.height / 2);
            }
        } catch (Throwable ignored) {}
    }

    public synchronized void mousePress(int buttons) {
        if (!isAvailable()) return;
        try {
            robot.mousePress(buttons);
        } catch (Throwable ignored) {}
    }

    public synchronized void mouseRelease(int buttons) {
        if (!isAvailable()) return;
        try {
            robot.mouseRelease(buttons);
        } catch (Throwable ignored) {}
    }

    public synchronized void handleMouseDown(String btn) {
        if ("LEFT".equalsIgnoreCase(btn) || "1".equals(btn)) {
            mousePress(InputEvent.BUTTON1_DOWN_MASK);
        } else if ("RIGHT".equalsIgnoreCase(btn) || "3".equals(btn)) {
            mousePress(InputEvent.BUTTON3_DOWN_MASK);
        } else if ("MIDDLE".equalsIgnoreCase(btn) || "2".equals(btn)) {
            mousePress(InputEvent.BUTTON2_DOWN_MASK);
        }
    }

    public synchronized void handleMouseUp(String btn) {
        if ("LEFT".equalsIgnoreCase(btn) || "1".equals(btn)) {
            mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        } else if ("RIGHT".equalsIgnoreCase(btn) || "3".equals(btn)) {
            mouseRelease(InputEvent.BUTTON3_DOWN_MASK);
        } else if ("MIDDLE".equalsIgnoreCase(btn) || "2".equals(btn)) {
            mouseRelease(InputEvent.BUTTON2_DOWN_MASK);
        }
    }

    public synchronized void leftClick() {
        if (!isAvailable()) return;
        try {
            robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
            robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        } catch (Throwable ignored) {}
    }

    public synchronized void rightClick() {
        if (!isAvailable()) return;
        try {
            robot.mousePress(InputEvent.BUTTON3_DOWN_MASK);
            robot.mouseRelease(InputEvent.BUTTON3_DOWN_MASK);
        } catch (Throwable ignored) {}
    }

    public synchronized void middleClick() {
        if (!isAvailable()) return;
        try {
            robot.mousePress(InputEvent.BUTTON2_DOWN_MASK);
            robot.mouseRelease(InputEvent.BUTTON2_DOWN_MASK);
        } catch (Throwable ignored) {}
    }

    public synchronized void doubleClick() {
        if (!isAvailable()) return;
        try {
            robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
            robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
            robot.delay(60);
            robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
            robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        } catch (Throwable ignored) {}
    }

    public synchronized void scroll(int amount) {
        if (!isAvailable()) return;
        try {
            int adjusted = (int) Math.round(amount * scrollSensitivity);
            if (adjusted == 0) adjusted = amount > 0 ? 1 : -1;
            robot.mouseWheel(adjusted);
        } catch (Throwable ignored) {}
    }

    // ================= KEYBOARD CONTROLS =================

    public static int parseKeyCode(String key) {
        if (key == null || key.isEmpty()) return KeyEvent.VK_UNDEFINED;
        String u = key.toUpperCase().trim();
        switch (u) {
            case "CTRL":
            case "CONTROL":
            case "KEY_CTRL":
                return KeyEvent.VK_CONTROL;
            case "ALT":
            case "KEY_ALT":
                return KeyEvent.VK_ALT;
            case "SHIFT":
            case "KEY_SHIFT":
                return KeyEvent.VK_SHIFT;
            case "WIN":
            case "WINDOWS":
            case "KEY_WIN":
            case "META":
            case "SUPER":
                return KeyEvent.VK_WINDOWS;
            case "ENTER":
            case "RETURN":
                return KeyEvent.VK_ENTER;
            case "BACKSPACE":
            case "BKSP":
                return KeyEvent.VK_BACK_SPACE;
            case "TAB":
                return KeyEvent.VK_TAB;
            case "SPACE":
                return KeyEvent.VK_SPACE;
            case "ESC":
            case "ESCAPE":
                return KeyEvent.VK_ESCAPE;
            case "DEL":
            case "DELETE":
                return KeyEvent.VK_DELETE;
            case "CAPS":
            case "CAPS_LOCK":
                return KeyEvent.VK_CAPS_LOCK;
            case "UP":
            case "ARROW_UP":
                return KeyEvent.VK_UP;
            case "DOWN":
            case "ARROW_DOWN":
                return KeyEvent.VK_DOWN;
            case "LEFT":
            case "ARROW_LEFT":
                return KeyEvent.VK_LEFT;
            case "RIGHT":
            case "ARROW_RIGHT":
                return KeyEvent.VK_RIGHT;
            case "HOME":
                return KeyEvent.VK_HOME;
            case "END":
                return KeyEvent.VK_END;
            case "PAGE_UP":
            case "PGUP":
                return KeyEvent.VK_PAGE_UP;
            case "PAGE_DOWN":
            case "PGDN":
                return KeyEvent.VK_PAGE_DOWN;
            case "PRINTSCREEN":
            case "PRTSC":
                return KeyEvent.VK_PRINTSCREEN;
            default:
                if (u.matches("F\\d{1,2}")) {
                    int fNum = Integer.parseInt(u.substring(1));
                    if (fNum >= 1 && fNum <= 12) {
                        return KeyEvent.VK_F1 + (fNum - 1);
                    }
                }
                if (u.length() == 1) {
                    char c = u.charAt(0);
                    if (c >= 'A' && c <= 'Z') return KeyEvent.VK_A + (c - 'A');
                    if (c >= '0' && c <= '9') return KeyEvent.VK_0 + (c - '0');
                }
                return KeyEvent.VK_UNDEFINED;
        }
    }

    public synchronized void pressKey(int keyCode) {
        if (!isAvailable() || keyCode == KeyEvent.VK_UNDEFINED) return;
        try {
            robot.keyPress(keyCode);
            robot.keyRelease(keyCode);
        } catch (Throwable ignored) {}
    }

    public synchronized void keyDown(int keyCode) {
        if (!isAvailable() || keyCode == KeyEvent.VK_UNDEFINED) return;
        try {
            robot.keyPress(keyCode);
        } catch (Throwable ignored) {}
    }

    public synchronized void keyUp(int keyCode) {
        if (!isAvailable() || keyCode == KeyEvent.VK_UNDEFINED) return;
        try {
            robot.keyRelease(keyCode);
        } catch (Throwable ignored) {}
    }

    public synchronized void handleKeyDown(String key) {
        if ("MOUSE_LEFT".equalsIgnoreCase(key) || "L1".equalsIgnoreCase(key)) {
            mousePress(InputEvent.BUTTON1_DOWN_MASK);
            return;
        }
        if ("MOUSE_RIGHT".equalsIgnoreCase(key) || "R1".equalsIgnoreCase(key)) {
            mousePress(InputEvent.BUTTON3_DOWN_MASK);
            return;
        }
        int code = parseKeyCode(key);
        if (code != KeyEvent.VK_UNDEFINED) {
            keyDown(code);
        }
    }

    public synchronized void handleKeyUp(String key) {
        if ("MOUSE_LEFT".equalsIgnoreCase(key) || "L1".equalsIgnoreCase(key)) {
            mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
            return;
        }
        if ("MOUSE_RIGHT".equalsIgnoreCase(key) || "R1".equalsIgnoreCase(key)) {
            mouseRelease(InputEvent.BUTTON3_DOWN_MASK);
            return;
        }
        int code = parseKeyCode(key);
        if (code != KeyEvent.VK_UNDEFINED) {
            keyUp(code);
        }
    }

    public synchronized void executeHotkey(String... keys) {
        if (!isAvailable() || keys == null || keys.length == 0) return;
        try {
            int[] codes = new int[keys.length];
            for (int i = 0; i < keys.length; i++) {
                codes[i] = parseKeyCode(keys[i]);
            }

            for (int c : codes) {
                if (c == KeyEvent.VK_UNDEFINED) return;
            }

            // Press modifiers in order
            for (int i = 0; i < codes.length - 1; i++) {
                robot.keyPress(codes[i]);
                robot.delay(10);
            }

            // Press and release target key
            int target = codes[codes.length - 1];
            robot.keyPress(target);
            robot.delay(25);
            robot.keyRelease(target);
            robot.delay(10);

            // Release modifiers in reverse order
            for (int i = codes.length - 2; i >= 0; i--) {
                robot.keyRelease(codes[i]);
                robot.delay(10);
            }
        } catch (Throwable ignored) {}
    }

    public synchronized void handleSpecialKey(String key) {
        if (!isAvailable()) return;
        int code = parseKeyCode(key);
        if (code != KeyEvent.VK_UNDEFINED) {
            pressKey(code);
        }
    }

    public synchronized void typeChar(char c) {
        if (!isAvailable()) return;
        try {
            // Check symbol table first
            if (SYMBOL_MAP.containsKey(c)) {
                KeyStrokeInfo info = SYMBOL_MAP.get(c);
                if (info.shift) robot.keyPress(KeyEvent.VK_SHIFT);
                robot.keyPress(info.keyCode);
                robot.keyRelease(info.keyCode);
                if (info.shift) robot.keyRelease(KeyEvent.VK_SHIFT);
                return;
            }

            // Letters A-Z
            if (Character.isLetter(c)) {
                boolean upper = Character.isUpperCase(c);
                char upperChar = Character.toUpperCase(c);
                int keyCode = KeyEvent.VK_A + (upperChar - 'A');

                // Check PC hardware caps lock state to avoid Shift-inversion
                boolean hwCaps = false;
                try {
                    hwCaps = Toolkit.getDefaultToolkit().getLockingKeyState(KeyEvent.VK_CAPS_LOCK);
                } catch (Throwable ignored) {}

                boolean needShift = upper ^ hwCaps;
                if (needShift) robot.keyPress(KeyEvent.VK_SHIFT);
                robot.keyPress(keyCode);
                robot.keyRelease(keyCode);
                if (needShift) robot.keyRelease(KeyEvent.VK_SHIFT);
                return;
            }

            // Fallback for special unicode characters: paste via clipboard
            pasteText(String.valueOf(c));
        } catch (Throwable t) {
            // Safe fallback
            pasteText(String.valueOf(c));
        }
    }

    public synchronized void pasteText(String text) {
        if (!isAvailable() || text == null || text.isEmpty()) return;
        try {
            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
            StringSelection selection = new StringSelection(text);
            clipboard.setContents(selection, null);

            boolean isMac = System.getProperty("os.name", "").toLowerCase().contains("mac");
            int modifierKey = isMac ? KeyEvent.VK_META : KeyEvent.VK_CONTROL;

            robot.keyPress(modifierKey);
            robot.keyPress(KeyEvent.VK_V);
            robot.keyRelease(KeyEvent.VK_V);
            robot.keyRelease(modifierKey);
        } catch (Throwable ignored) {}
    }
}
