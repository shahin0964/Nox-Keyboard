import '../../app/app_config.dart';
import '../bridge/nox_platform_channel.dart';

/// Explicit dependency container for the Flutter companion application.
class ServiceLocator {
  ServiceLocator._({
    required this.config,
    required this.platformBridge,
  });

  final AppConfig config;
  final NoxPlatformBridge platformBridge;

  static ServiceLocator? _instance;

  static ServiceLocator get instance {
    final current = _instance;
    if (current == null) {
      throw StateError('ServiceLocator.initialize() must be called before use.');
    }
    return current;
  }

  static void initialize({
    AppConfig? config,
    NoxPlatformBridge? platformBridge,
  }) {
    _instance = ServiceLocator._(
      config: config ?? AppConfig.fromEnvironment(),
      platformBridge: platformBridge ?? NoxPlatformBridge(),
    );
  }

  static void reset() {
    _instance = null;
  }
}
