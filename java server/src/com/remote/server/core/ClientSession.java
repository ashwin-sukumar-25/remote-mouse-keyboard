package com.remote.server.core;

import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ClientSession {
    private final String id;
    private final Socket socket;
    private final String ipAddress;
    private final LocalDateTime connectedAt;
    private long commandsCount = 0;
    private LocalDateTime lastActiveAt;

    public ClientSession(String id, Socket socket) {
        this.id = id;
        this.socket = socket;
        this.ipAddress = socket.getInetAddress().getHostAddress();
        this.connectedAt = LocalDateTime.now();
        this.lastActiveAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public Socket getSocket() {
        return socket;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public LocalDateTime getConnectedAt() {
        return connectedAt;
    }

    public String getFormattedConnectedTime() {
        return connectedAt.format(DateTimeFormatter.ofPattern("HH:mm:ss"));
    }

    public synchronized void recordCommand() {
        this.commandsCount++;
        this.lastActiveAt = LocalDateTime.now();
    }

    public synchronized long getCommandsCount() {
        return commandsCount;
    }

    public synchronized LocalDateTime getLastActiveAt() {
        return lastActiveAt;
    }

    public void close() {
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (Exception ignored) {}
    }
}
