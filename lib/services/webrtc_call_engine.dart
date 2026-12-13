import 'dart:async';

import 'package:flutter_webrtc/flutter_webrtc.dart';

import '../domain/call_signal.dart';

/// WebRTC media engine for a single peer-to-peer call.
///
/// It deliberately uses no STUN/TURN server: only host ICE candidates are
/// gathered, which keeps the configured path local-network-only. A Nearby
/// signaling channel can carry the SDP/ICE messages, but the devices still
/// need a mutually reachable IP path (for example, the same Wi-Fi/LAN).
class WebRtcCallEngine {
  WebRtcCallEngine({
    required this.localDeviceId,
    required this.remoteDeviceId,
    required this.callId,
  });

  final String localDeviceId;
  final String remoteDeviceId;
  final String callId;

  final StreamController<CallSignal> _outboundSignals =
      StreamController<CallSignal>.broadcast();
  final StreamController<String> _states =
      StreamController<String>.broadcast();

  RTCPeerConnection? _peerConnection;
  MediaStream? _localStream;
  MediaStream? _remoteStream;
  final List<RTCIceCandidate> _pendingCandidates = [];
  bool _remoteDescriptionReady = false;
  bool _closed = false;
  bool _videoEnabled = false;

  Stream<CallSignal> get outboundSignals => _outboundSignals.stream;
  Stream<String> get states => _states.stream;
  MediaStream? get localStream => _localStream;
  MediaStream? get remoteStream => _remoteStream;
  bool get isClosed => _closed;

  Future<CallSignal> createOffer({bool withVideo = true}) async {
    _ensureOpen();
    await _prepareMedia(withVideo: withVideo);
    final pc = await _createPeerConnection();
    final offer = await pc.createOffer({
      'offerToReceiveAudio': true,
      'offerToReceiveVideo': withVideo,
    });
    await pc.setLocalDescription(offer);
    _videoEnabled = withVideo;
    return _signal(CallSignalType.offer, sdp: offer.sdp);
  }

  Future<CallSignal> acceptOffer(
    CallSignal offer, {
    bool withVideo = true,
  }) async {
    _ensureMatchingCall(offer, CallSignalType.offer);
    await _prepareMedia(withVideo: withVideo);
    final pc = await _createPeerConnection();
    await pc.setRemoteDescription(
      RTCSessionDescription(offer.sdp, 'offer'),
    );
    _remoteDescriptionReady = true;
    await _flushPendingCandidates();
    final answer = await pc.createAnswer({
      'offerToReceiveAudio': true,
      'offerToReceiveVideo': withVideo,
    });
    await pc.setLocalDescription(answer);
    _videoEnabled = withVideo;
    return _signal(CallSignalType.answer, sdp: answer.sdp);
  }

  Future<void> acceptAnswer(CallSignal answer) async {
    _ensureMatchingCall(answer, CallSignalType.answer);
    final pc = _peerConnection;
    if (pc == null) throw StateError('Create an offer before accepting an answer.');
    await pc.setRemoteDescription(
      RTCSessionDescription(answer.sdp, 'answer'),
    );
    _remoteDescriptionReady = true;
    await _flushPendingCandidates();
  }

  Future<void> addRemoteCandidate(CallSignal signal) async {
    _ensureMatchingCall(signal, CallSignalType.iceCandidate);
    final candidate = RTCIceCandidate(
      signal.candidate,
      signal.sdpMid,
      signal.sdpMLineIndex,
    );
    if (!_remoteDescriptionReady || _peerConnection == null) {
      if (_pendingCandidates.length >= 256) {
        throw StateError('Too many ICE candidates received before SDP.');
      }
      _pendingCandidates.add(candidate);
      return;
    }
    await _peerConnection!.addCandidate(candidate);
  }

  Future<void> setMicrophoneEnabled(bool enabled) async {
    _ensureOpen();
    for (final track in _localStream?.getAudioTracks() ?? <MediaStreamTrack>[]) {
      track.enabled = enabled;
    }
  }

  Future<void> setCameraEnabled(bool enabled) async {
    _ensureOpen();
    for (final track in _localStream?.getVideoTracks() ?? <MediaStreamTrack>[]) {
      track.enabled = enabled;
    }
  }

  Future<void> switchCamera() async {
    _ensureOpen();
    final tracks = _localStream?.getVideoTracks() ?? <MediaStreamTrack>[];
    if (tracks.isEmpty) throw StateError('This call has no video track.');
    await Helper.switchCamera(tracks.first);
  }

  Future<void> hangUp({String reason = 'hangup'}) async {
    if (_closed) return;
    _outboundSignals.add(_signal(
      CallSignalType.hangup,
      reason: reason.length > 256 ? reason.substring(0, 256) : reason,
    ));
    await dispose();
  }

  Future<RTCPeerConnection> _createPeerConnection() async {
    if (_peerConnection != null) return _peerConnection!;
    // No public STUN/TURN servers are configured. This is intentionally
    // local-only; it cannot bridge different NATs or disconnected networks.
    final pc = await createPeerConnection({
      'iceServers': <Map<String, dynamic>>[],
      'sdpSemantics': 'unified-plan',
    });
    _peerConnection = pc;
    for (final track in _localStream?.getTracks() ?? <MediaStreamTrack>[]) {
      await pc.addTrack(track, _localStream);
    }
    pc.onIceCandidate = (candidate) {
      if (_closed || candidate.candidate == null ||
          candidate.candidate!.isEmpty) return;
      _outboundSignals.add(_signal(
        CallSignalType.iceCandidate,
        candidate: candidate.candidate,
        sdpMid: candidate.sdpMid,
        sdpMLineIndex: candidate.sdpMLineIndex,
      ));
    };
    pc.onTrack = (event) {
      if (event.streams.isNotEmpty) {
        _remoteStream = event.streams.first;
        if (!_states.isClosed) _states.add('remote_track_received');
      }
    };
    pc.onConnectionState = (state) {
      if (!_states.isClosed) _states.add(state.name);
    };
    pc.onIceConnectionState = (state) {
      if (!_states.isClosed) _states.add('ice:${state.name}');
    };
    return pc;
  }

  Future<void> _prepareMedia({required bool withVideo}) async {
    if (_localStream != null) return;
    _localStream = await navigator.mediaDevices.getUserMedia({
      'audio': true,
      'video': withVideo ? {'facingMode': 'user'} : false,
    });
  }

  Future<void> _flushPendingCandidates() async {
    final pc = _peerConnection;
    if (pc == null) return;
    for (final candidate in _pendingCandidates) {
      await pc.addCandidate(candidate);
    }
    _pendingCandidates.clear();
  }

  CallSignal _signal(
    CallSignalType type, {
    String? sdp,
    String? candidate,
    String? sdpMid,
    int? sdpMLineIndex,
    String? reason,
  }) =>
      CallSignal(
        callId: callId,
        fromDeviceId: localDeviceId,
        toDeviceId: remoteDeviceId,
        type: type,
        createdAt: DateTime.now().toUtc(),
        sdp: sdp,
        candidate: candidate,
        sdpMid: sdpMid,
        sdpMLineIndex: sdpMLineIndex,
        reason: reason,
      );

  void _ensureMatchingCall(CallSignal signal, CallSignalType expected) {
    _ensureOpen();
    if (signal.callId != callId ||
        signal.fromDeviceId != remoteDeviceId ||
        signal.toDeviceId != localDeviceId ||
        signal.type != expected) {
      throw ArgumentError('Call signal does not belong to this call.');
    }
  }

  void _ensureOpen() {
    if (_closed) throw StateError('Call engine is already closed.');
    if (localDeviceId.isEmpty ||
        remoteDeviceId.isEmpty ||
        localDeviceId == remoteDeviceId ||
        callId.isEmpty) {
      throw ArgumentError('Invalid call or device identity.');
    }
  }

  Future<void> dispose() async {
    if (_closed) return;
    _closed = true;
    final pc = _peerConnection;
    _peerConnection = null;
    await pc?.close();
    await pc?.dispose();
    for (final track in _localStream?.getTracks() ?? <MediaStreamTrack>[]) {
      await track.stop();
    }
    await _localStream?.dispose();
    await _remoteStream?.dispose();
    _localStream = null;
    _remoteStream = null;
    _pendingCandidates.clear();
    await _states.close();
    await _outboundSignals.close();
  }
}
