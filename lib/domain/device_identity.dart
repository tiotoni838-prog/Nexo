/// A local installation identity, not an account or verified human identity.
class DeviceIdentity {
  const DeviceIdentity({
    required this.deviceId,
    required this.displayName,
    required this.createdAt,
  });

  final String deviceId;
  final String displayName;
  final DateTime createdAt;

  DeviceIdentity copyWith({String? displayName}) => DeviceIdentity(
        deviceId: deviceId,
        displayName: displayName ?? this.displayName,
        createdAt: createdAt,
      );
}
