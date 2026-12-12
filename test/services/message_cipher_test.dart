import 'package:cryptography/cryptography.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nexo_red/domain/message.dart';
import 'package:nexo_red/services/message_cipher.dart';

void main() {
  group('MessageCipher', () {
    final cipher = MessageCipher();
    final key = SecretKey(List<int>.generate(32, (index) => index + 1));

    test('encrypts and decrypts text with AES-256-GCM', () async {
      final message = await cipher.encrypt(
        plaintext: 'Mensaje privado de prueba',
        key: key,
        id: 'message-1',
        conversationId: 'conversation-1',
        senderId: 'device-a',
        recipientId: 'device-b',
        keyId: 'conversation-key-1',
        createdAt: DateTime.utc(2026, 12, 12),
      );

      expect(message.ciphertext.length, greaterThan('Mensaje privado de prueba'.length));
      expect(message.nonce, hasLength(12));
      expect(
        await cipher.decrypt(message: message, key: key),
        'Mensaje privado de prueba',
      );
    });

    test('rejects a message modified after encryption', () async {
      final message = await cipher.encrypt(
        plaintext: 'Texto autenticado',
        key: key,
        id: 'message-2',
        conversationId: 'conversation-1',
        senderId: 'device-a',
        recipientId: 'device-b',
        keyId: 'conversation-key-1',
      );
      final tampered = message.ciphertext.toList()..[0] ^= 1;
      final altered = EncryptedMessage(
        id: message.id,
        conversationId: message.conversationId,
        senderId: message.senderId,
        recipientId: message.recipientId,
        ciphertext: tampered,
        nonce: message.nonce,
        keyId: message.keyId,
        createdAt: message.createdAt,
      );

      await expectLater(
        cipher.decrypt(message: altered, key: key),
        throwsA(anything),
      );
    });

    test('rejects a wrong key', () async {
      final message = await cipher.encrypt(
        plaintext: 'Solo para el destinatario',
        key: key,
        id: 'message-3',
        conversationId: 'conversation-1',
        senderId: 'device-a',
        recipientId: 'device-b',
        keyId: 'conversation-key-1',
      );
      final wrongKey = SecretKey(List<int>.filled(32, 9));

      await expectLater(
        cipher.decrypt(message: message, key: wrongKey),
        throwsA(anything),
      );
    });
  });
}
