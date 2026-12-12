import 'dart:async';

import 'package:nearby/nearby.dart';

import '../storage/message_inbox_store.dart';

class InboxReceiveEvent {
  const InboxReceiveEvent({
    required this.result,
    this.messageId,
    this.error,
  });

  final InboxInsertResult? result;
  final String? messageId;
  final Object? error;
}

/// Persists incoming byte envelopes from established Nearby sessions.
///
/// The transport stream currently does not provide an authenticated NEXO
/// identity. The inbox therefore records a generic transport label and does
/// not treat the envelope's senderId as verified.
class NearbyInboxReceiver {
  NearbyInboxReceiver({
    required NearbyService service,
    required MessageInboxStore inbox,
  })  : _service = service,
        _inbox = inbox;

  final NearbyService _service;
  final MessageInboxStore _inbox;
  final StreamController<InboxReceiveEvent> _events =
      StreamController<InboxReceiveEvent>.broadcast();
  StreamSubscription<dynamic>? _subscription;

  Stream<InboxReceiveEvent> get events => _events.stream;

  void start() {
    if (_subscription != null) return;
    _subscription = _service.payloadReceivedStream.listen((payload) async {
      if (payload.type != PayloadType.bytes || payload.bytes == null) return;
      try {
        final result = await _inbox.insert(
          encodedEnvelope: payload.bytes!,
          transportPeerId: 'nearby-session-unverified',
        );
        _events.add(InboxReceiveEvent(
          result: result,
          messageId: _messageIdFromBytes(payload.bytes!),
        ));
      } catch (error) {
        _events.add(InboxReceiveEvent(error: error));
      }
    });
  }

  String? _messageIdFromBytes(List<int> bytes) {
    // The store performs strict envelope decoding and validation. This helper
    // is intentionally omitted to avoid parsing untrusted input twice.
    return null;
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
