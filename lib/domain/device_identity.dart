/// A local installation identity, not an account or verified human identity.
///
/// The identifier is random and scoped to this app installation. It must not
/// be treated as proof that a person owns or controls the device.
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
