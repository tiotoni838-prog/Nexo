import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:nexo_red/domain/contact.dart';
import 'package:nexo_red/storage/contact_store.dart';

void main() {
  setUp(() => SharedPreferences.setMockInitialValues({}));

  NexoContact contact(String id, {String name = 'Amigo'}) => NexoContact(
        peerId: id,
        displayName: name,
        addedAt: DateTime.utc(2026, 1, 1),
      );

  test('adds and reloads a contact', () async {
    final store = ContactStore();
    await store.add(contact('nexo:peer:one'));
    final loaded = await ContactStore().getAll();
    expect(loaded, hasLength(1));
    expect(loaded.single.peerId, 'nexo:peer:one');
    expect(loaded.single.isVerified, isFalse);
  });

  test('rejects duplicate peer addresses', () async {
    final store = ContactStore();
    await store.add(contact('peer-1'));
    await expectLater(store.add(contact('peer-1')), throwsStateError);
  });

  test('updates and removes a contact', () async {
    final store = ContactStore();
    await store.add(contact('peer-1'));
    await store.update(contact('peer-1', name: 'Nuevo nombre'));
    expect((await store.getAll()).single.displayName, 'Nuevo nombre');
    await store.remove('peer-1');
    expect(await store.getAll(), isEmpty);
  });

  test('rejects invalid contact fields', () async {
    final store = ContactStore();
    await expectLater(store.add(contact(' ', name: 'X')), throwsArgumentError);
    await expectLater(store.add(contact('peer-2', name: ' ')), throwsArgumentError);
  });
}
