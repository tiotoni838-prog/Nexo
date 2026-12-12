import 'dart:convert';

import 'message.dart';

/// Versioned, bounded wire representation of an already-encrypted message.
/// This codec does not encrypt, authenticate, or verify the sender.
class MessageEnvelope {
  const MessageEnvelope._(this.version, this.message);

  static const currentVersion = 1;
  static const maxCiphertextBytes = 256 * 1024;
  static const maxEnvelopeBytes = 350 * 1024;

  final int version;
  final EncryptedMessage message;

  factory MessageEnvelope.fromMessage(EncryptedMessage message) {
    if (message.ciphertext.length > maxCiphertextBytes) {
      throw ArgumentError('Encrypted message exceeds the size limit.');
    }
    return MessageEnvelope._(currentVersion, message);
  }

  Map<String, Object?> toJson() => {
        'v': version,
        'type': 'message',
        'id': message.id,
        'conversationId': message.conversationId,
        'senderId': message.senderId,
        'recipientId': message.recipientId,
        'ciphertext': base64Encode(message.ciphertext),
        'nonce': base64Encode(message.nonce),
        'keyId': message.keyId,
        'createdAt': message.createdAt.toUtc().toIso8601String(),
      };

  List<int> encode() {
    final bytes = utf8.encode(jsonEncode(toJson()));
    if (bytes.length > maxEnvelopeBytes) {
      throw ArgumentError('Message envelope exceeds the size limit.');
    }
    return bytes;
  }

  factory MessageEnvelope.decode(List<int> bytes) {
    if (bytes.isEmpty || bytes.length > maxEnvelopeBytes) {
      throw const FormatException('Invalid message envelope size.');
    }
    final decoded = jsonDecode(utf8.decode(bytes));
    if (decoded is! Map) {
      throw const FormatException('Invalid message envelope.');
    }
    final json = Map<String, Object?>.from(decoded);
    if (json['v'] != currentVersion || json['type'] != 'message') {
      throw const FormatException('Unsupported message envelope version.');
    }

    String requiredString(String key) {
      final value = json[key];
      if (value is! String || value.trim().isEmpty) {
        throw FormatException('Missing or invalid $key.');
      }
      return value;
    }

    final ciphertext = _decodeBase64(requiredString('ciphertext'));
    final nonce = _decodeBase64(requiredString('nonce'));
    if (ciphertext.isEmpty || ciphertext.length > maxCiphertextBytes) {
      throw const FormatException('Invalid ciphertext size.');
    }
    if (nonce.isEmpty || nonce.length > 64) {
      throw const FormatException('Invalid nonce size.');
    }
    final timestamp = DateTime.tryParse(requiredString('createdAt'));
    if (timestamp == null) {
      throw const FormatException('Invalid message timestamp.');
    }

    final message = EncryptedMessage(
      id: requiredString('id'),
      conversationId: requiredString('conversationId'),
      senderId: requiredString('senderId'),
      recipientId: requiredString('recipientId'),
      ciphertext: ciphertext,
      nonce: nonce,
      keyId: requiredString('keyId'),
      createdAt: timestamp,
    );
    return MessageEnvelope._(currentVersion, message);
  }

  static List<int> _decodeBase64(String value) {
    try {
      return base64Decode(value);
    } on FormatException {
      throw const FormatException('Invalid base64 field in message envelope.');
    }
  }
}
