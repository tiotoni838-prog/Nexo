import 'dart:convert';

enum CallSignalType { offer, answer, iceCandidate, reject, hangup }

/// Bounded signaling envelope for a peer call.
///
/// It carries setup/control data only; it is not an audio/video transport and
/// does not authenticate the sender. The caller must authenticate the paired
/// peer and deliver this envelope through an authenticated session.
class CallSignal {
  const CallSignal({
    required this.callId,
    required this.fromDeviceId,
    required this.toDeviceId,
    required this.type,
    required this.createdAt,
    this.sdp,
    this.candidate,
    this.sdpMid,
    this.sdpMLineIndex,
    this.reason,
  });

  static const currentVersion = 1;
  static const maxEncodedBytes = 96 * 1024;
  static const maxSdpCharacters = 64 * 1024;
  static const maxCandidateCharacters = 4096;

  final String callId;
  final String fromDeviceId;
  final String toDeviceId;
  final CallSignalType type;
  final DateTime createdAt;
  final String? sdp;
  final String? candidate;
  final String? sdpMid;
  final int? sdpMLineIndex;
  final String? reason;

  Map<String, Object?> toJson() {
    _validate();
    return {
      'v': currentVersion,
      'type': type.name,
      'callId': callId,
      'fromDeviceId': fromDeviceId,
      'toDeviceId': toDeviceId,
      'createdAt': createdAt.toUtc().toIso8601String(),
      if (sdp != null) 'sdp': sdp,
      if (candidate != null) 'candidate': candidate,
      if (sdpMid != null) 'sdpMid': sdpMid,
      if (sdpMLineIndex != null) 'sdpMLineIndex': sdpMLineIndex,
      if (reason != null) 'reason': reason,
    };
  }

  List<int> encode() {
    final bytes = utf8.encode(jsonEncode(toJson()));
    if (bytes.length > maxEncodedBytes) {
      throw ArgumentError('Call signaling message exceeds the size limit.');
    }
    return bytes;
  }

  factory CallSignal.decode(List<int> bytes) {
    if (bytes.isEmpty || bytes.length > maxEncodedBytes) {
      throw const FormatException('Invalid call signaling message size.');
    }
    final decoded = jsonDecode(utf8.decode(bytes));
    if (decoded is! Map) {
      throw const FormatException('Invalid call signaling envelope.');
    }
    final json = Map<String, Object?>.from(decoded);
    if (json['v'] != currentVersion) {
      throw const FormatException('Unsupported call signaling version.');
    }

    String requiredString(String key) {
      final value = json[key];
      if (value is! String || value.trim().isEmpty) {
        throw FormatException('Missing or invalid $key.');
      }
      return value;
    }

    final typeName = requiredString('type');
    final type = CallSignalType.values.firstWhere(
      (value) => value.name == typeName,
      orElse: () => throw const FormatException('Unknown call signal type.'),
    );
    final timestamp = DateTime.tryParse(requiredString('createdAt'));
    if (timestamp == null) {
      throw const FormatException('Invalid call signal timestamp.');
    }
    final signal = CallSignal(
      callId: requiredString('callId'),
      fromDeviceId: requiredString('fromDeviceId'),
      toDeviceId: requiredString('toDeviceId'),
      type: type,
      createdAt: timestamp,
      sdp: json['sdp'] as String?,
      candidate: json['candidate'] as String?,
      sdpMid: json['sdpMid'] as String?,
      sdpMLineIndex: json['sdpMLineIndex'] as int?,
      reason: json['reason'] as String?,
    );
    signal._validate();
    return signal;
  }

  void _validate() {
    if ([callId, fromDeviceId, toDeviceId]
        .any((value) => value.trim().isEmpty)) {
      throw ArgumentError('Call and device IDs must not be empty.');
    }
    if (fromDeviceId == toDeviceId) {
      throw ArgumentError('A call cannot target the sending device.');
    }
    if (sdp != null && sdp!.length > maxSdpCharacters) {
      throw ArgumentError('Call SDP exceeds the size limit.');
    }
    if (candidate != null &&
        (candidate!.isEmpty ||
            candidate!.length > maxCandidateCharacters)) {
      throw ArgumentError('Invalid ICE candidate size.');
    }
    if (sdpMid != null && sdpMid!.length > 256) {
      throw ArgumentError('Invalid SDP media identifier.');
    }
    if (reason != null && reason!.length > 256) {
      throw ArgumentError('Call reason exceeds the size limit.');
    }
    switch (type) {
      case CallSignalType.offer:
      case CallSignalType.answer:
        if (sdp == null || sdp!.trim().isEmpty || candidate != null) {
          throw ArgumentError('Offer/answer requires SDP only.');
        }
        break;
      case CallSignalType.iceCandidate:
        if (candidate == null || candidate!.trim().isEmpty || sdp != null) {
          throw ArgumentError('ICE signal requires a candidate only.');
        }
        break;
      case CallSignalType.reject:
      case CallSignalType.hangup:
        if (sdp != null || candidate != null) {
          throw ArgumentError('Control signals cannot contain media data.');
        }
        break;
    }
  }
}
