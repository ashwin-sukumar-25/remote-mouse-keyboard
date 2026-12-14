import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../services/socket_service.dart';
import 'mouse_page.dart';
import 'connect_page.dart';
import 'gamepad_page.dart';

class KeyboardPage extends StatefulWidget {
  const KeyboardPage({super.key});

  @override
  State<KeyboardPage> createState() => _KeyboardPageState();
}

class _KeyboardPageState extends State<KeyboardPage> {
  bool _isShift = false;
  bool _isCaps = false;
  bool _isCtrl = false;
  bool _isAlt = false;
  bool _isWin = false;
  bool _showFnKeys = false;

  @override
  void initState() {
    super.initState();
    // Lock orientation to landscape mode when keyboard page is opened
    SystemChrome.setPreferredOrientations([
      DeviceOrientation.landscapeLeft,
      DeviceOrientation.landscapeRight,
    ]);
  }

  @override
  void dispose() {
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

  void _handleKeyTap(String keyId, {String? displayChar}) {
    // Modifier toggles
    if (keyId == 'SHIFT') {
      setState(() => _isShift = !_isShift);
      return;
    }
    if (keyId == 'CAPS') {
      // Toggle local Caps state only; do NOT toggle PC physical caps lock
      setState(() => _isCaps = !_isCaps);
      return;
    }
    if (keyId == 'CTRL') {
      setState(() => _isCtrl = !_isCtrl);
      return;
    }
    if (keyId == 'ALT') {
      setState(() => _isAlt = !_isAlt);
      return;
    }
    if (keyId == 'WIN') {
      setState(() => _isWin = !_isWin);
      return;
    }
    if (keyId == 'FN_TOGGLE') {
      setState(() => _showFnKeys = !_showFnKeys);
      return;
    }

    // If any modifier (CTRL, ALT, WIN) is active, dispatch as HOTKEY
    if (_isCtrl || _isAlt || _isWin) {
      final List<String> mods = [];
      if (_isCtrl) mods.add("CTRL");
      if (_isAlt) mods.add("ALT");
      if (_isShift) mods.add("SHIFT");
      if (_isWin) mods.add("WIN");

      String targetKey = keyId.toUpperCase();
      if (displayChar != null && displayChar.trim().isNotEmpty) {
        targetKey = displayChar.trim().toUpperCase();
      }

      socketService.sendTcp("HOTKEY ${mods.join(' ')} $targetKey");

      setState(() {
        _isCtrl = false;
        _isAlt = false;
        _isShift = false;
        _isWin = false;
      });
      return;
    }

    switch (keyId) {
      case 'BACKSPACE':
        socketService.sendTcp("BACKSPACE");
        return;
      case 'ENTER':
        socketService.sendTcp("ENTER");
        return;
      case 'SPACE':
        socketService.sendTcp("SPACE");
        return;
      case 'TAB':
        socketService.sendTcp("TAB");
        return;
      case 'ESC':
        socketService.sendTcp("ESC");
        return;
      case 'DEL':
        socketService.sendTcp("DELETE");
        return;
      case 'UP':
        socketService.sendTcp("ARROW_UP");
        return;
      case 'DOWN':
        socketService.sendTcp("ARROW_DOWN");
        return;
      case 'LEFT':
        socketService.sendTcp("ARROW_LEFT");
        return;
      case 'RIGHT':
        socketService.sendTcp("ARROW_RIGHT");
        return;
      case 'HOME':
        socketService.sendTcp("HOME");
        return;
      case 'END':
        socketService.sendTcp("END");
        return;
      case 'PGUP':
        socketService.sendTcp("PAGE_UP");
        return;
      case 'PGDN':
        socketService.sendTcp("PAGE_DOWN");
        return;
      case 'PRTSC':
        socketService.sendTcp("PRINTSCREEN");
        return;
      default:
        if (keyId.startsWith('F') && keyId.length <= 3 && int.tryParse(keyId.substring(1)) != null) {
          socketService.sendTcp(keyId);
          return;
        }

        // Single character key
        final char = displayChar ?? keyId;
        socketService.sendTcp("KEY $char");

        // Reset temporary shift after typing a character
        if (_isShift) {
          setState(() => _isShift = false);
        }
        return;
    }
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
        backgroundColor: const Color(0xFF0E0E12),
        body: SafeArea(
          child: Column(
            children: [
              _buildTopBar(),
              Expanded(
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 4.0, vertical: 2.0),
                  child: _showFnKeys ? _buildFnKeyboard() : _buildMainKeyboard(),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildTopBar() {
    return Container(
      height: 38,
      padding: const EdgeInsets.symmetric(horizontal: 8),
      decoration: const BoxDecoration(
        color: Color(0xFF16181F),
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
                  Text(
                    "Touchpad",
                    style: TextStyle(
                      fontSize: 11,
                      fontWeight: FontWeight.bold,
                      color: Color(0xFF9D95FF),
                    ),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(width: 6),

          // Switch to Gamepad
          InkWell(
            onTap: () {
              SystemChrome.setPreferredOrientations([
                DeviceOrientation.landscapeLeft,
                DeviceOrientation.landscapeRight,
              ]);
              Navigator.pushReplacement(
                context,
                MaterialPageRoute(builder: (_) => const GamepadPage()),
              );
            },
            borderRadius: BorderRadius.circular(6),
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
              decoration: BoxDecoration(
                color: const Color(0xFF00E676).withValues(alpha: 0.15),
                borderRadius: BorderRadius.circular(6),
                border: Border.all(color: const Color(0xFF00E676).withValues(alpha: 0.4)),
              ),
              child: const Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Icon(Icons.sports_esports, size: 14, color: Color(0xFF69F0AE)),
                  SizedBox(width: 4),
                  Text(
                    "Gamepad",
                    style: TextStyle(
                      fontSize: 11,
                      fontWeight: FontWeight.bold,
                      color: Color(0xFF69F0AE),
                    ),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(width: 10),

          // Status Badges
          _buildStatusPill("SHIFT", _isShift),
          const SizedBox(width: 4),
          _buildStatusPill("CAPS", _isCaps),
          const SizedBox(width: 4),
          _buildStatusPill("CTRL", _isCtrl),
          const SizedBox(width: 4),
          _buildStatusPill("ALT", _isAlt),

          const Spacer(),

          // Toggle Fn Keys
          TextButton.icon(
            style: TextButton.styleFrom(
              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 0),
              minimumSize: const Size(50, 28),
              backgroundColor: _showFnKeys ? const Color(0xFF6C63FF) : Colors.white10,
              foregroundColor: Colors.white,
              shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(6)),
            ),
            onPressed: () => setState(() => _showFnKeys = !_showFnKeys),
            icon: Icon(_showFnKeys ? Icons.keyboard : Icons.grid_view, size: 14),
            label: Text(_showFnKeys ? "ABC" : "Fn / Numpad", style: const TextStyle(fontSize: 11)),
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

  Widget _buildStatusPill(String label, bool active) {
    if (!active) return const SizedBox.shrink();
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
      decoration: BoxDecoration(
        color: const Color(0xFF6C63FF),
        borderRadius: BorderRadius.circular(4),
      ),
      child: Text(
        label,
        style: const TextStyle(fontSize: 10, fontWeight: FontWeight.bold, color: Colors.white),
      ),
    );
  }

  // ================= MAIN 5-ROW QWERTY KEYBOARD =================

  Widget _buildMainKeyboard() {
    final bool upper = (_isShift && !_isCaps) || (!_isShift && _isCaps);

    return Column(
      children: [
        // Row 1: ESC, Numbers, Backspace (Total flex: 164)
        Expanded(
          child: Row(
            children: [
              _key("ESC", "Esc", flex: 14, isAction: true),
              _dualKey("1", "!", upper: _isShift),
              _dualKey("2", "@", upper: _isShift),
              _dualKey("3", "#", upper: _isShift),
              _dualKey("4", "\$", upper: _isShift),
              _dualKey("5", "%", upper: _isShift),
              _dualKey("6", "^", upper: _isShift),
              _dualKey("7", "&", upper: _isShift),
              _dualKey("8", "*", upper: _isShift),
              _dualKey("9", "(", upper: _isShift),
              _dualKey("0", ")", upper: _isShift),
              _dualKey("-", "_", upper: _isShift),
              _dualKey("=", "+", upper: _isShift),
              _key("BACKSPACE", "⌫", flex: 20, isAction: true),
            ],
          ),
        ),

        // Row 2: Tab, QWERTY, Brackets (Total flex: 164)
        Expanded(
          child: Row(
            children: [
              _key("TAB", "Tab", flex: 16, isAction: true),
              _charKey("q", upper),
              _charKey("w", upper),
              _charKey("e", upper),
              _charKey("r", upper),
              _charKey("t", upper),
              _charKey("y", upper),
              _charKey("u", upper),
              _charKey("i", upper),
              _charKey("o", upper),
              _charKey("p", upper),
              _dualKey("[", "{", upper: _isShift),
              _dualKey("]", "}", upper: _isShift),
              _dualKey("\\", "|", upper: _isShift),
              const Spacer(flex: 8),
            ],
          ),
        ),

        // Row 3: Caps, ASDFGHJKL, Enter (Total flex: 164)
        Expanded(
          child: Row(
            children: [
              _key("CAPS", "Caps", flex: 18, isActive: _isCaps, isAction: true),
              _charKey("a", upper),
              _charKey("s", upper),
              _charKey("d", upper),
              _charKey("f", upper),
              _charKey("g", upper),
              _charKey("h", upper),
              _charKey("j", upper),
              _charKey("k", upper),
              _charKey("l", upper),
              _dualKey(";", ":", upper: _isShift),
              _dualKey("'", "\"", upper: _isShift),
              _key("ENTER", "Enter ↵", flex: 26, isPrimary: true),
            ],
          ),
        ),

        // Row 4: Shift, ZXCVBNM, Shift, Arrow UP (Aligned directly over DOWN!)
        // Flex: Shift(18) + 10 chars(100) + Shift(16) + Spacer(10) + UP(10) + Del(10) = 164!
        Expanded(
          child: Row(
            children: [
              _key("SHIFT", "Shift ⇧", flex: 18, isActive: _isShift, isAction: true),
              _charKey("z", upper),
              _charKey("x", upper),
              _charKey("c", upper),
              _charKey("v", upper),
              _charKey("b", upper),
              _charKey("n", upper),
              _charKey("m", upper),
              _dualKey(",", "<", upper: _isShift),
              _dualKey(".", ">", upper: _isShift),
              _dualKey("/", "?", upper: _isShift),
              _key("SHIFT", "Shift ⇧", flex: 16, isActive: _isShift, isAction: true),
              const Spacer(flex: 10),
              _key("UP", "", icon: Icons.keyboard_arrow_up, flex: 10, isAction: true),
              _key("DEL", "Del", flex: 10, isAction: true),
            ],
          ),
        ),

        // Row 5: Ctrl, Win, Alt, Space, Alt, Ctrl, LEFT, DOWN, RIGHT (Perfect arrow alignment!)
        // Flex: Ctrl(14) + Win(10) + Alt(10) + Space(80) + Alt(10) + Ctrl(10) + LEFT(10) + DOWN(10) + RIGHT(10) = 164!
        Expanded(
          child: Row(
            children: [
              _key("CTRL", "Ctrl", flex: 14, isActive: _isCtrl, isAction: true),
              _key("WIN", "⊞", flex: 10, isActive: _isWin, isAction: true),
              _key("ALT", "Alt", flex: 10, isActive: _isAlt, isAction: true),
              _key("SPACE", "Space", flex: 80),
              _key("ALT", "Alt", flex: 10, isActive: _isAlt, isAction: true),
              _key("CTRL", "Ctrl", flex: 10, isActive: _isCtrl, isAction: true),
              _key("LEFT", "", icon: Icons.keyboard_arrow_left, flex: 10, isAction: true),
              _key("DOWN", "", icon: Icons.keyboard_arrow_down, flex: 10, isAction: true),
              _key("RIGHT", "", icon: Icons.keyboard_arrow_right, flex: 10, isAction: true),
            ],
          ),
        ),
      ],
    );
  }

  // ================= FUNCTION / NUMPAD / NAV KEYBOARD =================
  // Divided into a Left Nav/Fn pane (60%) and Right Aligned Calculator Numpad (40%)

  Widget _buildFnKeyboard() {
    return Row(
      children: [
        // Left Column: Function & Navigation keys
        Expanded(
          flex: 62,
          child: Column(
            children: [
              // Row 1: ESC + F1 - F6
              Expanded(
                child: Row(
                  children: [
                    _key("ESC", "Esc", flex: 12, isAction: true),
                    _key("F1", "F1", flex: 10, isAction: true),
                    _key("F2", "F2", flex: 10, isAction: true),
                    _key("F3", "F3", flex: 10, isAction: true),
                    _key("F4", "F4", flex: 10, isAction: true),
                    _key("F5", "F5", flex: 10, isAction: true),
                    _key("F6", "F6", flex: 10, isAction: true),
                  ],
                ),
              ),

              // Row 2: TAB + F7 - F12
              Expanded(
                child: Row(
                  children: [
                    _key("TAB", "Tab", flex: 12, isAction: true),
                    _key("F7", "F7", flex: 10, isAction: true),
                    _key("F8", "F8", flex: 10, isAction: true),
                    _key("F9", "F9", flex: 10, isAction: true),
                    _key("F10", "F10", flex: 10, isAction: true),
                    _key("F11", "F11", flex: 10, isAction: true),
                    _key("F12", "F12", flex: 10, isAction: true),
                  ],
                ),
              ),

              // Row 3: Navigation: Home, End, PgUp, PgDn, PrtSc, Del
              Expanded(
                child: Row(
                  children: [
                    _key("HOME", "Home", flex: 12, isAction: true),
                    _key("END", "End", flex: 12, isAction: true),
                    _key("PGUP", "PgUp", flex: 12, isAction: true),
                    _key("PGDN", "PgDn", flex: 12, isAction: true),
                    _key("PRTSC", "PrtSc", flex: 12, isAction: true),
                    _key("DEL", "Del", flex: 12, isAction: true),
                  ],
                ),
              ),

              // Row 4: Modifiers & Arrow UP
              Expanded(
                child: Row(
                  children: [
                    _key("BACKSPACE", "Backspace", flex: 24, isAction: true),
                    _key("CAPS", "Caps", flex: 18, isActive: _isCaps, isAction: true),
                    const Spacer(flex: 12),
                    _key("UP", "", icon: Icons.keyboard_arrow_up, flex: 18, isAction: true),
                    const Spacer(flex: 18),
                  ],
                ),
              ),

              // Row 5: Ctrl, Win, Alt, Arrow cluster (Left, Down, Right)
              Expanded(
                child: Row(
                  children: [
                    _key("CTRL", "Ctrl", flex: 14, isActive: _isCtrl, isAction: true),
                    _key("WIN", "⊞", flex: 12, isActive: _isWin, isAction: true),
                    _key("ALT", "Alt", flex: 12, isActive: _isAlt, isAction: true),
                    const Spacer(flex: 6),
                    _key("LEFT", "", icon: Icons.keyboard_arrow_left, flex: 14, isAction: true),
                    _key("DOWN", "", icon: Icons.keyboard_arrow_down, flex: 14, isAction: true),
                    _key("RIGHT", "", icon: Icons.keyboard_arrow_right, flex: 14, isAction: true),
                  ],
                ),
              ),
            ],
          ),
        ),

        const VerticalDivider(width: 8, color: Colors.white12),

        // Right Column: Mathematically Aligned 4-Column Calculator Numpad!
        // Every single row has total flex 40 (10, 10, 10, 10) for 100% straight columns!
        Expanded(
          flex: 38,
          child: Column(
            children: [
              // Row 1: [ 7 ] [ 8 ] [ 9 ] [ / ]
              Expanded(
                child: Row(
                  children: [
                    _charKey("7", false),
                    _charKey("8", false),
                    _charKey("9", false),
                    _key("/", "/", flex: 10, isAction: true),
                  ],
                ),
              ),

              // Row 2: [ 4 ] [ 5 ] [ 6 ] [ * ]
              Expanded(
                child: Row(
                  children: [
                    _charKey("4", false),
                    _charKey("5", false),
                    _charKey("6", false),
                    _key("*", "*", flex: 10, isAction: true),
                  ],
                ),
              ),

              // Row 3: [ 1 ] [ 2 ] [ 3 ] [ - ]
              Expanded(
                child: Row(
                  children: [
                    _charKey("1", false),
                    _charKey("2", false),
                    _charKey("3", false),
                    _key("-", "-", flex: 10, isAction: true),
                  ],
                ),
              ),

              // Row 4: [ 0 (flex 20) ] [ . (flex 10) ] [ + (flex 10) ] -> total 40
              Expanded(
                child: Row(
                  children: [
                    _key("0", "0", flex: 20),
                    _charKey(".", false),
                    _key("+", "+", flex: 10, isAction: true),
                  ],
                ),
              ),

              // Row 5: [ Enter (flex 30) ] [ = (flex 10) ] -> total 40
              Expanded(
                child: Row(
                  children: [
                    _key("ENTER", "Enter ↵", flex: 30, isPrimary: true),
                    _key("=", "=", flex: 10, isAction: true),
                  ],
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }

  // ================= KEY BUILDERS =================

  Widget _charKey(String lowerChar, bool upper) {
    final char = upper ? lowerChar.toUpperCase() : lowerChar;
    return _key(char, char, flex: 10);
  }

  Widget _dualKey(String primary, String shifted, {required bool upper}) {
    final activeChar = upper ? shifted : primary;
    return Expanded(
      flex: 10,
      child: Padding(
        padding: const EdgeInsets.all(1.5),
        child: InkWell(
          onTap: () => _handleKeyTap(activeChar),
          borderRadius: BorderRadius.circular(6),
          child: Container(
            decoration: BoxDecoration(
              color: const Color(0xFF222430),
              borderRadius: BorderRadius.circular(6),
              border: Border.all(color: Colors.white10),
            ),
            child: Column(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                Text(
                  shifted,
                  style: TextStyle(
                    fontSize: 9,
                    color: upper ? Colors.white : Colors.white38,
                    fontWeight: upper ? FontWeight.bold : FontWeight.normal,
                  ),
                ),
                Text(
                  primary,
                  style: TextStyle(
                    fontSize: 13,
                    color: upper ? Colors.white54 : Colors.white,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }

  Widget _key(
    String keyId,
    String label, {
    IconData? icon,
    int flex = 10,
    bool isAction = false,
    bool isPrimary = false,
    bool isActive = false,
  }) {
    Color bg = const Color(0xFF20222A);
    Color fg = Colors.white;
    Border border = Border.all(color: Colors.white10);

    if (isActive) {
      bg = const Color(0xFF6C63FF);
      fg = Colors.white;
      border = Border.all(color: const Color(0xFF8E87FF), width: 1.5);
    } else if (isPrimary) {
      bg = const Color(0xFF5348D6);
      fg = Colors.white;
    } else if (isAction) {
      bg = const Color(0xFF191A23);
      fg = const Color(0xFFB0B3C7);
    }

    return Expanded(
      flex: flex,
      child: Padding(
        padding: const EdgeInsets.all(1.5),
        child: Material(
          color: bg,
          borderRadius: BorderRadius.circular(6),
          child: InkWell(
            onTap: () => _handleKeyTap(keyId, displayChar: label.isNotEmpty ? label : null),
            borderRadius: BorderRadius.circular(6),
            child: Container(
              decoration: BoxDecoration(
                borderRadius: BorderRadius.circular(6),
                border: border,
              ),
              alignment: Alignment.center,
              child: icon != null
                  ? Icon(icon, color: fg, size: 20)
                  : Text(
                      label,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: TextStyle(
                        color: fg,
                        fontSize: label.length > 3 ? 10 : 13,
                        fontWeight: (isAction || isPrimary || isActive) ? FontWeight.bold : FontWeight.w500,
                      ),
                    ),
            ),
          ),
        ),
      ),
    );
  }
}