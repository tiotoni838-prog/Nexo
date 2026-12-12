import '../domain/message.dart';
import '../domain/transport.dart';
import '../storage/message_queue_store.dart';

/// Attempts to hand queued ciphertext to the first available transport.
///
/// A transport acceptance is not a peer delivery receipt. This dispatcher
/// deliberately never marks a message delivered or read.
class OutboxDispatcher {
  OutboxDispatcher({
    required MessageQueueStore store,
    required List<TransportAdapter> transports,
  })  : _store = store,
        _transports = List.unmodifiable(transports);

  final MessageQueueStore _store;
  final List<TransportAdapter> _transports;
  bool _running = false;

  Future<OutboxDispatchReport> dispatchPending() async {
    if (_running) {
      return const OutboxDispatchReport(
        attempted: 0,
        accepted: 0,
        deferred: 0,
        alreadyRunning: true,
      );
    }
    _running = true;
    var attempted = 0;
    var accepted = 0;
    var deferred = 0;
    try {
      final pending = await _store.getReadyToSend();
      for (final entry in pending) {
        var handedOff = false;
        for (final transport in _transports) {
          attempted++;
          try {
            final result = await transport.send(entry.message);
            if (!result.accepted) continue;
            await _store.setState(
              entry.message.id,
              MessageDeliveryState.acceptedByTransport,
            );
            accepted++;
            handedOff = true;
            break;
          } catch (_) {
            // A temporary route failure must not discard the queued message.
          }
        }
        if (!handedOff) deferred++;
      }
      return OutboxDispatchReport(
        attempted: attempted,
        accepted: accepted,
        deferred: deferred,
      );
    } finally {
      _running = false;
    }
  }
}

class OutboxDispatchReport {
  const OutboxDispatchReport({
    required this.attempted,
    required this.accepted,
    required this.deferred,
    this.alreadyRunning = false,
  });

  final int attempted;
  final int accepted;
  final int deferred;
  final bool alreadyRunning;
}
