import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:nexo_red/domain/call_signal.dart';

void main() {
  final timestamp = DateTime.utc(2026, 12, 13, 12);

  test('round trips an offline call offer', () {
    final signal = CallSignal(
      callId: 'call-1',
      fromDeviceId: 'device-a',
      toDeviceId: 'device-b',
      type: CallSignalType.offer,
      createdAt: timestamp,
      sdp: 'v=0\\r\\no=- 1 1 IN IP4 127.0.0.1',
    );
    final decoded = CallSignal.decode(signal.encode());
    expect(decoded.type, CallSignalType.offer);
    expect(decoded.callId, 'call-1');
    expect(decoded.sdp, signal.sdp);
    expect(decoded.createdAt, timestamp);
  });

  test('round trips an ICE candidate', () {
    final signal = CallSignal(
      callId: 'call-2',
      fromDeviceId: 'device-a',
      toDeviceId: 'device-b',
      type: CallSignalType.iceCandidate,
      createdAt: timestamp,
      candidate: 'candidate:1 1 UDP 2122260223 192.168.1.20 5000 typ host',
      sdpMid: 'audio',
      sdpMLineIndex: 0,
    );
    final decoded = CallSignal.decode(signal.encode());
    expect(decoded.type, CallSignalType.iceCandidate);
    expect(decoded.candidate, signal.candidate);
    expect(decoded.sdpMLineIndex, 0);
  });

  test('rejects control messages carrying SDP', () {
    expect(
      () => CallSignal(
        callId: 'call-3',
        fromDeviceId: 'a',
        toDeviceId: 'b',
        type: CallSignalType.hangup,
        createdAt: timestamp,
        sdp: 'unexpected',
      ).encode(),
      throwsArgumentError,
    );
  });

  test('rejects oversized SDP and empty ICE candidates', () {
    expect(
      () => CallSignal(
        callId: 'call-4',
        fromDeviceId: 'a',
        toDeviceId: 'b',
        type: CallSignalType.offer,
        createdAt: timestamp,
        sdp: List<String>.filled(CallSignal.maxSdpCharacters + 1, 'x').join(),
      ).encode(),
      throwsArgumentError,
    );
    expect(
      () => CallSignal(
        callId: 'call-5',
        fromDeviceId: 'a',
        toDeviceId: 'b',
        type: CallSignalType.iceCandidate,
        createdAt: timestamp,
        candidate: ' ',
      ).encode(),
      throwsArgumentError,
    );
  });

  test('rejects unsupported versions and unknown signal types', () {
    final valid = CallSignal(
      callId: 'call-6',
      fromDeviceId: 'a',
      toDeviceId: 'b',
      type: CallSignalType.reject,
      createdAt: timestamp,
    ).toJson();
    expect(
      () => CallSignal.decode(utf8.encode(jsonEncode({...valid, 'v': 99}))),
      throwsFormatException,
    );
    expect(
      () => CallSignal.decode(
        utf8.encode(jsonEncode({...valid, 'type': 'execute'})),
      ),
      throwsFormatException,
    );
  });

  test('rejects self-calls', () {
    expect(
      () => CallSignal(
        callId: 'call-7',
        fromDeviceId: 'same',
        toDeviceId: 'same',
        type: CallSignalType.reject,
        createdAt: timestamp,
      ).encode(),
      throwsArgumentError,
    );
  });
}
