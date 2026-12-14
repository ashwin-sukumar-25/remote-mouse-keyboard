package com.remote.server;

import com.remote.server.core.ClientSession;
import com.remote.server.core.InputController;
import com.remote.server.core.RemoteEngine;
import com.remote.server.core.ServerEventListener;
import com.remote.server.ui.MainFrame;
import com.remote.server.util.NetworkUtils;

import javax.swing.*;
import java.awt.*;

public class RemoteServerApp {

    public static void main(String[] args) {
        boolean cliMode = false;
        int tcpPort = 5000;
        int udpPort = 6000;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if ("--cli".equalsIgnoreCase(arg) || "--headless".equalsIgnoreCase(arg)) {
                cliMode = true;
            } else if ("--port".equalsIgnoreCase(arg) && i + 1 < args.length) {
                try { tcpPort = Integer.parseInt(args[++i]); } catch (Exception ignored) {}
            } else if ("--udp-port".equalsIgnoreCase(arg) && i + 1 < args.length) {
                try { udpPort = Integer.parseInt(args[++i]); } catch (Exception ignored) {}
            }
        }

        // Initialize core engine
        InputController inputController = new InputController();
        RemoteEngine engine = new RemoteEngine(inputController);
        engine.setTcpPort(tcpPort);
        engine.setUdpPort(udpPort);

        // Shutdown hook
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\n[RemoteServer] Shutting down...");
            engine.stop();
        }));

        // Determine if GUI can be displayed
        boolean displayAvailable = false;
        if (!cliMode) {
            try {
                displayAvailable = !GraphicsEnvironment.isHeadless() &&
                        GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice() != null;
            } catch (Throwable t) {
                displayAvailable = false;
            }
        }

        if (displayAvailable && !cliMode) {
            launchGui(engine);
        } else {
            launchCli(engine);
        }
    }

    private static void launchGui(RemoteEngine engine) {
        try {
            // Enable anti-aliased font rendering
            System.setProperty("awt.useSystemAAFontSettings", "on");
            System.setProperty("swing.aatext", "true");

            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}

            SwingUtilities.invokeLater(() -> {
                try {
                    MainFrame frame = new MainFrame(engine);
                    frame.setVisible(true);

                    // Auto-start engine
                    engine.start();
                } catch (Throwable t) {
                    System.err.println("GUI initialization failed, falling back to CLI: " + t.getMessage());
                    launchCli(engine);
                }
            });
        } catch (Throwable t) {
            System.err.println("GUI setup error, falling back to CLI: " + t.getMessage());
            launchCli(engine);
        }
    }

    private static void launchCli(RemoteEngine engine) {
        System.out.println("=================================================");
        System.out.println("     ⚡ REMOTE CONTROLLER SERVER (CLI MODE) ⚡    ");
        System.out.println("=================================================");
        System.out.println("Host Name:    " + NetworkUtils.getHostName());
        System.out.println("Local IP(s):  " + String.join(", ", NetworkUtils.getAllLocalIpAddresses()));
        System.out.println("TCP Port:     " + engine.getTcpPort());
        System.out.println("UDP Port:     " + engine.getUdpPort());
        System.out.println("Robot Status: " + (engine.getInputController().isAvailable() ? "ACTIVE (Full Control)" : "LIMITED/HEADLESS"));
        System.out.println("-------------------------------------------------");
        System.out.println("Press Ctrl+C to terminate server.");
        System.out.println("=================================================\n");

        engine.addListener(new ServerEventListener() {
            @Override
            public void onServerStarted(int tcpPort, int udpPort) {
                System.out.println("[SERVER] Running on TCP " + tcpPort + " & UDP " + udpPort);
            }

            @Override
            public void onServerStopped() {
                System.out.println("[SERVER] Stopped.");
            }

            @Override
            public void onClientConnected(ClientSession client) {
                System.out.println("[CLIENT] Connected from " + client.getIpAddress());
            }

            @Override
            public void onClientDisconnected(ClientSession client) {
                System.out.println("[CLIENT] Disconnected from " + client.getIpAddress());
            }

            @Override
            public void onCommandExecuted(String clientIp, String commandCategory, String commandDetail) {
                // To avoid flooding the console on mouse move, only log non-movement or periodic
                if (!"MOUSE".equals(commandCategory)) {
                    System.out.println("[" + commandCategory + "] " + clientIp + ": " + commandDetail);
                }
            }

            @Override
            public void onLogMessage(String level, String category, String message) {
                System.out.println("[" + level + "] [" + category + "] " + message);
            }

            @Override
            public void onError(String message, Throwable t) {
                System.err.println("[ERROR] " + message);
            }
        });

        engine.start();

        // Keep main thread alive in CLI mode
        try {
            Thread.currentThread().join();
        } catch (InterruptedException ignored) {}
    }
}
