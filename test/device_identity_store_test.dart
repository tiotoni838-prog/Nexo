import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:nexo_red/storage/device_identity_store.dart';

void main() {
  setUp(() => SharedPreferences.setMockInitialValues({}));

  test('creates and persists a random installation identity', () async {
    final store = DeviceIdentityStore();
    final first = await store.getOrCreate();
    final second = await DeviceIdentityStore().getOrCreate();

    expect(first.deviceId, isNotEmpty);
    expect(first.deviceId, second.deviceId);
    expect(first.createdAt.isUtc, isTrue);
    expect(second.displayName, 'Dispositivo NEXO');
  });

  test('allows changing the local display name', () async {
    final store = DeviceIdentityStore();
    final before = await store.getOrCreate();
    final after = await store.updateDisplayName('Mi teléfono');

    expect(after.deviceId, before.deviceId);
    expect(after.displayName, 'Mi teléfono');
    expect((await store.getOrCreate()).displayName, 'Mi teléfono');
  });

  test('rejects blank and overly long display names', () async {
    final store = DeviceIdentityStore();
    await expectLater(store.updateDisplayName('  '), throwsArgumentError);
    await expectLater(
      store.updateDisplayName('x' * 41),
      throwsArgumentError,
    );
  });

  test('concurrent first access returns the same identity', () async {
    final store = DeviceIdentityStore();
    final identities = await Future.wait([
      store.getOrCreate(),
      store.getOrCreate(),
      store.getOrCreate(),
    ]);

    expect(identities.map((value) => value.deviceId).toSet(), hasLength(1));
  });
}
