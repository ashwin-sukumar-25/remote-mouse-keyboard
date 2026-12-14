import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../services/socket_service.dart';
import 'keyboard_page.dart';
import 'mouse_page.dart';
import 'connect_page.dart';

class GamepadPage extends StatefulWidget {
  const GamepadPage({super.key});

  @override
  State<GamepadPage> createState() => _GamepadPageState();
}

class _GamepadPageState extends State<GamepadPage> {
  // Mode: true = WASD (FPS/Action), false = ARROWS (Retro/Platformer/Driving)
  bool _isWasdMode = true;
  final Set<String> _heldKeys = {};
  Offset? _aimLast;

  @override
  void initState() {
    super.initState();
    // Lock orientation to landscape mode for gaming
    SystemChrome.setPreferredOrientations([
      DeviceOrientation.landscapeLeft,
      DeviceOrientation.landscapeRight,
    ]);
  }

  @override
  void dispose() {
    // Release any potentially held keys on exit
    for (final key in _heldKeys) {
      if (key.startsWith("M_")) {
        socketService.sendTcp("MOUSE_UP ${key.substring(2)}");
      } else {
        socketService.sendTcp("KEY_UP $key");
      }
    }
    super.dispose();
  }

  void _restorePortraitAndNavigate(Widget targetPage) {
    SystemChrome.setPreferredOrientations([
      DeviceOrientation.portraitUp,
      DeviceOrientation.portraitDown,
    ]);
    Navigator.pushReplacement(
      context,
      MaterialPageRoute(builder: (_) => targetPage),
    );
  }

  void _handleKeyDown(String key) {
    setState(() => _heldKeys.add(key));
    socketService.sendTcp("KEY_DOWN $key");
  }

  void _handleKeyUp(String key) {
    setState(() => _heldKeys.remove(key));
    socketService.sendTcp("KEY_UP $key");
  }

  void _handleMouseDown(String btn) {
    setState(() => _heldKeys.add("M_$btn"));
    socketService.sendTcp("MOUSE_DOWN $btn");
  }

  void _handleMouseUp(String btn) {
    setState(() => _heldKeys.remove("M_$btn"));
    socketService.sendTcp("MOUSE_UP $btn");
  }

  @override
  Widget build(BuildContext context) {
    return PopScope(
      canPop: true,
      onPopInvokedWithResult: (didPop, result) {
        SystemChrome.setPreferredOrientations([
          DeviceOrientation.portraitUp,
          DeviceOrientation.portraitDown,
        ]);
      },
      child: Scaffold(
        backgroundColor: const Color(0xFF0C0D14),
        body: SafeArea(
          child: Column(
            children: [
              _buildTopBar(),
              Expanded(
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                  child: Row(
                    children: [
                      // Left Section: D-Pad and Shoulders
                      Expanded(
                        flex: 38,
                        child: _buildLeftController(),
                      ),

                      const SizedBox(width: 8),

                      // Center Section: Aim Touchpad & Utility Buttons
                      Expanded(
                        flex: 34,
                        child: _buildCenterConsole(),
                      ),

                      const SizedBox(width: 8),

                      // Right Section: Action ABXY Buttons and Shoulders
                      Expanded(
                        flex: 38,
                        child: _buildRightController(),
                      ),
                    ],
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  // ================= TOP BAR =================

  Widget _buildTopBar() {
    return Container(
      height: 38,
      padding: const EdgeInsets.symmetric(horizontal: 8),
      decoration: const BoxDecoration(
        color: Color(0xFF141622),
        border: Border(bottom: BorderSide(color: Colors.white12, width: 0.5)),
      ),
      child: Row(
        children: [
          // Switch to Touchpad
          InkWell(
            onTap: () => _restorePortraitAndNavigate(const MousePage()),
            borderRadius: BorderRadius.circular(6),
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
              decoration: BoxDecoration(
                color: const Color(0xFF6C63FF).withValues(alpha: 0.2),
                borderRadius: BorderRadius.circular(6),
                border: Border.all(color: const Color(0xFF6C63FF).withValues(alpha: 0.4)),
              ),
              child: const Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Icon(Icons.mouse, size: 14, color: Color(0xFF9D95FF)),
                  SizedBox(width: 4),
                  Text("Touchpad", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: Color(0xFF9D95FF))),
                ],
              ),
            ),
          ),
          const SizedBox(width: 6),

          // Switch to Keyboard
          InkWell(
            onTap: () {
              SystemChrome.setPreferredOrientations([
                DeviceOrientation.landscapeLeft,
                DeviceOrientation.landscapeRight,
              ]);
              Navigator.pushReplacement(
                context,
                MaterialPageRoute(builder: (_) => const KeyboardPage()),
              );
            },
            borderRadius: BorderRadius.circular(6),
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
              decoration: BoxDecoration(
                color: Colors.white10,
                borderRadius: BorderRadius.circular(6),
                border: Border.all(color: Colors.white24),
              ),
              child: const Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Icon(Icons.keyboard, size: 14, color: Colors.white70),
                  SizedBox(width: 4),
                  Text("Keyboard", style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: Colors.white70)),
                ],
              ),
            ),
          ),
          const SizedBox(width: 10),

          // Mode Toggle Pill
          InkWell(
            onTap: () => setState(() => _isWasdMode = !_isWasdMode),
            borderRadius: BorderRadius.circular(16),
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 3),
              decoration: BoxDecoration(
                color: _isWasdMode ? const Color(0xFF00E676).withValues(alpha: 0.15) : const Color(0xFFFF9100).withValues(alpha: 0.15),
                borderRadius: BorderRadius.circular(16),
                border: Border.all(
                  color: _isWasdMode ? const Color(0xFF00E676) : const Color(0xFFFF9100),
                  width: 1.2,
                ),
              ),
              child: Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Icon(
                    _isWasdMode ? Icons.gamepad : Icons.navigation,
                    size: 13,
                    color: _isWasdMode ? const Color(0xFF69F0AE) : const Color(0xFFFFB74D),
                  ),
                  const SizedBox(width: 5),
                  Text(
                    _isWasdMode ? "D-PAD: WASD" : "D-PAD: ARROWS",
                    style: TextStyle(
                      fontSize: 11,
                      fontWeight: FontWeight.bold,
                      color: _isWasdMode ? const Color(0xFF69F0AE) : const Color(0xFFFFB74D),
                    ),
                  ),
                ],
              ),
            ),
          ),

          const Spacer(),

          // Active keys count
          if (_heldKeys.isNotEmpty)
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
              decoration: BoxDecoration(
                color: Colors.redAccent.withValues(alpha: 0.2),
                borderRadius: BorderRadius.circular(12),
                border: Border.all(color: Colors.redAccent, width: 0.8),
              ),
              child: Text(
                "HELD (${_heldKeys.length})",
                style: const TextStyle(fontSize: 10, fontWeight: FontWeight.bold, color: Colors.redAccent),
              ),
            ),

          const SizedBox(width: 8),

          // Disconnect
          IconButton(
            icon: const Icon(Icons.power_settings_new, size: 18, color: Colors.redAccent),
            tooltip: "Disconnect",
            padding: EdgeInsets.zero,
            constraints: const BoxConstraints(minWidth: 28, minHeight: 28),
            onPressed: () {
              socketService.disconnect();
              _restorePortraitAndNavigate(const ConnectPage());
            },
          ),
        ],
      ),
    );
  }

  // ================= LEFT CONTROLLER (D-PAD & SHOULDERS) =================

  Widget _buildLeftController() {
    final upKey = _isWasdMode ? "W" : "UP";
    final leftKey = _isWasdMode ? "A" : "LEFT";
    final downKey = _isWasdMode ? "S" : "DOWN";
    final rightKey = _isWasdMode ? "D" : "RIGHT";

    return Column(
      children: [
        // Left Shoulder Triggers
        Row(
          children: [
            Expanded(
              child: _buildTriggerButton(
                id: "M_LEFT",
                title: "L1",
                subtitle: "FIRE",
                color: const Color(0xFF2979FF),
                onDown: () => _handleMouseDown("LEFT"),
                onUp: () => _handleMouseUp("LEFT"),
              ),
            ),
            const SizedBox(width: 8),
            Expanded(
              child: _buildTriggerButton(
                id: "SHIFT",
                title: "L2",
                subtitle: "SPRINT",
                color: const Color(0xFF00E676),
                onDown: () => _handleKeyDown("SHIFT"),
                onUp: () => _handleKeyUp("SHIFT"),
              ),
            ),
          ],
        ),

        const Spacer(),

        // 4-Way D-Pad
        SizedBox(
          width: 170,
          height: 170,
          child: Stack(
            alignment: Alignment.center,
            children: [
              // Up Button
              Positioned(
                top: 0,
                child: _buildDpadButton(
                  keyId: upKey,
                  label: _isWasdMode ? "W" : "▲",
                  icon: _isWasdMode ? null : Icons.arrow_drop_up,
                  width: 52,
                  height: 58,
                  borderRadius: const BorderRadius.vertical(top: Radius.circular(12)),
                ),
              ),

              // Down Button
              Positioned(
                bottom: 0,
                child: _buildDpadButton(
                  keyId: downKey,
                  label: _isWasdMode ? "S" : "▼",
                  icon: _isWasdMode ? null : Icons.arrow_drop_down,
                  width: 52,
                  height: 58,
                  borderRadius: const BorderRadius.vertical(bottom: Radius.circular(12)),
                ),
              ),

              // Left Button
              Positioned(
                left: 0,
                child: _buildDpadButton(
                  keyId: leftKey,
                  label: _isWasdMode ? "A" : "◀",
                  icon: _isWasdMode ? null : Icons.arrow_left,
                  width: 58,
                  height: 52,
                  borderRadius: const BorderRadius.horizontal(left: Radius.circular(12)),
                ),
              ),

              // Right Button
              Positioned(
                right: 0,
                child: _buildDpadButton(
                  keyId: rightKey,
                  label: _isWasdMode ? "D" : "▶",
                  icon: _isWasdMode ? null : Icons.arrow_right,
                  width: 58,
                  height: 52,
                  borderRadius: const BorderRadius.horizontal(right: Radius.circular(12)),
                ),
              ),

              // Center Hub
              Container(
                width: 52,
                height: 52,
                decoration: BoxDecoration(
                  color: const Color(0xFF1E2130),
                  border: Border.all(color: Colors.white12),
                ),
                child: Center(
                  child: Container(
                    width: 16,
                    height: 16,
                    decoration: BoxDecoration(
                      color: _isWasdMode ? const Color(0xFF00E676).withValues(alpha: 0.6) : const Color(0xFFFF9100).withValues(alpha: 0.6),
                      shape: BoxShape.circle,
                    ),
                  ),
                ),
              ),
            ],
          ),
        ),

        const Spacer(),
      ],
    );
  }

  // ================= CENTER SECTION (AIM TRACKPAD & UTILITIES) =================

  Widget _buildCenterConsole() {
    return Column(
      children: [
        // Center Touchpad for aiming / cursor
        Expanded(
          child: GestureDetector(
            onTap: () => socketService.sendTcp("LEFT_CLICK"),
            onPanStart: (d) => _aimLast = d.localPosition,
            onPanUpdate: (d) {
              if (_aimLast == null) return;
              final dx = (d.localPosition.dx - _aimLast!.dx).toInt();
              final dy = (d.localPosition.dy - _aimLast!.dy).toInt();
              _aimLast = d.localPosition;
              if (dx != 0 || dy != 0) {
                socketService.sendUdp("MOVE ${dx * 2} ${dy * 2}");
              }
            },
            onPanEnd: (_) => _aimLast = null,
            child: Container(
              decoration: BoxDecoration(
                gradient: const LinearGradient(
                  begin: Alignment.topCenter,
                  end: Alignment.bottomCenter,
                  colors: [Color(0xFF171926), Color(0xFF1F2233)],
                ),
                borderRadius: BorderRadius.circular(16),
                border: Border.all(color: Colors.white12),
                boxShadow: const [
                  BoxShadow(color: Colors.black54, blurRadius: 6, offset: Offset(0, 3)),
                ],
              ),
              child: const Center(
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Icon(Icons.filter_center_focus, size: 28, color: Colors.white24),
                    SizedBox(height: 4),
                    Text(
                      "AIM / TRACKPAD",
                      style: TextStyle(
                        fontSize: 10,
                        fontWeight: FontWeight.bold,
                        letterSpacing: 1.5,
                        color: Colors.white38,
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),
        ),

        const SizedBox(height: 6),

        // Quick Action Buttons
        Row(
          children: [
            Expanded(child: _buildQuickKey("ESC", "Esc", isRed: true)),
            const SizedBox(width: 4),
            Expanded(child: _buildQuickKey("TAB", "Tab")),
            const SizedBox(width: 4),
            Expanded(child: _buildQuickKey("ENTER", "Enter")),
            const SizedBox(width: 4),
            Expanded(child: _buildQuickKey("SPACE", "Space", isPrimary: true)),
          ],
        ),
      ],
    );
  }

  // ================= RIGHT CONTROLLER (ACTION BUTTONS & SHOULDERS) =================

  Widget _buildRightController() {
    return Column(
      children: [
        // Right Shoulder Triggers
        Row(
          children: [
            Expanded(
              child: _buildTriggerButton(
                id: "CTRL",
                title: "R2",
                subtitle: "DUCK",
                color: const Color(0xFFFFAB00),
                onDown: () => _handleKeyDown("CTRL"),
                onUp: () => _handleKeyUp("CTRL"),
              ),
            ),
            const SizedBox(width: 8),
            Expanded(
              child: _buildTriggerButton(
                id: "M_RIGHT",
                title: "R1",
                subtitle: "AIM",
                color: const Color(0xFFFF5252),
                onDown: () => _handleMouseDown("RIGHT"),
                onUp: () => _handleMouseUp("RIGHT"),
              ),
            ),
          ],
        ),

        const Spacer(),

        // Diamond Action Buttons (Y, X, B, A)
        SizedBox(
          width: 170,
          height: 170,
          child: Stack(
            alignment: Alignment.center,
            children: [
              // Top: Y (E / Interact)
              Positioned(
                top: 0,
                child: _buildActionButton(
                  keyId: "E",
                  consoleLabel: "Y",
                  pcLabel: "[E]",
                  subtext: "USE",
                  color: const Color(0xFFFFD600),
                ),
              ),

              // Left: X (R / Reload)
              Positioned(
                left: 0,
                child: _buildActionButton(
                  keyId: "R",
                  consoleLabel: "X",
                  pcLabel: "[R]",
                  subtext: "RLD",
                  color: const Color(0xFF2979FF),
                ),
              ),

              // Right: B (C / Crouch)
              Positioned(
                right: 0,
                child: _buildActionButton(
                  keyId: "C",
                  consoleLabel: "B",
                  pcLabel: "[C]",
                  subtext: "BACK",
                  color: const Color(0xFFFF1744),
                ),
              ),

              // Bottom: A (Space / Jump)
              Positioned(
                bottom: 0,
                child: _buildActionButton(
                  keyId: "SPACE",
                  consoleLabel: "A",
                  pcLabel: "[⎵]",
                  subtext: "JUMP",
                  color: const Color(0xFF00E676),
                ),
              ),
            ],
          ),
        ),

        const Spacer(),
      ],
    );
  }

  // ================= BUTTON COMPONENT BUILDERS =================

  Widget _buildDpadButton({
    required String keyId,
    required String label,
    IconData? icon,
    required double width,
    required double height,
    required BorderRadius borderRadius,
  }) {
    final isHeld = _heldKeys.contains(keyId);

    return Listener(
      onPointerDown: (_) => _handleKeyDown(keyId),
      onPointerUp: (_) => _handleKeyUp(keyId),
      onPointerCancel: (_) => _handleKeyUp(keyId),
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 60),
        width: width,
        height: height,
        decoration: BoxDecoration(
          color: isHeld ? const Color(0xFF6C63FF) : const Color(0xFF1E2130),
          borderRadius: borderRadius,
          border: Border.all(
            color: isHeld ? const Color(0xFF9D95FF) : Colors.white12,
            width: isHeld ? 2.0 : 1.0,
          ),
          boxShadow: isHeld
              ? [const BoxShadow(color: Color(0xFF6C63FF), blurRadius: 10, spreadRadius: 1)]
              : [const BoxShadow(color: Colors.black38, blurRadius: 4, offset: Offset(0, 2))],
        ),
        alignment: Alignment.center,
        child: icon != null
            ? Icon(icon, color: isHeld ? Colors.white : Colors.white70, size: 24)
            : Text(
                label,
                style: TextStyle(
                  fontSize: 16,
                  fontWeight: FontWeight.bold,
                  color: isHeld ? Colors.white : Colors.white70,
                ),
              ),
      ),
    );
  }

  Widget _buildActionButton({
    required String keyId,
    required String consoleLabel,
    required String pcLabel,
    required String subtext,
    required Color color,
  }) {
    final isHeld = _heldKeys.contains(keyId);

    return Listener(
      onPointerDown: (_) => _handleKeyDown(keyId),
      onPointerUp: (_) => _handleKeyUp(keyId),
      onPointerCancel: (_) => _handleKeyUp(keyId),
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 60),
        width: 54,
        height: 54,
        decoration: BoxDecoration(
          color: isHeld ? color : const Color(0xFF1B1D2A),
          shape: BoxShape.circle,
          border: Border.all(
            color: isHeld ? Colors.white : color.withValues(alpha: 0.6),
            width: isHeld ? 2.2 : 1.4,
          ),
          boxShadow: isHeld
              ? [BoxShadow(color: color.withValues(alpha: 0.8), blurRadius: 12, spreadRadius: 2)]
              : [const BoxShadow(color: Colors.black45, blurRadius: 4, offset: Offset(0, 2))],
        ),
        child: Center(
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Text(
                consoleLabel,
                style: TextStyle(
                  fontSize: 15,
                  fontWeight: FontWeight.w900,
                  color: isHeld ? Colors.white : color,
                ),
              ),
              Text(
                pcLabel,
                style: TextStyle(
                  fontSize: 9,
                  fontWeight: FontWeight.w600,
                  color: isHeld ? Colors.white70 : Colors.white38,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildTriggerButton({
    required String id,
    required String title,
    required String subtitle,
    required Color color,
    required VoidCallback onDown,
    required VoidCallback onUp,
  }) {
    final isHeld = _heldKeys.contains(id);

    return Listener(
      onPointerDown: (_) => onDown(),
      onPointerUp: (_) => onUp(),
      onPointerCancel: (_) => onUp(),
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 60),
        height: 38,
        decoration: BoxDecoration(
          color: isHeld ? color : const Color(0xFF1C1F2D),
          borderRadius: BorderRadius.circular(8),
          border: Border.all(
            color: isHeld ? Colors.white : color.withValues(alpha: 0.4),
            width: isHeld ? 1.8 : 1.0,
          ),
          boxShadow: isHeld
              ? [BoxShadow(color: color.withValues(alpha: 0.6), blurRadius: 8, spreadRadius: 1)]
              : [],
        ),
        child: Row(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Text(
              title,
              style: TextStyle(
                fontSize: 13,
                fontWeight: FontWeight.bold,
                color: isHeld ? Colors.white : color,
              ),
            ),
            const SizedBox(width: 4),
            Text(
              subtitle,
              style: TextStyle(
                fontSize: 9,
                fontWeight: FontWeight.w500,
                color: isHeld ? Colors.white70 : Colors.white38,
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildQuickKey(String cmd, String label, {bool isRed = false, bool isPrimary = false}) {
    Color bg = const Color(0xFF1E2130);
    Color fg = Colors.white70;

    if (isRed) {
      bg = Colors.redAccent.withValues(alpha: 0.2);
      fg = Colors.redAccent;
    } else if (isPrimary) {
      bg = const Color(0xFF6C63FF).withValues(alpha: 0.3);
      fg = const Color(0xFF9D95FF);
    }

    return Listener(
      onPointerDown: (_) => _handleKeyDown(cmd),
      onPointerUp: (_) => _handleKeyUp(cmd),
      onPointerCancel: (_) => _handleKeyUp(cmd),
      child: Container(
        height: 32,
        decoration: BoxDecoration(
          color: bg,
          borderRadius: BorderRadius.circular(6),
          border: Border.all(color: Colors.white12),
        ),
        alignment: Alignment.center,
        child: Text(
          label,
          style: TextStyle(
            fontSize: 11,
            fontWeight: FontWeight.bold,
            color: fg,
          ),
        ),
      ),
    );
  }
}
