import 'dart:convert';

import 'package:cryptography/cryptography.dart';

import '../domain/message.dart';

/// Authenticated encryption for message bodies using AES-256-GCM.
///
/// The 16-byte GCM authentication tag is appended to [EncryptedMessage.ciphertext]
/// because the existing wire envelope stores ciphertext and nonce separately.
/// The caller must obtain [key] through a separately authenticated key agreement;
/// this class deliberately does not invent or share conversation keys.
class MessageCipher {
  MessageCipher({AesGcm? algorithm})
      : _algorithm = algorithm ?? AesGcm.with256bits();

  final AesGcm _algorithm;

  Future<EncryptedMessage> encrypt({
    required String plaintext,
    required SecretKey key,
    required String id,
    required String conversationId,
    required String senderId,
    required String recipientId,
    required String keyId,
    DateTime? createdAt,
  }) async {
    if (plaintext.isEmpty) {
      throw ArgumentError.value(plaintext, 'plaintext', 'Must not be empty.');
    }
    final box = await _algorithm.encrypt(
      utf8.encode(plaintext),
      secretKey: key,
    );
    return EncryptedMessage(
      id: id,
      conversationId: conversationId,
      senderId: senderId,
      recipientId: recipientId,
      ciphertext: [...box.cipherText, ...box.mac.bytes],
      nonce: box.nonce,
      keyId: keyId,
      createdAt: createdAt ?? DateTime.now().toUtc(),
    );
  }

  Future<String> decrypt({
    required EncryptedMessage message,
    required SecretKey key,
  }) async {
    if (message.ciphertext.length <= 16) {
      throw const FormatException('Encrypted payload is missing its GCM tag.');
    }
    if (message.nonce.length != 12) {
      throw const FormatException('AES-GCM nonce must contain 12 bytes.');
    }
    final split = message.ciphertext.length - 16;
    final box = SecretBox(
      message.ciphertext.sublist(0, split),
      nonce: message.nonce,
      mac: Mac(message.ciphertext.sublist(split)),
    );
    final cleartext = await _algorithm.decrypt(box, secretKey: key);
    return utf8.decode(cleartext);
  }
}
