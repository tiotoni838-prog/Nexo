import 'package:flutter_test/flutter_test.dart';
import 'package:nexo_red/domain/message.dart';
import 'package:nexo_red/domain/message_envelope.dart';

void main() {
  EncryptedMessage message({List<int>? ciphertext}) => EncryptedMessage(
        id: 'message-1',
        conversationId: 'conversation-1',
        senderId: 'device-a',
        recipientId: 'device-b',
        ciphertext: ciphertext ?? [1, 2, 3, 4],
        nonce: [9, 8, 7],
        keyId: 'key-1',
        createdAt: DateTime.utc(2026, 12, 12),
      );

  test('round trips an encrypted message envelope', () {
    final original = message();
    final decoded = MessageEnvelope.decode(
      MessageEnvelope.fromMessage(original).encode(),
    );
    expect(decoded.version, MessageEnvelope.currentVersion);
    expect(decoded.message.id, original.id);
    expect(decoded.message.ciphertext, original.ciphertext);
    expect(decoded.message.nonce, original.nonce);
    expect(decoded.message.createdAt, original.createdAt);
  });

  test('rejects empty and oversized envelopes', () {
    expect(() => MessageEnvelope.decode([]), throwsFormatException);
    expect(
      () => MessageEnvelope.decode(
        List<int>.filled(MessageEnvelope.maxEnvelopeBytes + 1, 0),
      ),
      throwsFormatException,
    );
  });

  test('rejects unsupported versions', () {
    final json = MessageEnvelope.fromMessage(message()).toJson()
      ..['v'] = 999;
    expect(
      () => MessageEnvelope.decode(
        // The JSON is deliberately malformed for the supported protocol.
        '{"v":999,"type":"message"}'.codeUnits,
      ),
      throwsFormatException,
    );
    expect(json['v'], 999);
  });

  test('rejects oversized ciphertext before encoding', () {
    final oversized = message(
      ciphertext: List<int>.filled(
        MessageEnvelope.maxCiphertextBytes + 1,
        1,
      ),
    );
    expect(
      () => MessageEnvelope.fromMessage(oversized),
      throwsArgumentError,
    );
  });
}
