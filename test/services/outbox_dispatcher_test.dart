import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:nexo_red/domain/message.dart';
import 'package:nexo_red/domain/transport.dart';
import 'package:nexo_red/services/outbox_dispatcher.dart';
import 'package:nexo_red/storage/message_queue_store.dart';

class FakeTransport implements TransportAdapter {
  FakeTransport(this.id, this.result);

  @override
  final String id;

  final Future<TransportSendResult> Function(EncryptedMessage) result;

  @override
  Future<void> close() async {}

  @override
  Future<TransportCapabilities> inspectCapabilities() async =>
      TransportCapabilities(
        transportId: id,
        supportsDiscovery: true,
        supportsBackgroundOperation: false,
        maxPayloadBytes: 1024 * 1024,
      );

  @override
  Future<TransportSendResult> send(EncryptedMessage message) =>
      result(message);
}

EncryptedMessage message(String id) => EncryptedMessage(
      id: id,
      conversationId: 'conversation',
      senderId: 'sender',
      recipientId: 'recipient',
      ciphertext: [1, 2, 3],
      nonce: [4, 5, 6],
      keyId: 'key',
      createdAt: DateTime.utc(2026, 12, 12),
    );

void main() {
  setUp(() => SharedPreferences.setMockInitialValues({}));

  test('tries transports in order and records only local acceptance', () async {
    final store = MessageQueueStore();
    await store.enqueue(message('m1'));
    final dispatcher = OutboxDispatcher(
      store: store,
      transports: [
        FakeTransport('offline', (_) async => const TransportSendResult(
              accepted: false,
              failureCode: 'no_route',
            )),
        FakeTransport('lan', (_) async => const TransportSendResult(
              accepted: true,
              transportReceiptId: 'local-accept-1',
            )),
      ],
    );

    final report = await dispatcher.dispatchPending();
    expect(report.attempted, 2);
    expect(report.accepted, 1);
    expect(report.deferred, 0);
    expect(
      (await store.getById('m1'))!.state,
      MessageDeliveryState.acceptedByTransport,
    );
  });

  test('keeps messages queued when no transport can accept them', () async {
    final store = MessageQueueStore();
    await store.enqueue(message('m2'));
    final dispatcher = OutboxDispatcher(
      store: store,
      transports: [
        FakeTransport('unavailable', (_) async {
          throw StateError('radio unavailable');
        }),
      ],
    );

    final report = await dispatcher.dispatchPending();
    expect(report.accepted, 0);
    expect(report.deferred, 1);
    expect(
      (await store.getById('m2'))!.state,
      MessageDeliveryState.queuedLocally,
    );
  });

  test('does not mark messages delivered without a peer receipt', () async {
    final store = MessageQueueStore();
    await store.enqueue(message('m3'));
    final dispatcher = OutboxDispatcher(
      store: store,
      transports: [
        FakeTransport('local', (_) async =>
            const TransportSendResult(accepted: true)),
      ],
    );

    await dispatcher.dispatchPending();
    expect(
      (await store.getById('m3'))!.state,
      isNot(MessageDeliveryState.delivered),
    );
  });
}
