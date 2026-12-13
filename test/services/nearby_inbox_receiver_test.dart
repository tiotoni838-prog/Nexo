import 'dart:async';

import 'package:flutter_test/flutter_test.dart';
import 'package:nearby/nearby.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:nexo_red/domain/message.dart';
import 'package:nexo_red/domain/message_envelope.dart';
import 'package:nexo_red/services/nearby_inbox_receiver.dart';
import 'package:nexo_red/storage/message_inbox_store.dart';

class FakePayload {
  const FakePayload(this.bytes, {this.peerId = 'remote-device'});

  final List<int> bytes;
  final String? peerId;
  PayloadType get type => PayloadType.bytes;
}

EncryptedMessage message() => EncryptedMessage(
      id: 'incoming-1',
      conversationId: 'conversation-1',
      senderId: 'remote-device',
      recipientId: 'local-device',
      ciphertext: [4, 5, 6],
      nonce: [7, 8, 9],
      keyId: 'key-1',
      createdAt: DateTime.utc(2026, 12, 12),
    );

void main() {
  setUp(() => SharedPreferences.setMockInitialValues({}));

  test('stores incoming byte envelopes and reports insertion', () async {
    final payloads = StreamController<dynamic>();
    final inbox = MessageInboxStore(localDeviceId: 'local-device');
    final receiver = NearbyInboxReceiver(payloads: payloads.stream, inbox: inbox);
    final eventFuture = receiver.events.first;

    receiver.start();
    payloads.add(FakePayload(MessageEnvelope.fromMessage(message()).encode()));

    final event = await eventFuture;
    expect(event.result, InboxInsertResult.inserted);
    expect(event.error, isNull);
    expect(await inbox.getById('incoming-1'), isNotNull);

    await receiver.dispose();
    await payloads.close();
  });

  test('rejects a sender ID that does not match the Nearby peer', () async {
    final payloads = StreamController<dynamic>();
    final inbox = MessageInboxStore(localDeviceId: 'local-device');
    final receiver = NearbyInboxReceiver(payloads: payloads.stream, inbox: inbox);
    final eventFuture = receiver.events.first;

    receiver.start();
    payloads.add(FakePayload(
      MessageEnvelope.fromMessage(message()).encode(),
      peerId: 'different-peer',
    ));

    final event = await eventFuture;
    expect(event.result, isNull);
    expect(event.error, isA<FormatException>());
    expect(await inbox.getAll(), isEmpty);

    await receiver.dispose();
    await payloads.close();
  });

  test('rejects payloads without a transport peer ID', () async {
    final payloads = StreamController<dynamic>();
    final inbox = MessageInboxStore(localDeviceId: 'local-device');
    final receiver = NearbyInboxReceiver(payloads: payloads.stream, inbox: inbox);
    final eventFuture = receiver.events.first;

    receiver.start();
    payloads.add(FakePayload(
      MessageEnvelope.fromMessage(message()).encode(),
      peerId: null,
    ));

    final event = await eventFuture;
    expect(event.result, isNull);
    expect(event.error, isA<FormatException>());
    expect(await inbox.getAll(), isEmpty);

    await receiver.dispose();
    await payloads.close();
  });

  test('reports malformed payloads without storing them', () async {
    final payloads = StreamController<dynamic>();
    final inbox = MessageInboxStore(localDeviceId: 'local-device');
    final receiver = NearbyInboxReceiver(payloads: payloads.stream, inbox: inbox);
    final eventFuture = receiver.events.first;

    receiver.start();
    payloads.add(const FakePayload([1, 2, 3]));

    final event = await eventFuture;
    expect(event.result, isNull);
    expect(event.error, isA<FormatException>());
    expect(await inbox.getAll(), isEmpty);

    await receiver.dispose();
    await payloads.close();
  });
}
