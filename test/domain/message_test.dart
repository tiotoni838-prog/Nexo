import 'package:flutter_test/flutter_test.dart';
import 'package:nexo_red/domain/message.dart';

void main() {
  EncryptedMessage makeMessage({
    List<int> ciphertext = const [1, 2, 3],
    List<int> nonce = const [4, 5, 6],
  }) {
    return EncryptedMessage(
      id: 'message-1',
      conversationId: 'conversation-1',
      senderId: 'device-a',
      recipientId: 'device-b',
      ciphertext: ciphertext,
      nonce: nonce,
      keyId: 'key-1',
      createdAt: DateTime.utc(2026, 12, 12),
    );
  }

  test('stores immutable ciphertext and nonce', () {
    final source = <int>[1, 2, 3];
    final message = makeMessage(ciphertext: source);
    source[0] = 99;
    expect(message.ciphertext, [1, 2, 3]);
    expect(() => message.ciphertext[0] = 8, throwsUnsupportedError);
    expect(() => message.nonce[0] = 8, throwsUnsupportedError);
  });

  test('normalizes timestamps to UTC', () {
    final message = makeMessage();
    expect(message.createdAt.isUtc, isTrue);
  });

  test('rejects empty ciphertext', () {
    expect(() => makeMessage(ciphertext: const []), throwsArgumentError);
  });

  test('rejects empty nonce', () {
    expect(() => makeMessage(nonce: const []), throwsArgumentError);
  });

  test('rejects empty identifiers', () {
    expect(
      () => EncryptedMessage(
        id: '',
        conversationId: 'c',
        senderId: 'a',
        recipientId: 'b',
        ciphertext: [1],
        nonce: [2],
        keyId: 'k',
        createdAt: DateTime.utc(2026),
      ),
      throwsArgumentError,
    );
  });

  test('new message state starts in local queue', () {
    expect(MessageDeliveryState.queuedLocally.index, 0);
  });
}
