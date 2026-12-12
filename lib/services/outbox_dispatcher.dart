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
        persistenceFailures: 0,
        alreadyRunning: true,
      );
    }
    _running = true;
    var attempted = 0;
    var accepted = 0;
    var deferred = 0;
    var persistenceFailures = 0;
    try {
      final pending = await _store.getReadyToSend();
      for (final entry in pending) {
        var handedOff = false;
        var persistenceFailedThisEntry = false;
        for (final transport in _transports) {
          attempted++;
          TransportSendResult result;
          try {
            result = await transport.send(entry.message);
          } catch (_) {
            // A failed route may be followed by another independent route.
            continue;
          }
          if (!result.accepted) continue;

          // Do not try another route after acceptance: doing so could create
          // duplicate deliveries if persisting this state temporarily fails.
          try {
            await _store.setState(
              entry.message.id,
              MessageDeliveryState.acceptedByTransport,
            );
            accepted++;
            handedOff = true;
          } catch (_) {
            persistenceFailures++;
            persistenceFailedThisEntry = true;
          }
          break;
        }
        if (!handedOff && !persistenceFailedThisEntry) deferred++;
        if (persistenceFailedThisEntry) deferred++;
      }
      return OutboxDispatchReport(
        attempted: attempted,
        accepted: accepted,
        deferred: deferred,
        persistenceFailures: persistenceFailures,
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
    this.persistenceFailures = 0,
    this.alreadyRunning = false,
  });

  final int attempted;
  final int accepted;
  final int deferred;
  final int persistenceFailures;
  final bool alreadyRunning;
}
