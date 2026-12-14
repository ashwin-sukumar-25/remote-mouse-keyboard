import 'dart:async';
import 'dart:io';

class DiscoveredDevice {
  final String name;
  final String ip;

  DiscoveredDevice(this.name, this.ip);
}

class DiscoveryService {
  static const int port = 6000;

  Future<List<DiscoveredDevice>> discover() async {
    List<DiscoveredDevice> devices = [];

    RawDatagramSocket? socket;
    try {
      socket = await RawDatagramSocket.bind(
        InternetAddress.anyIPv4,
        0,
      );

      socket.broadcastEnabled = true;

      socket.send(
        "DISCOVER_REMOTE_SERVER".codeUnits,
        InternetAddress("255.255.255.255"),
        port,
      );

      socket.listen((event) {
        if (event == RawSocketEvent.read) {
          final dg = socket?.receive();
          if (dg == null) return;

          final msg = String.fromCharCodes(dg.data).trim();
          if (msg.startsWith("REMOTE_SERVER:")) {
            final payload = msg.substring(14);
            final parts = payload.split(":");
            final name = parts.isNotEmpty ? parts[0] : "Remote-PC";
            final ip = dg.address.address;

            if (!devices.any((d) => d.ip == ip)) {
              devices.add(DiscoveredDevice(name, ip));
            }
          }
        }
      });

      await Future.delayed(const Duration(milliseconds: 1800));
    } catch (_) {
    } finally {
      socket?.close();
    }

    return devices;
  }

  Future<String?> getLocalIp() async {
    try {
      final interfaces = await NetworkInterface.list(
        type: InternetAddressType.IPv4,
        includeLoopback: false,
      );
      for (final iface in interfaces) {
        for (final addr in iface.addresses) {
          if (!addr.isLoopback && !addr.address.startsWith("127.")) {
            return addr.address;
          }
        }
      }
    } catch (_) {}

    try {
      final result = await Process.run('hostname', ['-I']);
      final ip = (result.stdout as String).trim().split(' ').first;
      if (ip.isNotEmpty && !ip.startsWith('127.')) {
        return ip;
      }
    } catch (_) {}
    return null;
  }
}

final discoveryService = DiscoveryService();
