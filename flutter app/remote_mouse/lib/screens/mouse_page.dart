import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../services/socket_service.dart';
import 'keyboard_page.dart';
import 'connect_page.dart';
import 'gamepad_page.dart';

class MousePage extends StatefulWidget {
  const MousePage({super.key});

  @override
  State<MousePage> createState() => _MousePageState();
}

class _MousePageState extends State<MousePage> {
  Offset? last;
  double _scrollAccumulator = 0;

  @override
  void initState() {
    super.initState();
    // Ensure mouse page is in portrait orientation
    SystemChrome.setPreferredOrientations([
      DeviceOrientation.portraitUp,
      DeviceOrientation.portraitDown,
    ]);
  }

  void onPanStart(DragStartDetails d) => last = d.localPosition;

  void onPanUpdate(DragUpdateDetails d) {
    if (last == null) return;
    final cur = d.localPosition;
    final dx = (cur.dx - last!.dx).toInt();
    final dy = (cur.dy - last!.dy).toInt();
    last = cur;

    if (dx != 0 || dy != 0) {
      // Sent over UDP for fast, non-blocking motion streaming
      socketService.sendUdp("MOVE ${dx * 2} ${dy * 2}");
    }
  }

  void onPanEnd(_) => last = null;

  void _onScrollUpdate(DragUpdateDetails d) {
    _scrollAccumulator += d.delta.dy;
    // Every 12 pixels of drag counts as one scroll step
    if (_scrollAccumulator.abs() >= 12) {
      final steps = -(_scrollAccumulator / 12).toInt();
      if (steps != 0) {
        socketService.sendTcp("SCROLL $steps");
      }
      _scrollAccumulator = 0;
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFF0E0E12),
      appBar: AppBar(
        title: const Text("Touchpad"),
        backgroundColor: const Color(0xFF16181F),
        actions: [
          IconButton(
            icon: const Icon(Icons.sports_esports, color: Color(0xFF69F0AE)),
            tooltip: "Open Gamepad (Landscape)",
            onPressed: () {
              SystemChrome.setPreferredOrientations([
                DeviceOrientation.landscapeLeft,
                DeviceOrientation.landscapeRight,
              ]);
              Navigator.pushReplacement(
                context,
                MaterialPageRoute(builder: (_) => const GamepadPage()),
              );
            },
          ),
          IconButton(
            icon: const Icon(Icons.keyboard, color: Color(0xFF9D95FF)),
            tooltip: "Open Keyboard (Landscape)",
            onPressed: () {
              SystemChrome.setPreferredOrientations([
                DeviceOrientation.landscapeLeft,
                DeviceOrientation.landscapeRight,
              ]);
              Navigator.pushReplacement(
                context,
                MaterialPageRoute(builder: (_) => const KeyboardPage()),
              );
            },
          ),
        ],
      ),
      body: SafeArea(
        child: Column(
          children: [
            Expanded(
              child: Padding(
                padding: const EdgeInsets.all(16.0),
                child: Row(
                  children: [
                    // Main Touchpad Area
                    Expanded(
                      flex: 8,
                      child: GestureDetector(
                        onTap: () => socketService.sendTcp("LEFT_CLICK"),
                        onDoubleTap: () => socketService.sendTcp("DOUBLE_CLICK"),
                        onPanStart: onPanStart,
                        onPanUpdate: onPanUpdate,
                        onPanEnd: onPanEnd,
                        child: Container(
                          decoration: BoxDecoration(
                            borderRadius: BorderRadius.circular(24),
                            gradient: const LinearGradient(
                              begin: Alignment.topLeft,
                              end: Alignment.bottomRight,
                              colors: [Color(0xFF1F222E), Color(0xFF2E3245)],
                            ),
                            border: Border.all(color: Colors.white12),
                            boxShadow: const [
                              BoxShadow(
                                color: Colors.black45,
                                blurRadius: 10,
                                offset: Offset(0, 4),
                              ),
                            ],
                          ),
                          child: const Center(
                            child: Column(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                Icon(Icons.touch_app, size: 48, color: Colors.white24),
                                SizedBox(height: 12),
                                Text(
                                  "Trackpad Area",
                                  style: TextStyle(
                                    color: Colors.white60,
                                    fontSize: 16,
                                    fontWeight: FontWeight.w500,
                                  ),
                                ),
                                SizedBox(height: 4),
                                Text(
                                  "Drag to move • Tap to click",
                                  style: TextStyle(color: Colors.white30, fontSize: 12),
                                ),
                              ],
                            ),
                          ),
                        ),
                      ),
                    ),

                    const SizedBox(width: 12),

                    // Dedicated Scroll Strip on right
                    GestureDetector(
                      onVerticalDragUpdate: _onScrollUpdate,
                      child: Container(
                        width: 44,
                        decoration: BoxDecoration(
                          borderRadius: BorderRadius.circular(20),
                          color: const Color(0xFF191B24),
                          border: Border.all(color: Colors.white12),
                        ),
                        child: const Column(
                          mainAxisAlignment: MainAxisAlignment.center,
                          children: [
                            Icon(Icons.arrow_drop_up, color: Colors.white38),
                            RotatedBox(
                              quarterTurns: 3,
                              child: Text(
                                "SCROLL",
                                style: TextStyle(
                                  color: Colors.white38,
                                  fontSize: 10,
                                  letterSpacing: 2,
                                  fontWeight: FontWeight.bold,
                                ),
                              ),
                            ),
                            Icon(Icons.arrow_drop_down, color: Colors.white38),
                          ],
                        ),
                      ),
                    ),
                  ],
                ),
              ),
            ),

            // Left & Right Mouse Buttons
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 16.0),
              child: Row(
                children: [
                  Expanded(
                    child: ElevatedButton(
                      onPressed: () => socketService.sendTcp("LEFT_CLICK"),
                      style: ElevatedButton.styleFrom(
                        backgroundColor: const Color(0xFF222533),
                        foregroundColor: Colors.white,
                        padding: const EdgeInsets.symmetric(vertical: 20),
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(16),
                          side: const BorderSide(color: Colors.white12),
                        ),
                      ),
                      child: const Text("LEFT CLICK", style: TextStyle(fontWeight: FontWeight.bold)),
                    ),
                  ),
                  const SizedBox(width: 8),
                  IconButton(
                    icon: const Icon(Icons.radio_button_checked, color: Colors.white38),
                    tooltip: "Middle Click",
                    onPressed: () => socketService.sendTcp("MIDDLE_CLICK"),
                  ),
                  const SizedBox(width: 8),
                  Expanded(
                    child: ElevatedButton(
                      onPressed: () => socketService.sendTcp("RIGHT_CLICK"),
                      style: ElevatedButton.styleFrom(
                        backgroundColor: const Color(0xFF222533),
                        foregroundColor: Colors.white,
                        padding: const EdgeInsets.symmetric(vertical: 20),
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(16),
                          side: const BorderSide(color: Colors.white12),
                        ),
                      ),
                      child: const Text("RIGHT CLICK", style: TextStyle(fontWeight: FontWeight.bold)),
                    ),
                  ),
                ],
              ),
            ),

            const SizedBox(height: 12),

            // Disconnect Button
            TextButton.icon(
              onPressed: () {
                socketService.disconnect();
                Navigator.pushReplacement(
                  context,
                  MaterialPageRoute(builder: (_) => const ConnectPage()),
                );
              },
              icon: const Icon(Icons.power_settings_new, color: Colors.redAccent, size: 18),
              label: const Text("DISCONNECT", style: TextStyle(color: Colors.redAccent)),
            ),
            const SizedBox(height: 12),
          ],
        ),
      ),
    );
  }
}