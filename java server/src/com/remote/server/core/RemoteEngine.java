package com.remote.server.core;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class RemoteEngine {
    private int tcpPort = 5000;
    private int udpPort = 6000;

    private final InputController inputController;
    private final List<ServerEventListener> listeners = new ArrayList<>();
    private final Map<String, ClientSession> activeClients = new ConcurrentHashMap<>();

    private volatile boolean running = false;
    private ServerSocket serverSocket;
    private Thread tcpThread;
    private DiscoveryServer discoveryServer;

    // Statistics
    private final AtomicLong totalCommands = new AtomicLong(0);
    private final AtomicLong mouseMovesCount = new AtomicLong(0);
    private final AtomicLong clicksCount = new AtomicLong(0);
    private final AtomicLong keystrokesCount = new AtomicLong(0);
    private long serverStartTime = 0;

    public RemoteEngine(InputController inputController) {
        this.inputController = inputController;
    }

    public synchronized void addListener(ServerEventListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public synchronized void removeListener(ServerEventListener listener) {
        listeners.remove(listener);
    }

    public int getTcpPort() {
        return tcpPort;
    }

    public void setTcpPort(int tcpPort) {
        if (!running) this.tcpPort = tcpPort;
    }

    public int getUdpPort() {
        return udpPort;
    }

    public void setUdpPort(int udpPort) {
        if (!running) this.udpPort = udpPort;
    }

    public InputController getInputController() {
        return inputController;
    }

    public boolean isRunning() {
        return running;
    }

    public Map<String, ClientSession> getActiveClients() {
        return Collections.unmodifiableMap(activeClients);
    }

    public long getTotalCommands() {
        return totalCommands.get();
    }

    public long getMouseMovesCount() {
        return mouseMovesCount.get();
    }

    public long getClicksCount() {
        return clicksCount.get();
    }

    public long getKeystrokesCount() {
        return keystrokesCount.get();
    }

    public long getUptimeSeconds() {
        if (!running || serverStartTime == 0) return 0;
        return (System.currentTimeMillis() - serverStartTime) / 1000;
    }

    public synchronized boolean start() {
        if (running) return true;

        try {
            serverSocket = new ServerSocket(tcpPort);
            running = true;
            serverStartTime = System.currentTimeMillis();

            // Start UDP discovery & movement server
            discoveryServer = new DiscoveryServer(udpPort, tcpPort, inputController, new InternalUdpListener());
            discoveryServer.start();

            // Start TCP Client Acceptor
            tcpThread = new Thread(this::acceptTcpClients, "TCP-Server-Acceptor");
            tcpThread.start();

            notifyLog("INFO", "SERVER", "TCP control server started on port " + tcpPort);
            for (ServerEventListener l : listeners) {
                l.onServerStarted(tcpPort, udpPort);
            }
            return true;
        } catch (Exception e) {
            stop();
            notifyError("Failed to start server on port " + tcpPort + ": " + e.getMessage(), e);
            return false;
        }
    }

    private void acceptTcpClients() {
        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                Socket clientSocket = serverSocket.accept();
                clientSocket.setTcpNoDelay(true);

                String clientId = clientSocket.getInetAddress().getHostAddress() + ":" + clientSocket.getPort();
                ClientSession session = new ClientSession(clientId, clientSocket);
                activeClients.put(clientId, session);

                notifyLog("INFO", "CONNECT", "Client connected: " + session.getIpAddress());
                for (ServerEventListener l : listeners) {
                    l.onClientConnected(session);
                }

                new Thread(() -> handleClientSession(session), "Client-Worker-" + clientId).start();
            } catch (Exception e) {
                if (running) {
                    notifyLog("WARN", "SERVER", "Accept loop message: " + e.getMessage());
                }
            }
        }
    }

    private void handleClientSession(ClientSession session) {
        String clientIp = session.getIpAddress();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(session.getSocket().getInputStream()))) {
            String line = in.readLine();
            if (line == null) return;

            // Handle HTTP requests from phone cameras / Google Lens opening the QR link
            if (line.startsWith("GET ")) {
                sendHttpLandingPage(session.getSocket());
                return;
            }

            // Standard TCP command loop
            while (running && line != null) {
                line = line.trim();
                if ("DISCONNECT".equals(line)) {
                    break;
                }
                session.recordCommand();
                totalCommands.incrementAndGet();
                processTcpCommand(line, clientIp);
                line = in.readLine();
            }
        } catch (Exception e) {
            notifyLog("INFO", "CLIENT", "Session ended for " + clientIp);
        } finally {
            disconnectClient(session.getId());
        }
    }

    private void sendHttpLandingPage(Socket socket) {
        try (java.io.OutputStream out = socket.getOutputStream()) {
            String myIp = com.remote.server.util.NetworkUtils.getPrimaryLocalIp();
            String deepLink = "remotemouse://connect?ip=" + myIp + "&port=" + tcpPort;
            String html = "<!DOCTYPE html><html><head>"
                    + "<meta name='viewport' content='width=device-width, initial-scale=1.0'>"
                    + "<title>Remote Controller Connect</title>"
                    + "<style>"
                    + "body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; background: #0e0f17; color: #fff; text-align: center; padding: 30px 16px; }"
                    + ".card { background: #1c1f2e; border: 1px solid #2c3148; border-radius: 20px; padding: 28px; max-width: 380px; margin: 0 auto; box-shadow: 0 10px 30px rgba(0,0,0,0.5); }"
                    + ".btn { display: block; background: #6c63ff; color: #fff; font-weight: bold; padding: 16px 20px; border-radius: 12px; text-decoration: none; font-size: 17px; margin: 24px 0; }"
                    + ".ip { font-family: monospace; font-size: 18px; color: #7dcfff; background: #10121d; padding: 8px 12px; border-radius: 8px; display: inline-block; }"
                    + "</style></head><body>"
                    + "<div class='card'>"
                    + "<h2>⚡ Remote Controller</h2>"
                    + "<p style='color:#a0a5b8;'>QR Scan Successful!</p>"
                    + "<a href='" + deepLink + "' class='btn'>🚀 Open Remote App</a>"
                    + "<p style='color:#8a90a5; font-size:13px;'>PC Address:</p>"
                    + "<span class='ip'>" + myIp + ":" + tcpPort + "</span>"
                    + "</div>"
                    + "<script>"
                    + "setTimeout(function() { window.location.href = '" + deepLink + "'; }, 350);"
                    + "</script></body></html>";

            byte[] htmlBytes = html.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            String header = "HTTP/1.1 200 OK\r\n"
                    + "Content-Type: text/html; charset=UTF-8\r\n"
                    + "Content-Length: " + htmlBytes.length + "\r\n"
                    + "Connection: close\r\n\r\n";
            out.write(header.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            out.write(htmlBytes);
            out.flush();
            notifyLog("INFO", "QR-SCAN", "Served QR connect page to browser");
        } catch (Exception ignored) {}
    }

    public void disconnectClient(String clientId) {
        ClientSession session = activeClients.remove(clientId);
        if (session != null) {
            session.close();
            notifyLog("INFO", "DISCONNECT", "Client disconnected: " + session.getIpAddress());
            for (ServerEventListener l : listeners) {
                l.onClientDisconnected(session);
            }
        }
    }

    public synchronized void stop() {
        if (!running) return;
        running = false;

        // Disconnect all clients
        for (String id : new ArrayList<>(activeClients.keySet())) {
            disconnectClient(id);
        }
        activeClients.clear();

        // Close discovery server
        if (discoveryServer != null) {
            discoveryServer.stop();
            discoveryServer = null;
        }

        // Close TCP socket
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (Exception ignored) {}
        }

        if (tcpThread != null) {
            tcpThread.interrupt();
            tcpThread = null;
        }

        notifyLog("INFO", "SERVER", "Server stopped.");
        for (ServerEventListener l : listeners) {
            l.onServerStopped();
        }
    }

    public synchronized void restart() {
        stop();
        try {
            Thread.sleep(200);
        } catch (InterruptedException ignored) {}
        start();
    }

    // ================= COMMAND PROCESSOR =================

    private void processTcpCommand(String cmd, String clientIp) {
        if (cmd.isEmpty()) return;

        try {
            if (cmd.equals("LEFT_CLICK")) {
                clicksCount.incrementAndGet();
                inputController.leftClick();
                notifyCommand(clientIp, "CLICK", "LEFT_CLICK");
            } else if (cmd.equals("RIGHT_CLICK")) {
                clicksCount.incrementAndGet();
                inputController.rightClick();
                notifyCommand(clientIp, "CLICK", "RIGHT_CLICK");
            } else if (cmd.equals("MIDDLE_CLICK")) {
                clicksCount.incrementAndGet();
                inputController.middleClick();
                notifyCommand(clientIp, "CLICK", "MIDDLE_CLICK");
            } else if (cmd.equals("DOUBLE_CLICK")) {
                clicksCount.incrementAndGet();
                inputController.doubleClick();
                notifyCommand(clientIp, "CLICK", "DOUBLE_CLICK");
            } else if (cmd.startsWith("MOUSE_DOWN ")) {
                clicksCount.incrementAndGet();
                String btn = cmd.substring(11).trim();
                inputController.handleMouseDown(btn);
                notifyCommand(clientIp, "CLICK", "MOUSE_DOWN " + btn);
            } else if (cmd.startsWith("MOUSE_UP ")) {
                String btn = cmd.substring(9).trim();
                inputController.handleMouseUp(btn);
                notifyCommand(clientIp, "CLICK", "MOUSE_UP " + btn);
            } else if (cmd.startsWith("SCROLL ")) {
                try {
                    int dy = Integer.parseInt(cmd.substring(7).trim());
                    inputController.scroll(dy);
                    notifyCommand(clientIp, "SCROLL", "dy=" + dy);
                } catch (NumberFormatException ignored) {}
            } else if (cmd.startsWith("MOVE ")) {
                mouseMovesCount.incrementAndGet();
                String[] parts = cmd.split("\\s+");
                if (parts.length >= 3) {
                    int dx = Integer.parseInt(parts[1]);
                    int dy = Integer.parseInt(parts[2]);
                    inputController.moveMouse(dx, dy);
                    notifyCommand(clientIp, "MOUSE", "MOVE dx=" + dx + ", dy=" + dy);
                }
            } else if (cmd.startsWith("HOTKEY ")) {
                keystrokesCount.incrementAndGet();
                String[] keys = cmd.substring(7).trim().split("\\s+");
                inputController.executeHotkey(keys);
                notifyCommand(clientIp, "KEY", "HOTKEY " + String.join("+", keys));
            } else if (cmd.startsWith("KEY_DOWN ")) {
                keystrokesCount.incrementAndGet();
                String key = cmd.substring(9).trim();
                inputController.handleKeyDown(key);
                notifyCommand(clientIp, "KEY", "DOWN " + key);
            } else if (cmd.startsWith("KEY_UP ")) {
                String key = cmd.substring(7).trim();
                inputController.handleKeyUp(key);
                notifyCommand(clientIp, "KEY", "UP " + key);
            } else if (cmd.startsWith("KEY ")) {
                keystrokesCount.incrementAndGet();
                String keyContent = cmd.substring(4);
                if (keyContent.length() == 1) {
                    char c = keyContent.charAt(0);
                    inputController.typeChar(c);
                    notifyCommand(clientIp, "KEY", "'" + c + "'");
                } else {
                    inputController.handleSpecialKey(keyContent);
                    notifyCommand(clientIp, "KEY", keyContent);
                }
            } else if (cmd.startsWith("TYPE ")) {
                keystrokesCount.incrementAndGet();
                String text = cmd.substring(5);
                for (char c : text.toCharArray()) {
                    inputController.typeChar(c);
                }
                notifyCommand(clientIp, "KEY", "TYPE \"" + text + "\"");
            } else {
                // Special keys directly sent e.g. ENTER, BACKSPACE, TAB, ESC, etc.
                keystrokesCount.incrementAndGet();
                inputController.handleSpecialKey(cmd);
                notifyCommand(clientIp, "KEY", cmd);
            }
        } catch (Exception e) {
            notifyError("Command execution error for '" + cmd + "': " + e.getMessage(), e);
        }
    }

    private void notifyCommand(String clientIp, String category, String detail) {
        for (ServerEventListener l : listeners) {
            l.onCommandExecuted(clientIp, category, detail);
        }
    }

    private void notifyLog(String level, String category, String msg) {
        for (ServerEventListener l : listeners) {
            l.onLogMessage(level, category, msg);
        }
    }

    private void notifyError(String msg, Throwable t) {
        for (ServerEventListener l : listeners) {
            l.onError(msg, t);
        }
    }

    private class InternalUdpListener implements ServerEventListener {
        @Override
        public void onServerStarted(int tcpPort, int udpPort) {}
        @Override
        public void onServerStopped() {}
        @Override
        public void onClientConnected(ClientSession client) {}
        @Override
        public void onClientDisconnected(ClientSession client) {}
        @Override
        public void onCommandExecuted(String clientIp, String commandCategory, String commandDetail) {
            totalCommands.incrementAndGet();
            if ("MOUSE".equals(commandCategory)) mouseMovesCount.incrementAndGet();
            notifyCommand(clientIp, commandCategory, commandDetail);
        }
        @Override
        public void onLogMessage(String level, String category, String message) {
            notifyLog(level, category, message);
        }
        @Override
        public void onError(String message, Throwable t) {
            notifyError(message, t);
        }
    }
}
