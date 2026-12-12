enum MessageDeliveryState {
  queuedLocally,
  acceptedByTransport,
  acknowledgedByPeer,
  delivered,
  read,
  failed,
}

class EncryptedMessage {
  EncryptedMessage({
    required this.id,
    required this.conversationId,
    required this.senderId,
    required this.recipientId,
    required List<int> ciphertext,
    required List<int> nonce,
    required this.keyId,
    required DateTime createdAt,
  })  : ciphertext = List<int>.unmodifiable(ciphertext),
        nonce = List<int>.unmodifiable(nonce),
        createdAt = createdAt.toUtc() {
    if ([id, conversationId, senderId, recipientId, keyId]
        .any((value) => value.trim().isEmpty)) {
      throw ArgumentError('Message identifiers must not be empty.');
    }
    if (this.ciphertext.isEmpty) {
      throw ArgumentError('Ciphertext must not be empty.');
    }
    if (this.nonce.isEmpty) {
      throw ArgumentError('Nonce must not be empty.');
    }
  }

  final String id;
  final String conversationId;
  final String senderId;
  final String recipientId;
  /// Ciphertext only. Plaintext must never be passed to a transport adapter.
  final List<int> ciphertext;
  /// Cryptographic nonce/IV required by the selected encryption scheme.
  final List<int> nonce;
  final String keyId;
  final DateTime createdAt;
}

/// Data from a peer. Verify its signature and message binding before use.
class MessageReceipt {
  const MessageReceipt({
    required this.messageId,
    required this.recipientId,
    required this.state,
    required this.issuedAt,
    required this.signature,
  });

  final String messageId;
  final String recipientId;
  final MessageDeliveryState state;
  final DateTime issuedAt;
  final List<int> signature;
}
