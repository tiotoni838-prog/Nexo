import 'dart:async';
import 'dart:convert';

import 'package:nearby/nearby.dart';

import '../domain/message_envelope.dart';
import '../storage/message_inbox_store.dart';

class InboxReceiveEvent {
  const InboxReceiveEvent({
    this.result,
    this.error,
  });

  final InboxInsertResult? result;
  final Object? error;
}

/// Persists incoming byte envelopes from established Nearby sessions.
///
/// The transport stream currently does not provide an authenticated NEXO
/// identity. The inbox therefore records a generic transport label and does
/// not treat the envelope's senderId as verified.
class NearbyInboxReceiver {
  NearbyInboxReceiver({
    required this.payloads,
    required this.inbox,
  });

  final Stream<dynamic> payloads;
  final MessageInboxStore inbox;
  final StreamController<InboxReceiveEvent> _events =
      StreamController<InboxReceiveEvent>.broadcast();
  StreamSubscription<dynamic>? _subscription;

  Stream<InboxReceiveEvent> get events => _events.stream;

  void start() {
    if (_subscription != null) return;
    _subscription = payloads.listen((payload) async {
      if (payload.type != PayloadType.bytes || payload.bytes == null) return;
      try {
        final decoded = jsonDecode(utf8.decode(payload.bytes!));
        if (decoded is! Map || decoded['type'] != 'message') return;
        final transportPeerId = payload.peerId as String?;
        if (transportPeerId == null || transportPeerId.trim().isEmpty) {
          throw const FormatException('Received payload has no authenticated transport peer ID.');
        }
        final envelope = MessageEnvelope.decode(payload.bytes!);
        if (envelope.message.senderId != transportPeerId) {
          throw const FormatException('Message sender does not match the authenticated transport peer.');
        }
        final result = await inbox.insert(
          encodedEnvelope: payload.bytes!,
          transportPeerId: transportPeerId,
        );
        if (_events.isClosed) return;
        _events.add(InboxReceiveEvent(result: result));
      } catch (error) {
        if (_events.isClosed) return;
        _events.add(InboxReceiveEvent(error: error));
      }
    }, onError: (Object error) {
      if (!_events.isClosed) {
        _events.add(InboxReceiveEvent(error: error));
      }
    });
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
