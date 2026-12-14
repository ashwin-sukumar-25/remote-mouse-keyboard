import 'dart:io';

class SocketService {
  Socket? _tcpSocket;
  RawDatagramSocket? _udpSocket;
  String? _targetIp;
  static const int tcpPort = 5000;
  static const int udpPort = 6000;

  bool get isConnected => _tcpSocket != null;

  Future<bool> connect(String ip, int port) async {
    try {
      disconnect();
      _targetIp = ip;

      // Establish TCP connection for clicks & keyboard
      _tcpSocket = await Socket.connect(
        ip,
        tcpPort,
        timeout: const Duration(seconds: 5),
      );
      _tcpSocket?.setOption(SocketOption.tcpNoDelay, true);

      // Initialize UDP socket for low-latency mouse movements
      _udpSocket = await RawDatagramSocket.bind(InternetAddress.anyIPv4, 0);

      return true;
    } catch (_) {
      disconnect();
      return false;
    }
  }

  /// Sends reliable control commands over TCP (Clicks, Keyboard events, Scroll)
  void sendTcp(String msg) {
    try {
      _tcpSocket?.write("$msg\n");
    } catch (_) {}
  }

  /// Sends real-time movement deltas over UDP
  void sendUdp(String msg) {
    try {
      if (_udpSocket != null && _targetIp != null) {
        _udpSocket!.send(
          msg.codeUnits,
          InternetAddress(_targetIp!),
          udpPort,
        );
      }
    } catch (_) {}
  }

  void disconnect() {
    try {
      if (_tcpSocket != null) {
        _tcpSocket?.write("DISCONNECT\n");
      }
      _tcpSocket?.destroy();
      _udpSocket?.close();
    } catch (_) {}
    _tcpSocket = null;
    _udpSocket = null;
    _targetIp = null;
  }
}

final socketService = SocketService();