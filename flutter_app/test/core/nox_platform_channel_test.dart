import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nox_keyboard_companion/core/bridge/nox_platform_channel.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  const channel = MethodChannel(NoxChannelNames.methodChannel);

  tearDown(() {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, null);
  });

  test('reads native app identity over platform channel', () async {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (call) async {
      if (call.method == NoxBridgeMethods.getAppIdentity) {
        return <String, Object>{
          'applicationName': 'Nox Keyboard',
          'packageName': 'com.nox.keyboard',
          'organization': 'Nox Studios',
          'imeServiceClass': 'com.nox.keyboard.ime.KeyboardService',
        };
      }
      return null;
    });

    final bridge = NoxPlatformBridge(methodChannel: channel);
    final identity = await bridge.getAppIdentity();

    expect(identity, isNotNull);
    expect(identity!.packageName, 'com.nox.keyboard');
    expect(identity.organization, 'Nox Studios');
  });
}
