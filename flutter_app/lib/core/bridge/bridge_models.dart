class NativeAppIdentity {
  const NativeAppIdentity({
    required this.applicationName,
    required this.packageName,
    required this.organization,
    required this.imeServiceClass,
  });

  final String applicationName;
  final String packageName;
  final String organization;
  final String imeServiceClass;

  factory NativeAppIdentity.fromMap(Map<Object?, Object?> map) {
    return NativeAppIdentity(
      applicationName: (map['applicationName'] as String?) ?? '',
      packageName: (map['packageName'] as String?) ?? '',
      organization: (map['organization'] as String?) ?? '',
      imeServiceClass: (map['imeServiceClass'] as String?) ?? '',
    );
  }
}

class ImeRegistrationStatus {
  const ImeRegistrationStatus({
    required this.isEnabledInSystem,
    required this.isSelectedAsDefault,
    required this.imeId,
  });

  final bool isEnabledInSystem;
  final bool isSelectedAsDefault;
  final String imeId;

  factory ImeRegistrationStatus.fromMap(Map<Object?, Object?> map) {
    return ImeRegistrationStatus(
      isEnabledInSystem: (map['isEnabledInSystem'] as bool?) ?? false,
      isSelectedAsDefault: (map['isSelectedAsDefault'] as bool?) ?? false,
      imeId: (map['imeId'] as String?) ?? '',
    );
  }
}
