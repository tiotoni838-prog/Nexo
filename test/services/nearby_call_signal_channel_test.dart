import 'dart:async';
import 'dart:convert';
import 'dart:typed_data';

import 'package:flutter_test/flutter_test.dart';
import 'package:nearby/nearby.dart';
import 'package:nexo_red/domain/call_signal.dart';
import 'package:nexo_red/services/nearby_call_signal_channel.dart';

class FakePayload {
  const FakePayload(this.bytes, this.peerId);

  final Uint8List bytes;
  final String? peerId;
  PayloadType get type => PayloadType.bytes;
}

CallSignal incomingOffer() => CallSignal(
      callId: 'call-1',
      fromDeviceId: 'remote-device',
      toDeviceId: 'local-device',
      type: CallSignalType.offer,
      createdAt: DateTime.utc(2026, 12, 13),
      sdp: 'v=0\\r\\n',
    );

void main() {
  test('accepts call signaling only when sender matches Nearby peer', () async {
    final payloads = StreamController<dynamic>();
    final nearby = NearbyService(
      localPeerId: 'local-device',
      localDisplayName: 'NEXO test',
    );
    final channel = NearbyCallSignalChannel(
      service: nearby,
      payloads: payloads.stream,
      localDeviceId: 'local-device',
    );
    final eventFuture = channel.events.first;

    channel.start();
    final packet = incomingOffer().toJson()..['kind'] = 'call_signal';
    payloads.add(FakePayload(
      Uint8List.fromList(utf8.encode(jsonEncode(packet))),
      'remote-device',
    ));

    final event = await eventFuture;
    expect(event.error, isNull);
    expect(event.signal?.fromDeviceId, 'remote-device');
    expect(event.signal?.type, CallSignalType.offer);

    await channel.dispose();
    await nearby.dispose();
    await payloads.close();
  });

  test('rejects a forged call sender that differs from Nearby peer', () async {
    final payloads = StreamController<dynamic>();
    final nearby = NearbyService(
      localPeerId: 'local-device',
      localDisplayName: 'NEXO test',
    );
    final channel = NearbyCallSignalChannel(
      service: nearby,
      payloads: payloads.stream,
      localDeviceId: 'local-device',
    );
    final eventFuture = channel.events.first;

    channel.start();
    final packet = incomingOffer().toJson()..['kind'] = 'call_signal';
    payloads.add(FakePayload(
      Uint8List.fromList(utf8.encode(jsonEncode(packet))),
      'attacker-device',
    ));

    final event = await eventFuture;
    expect(event.signal, isNull);
    expect(event.error, isA<FormatException>());

    await channel.dispose();
    await nearby.dispose();
    await payloads.close();
  });
}
