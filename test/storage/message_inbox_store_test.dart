import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:nexo_red/domain/message.dart';
import 'package:nexo_red/domain/message_envelope.dart';
import 'package:nexo_red/storage/message_inbox_store.dart';

EncryptedMessage incomingMessage({
  String id = 'message-1',
  String recipientId = 'local-device',
}) =>
    EncryptedMessage(
      id: id,
      conversationId: 'conversation-1',
      senderId: 'remote-device',
      recipientId: recipientId,
      ciphertext: [10, 20, 30, 40],
      nonce: [1, 2, 3, 4],
      keyId: 'key-1',
      createdAt: DateTime.utc(2026, 12, 12),
    );

void main() {
  setUp(() => SharedPreferences.setMockInitialValues({}));

  test('persists ciphertext envelope for the local recipient', () async {
    final store = MessageInboxStore(
      localDeviceId: 'local-device',
      clock: () => DateTime.utc(2026, 12, 12, 12),
    );
    final encoded = MessageEnvelope.fromMessage(incomingMessage()).encode();

    final result = await store.insert(
      encodedEnvelope: encoded,
      transportPeerId: 'nearby-peer',
    );

    expect(result, InboxInsertResult.inserted);
    final saved = await store.getById('message-1');
    expect(saved, isNotNull);
    expect(saved!.envelope.message.ciphertext, [10, 20, 30, 40]);
    expect(saved.transportPeerId, 'nearby-peer');
    expect(saved.receivedAt, DateTime.utc(2026, 12, 12, 12));
  });

  test('rejects envelopes addressed to another device', () async {
    final store = MessageInboxStore(localDeviceId: 'local-device');
    final encoded = MessageEnvelope.fromMessage(
      incomingMessage(recipientId: 'someone-else'),
    ).encode();

    final result = await store.insert(
      encodedEnvelope: encoded,
      transportPeerId: 'nearby-peer',
    );

    expect(result, InboxInsertResult.wrongRecipient);
    expect(await store.getAll(), isEmpty);
  });

  test('deduplicates repeated message IDs', () async {
    final store = MessageInboxStore(localDeviceId: 'local-device');
    final encoded = MessageEnvelope.fromMessage(incomingMessage()).encode();

    final first = await store.insert(
      encodedEnvelope: encoded,
      transportPeerId: 'nearby-peer',
    );
    final second = await store.insert(
      encodedEnvelope: encoded,
      transportPeerId: 'nearby-peer',
    );

    expect(first, InboxInsertResult.inserted);
    expect(second, InboxInsertResult.duplicate);
    expect(await store.getAll(), hasLength(1));
  });

  test('serializes concurrent inserts with the same message ID', () async {
    final store = MessageInboxStore(localDeviceId: 'local-device');
    final encoded = MessageEnvelope.fromMessage(incomingMessage()).encode();

    final results = await Future.wait([
      store.insert(encodedEnvelope: encoded, transportPeerId: 'peer-a'),
      store.insert(encodedEnvelope: encoded, transportPeerId: 'peer-b'),
    ]);

    expect(results.where((result) => result == InboxInsertResult.inserted), hasLength(1));
    expect(results.where((result) => result == InboxInsertResult.duplicate), hasLength(1));
    expect(await store.getAll(), hasLength(1));
  });

  test('rejects malformed envelopes without changing the inbox', () async {
    final store = MessageInboxStore(localDeviceId: 'local-device');

    expect(
      () => store.insert(
        encodedEnvelope: [0, 1, 2],
        transportPeerId: 'nearby-peer',
      ),
      throwsFormatException,
    );
    expect(await store.getAll(), isEmpty);
  });
}
