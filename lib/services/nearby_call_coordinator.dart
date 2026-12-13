import 'dart:async';

import '../domain/call_signal.dart';
import 'nearby_discovery_controller.dart';
import 'webrtc_call_engine.dart';

class CallCoordinatorEvent {
  const CallCoordinatorEvent({
    this.incomingOffer,
    this.status,
    this.error,
  });

  final CallSignal? incomingOffer;
  final String? status;
  final Object? error;
}

/// Connects Nearby's signaling stream to the WebRTC media engine.
/// Incoming offers are surfaced to the UI for explicit user acceptance.
class NearbyCallCoordinator {
  NearbyCallCoordinator({
    required this.nearby,
    required this.localDeviceId,
  });

  final NearbyDiscoveryController nearby;
  final String localDeviceId;

  final StreamController<CallCoordinatorEvent> _events =
      StreamController<CallCoordinatorEvent>.broadcast();
  StreamSubscription<CallSignalReceiveEvent>? _incomingSubscription;
  StreamSubscription<CallSignal>? _outgoingSubscription;
  StreamSubscription<String>? _stateSubscription;
  WebRtcCallEngine? _engine;
  String? _remoteDeviceId;
  String? _callId;
  bool _disposed = false;
  bool _initialDescriptionSent = false;
  final List<CallSignal> _bufferedOutgoingCandidates = [];
  final Map<String, List<CallSignal>> _pendingIncomingCandidates = {};

  Stream<CallCoordinatorEvent> get events => _events.stream;
  WebRtcCallEngine? get engine => _engine;
  bool get hasActiveCall => _engine != null;

  void start() {
    if (_incomingSubscription != null) return;
    _incomingSubscription = nearby.callSignalEvents.listen(_handleIncoming);
  }

  Future<void> startOutgoing({
    required String remoteDeviceId,
    required String callId,
    bool withVideo = true,
  }) async {
    _ensureAvailable();
    if (remoteDeviceId.trim().isEmpty ||
        remoteDeviceId == localDeviceId ||
        callId.trim().isEmpty) {
      throw ArgumentError('Invalid remote device or call ID.');
    }
    final engine = WebRtcCallEngine(
      localDeviceId: localDeviceId,
      remoteDeviceId: remoteDeviceId,
      callId: callId,
    );
    _attach(engine);
    _initialDescriptionSent = false;
    try {
      final offer = await engine.createOffer(withVideo: withVideo);
      await nearby.sendCallSignal(remoteDeviceId, offer);
      _initialDescriptionSent = true;
      await _flushOutgoingCandidates();
    } catch (_) {
      await _disposeActiveEngine();
      rethrow;
    }
  }

  Future<void> acceptIncoming(
    CallSignal offer, {
    bool withVideo = true,
  }) async {
    _ensureAvailable();
    if (offer.type != CallSignalType.offer ||
        offer.toDeviceId != localDeviceId ||
        offer.fromDeviceId.trim().isEmpty) {
      throw ArgumentError('Invalid incoming call offer.');
    }
    final engine = WebRtcCallEngine(
      localDeviceId: localDeviceId,
      remoteDeviceId: offer.fromDeviceId,
      callId: offer.callId,
    );
    _attach(engine);
    _initialDescriptionSent = false;
    try {
      final answer = await engine.acceptOffer(offer, withVideo: withVideo);
      await nearby.sendCallSignal(offer.fromDeviceId, answer);
      _initialDescriptionSent = true;
      await _flushOutgoingCandidates();
      final earlyCandidates = _pendingIncomingCandidates.remove(offer.callId) ?? [];
      for (final candidate in earlyCandidates) {
        if (candidate.fromDeviceId == offer.fromDeviceId &&
            candidate.toDeviceId == localDeviceId) {
          await engine.addRemoteCandidate(candidate);
        } else {
          _emitError(StateError('Discarded an ICE candidate from an unexpected peer.'));
        }
      }
    } catch (_) {
      _pendingIncomingCandidates.remove(offer.callId);
      await _disposeActiveEngine();
      rethrow;
    }
  }

  Future<void> rejectIncoming(CallSignal offer,
      {String reason = 'declined'}) async {
    if (offer.type != CallSignalType.offer ||
        offer.toDeviceId != localDeviceId) {
      throw ArgumentError('Invalid incoming call offer.');
    }
    final signal = CallSignal(
      callId: offer.callId,
      fromDeviceId: localDeviceId,
      toDeviceId: offer.fromDeviceId,
      type: CallSignalType.reject,
      createdAt: DateTime.now().toUtc(),
      reason: reason.length > 256 ? reason.substring(0, 256) : reason,
    );
    await nearby.sendCallSignal(offer.fromDeviceId, signal);
    _pendingIncomingCandidates.remove(offer.callId);
  }

  Future<void> hangUp() async {
    final engine = _engine;
    if (engine == null) return;
    try {
      await nearby.sendCallSignal(
        engine.remoteDeviceId,
        CallSignal(
          callId: engine.callId,
          fromDeviceId: localDeviceId,
          toDeviceId: engine.remoteDeviceId,
          type: CallSignalType.hangup,
          createdAt: DateTime.now().toUtc(),
        ),
      );
    } finally {
      await _disposeActiveEngine();
    }
  }

  void _attach(WebRtcCallEngine engine) {
    _engine = engine;
    _remoteDeviceId = engine.remoteDeviceId;
    _callId = engine.callId;
    _outgoingSubscription = engine.outboundSignals.listen((signal) {
      _sendSignal(signal);
    }, onError: _emitError);
    _stateSubscription = engine.states.listen((state) {
      _emit(CallCoordinatorEvent(status: state));
    }, onError: _emitError);
  }

  void _handleIncoming(CallSignalReceiveEvent event) {
    if (_disposed) return;
    if (event.error != null) {
      _emitError(event.error!);
      return;
    }
    final signal = event.signal;
    if (signal == null) return;
    if (signal.type == CallSignalType.iceCandidate &&
        (_engine == null || signal.callId != _callId)) {
      if (!_pendingIncomingCandidates.containsKey(signal.callId) &&
          _pendingIncomingCandidates.length >= 8) {
        _emitError(StateError('Too many pending call IDs.'));
        return;
      }
      final pending = _pendingIncomingCandidates.putIfAbsent(
        signal.callId, () => <CallSignal>[],
      );
      if (pending.length >= 256) {
        _emitError(StateError('Too many ICE candidates before call setup.'));
      } else {
        pending.add(signal);
      }
      return;
    }
    if (signal.type == CallSignalType.offer) {
      if (_engine != null) {
        rejectIncoming(signal, reason: 'busy').catchError(_emitError);
      } else {
        _emit(CallCoordinatorEvent(incomingOffer: signal));
      }
      return;
    }
    final engine = _engine;
    if (engine == null ||
        signal.callId != _callId ||
        signal.fromDeviceId != _remoteDeviceId) {
      _emitError(StateError('Received a signal for an unknown call.'));
      return;
    }
    switch (signal.type) {
      case CallSignalType.answer:
        engine.acceptAnswer(signal).catchError(_emitError);
        break;
      case CallSignalType.iceCandidate:
        engine.addRemoteCandidate(signal).catchError(_emitError);
        break;
      case CallSignalType.reject:
        _emit(CallCoordinatorEvent(status: 'call_rejected'));
        _disposeActiveEngine();
        break;
      case CallSignalType.hangup:
        _emit(CallCoordinatorEvent(status: 'remote_hangup'));
        _disposeActiveEngine();
        break;
      case CallSignalType.offer:
        break;
    }
  }

  void _sendSignal(CallSignal signal) {
    if (signal.type == CallSignalType.iceCandidate && !_initialDescriptionSent) {
      if (_bufferedOutgoingCandidates.length >= 256) {
        _emitError(StateError('Too many local ICE candidates waiting for SDP.'));
      } else {
        _bufferedOutgoingCandidates.add(signal);
      }
      return;
    }
    nearby.sendCallSignal(signal.toDeviceId, signal).catchError(_emitError);
  }

  Future<void> _flushOutgoingCandidates() async {
    final queued = List<CallSignal>.from(_bufferedOutgoingCandidates);
    _bufferedOutgoingCandidates.clear();
    for (final signal in queued) {
      await nearby.sendCallSignal(signal.toDeviceId, signal);
    }
  }

  Future<void> _disposeActiveEngine() async {
    final engine = _engine;
    _clearEngineReferences();
    await engine?.dispose();
  }

  void _clearEngineReferences() {
    _engine = null;
    _remoteDeviceId = null;
    _callId = null;
    _initialDescriptionSent = false;
    _bufferedOutgoingCandidates.clear();
    _outgoingSubscription?.cancel();
    _stateSubscription?.cancel();
    _outgoingSubscription = null;
    _stateSubscription = null;
  }

  void _emitError(Object error) {
    if (!_events.isClosed) _events.add(CallCoordinatorEvent(error: error));
  }

  void _emit(CallCoordinatorEvent event) {
    if (!_events.isClosed) _events.add(event);
  }

  void _ensureAvailable() {
    if (_disposed) throw StateError('Call coordinator is disposed.');
    if (_engine != null) throw StateError('Another call is already active.');
  }

  Future<void> dispose() async {
    if (_disposed) return;
    _disposed = true;
    await _incomingSubscription?.cancel();
    _incomingSubscription = null;
    await _outgoingSubscription?.cancel();
    await _stateSubscription?.cancel();
    final engine = _engine;
    _clearEngineReferences();
    await engine?.dispose();
    _pendingIncomingCandidates.clear();
    await _events.close();
  }
}
