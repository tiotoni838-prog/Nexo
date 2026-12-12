import 'dart:typed_data';

import 'package:nearby/nearby.dart';

import '../domain/message.dart';
import '../domain/message_envelope.dart';
import '../domain/transport.dart';

/// Sends an already-encrypted message over an established Nearby session.
///
/// The caller must establish and authenticate the session first (prefer
/// SecurityMode.pinVerification), and must only pass a peer ID that is
/// currently connected. This adapter does not perform discovery, pairing,
/// encryption of message content, or delivery-receipt verification.
class NearbySessionTransport implements TransportAdapter {
  NearbySessionTransport({
    required NearbyService service,
    required String peerId,
  })  : _service = service,
        _peerId = peerId;

  final NearbyService _service;
  final String _peerId;

  @override
  String get id => 'nearby:$_peerId';

  @override
  Future<TransportCapabilities> inspectCapabilities() async =>
      const TransportCapabilities(
        transportId: 'nearby',
        supportsDiscovery: true,
        supportsBackgroundOperation: false,
        maxPayloadBytes: MessageEnvelope.maxEnvelopeBytes,
      );

  @override
  Future<TransportSendResult> send(EncryptedMessage message) async {
    if (_peerId.trim().isEmpty) {
      return const TransportSendResult(
        accepted: false,
        failureCode: 'missing_peer_id',
      );
    }

    final payload = MessageEnvelope.fromMessage(message).encode();
    try {
      await _service.sendBytes(_peerId, Uint8List.fromList(payload));
      // Nearby's sendBytes completion means the local session accepted the
      // payload; it is not an authenticated application-level delivery ACK.
      return const TransportSendResult(accepted: true);
    } catch (_) {
      return const TransportSendResult(
        accepted: false,
        failureCode: 'nearby_send_failed',
      );
    }
  }

  @override
  Future<void> close() async {
    await _service.disconnectPeer(_peerId);
  }
}
