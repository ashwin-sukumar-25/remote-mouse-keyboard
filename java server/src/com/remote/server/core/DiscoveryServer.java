package com.remote.server.core;

import com.remote.server.util.NetworkUtils;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.nio.charset.StandardCharsets;

public class DiscoveryServer {
    private final int udpPort;
    private final int tcpPort;
    private final InputController inputController;
    private final ServerEventListener listener;
    private volatile boolean running = false;
    private DatagramSocket socket;
    private Thread listenerThread;

    public DiscoveryServer(int udpPort, int tcpPort, InputController inputController, ServerEventListener listener) {
        this.udpPort = udpPort;
        this.tcpPort = tcpPort;
        this.inputController = inputController;
        this.listener = listener;
    }

    public synchronized void start() {
        if (running) return;
        running = true;

        listenerThread = new Thread(() -> {
            try {
                socket = new DatagramSocket(udpPort);
                socket.setBroadcast(true);
                if (listener != null) {
                    listener.onLogMessage("INFO", "UDP", "Discovery & fast movement listener active on port " + udpPort);
                }

                byte[] buffer = new byte[1024];

                while (running && !Thread.currentThread().isInterrupted()) {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    socket.receive(packet);

                    String msg = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8).trim();
                    String clientIp = packet.getAddress().getHostAddress();

                    if ("DISCOVER_REMOTE_SERVER".equals(msg)) {
                        String pcName = NetworkUtils.getHostName();
                        String responseText = "REMOTE_SERVER:" + pcName + ":" + tcpPort;
                        byte[] respBytes = responseText.getBytes(StandardCharsets.UTF_8);

                        DatagramPacket resp = new DatagramPacket(
                                respBytes, respBytes.length, packet.getAddress(), packet.getPort()
                        );
                        socket.send(resp);

                        if (listener != null) {
                            listener.onLogMessage("INFO", "DISCOVERY", "Discovered by " + clientIp + " (" + pcName + ")");
                        }
                    } else if (msg.startsWith("MOVE ")) {
                        handleUdpMove(msg, clientIp);
                    }
                }
            } catch (Exception e) {
                if (running && listener != null) {
                    listener.onError("UDP Discovery socket error: " + e.getMessage(), e);
                }
            } finally {
                stop();
            }
        }, "UDP-Discovery-Thread");

        listenerThread.start();
    }

    private void handleUdpMove(String msg, String clientIp) {
        try {
            String[] parts = msg.split("\\s+");
            if (parts.length >= 3) {
                int dx = Integer.parseInt(parts[1]);
                int dy = Integer.parseInt(parts[2]);
                inputController.moveMouse(dx, dy);
                if (listener != null) {
                    listener.onCommandExecuted(clientIp, "MOUSE", "MOVE dx=" + dx + ", dy=" + dy);
                }
            }
        } catch (Exception ignored) {}
    }

    public synchronized void stop() {
        running = false;
        if (socket != null && !socket.isClosed()) {
            try {
                socket.close();
            } catch (Exception ignored) {}
        }
        if (listenerThread != null) {
            listenerThread.interrupt();
            listenerThread = null;
        }
    }

    public boolean isRunning() {
        return running;
    }
}
