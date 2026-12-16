import 'package:flutter/material.dart';

import '../core/bridge/bridge_models.dart';
import '../core/bridge/nox_platform_channel.dart';
import '../features/theme_studio/theme_studio_models.dart';

enum BridgeConnectionState { loading, connected, unavailable }

class CompanionSettings {
  const CompanionSettings({
    this.activeLocale = 'en_US',
    this.activeThemeId = 'nox_dark',
    this.themeSyncMode = NoxThemeSyncMode.system,
    this.alphaLayout = 'QWERTY',
    this.showNumberRow = false,
    this.autoCapitalization = true,
    this.autoPunctuation = true,
    this.autocorrect = true,
    this.suggestions = true,
    this.personalization = true,
    this.swipeTyping = true,
    this.swipeSensitivity = 1.0,
    this.soundEnabled = false,
    this.hapticEnabled = true,
    this.clipboardHistoryEnabled = false,
    this.clipboardRetentionHours = 24,
    this.voicePreferOffline = true,
    this.onlineMediaEnabled = false,
    this.keyboardHeightScale = 1.0,
  });

  final String activeLocale;
  final String activeThemeId;
  final NoxThemeSyncMode themeSyncMode;
  final String alphaLayout;
  final bool showNumberRow;
  final bool autoCapitalization;
  final bool autoPunctuation;
  final bool autocorrect;
  final bool suggestions;
  final bool personalization;
  final bool swipeTyping;
  final double swipeSensitivity;
  final bool soundEnabled;
  final bool hapticEnabled;
  final bool clipboardHistoryEnabled;
  final int clipboardRetentionHours;
  final bool voicePreferOffline;
  final bool onlineMediaEnabled;
  final double keyboardHeightScale;

  CompanionSettings copyWith({
    String? activeLocale,
    String? activeThemeId,
    NoxThemeSyncMode? themeSyncMode,
    String? alphaLayout,
    bool? showNumberRow,
    bool? autoCapitalization,
    bool? autoPunctuation,
    bool? autocorrect,
    bool? suggestions,
    bool? personalization,
    bool? swipeTyping,
    double? swipeSensitivity,
    bool? soundEnabled,
    bool? hapticEnabled,
    bool? clipboardHistoryEnabled,
    int? clipboardRetentionHours,
    bool? voicePreferOffline,
    bool? onlineMediaEnabled,
    double? keyboardHeightScale,
  }) {
    return CompanionSettings(
      activeLocale: activeLocale ?? this.activeLocale,
      activeThemeId: activeThemeId ?? this.activeThemeId,
      themeSyncMode: themeSyncMode ?? this.themeSyncMode,
      alphaLayout: alphaLayout ?? this.alphaLayout,
      showNumberRow: showNumberRow ?? this.showNumberRow,
      autoCapitalization: autoCapitalization ?? this.autoCapitalization,
      autoPunctuation: autoPunctuation ?? this.autoPunctuation,
      autocorrect: autocorrect ?? this.autocorrect,
      suggestions: suggestions ?? this.suggestions,
      personalization: personalization ?? this.personalization,
      swipeTyping: swipeTyping ?? this.swipeTyping,
      swipeSensitivity: swipeSensitivity ?? this.swipeSensitivity,
      soundEnabled: soundEnabled ?? this.soundEnabled,
      hapticEnabled: hapticEnabled ?? this.hapticEnabled,
      clipboardHistoryEnabled:
          clipboardHistoryEnabled ?? this.clipboardHistoryEnabled,
      clipboardRetentionHours:
          clipboardRetentionHours ?? this.clipboardRetentionHours,
      voicePreferOffline: voicePreferOffline ?? this.voicePreferOffline,
      onlineMediaEnabled: onlineMediaEnabled ?? this.onlineMediaEnabled,
      keyboardHeightScale: keyboardHeightScale ?? this.keyboardHeightScale,
    );
  }
}

/// Real state controller backed by [NoxPlatformBridge].
/// Never fabricates enabled/default IME status when native Android bridge is unavailable.
class CompanionController extends ChangeNotifier {
  CompanionController({required NoxPlatformBridge bridge}) : _bridge = bridge;

  final NoxPlatformBridge _bridge;

  BridgeConnectionState connectionState = BridgeConnectionState.loading;
  ImeRegistrationStatus? imeStatus;
  CompanionSettings settings = const CompanionSettings();
  final List<String> personalWords = <String>[];
  final Map<String, String> textShortcuts = <String, String>{};
  String? lastError;

  final List<NoxThemeModel> themes = <NoxThemeModel>[
    const NoxThemeModel(
      id: 'nox_light',
      name: 'Nox Light',
      isDark: false,
      isBuiltIn: true,
      backgroundColor: Color(0xFFF5F6F8),
      keyPrimaryColor: Color(0xFFFFFFFF),
      keySecondaryColor: Color(0xFFE3E7EE),
      accentColor: Color(0xFF2563EB),
      textPrimaryColor: Color(0xFF0F172A),
      borderColor: Color(0xFFDCE1EB),
    ),
    const NoxThemeModel(
      id: 'nox_dark',
      name: 'Nox Dark',
      isDark: true,
      isBuiltIn: true,
      backgroundColor: Color(0xFF0B0E14),
      keyPrimaryColor: Color(0xFF1E2636),
      keySecondaryColor: Color(0xFF151B26),
      accentColor: Color(0xFF60A5FA),
      textPrimaryColor: Color(0xFFF8FAFC),
      borderColor: Color(0xFF263042),
    ),
    const NoxThemeModel(
      id: 'nox_amoled',
      name: 'Nox AMOLED',
      isDark: true,
      isBuiltIn: true,
      backgroundColor: Color(0xFF000000),
      keyPrimaryColor: Color(0xFF121212),
      keySecondaryColor: Color(0xFF0B0B0B),
      accentColor: Color(0xFF38BDF8),
      textPrimaryColor: Color(0xFFFFFFFF),
      borderColor: Color(0xFF262626),
    ),
  ];

  NoxThemeModel get activeTheme => themes.firstWhere(
        (t) => t.id == settings.activeThemeId,
        orElse: () => themes[1],
      );

  Future<void> refreshFromNative() async {
    connectionState = BridgeConnectionState.loading;
    lastError = null;
    notifyListeners();

    final status = await _bridge.getImeRegistrationStatus();
    final snapshot = await _bridge.getSettingsSnapshot();

    if (status == null && snapshot == null) {
      connectionState = BridgeConnectionState.unavailable;
      imeStatus = null;
      notifyListeners();
      return;
    }

    connectionState = BridgeConnectionState.connected;
    imeStatus = status;
    if (snapshot != null) {
      settings = settings.copyWith(
        activeLocale: snapshot['active_locale'] as String?,
        activeThemeId: snapshot['active_theme_id'] as String?,
        alphaLayout: snapshot['alpha_layout'] as String?,
        showNumberRow: snapshot['show_number_row'] as bool?,
        autoCapitalization: snapshot['auto_capitalization'] as bool?,
        autoPunctuation: snapshot['auto_punctuation_enabled'] as bool?,
        autocorrect: snapshot['autocorrect_enabled'] as bool?,
        suggestions: snapshot['suggestions_enabled'] as bool?,
        personalization: snapshot['personalization_enabled'] as bool?,
        swipeTyping: snapshot['swipe_typing_enabled'] as bool?,
        soundEnabled: snapshot['sound_enabled'] as bool?,
        hapticEnabled: snapshot['haptic_enabled'] as bool?,
        clipboardHistoryEnabled: snapshot['clipboard_history_enabled'] as bool?,
        onlineMediaEnabled: snapshot['online_media_enabled'] as bool?,
      );
    }
    notifyListeners();
  }

  Future<bool> updateSetting(
    String nativeKey,
    Object value,
    CompanionSettings Function(CompanionSettings current) transform,
  ) async {
    settings = transform(settings);
    notifyListeners();
    final persisted = await _bridge.updateSetting(nativeKey, value);
    if (!persisted && connectionState == BridgeConnectionState.connected) {
      lastError = 'Failed to persist "$nativeKey" to native DataStore.';
      notifyListeners();
    }
    return persisted;
  }

  Future<bool> openSystemImeSettings() => _bridge.openSystemImeSettings();
  Future<bool> openInputMethodPicker() => _bridge.openInputMethodPicker();
  Future<bool> clearLearnedData() => _bridge.clearLearnedData();

  void addPersonalWord(String word) {
    final clean = word.trim();
    if (clean.isEmpty || personalWords.contains(clean)) return;
    personalWords.add(clean);
    notifyListeners();
  }

  void removePersonalWord(String word) {
    personalWords.remove(word);
    notifyListeners();
  }

  void addShortcut(String trigger, String expansion) {
    final t = trigger.trim().toLowerCase();
    final e = expansion.trim();
    if (t.isEmpty || e.isEmpty) return;
    textShortcuts[t] = e;
    notifyListeners();
  }

  void removeShortcut(String trigger) {
    textShortcuts.remove(trigger);
    notifyListeners();
  }
}
