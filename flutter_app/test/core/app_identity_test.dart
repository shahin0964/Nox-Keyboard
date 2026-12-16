import 'package:flutter_test/flutter_test.dart';
import 'package:nox_keyboard_companion/app/app_config.dart';
import 'package:nox_keyboard_companion/core/constants/app_identity.dart';

void main() {
  group('AppIdentity & AppConfig', () {
    test('preserves official project identity', () {
      expect(AppIdentity.applicationName, 'Nox Keyboard');
      expect(AppIdentity.packageName, 'com.nox.keyboard');
      expect(AppIdentity.organization, 'Nox Studios');
    });

    test('enforces HTTPS for API base URL', () {
      expect(
        () => AppConfig(
          environment: AppEnvironment.prod,
          apiBaseUrl: 'http://insecure.example.com',
          enableVerboseLogging: false,
        ),
        throwsArgumentError,
      );
    });
  });
}
