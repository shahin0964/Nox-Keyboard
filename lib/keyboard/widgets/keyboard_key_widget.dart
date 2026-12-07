import 'dart:math' as math;
import 'package:flutter/cupertino.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import '../../themes/theme_model.dart';
import '../../languages/language_manager.dart';
import '../layouts/keyboard_layout.dart';
import '../engine/keyboard_engine.dart';

/// Purely visual key. All touch handling lives in [KeyboardTouchController]
/// (keyboard_view.dart) so that multi-touch, rollover typing, slide-to-correct and
/// nearest-key hit testing work across the whole keyboard like Gboard.
class KeyboardKeyWidget extends StatefulWidget {
  final KeyboardKey keyboardKey;
  final NoxKeyboardTheme theme;
  final KeyboardEngine engine;
  final double animValue;
  final int colIndex;
  final int rowIndex;
  final int keyId;
  final ValueListenable<Set<int>> pressedKeys;
  final bool isCompact;

  const KeyboardKeyWidget({
    super.key,
    required this.keyboardKey,
    required this.theme,
    required this.engine,
    required this.keyId,
    required this.pressedKeys,
    this.animValue = 0.0,
    this.colIndex = 0,
    this.rowIndex = 0,
    this.isCompact = false,
  });

  @override
  State<KeyboardKeyWidget> createState() => _KeyboardKeyWidgetState();
}

class _KeyboardKeyWidgetState extends State<KeyboardKeyWidget> {
  bool _isPressed = false;

  @override
  void initState() {
    super.initState();
    _isPressed = widget.pressedKeys.value.contains(widget.keyId);
    widget.pressedKeys.addListener(_onPressedChanged);
  }

  @override
  void didUpdateWidget(covariant KeyboardKeyWidget oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.pressedKeys != widget.pressedKeys) {
      oldWidget.pressedKeys.removeListener(_onPressedChanged);
      widget.pressedKeys.addListener(_onPressedChanged);
    }
    _isPressed = widget.pressedKeys.value.contains(widget.keyId);
  }

  @override
  void dispose() {
    widget.pressedKeys.removeListener(_onPressedChanged);
    super.dispose();
  }

  void _onPressedChanged() {
    final p = widget.pressedKeys.value.contains(widget.keyId);
    if (p != _isPressed && mounted) setState(() => _isPressed = p);
  }

  String _getEffectiveChar() => widget.keyboardKey.primary;

  @override
  Widget build(BuildContext context) {
    final k = widget.keyboardKey;
    final isSpecial = k.action != KeyAction.character;
    final isShift = k.action == KeyAction.shift;
    final isEnter = k.action == KeyAction.enter;

    final isShiftActive = isShift && (widget.engine.isShifted || widget.engine.isCapsLock);
    final shape = widget.theme.keyShape;
    final animType = widget.theme.animationType;

    // Distinct key geometry per theme style
    double borderRadius;
    if (isEnter && shape != 'cyber_sharp' && shape != 'mechanical_3d') {
      borderRadius = 22.0; // Gboard's rounded accent Enter key
    } else {
      switch (shape) {
        case 'pill':
          borderRadius = 22.0;
          break;
        case 'soft_blob':
          borderRadius = 16.0;
          break;
        case 'cyber_sharp':
          borderRadius = 4.0;
          break;
        case 'mechanical_3d':
          borderRadius = 7.0;
          break;
        case 'glass_frost':
          borderRadius = 12.0;
          break;
        case 'neon_outline':
          borderRadius = 10.0;
          break;
        default:
          borderRadius = widget.theme.keyBorderRadius;
      }
    }

    // Dynamic animated accent color
    Color dynamicAccent = widget.theme.accentColor;
    if (animType == 'rgb_wave') {
      final hue = (widget.animValue * 360.0 + widget.colIndex * 24.0 + widget.rowIndex * 18.0) % 360.0;
      dynamicAccent = HSVColor.fromAHSV(1.0, hue, 0.88, 1.0).toColor();
    } else if (animType == 'cyber_scan') {
      final phase = (math.sin((widget.animValue * 2 * math.pi) - widget.colIndex * 0.45) + 1) * 0.5;
      dynamicAccent = Color.lerp(
            const Color(0xFFFF2A85),
            const Color(0xFF00E5FF),
            phase,
          ) ??
          widget.theme.accentColor;
    } else if (animType == 'aurora' && widget.theme.gradientColors.length >= 2) {
      final phase = (math.sin((widget.animValue * 2 * math.pi) + widget.colIndex * 0.35) + 1) * 0.5;
      dynamicAccent = Color.lerp(
            widget.theme.gradientColors[0],
            widget.theme.gradientColors[1],
            phase,
          ) ??
          widget.theme.accentColor;
    } else if (animType == 'shimmer') {
      final wavePos = widget.animValue * 14.0 - 2.0;
      final dist = (widget.colIndex + widget.rowIndex * 0.6 - wavePos).abs();
      final glow = (1.0 - (dist / 2.6)).clamp(0.0, 1.0);
      dynamicAccent = Color.lerp(widget.theme.accentColor, Colors.white, glow * 0.55) ?? widget.theme.accentColor;
    } else if (animType == 'pulse_glow') {
      final pulse = (math.sin(widget.animValue * 2 * math.pi) + 1) * 0.5;
      dynamicAccent = Color.lerp(
            widget.theme.accentColor.withOpacity(0.55),
            widget.theme.accentColor,
            pulse,
          ) ??
          widget.theme.accentColor;
    }

    Color bg;
    final bool isHeartKey = (shape == 'heart_center') && _isHeartCell(widget.rowIndex, widget.colIndex);

    if (isHeartKey) {
      final pulse = (math.sin(widget.animValue * 2 * math.pi) + 1) * 0.5;
      bg = Color.lerp(
            const Color(0xFF6B0B24),
            const Color(0xFFFF1744),
            _isPressed ? 0.95 : (0.52 + pulse * 0.28),
          ) ??
          const Color(0xFFD50032);
    } else if (isShiftActive) {
      bg = dynamicAccent.withOpacity(0.35);
    } else if (isEnter) {
      bg = _isPressed
          ? dynamicAccent.withOpacity(0.42)
          : dynamicAccent.withOpacity(0.24);
    } else if (shape == 'neon_outline') {
      bg = _isPressed
          ? dynamicAccent.withOpacity(0.25)
          : widget.theme.keyColor.withOpacity(0.35);
    } else if (shape == 'glass_frost') {
      bg = (_isPressed ? widget.theme.keyPressedColor : widget.theme.keyColor)
          .withOpacity(isSpecial ? 0.58 : 0.72);
    } else if (isSpecial) {
      bg = _isPressed ? widget.theme.actionKeyPressedColor : widget.theme.actionKeyColor;
    } else {
      bg = _isPressed ? widget.theme.keyPressedColor : widget.theme.keyColor;
    }

    Color borderCol;
    double borderWidth;
    if (isHeartKey) {
      borderCol = const Color(0xFFFF5277).withOpacity(_isPressed ? 1.0 : 0.85);
      borderWidth = 1.25;
    } else if (isEnter) {
      borderCol = dynamicAccent.withOpacity(0.8);
      borderWidth = 1.3;
    } else if (animType == 'rgb_wave' || animType == 'cyber_scan' || shape == 'neon_outline') {
      borderCol = dynamicAccent.withOpacity(_isPressed ? 0.95 : 0.62);
      borderWidth = widget.theme.keyBorderWidth > 0 ? widget.theme.keyBorderWidth : 1.1;
    } else if (animType == 'aurora' || animType == 'pulse_glow' || animType == 'shimmer') {
      borderCol = dynamicAccent.withOpacity(_isPressed ? 0.85 : 0.42);
      borderWidth = 1.0;
    } else if (widget.theme.keyBorderWidth > 0) {
      borderCol = widget.theme.keyBorderColor;
      borderWidth = widget.theme.keyBorderWidth;
    } else {
      borderCol = Colors.white.withOpacity(widget.theme.isDark ? 0.09 : 0.22);
      borderWidth = 0.8;
    }

    Widget content = _buildKeyContent(k, isShiftActive);

    final bool isMech3D = shape == 'mechanical_3d';
    final double pressDepthOffset = (isMech3D && _isPressed) ? 2.0 : 0.0;

    // Fast, zero-jank Transform.scale instead of 35 heavy AnimatedScale + BoxShadow blurs
    Widget keyContainer = Transform.scale(
      scale: (_isPressed && isMech3D) ? 0.96 : 1.0,
      child: Container(
        margin: EdgeInsets.only(
          left: widget.theme.keyMarginH,
          right: widget.theme.keyMarginH,
          top: widget.theme.keyMarginV + pressDepthOffset,
          bottom: (widget.theme.keyMarginV - pressDepthOffset).clamp(1.0, 12.0),
        ),
        decoration: BoxDecoration(
          color: bg,
          borderRadius: BorderRadius.circular(borderRadius),
          gradient: (shape == 'neon_outline' || shape == 'spider_web')
              ? null
              : LinearGradient(
                  begin: Alignment.topCenter,
                  end: Alignment.bottomCenter,
                  colors: [
                    _isPressed
                        ? Colors.transparent
                        : Colors.white.withOpacity(
                            isHeartKey
                                ? 0.28
                                : (shape == 'glass_frost' ? 0.16 : (widget.theme.isDark ? 0.06 : 0.42)),
                          ),
                    Colors.transparent,
                  ],
                ),
          border: isMech3D
              ? Border(
                  top: BorderSide(color: Colors.white.withOpacity(widget.theme.isDark ? 0.14 : 0.65), width: 1.0),
                  left: BorderSide(color: borderCol, width: 0.9),
                  right: BorderSide(color: borderCol, width: 0.9),
                  bottom: BorderSide(
                    color: isEnter
                        ? dynamicAccent.withOpacity(0.85)
                        : Colors.black.withOpacity(widget.theme.isDark ? 0.55 : 0.25),
                    width: _isPressed ? 1.5 : 3.8,
                  ),
                )
              : Border.all(
                  color: borderCol,
                  width: borderWidth,
                ),
        ),
        alignment: Alignment.center,
        child: content,
      ),
    );

    return Expanded(
      flex: k.flex,
      child: RepaintBoundary(child: keyContainer),
    );
  }

  bool _isHeartCell(int row, int col) {
    if (row == 0) return col == 3 || col == 4 || col == 6 || col == 7;
    if (row == 1) return col >= 2 && col <= 6;
    if (row == 2) return col >= 3 && col <= 5;
    return false;
  }

  Widget _buildKeyContent(KeyboardKey k, bool isShiftActive) {
    if (k.action == KeyAction.shift) {
      return Icon(
        widget.engine.isCapsLock
            ? CupertinoIcons.capslock_fill
            : (isShiftActive ? CupertinoIcons.arrow_up_circle_fill : CupertinoIcons.arrow_up),
        size: 20,
        color: isShiftActive ? widget.theme.accentColor : widget.theme.textColor,
      );
    }

    if (k.action == KeyAction.backspace) {
      return Icon(
        CupertinoIcons.delete_left,
        size: 22,
        color: widget.theme.textColor,
      );
    }

    if (k.action == KeyAction.enter) {
      IconData enterIcon;
      switch (widget.engine.actionLabel) {
        case 'SEARCH':
          enterIcon = CupertinoIcons.search;
          break;
        case 'SEND':
          enterIcon = CupertinoIcons.paperplane_fill;
          break;
        case 'GO':
        case 'NEXT':
          enterIcon = CupertinoIcons.arrow_right;
          break;
        case 'DONE':
          enterIcon = CupertinoIcons.check_mark;
          break;
        default:
          enterIcon = CupertinoIcons.return_icon;
      }
      return Icon(
        enterIcon,
        size: 20,
        color: widget.theme.accentColor,
      );
    }

    if (k.action == KeyAction.space) {
      final lang = LanguageManager().currentLanguage;
      final label = lang.nativeName;
      return Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Container(
            width: 4,
            height: 4,
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              color: widget.theme.secondaryTextColor.withOpacity(0.4),
            ),
          ),
          const SizedBox(width: 8),
          Text(
            label,
            style: TextStyle(
              color: widget.theme.secondaryTextColor.withOpacity(0.8),
              fontSize: 12,
              fontWeight: FontWeight.w500,
              letterSpacing: 0.3,
            ),
          ),
          const SizedBox(width: 8),
          Container(
            width: 4,
            height: 4,
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              color: widget.theme.secondaryTextColor.withOpacity(0.4),
            ),
          ),
        ],
      );
    }

    if (k.action == KeyAction.switchLanguage) {
      return const Text(
        '🌐',
        style: TextStyle(fontSize: 17),
      );
    }

    if (k.action == KeyAction.emoji) {
      return Icon(
        CupertinoIcons.smiley,
        size: 20,
        color: widget.theme.textColor,
      );
    }

    if (k.action == KeyAction.switchSymbols ||
        k.action == KeyAction.switchMoreSymbols ||
        k.action == KeyAction.switchLetters) {
      return Text(
        k.primary,
        style: TextStyle(
          color: widget.theme.textColor,
          fontSize: 14,
          fontWeight: FontWeight.bold,
        ),
      );
    }

    // Standard character key with dynamic Shift + Hold-Key shortcut hint rendering
    final holdBadge = widget.engine.mode == KeyboardMode.letters
        ? widget.engine.getCommandLabelForKey(k.primary)
        : null;
    final secondaryText = holdBadge ?? k.secondary;
    final hasSecondary = secondaryText != null;
    final displayChar = _getEffectiveChar();
    final isSixRow = widget.isCompact;
    final charFontSize = isSixRow
        ? (widget.theme.fontSize - 1.5).clamp(15.0, 20.0)
        : widget.theme.fontSize;

    return Stack(
      children: [
        Center(
          child: Text(
            displayChar,
            style: TextStyle(
              color: widget.theme.textColor,
              fontSize: charFontSize,
              fontWeight: FontWeight.w500,
            ),
          ),
        ),
        if (hasSecondary)
          Positioned(
            top: 1.5,
            right: 3.5,
            child: Text(
              secondaryText,
              style: TextStyle(
                color: holdBadge != null
                    ? widget.theme.accentColor.withOpacity(0.85)
                    : widget.theme.secondaryTextColor.withOpacity(0.62),
                fontSize: holdBadge != null ? 8.0 : (isSixRow ? 9.0 : 10.0),
                fontWeight: holdBadge != null ? FontWeight.w700 : FontWeight.w400,
              ),
            ),
          ),
      ],
    );
  }
}
