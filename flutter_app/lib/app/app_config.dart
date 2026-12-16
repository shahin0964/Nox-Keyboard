enum AppEnvironment {
  dev('dev'),
  prod('prod');

  const AppEnvironment(this.id);
  final String id;

  static AppEnvironment fromId(String id) {
    return AppEnvironment.values.firstWhere(
      (env) => env.id.toLowerCase() == id.toLowerCase(),
      orElse: () => AppEnvironment.prod,
    );
  }
}

/// Centralized companion application configuration resolved from `--dart-define`.
class AppConfig {
  AppConfig({
    required this.environment,
    required this.apiBaseUrl,
    required this.enableVerboseLogging,
  }) {
    if (!apiBaseUrl.startsWith('https://')) {
      throw ArgumentError.value(
        apiBaseUrl,
        'apiBaseUrl',
        'Nox API base URL must use HTTPS.',
      );
    }
  }

  final AppEnvironment environment;
  final String apiBaseUrl;
  final bool enableVerboseLogging;

  factory AppConfig.fromEnvironment() {
    const rawEnv = String.fromEnvironment('NOX_ENV', defaultValue: 'prod');
    final env = AppEnvironment.fromId(rawEnv);

    final defaultBaseUrl = env == AppEnvironment.dev
        ? 'https://dev-api.noxstudios.io/v1/'
        : 'https://api.noxstudios.io/v1/';

    const definedBaseUrl = String.fromEnvironment('NOX_API_BASE_URL');
    final baseUrl = definedBaseUrl.isEmpty ? defaultBaseUrl : definedBaseUrl;

    return AppConfig(
      environment: env,
      apiBaseUrl: baseUrl,
      enableVerboseLogging: env == AppEnvironment.dev,
    );
  }
}
