import 'package:flutter/services.dart';

import 'bridge_models.dart';

/// Platform channel constants synchronized 1:1 with `NoxBridgeContract.kt`.
abstract final class NoxChannelNames {
  static const String methodChannel = 'com.nox.keyboard/bridge';
  static const String eventChannel = 'com.nox.keyboard/events';
}

abstract final class NoxBridgeMethods {
  static const String getAppIdentity = 'getAppIdentity';
  static const String getEnvironmentConfig = 'getEnvironmentConfig';
  static const String getImeRegistrationStatus = 'getImeRegistrationStatus';
  static const String openSystemImeSettings = 'openSystemImeSettings';
  static const String openInputMethodPicker = 'openInputMethodPicker';

  // Patch 11 live settings & management methods
  static const String getSettingsSnapshot = 'getSettingsSnapshot';
  static const String updateSetting = 'updateSetting';
  static const String clearLearnedData = 'clearLearnedData';
  static const String getLanguageState = 'getLanguageState';
  static const String setActiveLanguage = 'setActiveLanguage';
  static const String getThemeState = 'getThemeState';
  static const String applyTheme = 'applyTheme';
}

/// Typed Platform Channel bridge for Flutter <-> Native Android communication.
class NoxPlatformBridge {
  NoxPlatformBridge({
    MethodChannel? methodChannel,
    EventChannel? eventChannel,
  })  : _methodChannel =
            methodChannel ?? const MethodChannel(NoxChannelNames.methodChannel),
        _eventChannel =
            eventChannel ?? const EventChannel(NoxChannelNames.eventChannel);

  final MethodChannel _methodChannel;
  final EventChannel _eventChannel;

  Stream<dynamic> get nativeEvents => _eventChannel.receiveBroadcastStream();

  Future<NativeAppIdentity?> getAppIdentity() async {
    try {
      final result = await _methodChannel
          .invokeMethod<Map<Object?, Object?>>(NoxBridgeMethods.getAppIdentity);
      if (result == null) return null;
      return NativeAppIdentity.fromMap(result);
    } on MissingPluginException {
      return null;
    }
  }

  Future<ImeRegistrationStatus?> getImeRegistrationStatus() async {
    try {
      final result = await _methodChannel.invokeMethod<Map<Object?, Object?>>(
        NoxBridgeMethods.getImeRegistrationStatus,
      );
      if (result == null) return null;
      return ImeRegistrationStatus.fromMap(result);
    } on MissingPluginException {
      return null;
    }
  }

  Future<bool> openSystemImeSettings() async {
    try {
      final result = await _methodChannel
          .invokeMethod<bool>(NoxBridgeMethods.openSystemImeSettings);
      return result ?? false;
    } on MissingPluginException {
      return false;
    }
  }

  Future<bool> openInputMethodPicker() async {
    try {
      final result = await _methodChannel
          .invokeMethod<bool>(NoxBridgeMethods.openInputMethodPicker);
      return result ?? false;
    } on MissingPluginException {
      return false;
    }
  }

  Future<Map<String, Object?>?> getSettingsSnapshot() async {
    try {
      final result = await _methodChannel.invokeMethod<Map<Object?, Object?>>(
        NoxBridgeMethods.getSettingsSnapshot,
      );
      if (result == null) return null;
      return result.map((key, value) => MapEntry(key.toString(), value));
    } on MissingPluginException {
      return null;
    }
  }

  Future<bool> updateSetting(String key, Object value) async {
    try {
      final result = await _methodChannel.invokeMethod<bool>(
        NoxBridgeMethods.updateSetting,
        <String, Object>{'key': key, 'value': value},
      );
      return result ?? false;
    } on MissingPluginException {
      return false;
    }
  }

  Future<bool> clearLearnedData() async {
    try {
      final result = await _methodChannel
          .invokeMethod<bool>(NoxBridgeMethods.clearLearnedData);
      return result ?? false;
    } on MissingPluginException {
      return false;
    }
  }
}
