import 'dart:async';
import 'dart:math' as math;
import 'package:flutter/cupertino.dart';
import 'package:flutter/material.dart';
import '../../themes/theme_model.dart';
import '../../themes/theme_manager.dart';
import '../../data/preferences_helper.dart';
import '../../services/ime_platform_bridge.dart';
import '../engine/keyboard_engine.dart';
import '../engine/haptic_sound_service.dart';
import '../layouts/keyboard_layout.dart';
import 'toolbar_widget.dart';
import 'tools_grid_panel.dart';
import 'keyboard_key_widget.dart';
import 'key_preview_popup.dart';
import 'text_editing_pad.dart';
import 'spider_web_painter.dart';
import '../../features/clipboard/widgets/clipboard_panel.dart';
import '../../features/emoji/widgets/emoji_palette.dart';
import '../../features/voice/widgets/voice_typing_dialog.dart';
import '../../features/customization/widgets/theme_quick_switcher.dart';

/// A key resolved by the touch hit-test.
class _KeyHit {
  final KeyboardKey key;
  final int id; // stable id used for pressed-state highlighting
  final int row; // -1 = number row
  final int col;
  final Rect rect; // local rect inside the key grid
  const _KeyHit(this.key, this.id, this.row, this.col, this.rect);
}

/// State of one finger on the keyboard.
class _Touch {
  final int pointer;
  final _KeyHit downHit;
  _KeyHit hit;
  final Offset downLocal;
  Offset lastLocal;
  double pathLength = 0;
  bool consumed = false; // char already committed (rollover)
  bool longPressFired = false;
  bool cursorMode = false; // spacebar cursor drag
  bool glide = false;
  int swipeDeleteSteps = 0;
  bool fromSymbolSwitch = false;
  Timer? longTimer;
  Timer? repeatTimer;
  int repeatCount = 0;
  final List<Offset> glidePoints = [];
  // long-press alternates
  List<String>? alternates;
  int altIndex = 0;
  Rect altRectGlobal = Rect.zero;
  int altColumns = 1;

  _Touch(this.pointer, this.downHit, this.downLocal)
      : hit = downHit,
        lastLocal = downLocal;

  void dispose() {
    longTimer?.cancel();
    repeatTimer?.cancel();
  }
}

class NoxKeyboardView extends StatefulWidget {
  final bool isImeMode;
  final NoxKeyboardTheme? overrideTheme;

  const NoxKeyboardView({
    super.key,
    this.isImeMode = false,
    this.overrideTheme,
  });

  @override
  State<NoxKeyboardView> createState() => _NoxKeyboardViewState();
}

class _NoxKeyboardViewState extends State<NoxKeyboardView> with TickerProviderStateMixin {
  final KeyboardEngine _engine = KeyboardEngine();
  final ThemeManager _themeManager = ThemeManager();
  final PreferencesHelper _prefs = PreferencesHelper();
  final ImePlatformBridge _bridge = ImePlatformBridge();
  final GlobalKey _gridBoxKey = GlobalKey();

  static const double _toolbarHeight = 40.0;
  static const EdgeInsets _gridPadding = EdgeInsets.fromLTRB(3, 3, 3, 2);

  double _lastSyncedContentHeight = -1;
  int _lastGridRevision = -1;
  KeyboardPanel _lastPanel = KeyboardPanel.none;
  String _lastOneHandedMode = 'none';
  late AnimationController _themeAnimController;
  late AnimationController _rippleAnimController;
  Offset? _lastRippleOrigin;

  // ---- touch state ----
  final Map<int, _Touch> _touches = {};
  final ValueNotifier<Set<int>> _pressed = ValueNotifier<Set<int>>(<int>{});
  final List<Offset> _glideTrail = [];
  bool _showGlideTrail = false;
  OverlayEntry? _previewEntry;
  int? _previewPointer;
  Timer? _previewHideTimer;
  OverlayEntry? _altEntry;
  _Touch? _altTouch;

  double get _keyAreaHeight {
    final base = 220.0 + (_prefs.keyboardHeight - 275.0);
    final isSixRow = _engine.activePanel == KeyboardPanel.none && _engine.activePage.rows.length >= 6;
    final withNumberRow = _engine.activePanel == KeyboardPanel.none && _engine.numberRow != null;
    final extra = (isSixRow ? 34.0 : 0.0) + (withNumberRow ? 40.0 : 0.0);
    return (base + extra).clamp(175.0, 340.0);
  }

  NoxKeyboardTheme get _activeTheme => widget.overrideTheme ?? _themeManager.currentTheme;

  @override
  void initState() {
    super.initState();
    _lastGridRevision = _engine.gridRevision;
    _lastPanel = _engine.activePanel;
    _lastOneHandedMode = _engine.oneHandedMode;
    _themeAnimController = AnimationController(vsync: this, duration: const Duration(milliseconds: 3000));
    _rippleAnimController = AnimationController(vsync: this, duration: const Duration(milliseconds: 520));
    _updateAnimationPlayback();

    _engine.addListener(_onEngineUpdate);
    _themeManager.addListener(_onThemeUpdate);
    _bridge.bottomInsetDp.addListener(_onInsetChanged);

    WidgetsBinding.instance.addPostFrameCallback((_) => _syncNativeDimensions());
  }

  @override
  void didUpdateWidget(covariant NoxKeyboardView oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.overrideTheme?.id != widget.overrideTheme?.id) {
      _updateAnimationPlayback();
    }
  }

  void _updateAnimationPlayback() {
    final type = _activeTheme.animationType;
    if (_activeTheme.isAnimated && type != 'spider_ripple') {
      if (!_themeAnimController.isAnimating) _themeAnimController.repeat();
    } else {
      _themeAnimController.stop();
    }
  }

  void _triggerSpiderRipple(Offset localPos, Size size) {
    if (_activeTheme.animationType != 'spider_ripple') return;
    if (size.width <= 0 || size.height <= 0) return;
    _lastRippleOrigin = Offset(
      (localPos.dx / size.width).clamp(0.0, 1.0),
      (localPos.dy / size.height).clamp(0.0, 1.0),
    );
    _rippleAnimController.forward(from: 0.0);
  }

  void _syncNativeDimensions() {
    if (!widget.isImeMode) return;
    final contentHeight = _keyAreaHeight + _toolbarHeight;
    if ((_lastSyncedContentHeight - contentHeight).abs() > 0.5) {
      _lastSyncedContentHeight = contentHeight;
      _bridge.updateKeyboardDimensions(contentHeight: contentHeight);
    }
  }

  void _onInsetChanged() {
    if (mounted) setState(() {});
  }

  @override
  void dispose() {
    _cancelAllTouches();
    _removePreview();
    _removeAlternates();
    _themeAnimController.dispose();
    _rippleAnimController.dispose();
    _engine.removeListener(_onEngineUpdate);
    _themeManager.removeListener(_onThemeUpdate);
    _bridge.bottomInsetDp.removeListener(_onInsetChanged);
    _pressed.dispose();
    super.dispose();
  }

  void _onEngineUpdate() {
    _syncNativeDimensions();
    final needsLayoutRebuild = _lastGridRevision != _engine.gridRevision ||
        _lastPanel != _engine.activePanel ||
        _lastOneHandedMode != _engine.oneHandedMode;
    if (needsLayoutRebuild && mounted) {
      if (_lastPanel != _engine.activePanel) _cancelAllTouches();
      _lastGridRevision = _engine.gridRevision;
      _lastPanel = _engine.activePanel;
      _lastOneHandedMode = _engine.oneHandedMode;
      setState(() {});
    }
  }

  void _onThemeUpdate() {
    _updateAnimationPlayback();
    if (mounted) setState(() {});
  }

  @override
  Widget build(BuildContext context) {
    final theme = _activeTheme;
    final double navBarPadding = widget.isImeMode ? _bridge.bottomInsetDp.value : 0.0;
    final double keyAreaHeight = _keyAreaHeight;
    final double totalHeight = _toolbarHeight + keyAreaHeight + navBarPadding;

    Widget mainContent;
    switch (_engine.activePanel) {
      case KeyboardPanel.toolsGrid:
        mainContent = ToolsGridPanel(theme: theme, engine: _engine);
        break;
      case KeyboardPanel.emoji:
        mainContent = EmojiPalette(theme: theme, engine: _engine);
        break;
      case KeyboardPanel.clipboard:
        mainContent = ClipboardPanel(theme: theme, engine: _engine);
        break;
      case KeyboardPanel.textEditing:
        mainContent = TextEditingPad(theme: theme, engine: _engine);
        break;
      case KeyboardPanel.voice:
        mainContent = VoiceTypingPanel(theme: theme, engine: _engine);
        break;
      case KeyboardPanel.themes:
        mainContent = ThemeQuickSwitcher(currentTheme: theme, engine: _engine);
        break;
      case KeyboardPanel.none:
        mainContent = _buildOptimizedKeyArea(theme);
    }

    Widget keyboardBody = Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        SizedBox(
          height: _toolbarHeight,
          child: AnimatedBuilder(
            animation: _engine,
            builder: (_, __) => ToolbarWidget(engine: _engine, theme: theme),
          ),
        ),
        SizedBox(height: keyAreaHeight, child: mainContent),
        if (navBarPadding > 0) SizedBox(height: navBarPadding),
      ],
    );

    if (_engine.oneHandedMode != 'none') {
      keyboardBody = _buildOneHandedWrapper(keyboardBody, theme, totalHeight, navBarPadding);
    }

    return ClipRect(
      child: Directionality(
        textDirection: TextDirection.ltr,
        child: Material(
          color: theme.backgroundColor,
          child: Container(color: theme.backgroundColor, child: keyboardBody),
        ),
      ),
    );
  }

  // ===========================================================================
  // Key grid
  // ===========================================================================

  List<KeyboardRow> _currentRows() {
    final page = _engine.activePage;
    final nr = _engine.numberRow;
    return [if (nr != null) nr, ...page.rows];
  }

  int _keyId(int row, int col) => (row + 2) * 100 + col;

  Widget _buildOptimizedKeyArea(NoxKeyboardTheme theme) {
    final isSpider = theme.keyShape == 'spider_web';
    final isRipple = theme.animationType == 'spider_ripple';
    final needsContinuousAnim = theme.isAnimated && !isRipple;

    Widget keyGridWidget;
    if (needsContinuousAnim && !isSpider) {
      keyGridWidget = AnimatedBuilder(
        animation: _themeAnimController,
        builder: (context, _) => _buildKeyGrid(theme, _themeAnimController.value),
      );
    } else {
      keyGridWidget = _buildKeyGrid(theme, 0.0);
    }

    return Listener(
      behavior: HitTestBehavior.opaque,
      onPointerDown: _onPointerDown,
      onPointerMove: _onPointerMove,
      onPointerUp: _onPointerUp,
      onPointerCancel: _onPointerCancel,
      child: RepaintBoundary(
        key: _gridBoxKey,
        child: ClipRect(
          child: Stack(
            fit: StackFit.expand,
            children: [
              keyGridWidget,
              if (isSpider)
                IgnorePointer(
                  child: AnimatedBuilder(
                    animation: isRipple ? _rippleAnimController : _themeAnimController,
                    builder: (context, _) => CustomPaint(
                      painter: SpiderWebPainter(
                        isRippleMode: isRipple,
                        animValue: isRipple ? 0.0 : _themeAnimController.value,
                        rippleOrigin: _lastRippleOrigin,
                        rippleProgress: isRipple ? _rippleAnimController.value : 0.0,
                      ),
                    ),
                  ),
                ),
              if (_showGlideTrail && _glideTrail.length >= 2)
                IgnorePointer(
                  child: CustomPaint(
                    painter: _GlideTrailPainter(points: List<Offset>.from(_glideTrail), color: theme.accentColor),
                  ),
                ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildKeyGrid(NoxKeyboardTheme theme, double animValue) {
    final rows = _currentRows();
    final hasNumberRow = _engine.numberRow != null;
    final isCompact = rows.length >= 6;

    return Padding(
      padding: _gridPadding,
      child: Column(
        children: List.generate(rows.length, (i) {
          final row = rows[i];
          final rowIndex = hasNumberRow ? i - 1 : i;
          return Expanded(
            child: Row(
              children: [
                if (row.insetFlex > 0) Spacer(flex: row.insetFlex),
                ...List.generate(row.keys.length, (col) {
                  return KeyboardKeyWidget(
                    keyboardKey: row.keys[col],
                    theme: theme,
                    engine: _engine,
                    animValue: animValue,
                    colIndex: col,
                    rowIndex: rowIndex,
                    keyId: _keyId(rowIndex, col),
                    pressedKeys: _pressed,
                    isCompact: isCompact,
                  );
                }),
                if (row.insetFlex > 0) Spacer(flex: row.insetFlex),
              ],
            ),
          );
        }),
      ),
    );
  }

  // ===========================================================================
  // Touch controller — Gboard-like multi-touch
  //  * one listener for the whole grid, no dead zones between keys
  //  * nearest key wins (row indent / gaps / edges map to the closest key)
  //  * rollover: a new finger commits the previous finger's letter immediately
  //  * slide-to-correct: the key under the finger when it lifts is typed
  //  * long-press alternates are chosen by sliding, released to commit
  // ===========================================================================

  RenderBox? get _gridBox {
    final box = _gridBoxKey.currentContext?.findRenderObject() as RenderBox?;
    if (box == null || !box.hasSize || box.size.isEmpty) return null;
    return box;
  }

  _KeyHit? _hitTest(Offset local, Size size) {
    final rows = _currentRows();
    if (rows.isEmpty) return null;
    final hasNumberRow = _engine.numberRow != null;
    final inner = Rect.fromLTRB(
      _gridPadding.left,
      _gridPadding.top,
      size.width - _gridPadding.right,
      size.height - _gridPadding.bottom,
    );
    if (inner.width <= 0 || inner.height <= 0) return null;
    final rowH = inner.height / rows.length;
    final r = ((local.dy - inner.top) / rowH).floor().clamp(0, rows.length - 1);
    final row = rows[r];
    if (row.keys.isEmpty) return null;
    final total = row.totalFlex;
    final unit = inner.width / total;
    double x = inner.left + row.insetFlex * unit;
    int best = 0;
    double bestDist = double.infinity;
    Rect bestRect = Rect.zero;
    for (int c = 0; c < row.keys.length; c++) {
      final w = row.keys[c].flex * unit;
      final rect = Rect.fromLTWH(x, inner.top + r * rowH, w, rowH);
      final double d;
      if (local.dx < rect.left) {
        d = rect.left - local.dx;
      } else if (local.dx > rect.right) {
        d = local.dx - rect.right;
      } else {
        d = 0;
      }
      if (d < bestDist) {
        bestDist = d;
        best = c;
        bestRect = rect;
      }
      x += w;
    }
    final rowIndex = hasNumberRow ? r - 1 : r;
    return _KeyHit(row.keys[best], _keyId(rowIndex, best), rowIndex, best, bestRect);
  }

  void _setPressed() {
    final ids = <int>{};
    for (final t in _touches.values) {
      if (t.glide) continue;
      ids.add(t.hit.id);
    }
    _pressed.value = ids;
  }

  void _onPointerDown(PointerDownEvent e) {
    final box = _gridBox;
    if (box == null) return;
    final local = box.globalToLocal(e.position);
    final hit = _hitTest(local, box.size);
    if (hit == null) return;

    // Rollover: commit every other pending letter right now (fast two-thumb typing).
    for (final other in _touches.values.toList()) {
      if (other.alternates != null || other.glide) continue;
      if (other.hit.key.action == KeyAction.character && !other.consumed && !other.longPressFired) {
        other.consumed = true;
        other.longTimer?.cancel();
        _commitChar(other);
      }
    }

    final t = _Touch(e.pointer, hit, local);
    _touches[e.pointer] = t;
    _triggerSpiderRipple(local, box.size);

    final k = hit.key;
    final effect = (k.action == KeyAction.space || k.action == KeyAction.backspace || k.action == KeyAction.enter) ? 1 : 0;
    HapticSoundService().onKeyFeedback(effect);

    switch (k.action) {
      case KeyAction.character:
        _showPreview(t);
        _startCharLongPress(t);
        if (_prefs.glideTypingEnabled && _engine.mode == KeyboardMode.letters && _touches.length == 1) {
          t.glidePoints.add(local);
        }
        break;
      case KeyAction.shift:
        _engine.setShiftHeld(false);
        _engine.onKeyPress(k, skipFeedback: true);
        _engine.setShiftHeld(true);
        break;
      case KeyAction.backspace:
        _engine.onKeyPress(k, skipFeedback: true);
        t.repeatTimer = Timer(const Duration(milliseconds: 400), () => _startBackspaceRepeat(t));
        break;
      case KeyAction.space:
        t.longTimer = Timer(const Duration(milliseconds: 550), () {
          if (t.cursorMode || !_touches.containsKey(t.pointer)) return;
          t.longPressFired = true;
          _bridge.performHaptic(20);
          _bridge.showImePicker();
        });
        break;
      case KeyAction.switchSymbols:
        final wasLetters = _engine.mode == KeyboardMode.letters;
        _engine.onKeyPress(k, skipFeedback: true);
        t.fromSymbolSwitch = wasLetters;
        break;
      case KeyAction.switchMoreSymbols:
      case KeyAction.switchLetters:
        _engine.onKeyPress(k, skipFeedback: true);
        break;
      case KeyAction.switchLanguage:
        t.longTimer = Timer(const Duration(milliseconds: 500), () {
          if (!_touches.containsKey(t.pointer)) return;
          t.longPressFired = true;
          _bridge.performHaptic(20);
          _bridge.showImePicker();
        });
        break;
      case KeyAction.enter:
      case KeyAction.emoji:
        break;
    }
    _setPressed();
  }

  void _startCharLongPress(_Touch t) {
    t.longTimer?.cancel();
    final k = t.hit.key;
    if (k.action != KeyAction.character) return;
    final delay = Duration(milliseconds: _prefs.longPressDelayMs);
    final holdCmd = _engine.mode == KeyboardMode.letters ? _engine.getCommandLabelForKey(k.primary) : null;
    if (holdCmd != null) {
      t.longTimer = Timer(delay, () {
        if (!_touches.containsKey(t.pointer) || t.consumed || t.glide) return;
        t.longPressFired = true;
        _removePreview();
        _bridge.performHaptic(22);
        _engine.triggerHoldCommand(k.primary);
        _setPressed();
      });
    } else if (k.primary == ',' && _engine.mode == KeyboardMode.letters && k.alternateChars.isEmpty) {
      t.longTimer = Timer(delay, () {
        if (!_touches.containsKey(t.pointer) || t.consumed || t.glide) return;
        t.longPressFired = true;
        _removePreview();
        _bridge.performHaptic(20);
        _engine.openPanel(KeyboardPanel.emoji);
      });
    } else if (k.alternateChars.isNotEmpty) {
      t.longTimer = Timer(delay, () {
        if (!_touches.containsKey(t.pointer) || t.consumed || t.glide) return;
        t.longPressFired = true;
        _bridge.performHaptic(15);
        _showAlternates(t);
      });
    }
  }

  void _startBackspaceRepeat(_Touch t) {
    if (!_touches.containsKey(t.pointer) || t.swipeDeleteSteps > 0) return;
    void tick() {
      if (!_touches.containsKey(t.pointer) || t.swipeDeleteSteps > 0) return;
      t.repeatCount++;
      // After ~1.5 s of holding, delete whole words like Gboard.
      if (t.repeatCount > 28) {
        _engine.handleSwipeDelete();
      } else {
        _engine.onKeyPress(t.downHit.key, skipFeedback: true);
      }
      HapticSoundService().onKeyFeedback(1);
      final interval = t.repeatCount > 28 ? 160 : (t.repeatCount > 10 ? 40 : 60);
      t.repeatTimer = Timer(Duration(milliseconds: interval), tick);
    }

    tick();
  }

  void _onPointerMove(PointerMoveEvent e) {
    final t = _touches[e.pointer];
    if (t == null) return;
    final box = _gridBox;
    if (box == null) return;
    final local = box.globalToLocal(e.position);
    t.pathLength += (local - t.lastLocal).distance;
    final delta = local - t.lastLocal;
    t.lastLocal = local;

    // Long-press alternates: choose by sliding
    if (t.alternates != null) {
      _updateAlternatesSelection(t, e.position);
      return;
    }

    final downKey = t.downHit.key;
    final keyW = t.downHit.rect.width;

    switch (downKey.action) {
      case KeyAction.space:
        if (!t.cursorMode && (local.dx - t.downLocal.dx).abs() > 14 && !t.longPressFired) {
          t.cursorMode = true;
          t.longTimer?.cancel();
          _engine.beginCursorDrag();
        }
        if (t.cursorMode && delta.dx != 0) {
          _engine.onSpaceDragUpdate(DragUpdateDetails(
            globalPosition: e.position,
            delta: Offset(delta.dx, 0),
            primaryDelta: delta.dx,
          ));
        }
        return;
      case KeyAction.backspace:
        final dx = local.dx - t.downLocal.dx;
        if (dx < -30) {
          t.repeatTimer?.cancel();
          final steps = ((-dx - 30) / 42).floor() + 1;
          while (t.swipeDeleteSteps < steps) {
            t.swipeDeleteSteps++;
            _engine.handleSwipeDelete();
            _bridge.performHaptic(12);
          }
        }
        return;
      case KeyAction.shift:
      case KeyAction.enter:
      case KeyAction.emoji:
      case KeyAction.switchLanguage:
      case KeyAction.switchMoreSymbols:
      case KeyAction.switchLetters:
        if ((local - t.downLocal).distance > 20) t.longTimer?.cancel();
        return;
      case KeyAction.switchSymbols:
      case KeyAction.character:
        break;
    }

    // Glide typing (single finger, starts on a letter, travels further than ~1.6 keys)
    if (t.glidePoints.isNotEmpty && !t.glide && downKey.action == KeyAction.character) {
      t.glidePoints.add(local);
      if (t.pathLength > math.max(keyW * 1.6, 48.0) && _touches.length == 1 && !t.longPressFired && !t.consumed) {
        t.glide = true;
        t.longTimer?.cancel();
        _removePreview();
        _showGlideTrail = true;
        _glideTrail
          ..clear()
          ..addAll(t.glidePoints);
        setState(() {});
        _setPressed();
        return;
      }
    }
    if (t.glide) {
      if ((_glideTrail.isEmpty) || (local - _glideTrail.last).distance >= 5) {
        t.glidePoints.add(local);
        _glideTrail.add(local);
        setState(() {});
      }
      return;
    }

    // Slide-to-correct: track the key under the finger.
    final hit = _hitTest(local, box.size);
    if (hit != null && hit.id != t.hit.id) {
      t.hit = hit;
      t.longTimer?.cancel();
      if (hit.key.action == KeyAction.character) {
        _showPreview(t);
        _startCharLongPress(t);
      } else {
        _removePreview();
      }
      _setPressed();
    }
  }

  void _onPointerUp(PointerUpEvent e) {
    final t = _touches.remove(e.pointer);
    if (t == null) return;
    t.dispose();

    if (t.alternates != null) {
      final alts = t.alternates!;
      final choice = alts[t.altIndex.clamp(0, alts.length - 1)];
      _removeAlternates();
      _engine.onKeyPress(
        t.hit.key.copyWith(primary: choice, action: KeyAction.character),
        skipFeedback: true,
        bypassAutoKar: true,
      );
      _finishSymbolSlide(t);
      _setPressed();
      return;
    }

    if (t.glide) {
      _showGlideTrail = false;
      _glideTrail.clear();
      final box = _gridBox;
      if (box != null) _engine.handleGlideSwipe(_normalizeGlide(t.glidePoints, box.size));
      if (mounted) setState(() {});
      _setPressed();
      return;
    }

    final k = t.hit.key;
    final downK = t.downHit.key;
    if (_previewPointer == t.pointer) _schedulePreviewHide();

    switch (downK.action) {
      case KeyAction.character:
      case KeyAction.switchSymbols:
        if (k.action == KeyAction.character && !t.consumed && !t.longPressFired) {
          _commitChar(t);
          _finishSymbolSlide(t);
        }
        break;
      case KeyAction.space:
        if (t.cursorMode) {
          _engine.onSpaceDragEnd(DragEndDetails());
        } else if (!t.longPressFired) {
          _engine.onKeyPress(downK, skipFeedback: true);
        }
        break;
      case KeyAction.shift:
        _engine.setShiftHeld(false);
        break;
      case KeyAction.enter:
      case KeyAction.emoji:
      case KeyAction.switchLanguage:
        if (!t.longPressFired && t.hit.id == t.downHit.id) {
          _engine.onKeyPress(downK, skipFeedback: true);
        }
        break;
      case KeyAction.backspace:
      case KeyAction.switchMoreSymbols:
      case KeyAction.switchLetters:
        break;
    }
    _setPressed();
  }

  void _onPointerCancel(PointerCancelEvent e) {
    final t = _touches.remove(e.pointer);
    if (t == null) return;
    t.dispose();
    if (t.alternates != null) _removeAlternates();
    if (t.glide) {
      _showGlideTrail = false;
      _glideTrail.clear();
      if (mounted) setState(() {});
    }
    if (t.downHit.key.action == KeyAction.shift) _engine.setShiftHeld(false);
    if (t.cursorMode) _engine.onSpaceDragEnd(DragEndDetails());
    if (_previewPointer == t.pointer) _schedulePreviewHide();
    _setPressed();
  }

  void _cancelAllTouches() {
    for (final t in _touches.values) {
      t.dispose();
      if (t.downHit.key.action == KeyAction.shift) _engine.setShiftHeld(false);
    }
    _touches.clear();
    _showGlideTrail = false;
    _glideTrail.clear();
    _removeAlternates();
    _removePreview();
    if (_pressed.value.isNotEmpty) _pressed.value = <int>{};
  }

  void _commitChar(_Touch t) {
    final k = t.hit.key;
    if (k.action != KeyAction.character) return;
    _engine.onKeyPress(k, skipFeedback: true);
    if (_previewPointer == t.pointer) _schedulePreviewHide();
  }

  /// "?123" pressed and the finger slid to a symbol: type it and return to letters (Gboard).
  void _finishSymbolSlide(_Touch t) {
    if (t.fromSymbolSwitch && t.downHit.id != t.hit.id && _engine.mode == KeyboardMode.symbols) {
      _engine.onKeyPress(const KeyboardKey(primary: 'ABC', action: KeyAction.switchLetters), skipFeedback: true);
    }
  }

  List<Offset> _normalizeGlide(List<Offset> pts, Size size) {
    // Glide decoder expects coordinates relative to the letter page (number row excluded).
    final rowsTotal = _currentRows().length;
    final hasNumberRow = _engine.numberRow != null;
    final innerTop = _gridPadding.top;
    final innerH = size.height - _gridPadding.vertical;
    final rowH = innerH / rowsTotal;
    final pageTop = innerTop + (hasNumberRow ? rowH : 0);
    final pageH = innerH - (hasNumberRow ? rowH : 0);
    final innerW = size.width - _gridPadding.horizontal;
    return pts
        .map((p) => Offset(
              ((p.dx - _gridPadding.left) / innerW).clamp(0.0, 1.0),
              ((p.dy - pageTop) / pageH).clamp(0.0, 1.0),
            ))
        .toList();
  }

  // ---------------------------------------------------------------------------
  // Key preview bubble & long-press alternates
  // ---------------------------------------------------------------------------

  void _showPreview(_Touch t) {
    if (!_prefs.popupOnKeypress) return;
    final k = t.hit.key;
    if (k.action != KeyAction.character) return;
    final box = _gridBox;
    if (box == null) return;
    final overlay = Overlay.maybeOf(context);
    if (overlay == null) return;
    final topLeft = box.localToGlobal(t.hit.rect.topLeft);
    final screenW = MediaQuery.sizeOf(context).width;
    final keyW = t.hit.rect.width;
    final keyH = t.hit.rect.height;
    final popupW = keyW + 4;
    final double left = (topLeft.dx - 2).clamp(2.0, math.max(2.0, screenW - popupW - 2)).toDouble();
    final top = math.max(0.0, topLeft.dy - 44);

    _previewHideTimer?.cancel();
    _previewEntry?.remove();
    _previewPointer = t.pointer;
    final theme = _activeTheme;
    _previewEntry = OverlayEntry(
      builder: (_) => Positioned(
        left: left,
        top: top,
        child: KeyPreviewPopup(label: k.primary, theme: theme, keyWidth: keyW, keyHeight: keyH),
      ),
    );
    overlay.insert(_previewEntry!);
  }

  void _schedulePreviewHide() {
    _previewHideTimer?.cancel();
    _previewHideTimer = Timer(const Duration(milliseconds: 60), _removePreview);
  }

  void _removePreview() {
    _previewHideTimer?.cancel();
    _previewEntry?.remove();
    _previewEntry = null;
    _previewPointer = null;
  }

  void _showAlternates(_Touch t) {
    final alts = t.hit.key.alternateChars;
    if (alts.isEmpty) return;
    final box = _gridBox;
    if (box == null) return;
    final overlay = Overlay.maybeOf(context);
    if (overlay == null) return;
    _removePreview();
    _removeAlternates();

    const cellW = 40.0;
    const cellH = 46.0;
    final cols = math.min(alts.length, 8);
    final rowsN = (alts.length / cols).ceil();
    final popupW = cols * cellW + 12;
    final popupH = rowsN * cellH + 8;
    final keyTopLeft = box.localToGlobal(t.hit.rect.topLeft);
    final screenW = MediaQuery.sizeOf(context).width;
    double left = keyTopLeft.dx + t.hit.rect.width / 2 - popupW / 2;
    left = left.clamp(4.0, math.max(4.0, screenW - popupW - 4)).toDouble();
    final top = math.max(0.0, keyTopLeft.dy - popupH - 4);

    t.alternates = alts;
    t.altColumns = cols;
    t.altRectGlobal = Rect.fromLTWH(left, top, popupW, popupH);
    // Start on the cell closest to the finger (the hint symbol for most keys).
    t.altIndex = 0;
    _altTouch = t;
    final theme = _activeTheme;
    _altEntry = OverlayEntry(
      builder: (_) {
        final at = _altTouch;
        if (at == null || at.alternates == null) return const SizedBox.shrink();
        return Positioned(
          left: at.altRectGlobal.left,
          top: at.altRectGlobal.top,
          child: _AlternatesBubble(
            alternates: at.alternates!,
            selected: at.altIndex,
            columns: at.altColumns,
            theme: theme,
            cellW: cellW,
            cellH: cellH,
          ),
        );
      },
    );
    overlay.insert(_altEntry!);
    _setPressed();
  }

  void _updateAlternatesSelection(_Touch t, Offset global) {
    final alts = t.alternates;
    if (alts == null) return;
    const cellW = 40.0;
    const cellH = 46.0;
    final r = t.altRectGlobal;
    final col = ((global.dx - r.left - 6) / cellW).floor().clamp(0, t.altColumns - 1);
    final rowsN = (alts.length / t.altColumns).ceil();
    int row = rowsN - 1; // finger is below the bubble -> bottom row
    if (global.dy < r.bottom - 4) {
      row = ((global.dy - r.top - 4) / cellH).floor().clamp(0, rowsN - 1);
    }
    final idx = (row * t.altColumns + col).clamp(0, alts.length - 1);
    if (idx != t.altIndex) {
      t.altIndex = idx;
      _altEntry?.markNeedsBuild();
    }
  }

  void _removeAlternates() {
    _altEntry?.remove();
    _altEntry = null;
    _altTouch = null;
  }

  Widget _buildOneHandedWrapper(
    Widget child,
    NoxKeyboardTheme theme,
    double totalHeight,
    double navBarPadding,
  ) {
    final isLeft = _engine.oneHandedMode == 'left';

    final sidebar = Container(
      width: 48,
      height: totalHeight,
      padding: EdgeInsets.only(bottom: navBarPadding),
      color: theme.toolbarColor.withOpacity(theme.isDark ? 0.85 : 0.95),
      child: Column(
        mainAxisAlignment: MainAxisAlignment.spaceEvenly,
        children: [
          InkWell(
            onTap: () => _engine.setOneHandedMode('none'),
            borderRadius: BorderRadius.circular(18),
            child: Container(
              padding: const EdgeInsets.all(7),
              decoration: BoxDecoration(
                color: Colors.white.withOpacity(theme.isDark ? 0.08 : 0.25),
                shape: BoxShape.circle,
                border: Border.all(color: Colors.white.withOpacity(theme.isDark ? 0.1 : 0.18)),
              ),
              child: Icon(CupertinoIcons.arrow_up_left_arrow_down_right, size: 17, color: theme.textColor),
            ),
          ),
          InkWell(
            onTap: () => _engine.setOneHandedMode(isLeft ? 'right' : 'left'),
            borderRadius: BorderRadius.circular(18),
            child: Container(
              padding: const EdgeInsets.all(7),
              decoration: BoxDecoration(
                color: Colors.white.withOpacity(theme.isDark ? 0.08 : 0.25),
                shape: BoxShape.circle,
                border: Border.all(color: Colors.white.withOpacity(theme.isDark ? 0.1 : 0.18)),
              ),
              child: Icon(
                isLeft ? CupertinoIcons.arrow_right_circle : CupertinoIcons.arrow_left_circle,
                size: 19,
                color: theme.accentColor,
              ),
            ),
          ),
        ],
      ),
    );

    return SizedBox(
      height: totalHeight,
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          if (!isLeft) sidebar,
          Expanded(child: child),
          if (isLeft) sidebar,
        ],
      ),
    );
  }

}

class _AlternatesBubble extends StatelessWidget {
  final List<String> alternates;
  final int selected;
  final int columns;
  final NoxKeyboardTheme theme;
  final double cellW;
  final double cellH;

  const _AlternatesBubble({
    required this.alternates,
    required this.selected,
    required this.columns,
    required this.theme,
    required this.cellW,
    required this.cellH,
  });

  @override
  Widget build(BuildContext context) {
    final rowsN = (alternates.length / columns).ceil();
    return IgnorePointer(
      child: Material(
        color: Colors.transparent,
        child: Container(
          padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 4),
          decoration: BoxDecoration(
            color: theme.isDark
                ? (Color.lerp(theme.actionKeyColor, Colors.white, 0.08) ?? theme.actionKeyColor)
                : theme.keyColor,
            borderRadius: BorderRadius.circular(12),
            border: Border.all(color: theme.accentColor.withOpacity(0.35), width: 1),
            boxShadow: [
              BoxShadow(color: Colors.black.withOpacity(0.35), blurRadius: 10, offset: const Offset(0, 3)),
            ],
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: List.generate(rowsN, (r) {
              return Row(
                mainAxisSize: MainAxisSize.min,
                children: List.generate(columns, (c) {
                  final i = r * columns + c;
                  if (i >= alternates.length) return SizedBox(width: cellW, height: cellH);
                  final isSel = i == selected;
                  return Container(
                    width: cellW,
                    height: cellH,
                    alignment: Alignment.center,
                    decoration: BoxDecoration(
                      color: isSel ? theme.accentColor : Colors.transparent,
                      borderRadius: BorderRadius.circular(8),
                    ),
                    child: Text(
                      alternates[i],
                      style: TextStyle(
                        color: isSel ? (theme.isDark ? Colors.black : Colors.white) : theme.textColor,
                        fontSize: 21,
                        fontWeight: FontWeight.w500,
                      ),
                    ),
                  );
                }),
              );
            }),
          ),
        ),
      ),
    );
  }
}

class _GlideTrailPainter extends CustomPainter {
  final List<Offset> points;
  final Color color;

  const _GlideTrailPainter({required this.points, required this.color});

  @override
  void paint(Canvas canvas, Size size) {
    if (points.length < 2) return;
    final path = Path()..moveTo(points.first.dx, points.first.dy);
    for (int i = 1; i < points.length; i++) {
      path.lineTo(points[i].dx, points[i].dy);
    }
    final paint = Paint()
      ..color = color.withOpacity(0.75)
      ..strokeWidth = 4.5
      ..strokeCap = StrokeCap.round
      ..strokeJoin = StrokeJoin.round
      ..style = PaintingStyle.stroke;
    canvas.drawPath(path, paint);
  }

  @override
  bool shouldRepaint(covariant _GlideTrailPainter oldDelegate) => true;
}
