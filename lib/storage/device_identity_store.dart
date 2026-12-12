import 'package:shared_preferences/shared_preferences.dart';
import 'package:uuid/uuid.dart';

import '../domain/device_identity.dart';

/// Persists a random identifier for this app installation.
///
/// This is not authentication. Account linking and cryptographic device
/// verification must be implemented separately before trusting a peer.
class DeviceIdentityStore {
  DeviceIdentityStore({SharedPreferences? preferences, Uuid? uuid})
      : _preferencesOverride = preferences,
        _uuid = uuid ?? const Uuid();

  static const _idKey = 'nexo_red.device_identity.id.v1';
  static const _nameKey = 'nexo_red.device_identity.name.v1';
  static const _createdAtKey = 'nexo_red.device_identity.created_at.v1';

  final SharedPreferences? _preferencesOverride;
  final Uuid _uuid;
  SharedPreferences? _preferences;
  Future<void> _writeTail = Future<void>.value();

  Future<SharedPreferences> get _prefs async {
    final override = _preferencesOverride;
    if (override != null) return override;
    return _preferences ??= await SharedPreferences.getInstance();
  }

  Future<DeviceIdentity> getOrCreate() => _serialize(() async {
        final prefs = await _prefs;
        final existingId = prefs.getString(_idKey);
        final existingDate = prefs.getString(_createdAtKey);
        if (existingId != null && existingDate != null) {
          return DeviceIdentity(
            deviceId: existingId,
            displayName:
                prefs.getString(_nameKey) ?? 'Dispositivo NEXO',
            createdAt: DateTime.parse(existingDate).toUtc(),
          );
        }

        final identity = DeviceIdentity(
          deviceId: _uuid.v4(),
          displayName: 'Dispositivo NEXO',
          createdAt: DateTime.now().toUtc(),
        );
        await _save(identity, prefs);
        return identity;
      });

  Future<DeviceIdentity> updateDisplayName(String name) =>
      _serialize(() async {
        final trimmed = name.trim();
        if (trimmed.isEmpty || trimmed.length > 40) {
          throw ArgumentError('Name must contain 1 to 40 characters.');
        }
        final current = await getOrCreate();
        final updated = current.copyWith(displayName: trimmed);
        await _save(updated, await _prefs);
        return updated;
      });

  Future<void> _save(
    DeviceIdentity identity,
    SharedPreferences prefs,
  ) async {
    final values = await Future.wait<bool>([
      prefs.setString(_idKey, identity.deviceId),
      prefs.setString(_nameKey, identity.displayName),
      prefs.setString(
        _createdAtKey,
        identity.createdAt.toUtc().toIso8601String(),
      ),
    ]);
    if (values.any((saved) => !saved)) {
      throw StateError('Could not persist device identity.');
    }
  }

  Future<T> _serialize<T>(Future<T> Function() operation) {
    final result = _writeTail.then((_) => operation());
    _writeTail = result.then<void>((_) {}).catchError((Object _) {});
    return result;
  }
}
