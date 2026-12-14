package com.remote.server.util;

import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.net.*;
import java.util.*;

public class NetworkUtils {

    public static String getHostName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "Remote-PC";
        }
    }

    public static List<String> getAllLocalIpAddresses() {
        Set<String> addresses = new LinkedHashSet<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces == null) return Collections.singletonList("127.0.0.1");

            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (iface.isLoopback() || !iface.isUp()) continue;

                String name = iface.getName().toLowerCase();
                // Skip virtual adapters if possible
                if (name.contains("docker") || name.contains("vbox") || name.contains("virbr") || name.contains("vmnet")) {
                    continue;
                }

                Enumeration<InetAddress> inetAddresses = iface.getInetAddresses();
                while (inetAddresses.hasMoreElements()) {
                    InetAddress addr = inetAddresses.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress() && !addr.isLinkLocalAddress()) {
                        addresses.add(addr.getHostAddress());
                    }
                }
            }
        } catch (Exception ignored) {}

        if (addresses.isEmpty()) {
            try {
                String ip = InetAddress.getLocalHost().getHostAddress();
                if (!"127.0.0.1".equals(ip)) addresses.add(ip);
            } catch (Exception ignored) {}
        }

        if (addresses.isEmpty()) {
            addresses.add("127.0.0.1");
        }

        return new ArrayList<>(addresses);
    }

    public static String getPrimaryLocalIp() {
        List<String> ips = getAllLocalIpAddresses();
        return ips.isEmpty() ? "127.0.0.1" : ips.get(0);
    }

    public static void copyToClipboard(String text) {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
        } catch (Throwable ignored) {}
    }
}
