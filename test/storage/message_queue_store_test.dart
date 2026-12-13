import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:nexo_red/domain/message.dart';
import 'package:nexo_red/storage/message_queue_store.dart';

void main() {
  setUp(() {
    SharedPreferences.setMockInitialValues({});
  });

  EncryptedMessage message(String id) => EncryptedMessage(
        id: id,
        conversationId: 'conversation-1',
        senderId: 'device-a',
        recipientId: 'device-b',
        ciphertext: [1, 2, 3, 255],
        nonce: [4, 5, 6],
        keyId: 'key-1',
        createdAt: DateTime.utc(2026, 12, 12),
      );

  test('persists encrypted messages and restores them', () async {
    final store = MessageQueueStore();
    await store.enqueue(message('m-1'));

    final restored = await MessageQueueStore().getAll();
    expect(restored, hasLength(1));
    expect(restored.single.message.ciphertext, [1, 2, 3, 255]);
    expect(restored.single.state, MessageDeliveryState.queuedLocally);
  });

  test('enqueue is idempotent by message id', () async {
    final store = MessageQueueStore();
    await store.enqueue(message('m-1'));
    await store.enqueue(message('m-1'));
    expect(await store.getAll(), hasLength(1));
  });

  test('allows only sequential delivery transitions', () async {
    final store = MessageQueueStore();
    await store.enqueue(message('m-1'));
    await store.setState('m-1', MessageDeliveryState.acceptedByTransport);
    await expectLater(
      store.setState('m-1', MessageDeliveryState.delivered),
      throwsStateError,
    );
    await store.setState('m-1', MessageDeliveryState.acknowledgedByPeer);
    await store.setState('m-1', MessageDeliveryState.delivered);
    expect((await store.getAll()).single.state, MessageDeliveryState.delivered);
  });

  test('failed messages can be retried from local queue', () async {
    final store = MessageQueueStore();
    await store.enqueue(message('m-1'));
    await store.setState('m-1', MessageDeliveryState.failed);
    await store.setState('m-1', MessageDeliveryState.queuedLocally);
    expect((await store.getAll()).single.state, MessageDeliveryState.queuedLocally);
  });


  test('exposes only locally queued messages to transport workers', () async {
    final store = MessageQueueStore();
    await store.enqueue(message('m-1'));
    await store.enqueue(message('m-2'));
    await store.setState('m-2', MessageDeliveryState.acceptedByTransport);

    final ready = await store.getReadyToSend();
    expect(ready.map((entry) => entry.message.id), ['m-1']);
  });

  test('looks up a message by its stable id', () async {
    final store = MessageQueueStore();
    await store.enqueue(message('m-1'));
    expect((await store.getById('m-1'))?.message.id, 'm-1');
    expect(await store.getById('missing'), isNull);
  });

  test('removes a message from the outbox', () async {
    final store = MessageQueueStore();
    await store.enqueue(message('m-1'));
    await store.remove('m-1');
    expect(await store.getAll(), isEmpty);
  });

  test('rejects malformed persisted entries instead of silently dropping them', () async {
    SharedPreferences.setMockInitialValues({
      'nexo_red.encrypted_outbox.v1': '[1,{"broken":true}]',
    });
    await expectLater(
      MessageQueueStore().getAll(),
      throwsFormatException,
    );
  });

  test('enforces a maximum persisted queue size', () async {
    final store = MessageQueueStore();
    for (var i = 0; i < 20; i++) {
      await expectLater(
        store.enqueue(EncryptedMessage(
          id: 'large-$i',
          conversationId: 'conversation-1',
          senderId: 'device-a',
          recipientId: 'device-b',
          ciphertext: List<int>.filled(256 * 1024, 7),
          nonce: [1, 2, 3],
          keyId: 'key-1',
          createdAt: DateTime.utc(2026, 12, 12),
        )),
        i < 15 ? completes : throwsStateError,
      );
      if (i == 15) break;
    }
    expect(await store.getAll(), hasLength(15));
  });
}
