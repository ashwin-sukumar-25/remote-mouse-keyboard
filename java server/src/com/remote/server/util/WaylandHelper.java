package com.remote.server.util;

import java.awt.Desktop;
import java.net.URI;

public class WaylandHelper {

    // Sample YouTube tutorial link (user can replace this URL)
    public static final String TUTORIAL_VIDEO_URL = "https://www.youtube.com/watch?v=sample_wayland_fix";

    public static boolean isWayland() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (!os.contains("linux")) {
            return false;
        }

        String sessionType = System.getenv("XDG_SESSION_TYPE");
        if (sessionType != null && sessionType.trim().equalsIgnoreCase("wayland")) {
            return true;
        }

        String waylandDisplay = System.getenv("WAYLAND_DISPLAY");
        return waylandDisplay != null && !waylandDisplay.trim().isEmpty();
    }

    public static void openTutorialVideo() {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(TUTORIAL_VIDEO_URL));
            } else {
                // Fallback using xdg-open on Linux
                new ProcessBuilder("xdg-open", TUTORIAL_VIDEO_URL).start();
            }
        } catch (Throwable ignored) {}
    }
}
