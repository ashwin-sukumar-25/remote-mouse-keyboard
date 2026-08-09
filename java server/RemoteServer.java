import java.awt.*;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.*;
import java.net.*;

/**
 * RemoteServer
 * ------------
 * Hybrid UDP/TCP Remote Control Server
 * - UDP Port 6000: Auto-discovery & High-frequency Mouse Movements (Low Latency)
 * - TCP Port 5000: Reliable Control Commands (Clicks & Keypresses)
 */
public class RemoteServer {

    private static final int TCP_PORT = 5000;
    private static final int UDP_PORT = 6000;

    public static void main(String[] args) {
        try {
            Robot robot = new Robot();
            startUdpListener(robot);
            startTcpServer(robot);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ================= UDP LISTENER (Discovery + Mouse Movement) =================

    private static void startUdpListener(Robot robot) {
        new Thread(() -> {
            try (DatagramSocket socket = new DatagramSocket(UDP_PORT)) {
                socket.setBroadcast(true);
                System.out.println("UDP listener active on port " + UDP_PORT + " (Discovery & Movement)");

                byte[] buffer = new byte[1024];

                while (!Thread.currentThread().isInterrupted()) {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    socket.receive(packet);

                    String msg = new String(packet.getData(), 0, packet.getLength()).trim();

                    if ("DISCOVER_REMOTE_SERVER".equals(msg)) {
                        String pcName = InetAddress.getLocalHost().getHostName();
                        byte[] data = ("REMOTE_SERVER:" + pcName).getBytes();

                        DatagramPacket resp = new DatagramPacket(
                                data, data.length, packet.getAddress(), packet.getPort()
                        );
                        socket.send(resp);
                        System.out.println("Discovery response sent to " + packet.getAddress());
                    } 
                    else if (msg.startsWith("MOVE ")) {
                        handleMoveCommand(msg, robot);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    // ================= TCP CONTROL SERVER (Clicks & Keyboard) =================

    private static void startTcpServer(Robot robot) throws Exception {
        ServerSocket serverSocket = new ServerSocket(TCP_PORT);
        System.out.println("TCP control server started on port " + TCP_PORT);

        while (true) {
            Socket client = serverSocket.accept();
            System.out.println("TCP Client connected: " + client.getInetAddress());

            // Handle client connection in a separate thread
            new Thread(() -> handleTcpClient(client, robot)).start();
        }
    }

    private static void handleTcpClient(Socket client, Robot robot) {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()))) {
            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if ("DISCONNECT".equals(line)) break;
                handleTcpCommand(line, robot);
            }
        } catch (IOException e) {
            System.out.println("Client session ended: " + e.getMessage());
        } finally {
            try { client.close(); } catch (IOException ignored) {}
            System.out.println("TCP Client disconnected");
        }
    }

    // ================= COMMAND DISPATCHERS =================

    private static void handleMoveCommand(String cmd, Robot robot) {
        try {
            String[] p = cmd.split(" ");
            int dx = Integer.parseInt(p[1]);
            int dy = Integer.parseInt(p[2]);

            Point cur = MouseInfo.getPointerInfo().getLocation();
            robot.mouseMove(cur.x + dx, cur.y + dy);
        } catch (Exception ignored) {}
    }

    private static void handleTcpCommand(String cmd, Robot robot) {
        if (cmd.equals("LEFT_CLICK")) {
            robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
            robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        }
        else if (cmd.equals("RIGHT_CLICK")) {
            robot.mousePress(InputEvent.BUTTON3_DOWN_MASK);
            robot.mouseRelease(InputEvent.BUTTON3_DOWN_MASK);
        }
        else if (cmd.startsWith("KEY ")) {
            char c = cmd.substring(4).charAt(0);
            typeChar(robot, c);
        }
        else if (cmd.equals("BACKSPACE")) {
            robot.keyPress(KeyEvent.VK_BACK_SPACE);
            robot.keyRelease(KeyEvent.VK_BACK_SPACE);
        }
        else if (cmd.equals("ENTER")) {
            robot.keyPress(KeyEvent.VK_ENTER);
            robot.keyRelease(KeyEvent.VK_ENTER);
        }
        else if (cmd.equals("SPACE")) {
            robot.keyPress(KeyEvent.VK_SPACE);
            robot.keyRelease(KeyEvent.VK_SPACE);
        }
    }

    private static void typeChar(Robot robot, char c) {
        try {
            boolean upper = Character.isUpperCase(c);
            int code = KeyEvent.getExtendedKeyCodeForChar(c);

            if (code == KeyEvent.VK_UNDEFINED) return;

            if (upper) robot.keyPress(KeyEvent.VK_SHIFT);

            robot.keyPress(code);
            robot.keyRelease(code);

            if (upper) robot.keyRelease(KeyEvent.VK_SHIFT);
        } catch (Exception ignored) {}
    }
}