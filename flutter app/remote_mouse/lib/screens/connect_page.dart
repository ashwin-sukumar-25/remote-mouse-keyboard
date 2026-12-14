import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../services/discovery_service.dart';
import '../services/socket_service.dart';
import 'mouse_page.dart';

class ConnectPage extends StatefulWidget {
  const ConnectPage({super.key});

  @override
  State<ConnectPage> createState() => _ConnectPageState();
}

class _ConnectPageState extends State<ConnectPage> {
  static const _deeplinkChannel = MethodChannel('com.example.remote_mouse/deeplink');

  bool scanning = false;
  List<DiscoveredDevice> devices = [];
  final ipController = TextEditingController();
  String? localIp;
  bool isConnecting = false;
  String? errorMessage;

  @override
  void initState() {
    super.initState();
    SystemChrome.setPreferredOrientations([
      DeviceOrientation.portraitUp,
      DeviceOrientation.portraitDown,
    ]);
    _loadLocalIp();
    _checkInitialDeepLink();
    scan();
  }

  @override
  void dispose() {
    ipController.dispose();
    super.dispose();
  }

  Future<void> _checkInitialDeepLink() async {
    try {
      final String? deepLinkIp = await _deeplinkChannel.invokeMethod<String>('getInitialConnectIp');
      if (deepLinkIp != null && deepLinkIp.isNotEmpty && mounted) {
        connect(deepLinkIp);
      }
    } catch (_) {}
  }

  Future<void> _loadLocalIp() async {
    final ip = await discoveryService.getLocalIp();
    if (mounted) {
      setState(() => localIp = ip);
    }
  }

  Future<void> scan() async {
    if (scanning) return;
    setState(() {
      scanning = true;
      errorMessage = null;
      devices.clear();
    });

    final result = await discoveryService.discover();

    if (mounted) {
      setState(() {
        devices = result;
        scanning = false;
      });
    }
  }

  Future<void> connect(String ip) async {
    final targetIp = ip.trim();
    if (targetIp.isEmpty) {
      setState(() => errorMessage = "Please enter an IP address");
      return;
    }

    setState(() {
      isConnecting = true;
      errorMessage = null;
    });

    bool ok = await socketService.connect(targetIp, 5000);
    if (mounted) {
      setState(() => isConnecting = false);
      if (ok) {
        Navigator.pushReplacement(
          context,
          MaterialPageRoute(builder: (_) => const MousePage()),
        );
      } else {
        setState(() {
          errorMessage = "Could not connect to $targetIp:5000. Ensure server is running!";
        });
      }
    }
  }

  void _showQrScanHelp() {
    showModalBottomSheet(
      context: context,
      backgroundColor: const Color(0xFF161822),
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
      ),
      builder: (ctx) => Padding(
        padding: const EdgeInsets.all(24.0),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Row(
              children: [
                Icon(Icons.qr_code_scanner, color: Color(0xFF6C63FF), size: 28),
                SizedBox(width: 12),
                Text(
                  "Instant QR Code Connect",
                  style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold, color: Colors.white),
                ),
              ],
            ),
            const SizedBox(height: 16),
            const Text(
              "How to connect with QR code:",
              style: TextStyle(color: Colors.white70, fontWeight: FontWeight.w600, fontSize: 14),
            ),
            const SizedBox(height: 8),
            const Text(
              "1. Open your phone camera or Google Lens.\n"
              "2. Point at the QR code on your PC screen.\n"
              "3. Tap the link to open this app and connect automatically!",
              style: TextStyle(color: Colors.white60, fontSize: 13, height: 1.5),
            ),
            const SizedBox(height: 20),
            Row(
              children: [
                Expanded(
                  child: ElevatedButton.icon(
                    onPressed: () async {
                      Navigator.pop(ctx);
                      ClipboardData? data = await Clipboard.getData(Clipboard.kTextPlain);
                      if (data != null && data.text != null) {
                        String text = data.text!.trim();
                        // Extract IP if it was a URL
                        if (text.contains("://")) {
                          Uri? uri = Uri.tryParse(text);
                          if (uri != null && uri.host.isNotEmpty) {
                            text = uri.host;
                          }
                        }
                        ipController.text = text;
                        connect(text);
                      }
                    },
                    icon: const Icon(Icons.paste, size: 18),
                    label: const Text("Paste IP & Connect"),
                    style: ElevatedButton.styleFrom(
                      backgroundColor: const Color(0xFF6C63FF),
                      foregroundColor: Colors.white,
                      padding: const EdgeInsets.symmetric(vertical: 12),
                      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                    ),
                  ),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFF0E0E12),
      body: Container(
        decoration: const BoxDecoration(
          gradient: LinearGradient(
            colors: [Color(0xFF0E0F17), Color(0xFF1B1D2A), Color(0xFF141522)],
            begin: Alignment.topCenter,
            end: Alignment.bottomCenter,
          ),
        ),
        child: SafeArea(
          child: LayoutBuilder(
            builder: (context, constraints) {
              return SingleChildScrollView(
                physics: const BouncingScrollPhysics(),
                child: ConstrainedBox(
                  constraints: BoxConstraints(minHeight: constraints.maxHeight),
                  child: IntrinsicHeight(
                    child: Padding(
                      padding: const EdgeInsets.symmetric(horizontal: 20.0),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          const SizedBox(height: 20),

                          // App Branding
                          const Row(
                            mainAxisAlignment: MainAxisAlignment.center,
                            children: [
                              Icon(Icons.devices, color: Color(0xFF6C63FF), size: 30),
                              SizedBox(width: 10),
                              Text(
                                "Remote Control",
                                style: TextStyle(
                                  fontSize: 24,
                                  fontWeight: FontWeight.bold,
                                  letterSpacing: 0.5,
                                  color: Colors.white,
                                ),
                              ),
                            ],
                          ),
                          const SizedBox(height: 4),
                          const Text(
                            "Connect to your PC over Wi-Fi",
                            textAlign: TextAlign.center,
                            style: TextStyle(color: Colors.white54, fontSize: 13),
                          ),

                          const SizedBox(height: 18),

                          // Scan & QR Action Buttons
                          Row(
                            children: [
                              Expanded(
                                flex: 6,
                                child: ElevatedButton.icon(
                                  onPressed: scanning ? null : scan,
                                  icon: scanning
                                      ? const SizedBox(
                                          width: 16,
                                          height: 16,
                                          child: CircularProgressIndicator(strokeWidth: 2, color: Colors.white),
                                        )
                                      : const Icon(Icons.refresh, size: 18),
                                  label: Text(scanning ? "Scanning..." : "Scan Network"),
                                  style: ElevatedButton.styleFrom(
                                    backgroundColor: const Color(0xFF6C63FF),
                                    foregroundColor: Colors.white,
                                    padding: const EdgeInsets.symmetric(vertical: 12),
                                    shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                                  ),
                                ),
                              ),
                              const SizedBox(width: 10),
                              Expanded(
                                flex: 4,
                                child: OutlinedButton.icon(
                                  onPressed: _showQrScanHelp,
                                  icon: const Icon(Icons.qr_code_scanner, size: 18, color: Color(0xFF7DCFFF)),
                                  label: const Text("QR Help", style: TextStyle(color: Color(0xFF7DCFFF), fontSize: 12)),
                                  style: OutlinedButton.styleFrom(
                                    side: const BorderSide(color: Color(0xFF7DCFFF), width: 1),
                                    padding: const EdgeInsets.symmetric(vertical: 12),
                                    shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                                  ),
                                ),
                              ),
                            ],
                          ),

                          // Error Banner (Without causing layout overflow!)
                          if (errorMessage != null) ...[
                            const SizedBox(height: 12),
                            Container(
                              padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
                              decoration: BoxDecoration(
                                color: Colors.redAccent.withValues(alpha: 0.15),
                                borderRadius: BorderRadius.circular(10),
                                border: Border.all(color: Colors.redAccent.withValues(alpha: 0.4)),
                              ),
                              child: Row(
                                children: [
                                  const Icon(Icons.error_outline, color: Colors.redAccent, size: 18),
                                  const SizedBox(width: 8),
                                  Expanded(
                                    child: Text(
                                      errorMessage!,
                                      style: const TextStyle(color: Colors.redAccent, fontSize: 12),
                                    ),
                                  ),
                                ],
                              ),
                            ),
                          ],

                          const SizedBox(height: 16),

                          // Discovered Devices Section
                          if (devices.isNotEmpty) ...[
                            const Text(
                              "Discovered PC Devices",
                              style: TextStyle(color: Colors.white70, fontWeight: FontWeight.bold, fontSize: 13),
                            ),
                            const SizedBox(height: 8),
                            ...devices.map((d) => Card(
                                  color: const Color(0xFF1E212D),
                                  shape: RoundedRectangleBorder(
                                    borderRadius: BorderRadius.circular(14),
                                    side: const BorderSide(color: Colors.white12),
                                  ),
                                  margin: const EdgeInsets.only(bottom: 8),
                                  child: ListTile(
                                    contentPadding: const EdgeInsets.symmetric(horizontal: 14, vertical: 4),
                                    leading: Container(
                                      padding: const EdgeInsets.all(8),
                                      decoration: BoxDecoration(
                                        color: const Color(0xFF6C63FF).withValues(alpha: 0.2),
                                        shape: BoxShape.circle,
                                      ),
                                      child: const Icon(Icons.desktop_windows, color: Color(0xFF9D95FF), size: 20),
                                    ),
                                    title: Text(
                                      d.name,
                                      style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 14, color: Colors.white),
                                    ),
                                    subtitle: Text(
                                      d.ip,
                                      style: const TextStyle(
                                        color: Color(0xFF7DCFFF),
                                        fontFamily: 'monospace',
                                        fontSize: 12,
                                      ),
                                    ),
                                    trailing: ElevatedButton(
                                      onPressed: isConnecting ? null : () => connect(d.ip),
                                      style: ElevatedButton.styleFrom(
                                        backgroundColor: const Color(0xFF6C63FF),
                                        foregroundColor: Colors.white,
                                        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
                                        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(8)),
                                      ),
                                      child: const Text("Connect", style: TextStyle(fontSize: 12)),
                                    ),
                                  ),
                                )),
                          ] else ...[
                            _buildEmptyState(),
                          ],

                          const Spacer(),

                          const SizedBox(height: 16),

                          // Manual IP Section (Flexible, immune to keyboard overflow!)
                          Container(
                            padding: const EdgeInsets.all(16),
                            decoration: BoxDecoration(
                              color: const Color(0xFF161822),
                              borderRadius: BorderRadius.circular(18),
                              border: Border.all(color: Colors.white12),
                            ),
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                const Text(
                                  "Direct IP Connection",
                                  style: TextStyle(fontSize: 13, fontWeight: FontWeight.bold, color: Colors.white70),
                                ),
                                const SizedBox(height: 8),
                                Row(
                                  children: [
                                    Expanded(
                                      child: TextField(
                                        controller: ipController,
                                        style: const TextStyle(color: Colors.white, fontFamily: 'monospace', fontSize: 14),
                                        decoration: InputDecoration(
                                          filled: true,
                                          fillColor: const Color(0xFF222533),
                                          hintText: "192.168.x.x",
                                          hintStyle: const TextStyle(color: Colors.white30, fontSize: 13),
                                          prefixIcon: const Icon(Icons.lan, color: Colors.white38, size: 18),
                                          contentPadding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
                                          isDense: true,
                                          border: OutlineInputBorder(
                                            borderRadius: BorderRadius.circular(10),
                                            borderSide: BorderSide.none,
                                          ),
                                        ),
                                      ),
                                    ),
                                    const SizedBox(width: 8),
                                    ElevatedButton(
                                      onPressed: isConnecting ? null : () => connect(ipController.text),
                                      style: ElevatedButton.styleFrom(
                                        backgroundColor: const Color(0xFF6C63FF),
                                        foregroundColor: Colors.white,
                                        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
                                        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
                                      ),
                                      child: isConnecting
                                          ? const SizedBox(
                                              width: 16,
                                              height: 16,
                                              child: CircularProgressIndicator(strokeWidth: 2, color: Colors.white),
                                            )
                                          : const Text("Connect"),
                                    ),
                                  ],
                                ),
                              ],
                            ),
                          ),

                          const SizedBox(height: 16),
                        ],
                      ),
                    ),
                  ),
                ),
              );
            },
          ),
        ),
      ),
    );
  }

  Widget _buildEmptyState() {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 24.0),
      child: Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(
              scanning ? Icons.radar : Icons.wifi_find,
              size: 44,
              color: Colors.white24,
            ),
            const SizedBox(height: 10),
            Text(
              scanning ? "Listening for PC on local network..." : "No PC detected automatically",
              style: const TextStyle(color: Colors.white60, fontSize: 13),
            ),
            const SizedBox(height: 4),
            const Text(
              "Ensure both devices are on the same Wi-Fi,\nor connect via direct IP below.",
              textAlign: TextAlign.center,
              style: TextStyle(color: Colors.white30, fontSize: 11),
            ),
          ],
        ),
      ),
    );
  }
}