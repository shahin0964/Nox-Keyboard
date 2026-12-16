import 'package:flutter/material.dart';

import '../core/constants/app_identity.dart';
import '../core/di/service_locator.dart';
import '../design_system/nox_theme.dart';
import '../features/account/privacy_stats_account_screens.dart';
import '../features/home/home_dashboard_screen.dart';
import '../features/languages/language_manager_screen.dart';
import '../features/setup/setup_guides_screens.dart';
import '../features/theme_studio/theme_studio_screen.dart';
import '../features/tools/tools_settings_screens.dart';
import '../features/typing/typing_and_dictionary_screens.dart';
import 'companion_controller.dart';
import 'companion_routes.dart';

class NoxCompanionApp extends StatefulWidget {
  const NoxCompanionApp({
    super.key,
    this.controller,
  });

  final CompanionController? controller;

  @override
  State<NoxCompanionApp> createState() => _NoxCompanionAppState();
}

class _NoxCompanionAppState extends State<NoxCompanionApp> {
  late final CompanionController _controller;
  late final bool _ownsController;

  @override
  void initState() {
    super.initState();
    if (widget.controller != null) {
      _controller = widget.controller!;
      _ownsController = false;
    } else {
      _controller = CompanionController(
        bridge: ServiceLocator.instance.platformBridge,
      );
      _ownsController = true;
    }
    _controller.refreshFromNative();
  }

  @override
  void dispose() {
    if (_ownsController) {
      _controller.dispose();
    }
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: AppIdentity.applicationName,
      debugShowCheckedModeBanner: false,
      theme: NoxTheme.light(),
      darkTheme: NoxTheme.dark(),
      themeMode: ThemeMode.system,
      initialRoute: CompanionRoutes.home,
      routes: <String, WidgetBuilder>{
        CompanionRoutes.home: (_) =>
            HomeDashboardScreen(controller: _controller),
        CompanionRoutes.enableGuide: (_) =>
            EnableKeyboardGuideScreen(controller: _controller),
        CompanionRoutes.defaultGuide: (_) =>
            SetDefaultKeyboardGuideScreen(controller: _controller),
        CompanionRoutes.languages: (_) =>
            LanguageManagerScreen(controller: _controller),
        CompanionRoutes.themeStudio: (_) =>
            ThemeStudioScreen(controller: _controller),
        CompanionRoutes.aiSettings: (_) =>
            AiAssistantSettingsScreen(controller: _controller),
        CompanionRoutes.clipboard: (_) =>
            ClipboardSettingsScreen(controller: _controller),
        CompanionRoutes.voice: (_) =>
            VoiceTypingSettingsScreen(controller: _controller),
        CompanionRoutes.typingPreferences: (_) =>
            TypingPreferencesScreen(controller: _controller),
        CompanionRoutes.dictionary: (_) =>
            DictionaryManagerScreen(controller: _controller),
        CompanionRoutes.shortcuts: (_) =>
            TextShortcutsScreen(controller: _controller),
        CompanionRoutes.privacySecurity: (_) =>
            PrivacySecurityScreen(controller: _controller),
        CompanionRoutes.statistics: (_) =>
            TypingStatisticsScreen(controller: _controller),
        CompanionRoutes.accountCloud: (_) =>
            AccountCloudScreen(controller: _controller),
        CompanionRoutes.subscription: (_) =>
            SubscriptionSettingsScreen(controller: _controller),
        CompanionRoutes.about: (_) =>
            AboutNoxKeyboardScreen(controller: _controller),
      },
    );
  }
}
