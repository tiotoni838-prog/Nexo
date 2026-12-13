import 'dart:async';
import 'dart:convert';
import 'dart:typed_data';

import 'package:nearby/nearby.dart';

import '../domain/call_signal.dart';

class CallSignalReceiveEvent {
  const CallSignalReceiveEvent({this.signal, this.error});
  final CallSignal? signal;
  final Object? error;
}

/// Routes call-control packets over an already PIN-verified Nearby session.
/// This is signaling only: it does not capture or transmit media.
class NearbyCallSignalChannel {
  NearbyCallSignalChannel({
    required this.service,
    required this.payloads,
    required this.localDeviceId,
  });

  final NearbyService service;
  final Stream<dynamic> payloads;
  final String localDeviceId;
  final StreamController<CallSignalReceiveEvent> _events =
      StreamController<CallSignalReceiveEvent>.broadcast();
  StreamSubscription<dynamic>? _subscription;

  Stream<CallSignalReceiveEvent> get events => _events.stream;

  void start() {
    if (_subscription != null) return;
    _subscription = payloads.listen((payload) {
      if (payload.type != PayloadType.bytes || payload.bytes == null) return;
      try {
        final raw = jsonDecode(utf8.decode(payload.bytes!));
        if (raw is! Map || raw['kind'] != 'call_signal') return;
        final signal = CallSignal.decode(payload.bytes!);
        final transportPeerId = payload.peerId as String?;
        if (transportPeerId == null || transportPeerId.trim().isEmpty ||
            signal.fromDeviceId != transportPeerId) {
          throw const FormatException('Call signal sender does not match the authenticated transport peer.');
        }
        if (signal.toDeviceId != localDeviceId) {
          throw const FormatException('Call signal addressed to another device.');
        }
        if (!_events.isClosed) {
          _events.add(CallSignalReceiveEvent(signal: signal));
        }
      } catch (error) {
        if (!_events.isClosed) {
          _events.add(CallSignalReceiveEvent(error: error));
        }
      }
    }, onError: (Object error) {
      if (!_events.isClosed) _events.add(CallSignalReceiveEvent(error: error));
    });
  }

  Future<void> send(String peerId, CallSignal signal) async {
    if (peerId.trim().isEmpty ||
        signal.fromDeviceId != localDeviceId ||
        signal.toDeviceId != peerId) {
      throw ArgumentError('Call signal peer and device IDs do not match.');
    }
    final json = signal.toJson()..['kind'] = 'call_signal';
    final bytes = Uint8List.fromList(utf8.encode(jsonEncode(json)));
    if (bytes.length > CallSignal.maxEncodedBytes) {
      throw ArgumentError('Call signaling message exceeds the size limit.');
    }
    await service.sendBytes(peerId, bytes);
  }

  Future<void> stop() async {
    await _subscription?.cancel();
    _subscription = null;
  }

  Future<void> dispose() async {
    await stop();
    await _events.close();
  }
}
