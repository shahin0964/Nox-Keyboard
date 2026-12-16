import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nox_keyboard_companion/app/companion_controller.dart';
import 'package:nox_keyboard_companion/app/companion_routes.dart';
import 'package:nox_keyboard_companion/app/nox_app.dart';
import 'package:nox_keyboard_companion/core/bridge/nox_platform_channel.dart';
import 'package:nox_keyboard_companion/core/di/service_locator.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  const channel = MethodChannel(NoxChannelNames.methodChannel);

  setUp(() {
    ServiceLocator.initialize();
  });

  tearDown(() {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, null);
    ServiceLocator.reset();
  });

  test('all 16 companion routes are unique and non-duplicated', () {
    expect(CompanionRoutes.all.length, 16);
    expect(CompanionRoutes.all.toSet().length, 16);
  });

  testWidgets('home dashboard reflects live native bridge state and persists setting updates',
      (tester) async {
    final persisted = <String, Object?>{};

    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (call) async {
      switch (call.method) {
        case NoxBridgeMethods.getImeRegistrationStatus:
          return <String, Object>{
            'isEnabledInSystem': true,
            'isSelectedAsDefault': false,
            'imeId': 'com.nox.keyboard/com.nox.keyboard.ime.KeyboardService',
          };
        case NoxBridgeMethods.getSettingsSnapshot:
          return <String, Object>{
            'active_locale': 'bn_BD_phonetic',
            'active_theme_id': 'nox_dark',
            'autocorrect_enabled': true,
          };
        case NoxBridgeMethods.updateSetting:
          final args = call.arguments as Map<Object?, Object?>;
          persisted[args['key'].toString()] = args['value'];
          return true;
      }
      return null;
    });

    final controller = CompanionController(
      bridge: NoxPlatformBridge(methodChannel: channel),
    );

    await tester.pumpWidget(NoxCompanionApp(controller: controller));
    await tester.pumpAndSettle();

    expect(find.text('Nox Keyboard'), findsOneWidget);
    expect(find.text('Enabled'), findsOneWidget);
    expect(find.text('Not selected'), findsOneWidget);
    expect(find.text('bn_BD_phonetic'), findsOneWidget);

    await controller.updateSetting(
      'show_number_row',
      true,
      (s) => s.copyWith(showNumberRow: true),
    );
    expect(persisted['show_number_row'], isTrue);
  });
}
