/// Unique, non-duplicated routes for all 16 Patch 11 Companion Application screens.
abstract final class CompanionRoutes {
  static const String home = '/';
  static const String enableGuide = '/setup/enable';
  static const String defaultGuide = '/setup/default';
  static const String languages = '/languages';
  static const String themeStudio = '/themes';
  static const String aiSettings = '/ai';
  static const String clipboard = '/clipboard';
  static const String voice = '/voice';
  static const String typingPreferences = '/typing';
  static const String dictionary = '/dictionary';
  static const String shortcuts = '/shortcuts';
  static const String privacySecurity = '/privacy';
  static const String statistics = '/statistics';
  static const String accountCloud = '/account';
  static const String subscription = '/subscription';
  static const String about = '/about';

  static const List<String> all = <String>[
    home,
    enableGuide,
    defaultGuide,
    languages,
    themeStudio,
    aiSettings,
    clipboard,
    voice,
    typingPreferences,
    dictionary,
    shortcuts,
    privacySecurity,
    statistics,
    accountCloud,
    subscription,
    about,
  ];
}
