import 'dart:convert';

import 'package:shared_preferences/shared_preferences.dart';

import '../domain/message.dart';

/// Persistent outbox for already-encrypted messages.
///
/// SharedPreferences is a bounded first-stage store, not a transactional
/// database. Move high-volume queues and attachments to SQLite/Drift.
class MessageQueueStore {
  MessageQueueStore({SharedPreferences? preferences})
      : _preferencesOverride = preferences;

  static const _storageKey = 'nexo_red.encrypted_outbox.v1';
  static const maxMessages = 500;
  static const maxQueueBytes = 5 * 1024 * 1024;

  final SharedPreferences? _preferencesOverride;
  SharedPreferences? _preferences;
  Future<void> _writeTail = Future<void>.value();

  Future<SharedPreferences> get _prefs async {
    final override = _preferencesOverride;
    if (override != null) return override;
    return _preferences ??= await SharedPreferences.getInstance();
  }

  Future<List<QueuedMessage>> getAll() async {
    final prefs = await _prefs;
    final raw = prefs.getString(_storageKey);
    if (raw == null || raw.isEmpty) return <QueuedMessage>[];
    final decoded = jsonDecode(raw);
    if (decoded is! List) {
      throw const FormatException('Outbox data must be a JSON list.');
    }
    final entries = <QueuedMessage>[];
    for (final value in decoded) {
      if (value is! Map) {
        throw const FormatException('Outbox contains a malformed entry.');
      }
      try {
        entries.add(QueuedMessage.fromJson(Map<String, dynamic>.from(value)));
      } on Object {
        throw const FormatException('Outbox contains a malformed entry.');
      }
    }
    if (entries.length > maxMessages ||
        _encodedSize(entries) > maxQueueBytes) {
      throw const FormatException('Outbox exceeds its storage limits.');
    }
    return entries;
  }

  Future<List<QueuedMessage>> getReadyToSend() async => (await getAll())
      .where((entry) => entry.state == MessageDeliveryState.queuedLocally)
      .toList(growable: false);

  Future<QueuedMessage?> getById(String messageId) async {
    for (final entry in await getAll()) {
      if (entry.message.id == messageId) return entry;
    }
    return null;
  }

  Future<void> enqueue(EncryptedMessage message) => _serialize(() async {
        final entries = await getAll();
        if (entries.any((entry) => entry.message.id == message.id)) return;
        final updated = [
          ...entries,
          QueuedMessage(
            message: message,
            state: MessageDeliveryState.queuedLocally,
          ),
        ];
        _validateCapacity(updated);
        await _save(updated);
      });

  Future<void> setState(
    String messageId,
    MessageDeliveryState nextState,
  ) =>
      _serialize(() async {
        final entries = await getAll();
        final index = entries.indexWhere(
          (entry) => entry.message.id == messageId,
        );
        if (index < 0) throw StateError('Message not found: $messageId');
        final current = entries[index].state;
        if (!_isAllowed(current, nextState)) {
          throw StateError('Invalid delivery transition: $current -> $nextState');
        }
        entries[index] = entries[index].copyWith(state: nextState);
        await _save(entries);
      });

  Future<void> remove(String messageId) => _serialize(() async {
        final entries = await getAll();
        entries.removeWhere((entry) => entry.message.id == messageId);
        await _save(entries);
      });

  Future<void> clear() => _serialize(() async {
        final prefs = await _prefs;
        await prefs.remove(_storageKey);
      });

  void _validateCapacity(List<QueuedMessage> entries) {
    if (entries.length > maxMessages || _encodedSize(entries) > maxQueueBytes) {
      throw StateError('Encrypted outbox is full; send or remove queued messages before adding more.');
    }
  }

  int _encodedSize(List<QueuedMessage> entries) =>
      utf8.encode(jsonEncode(entries.map((entry) => entry.toJson()).toList())).length;

  Future<void> _save(List<QueuedMessage> entries) async {
    _validateCapacity(entries);
    final prefs = await _prefs;
    final raw = jsonEncode(entries.map((entry) => entry.toJson()).toList());
    final saved = await prefs.setString(_storageKey, raw);
    if (!saved) throw StateError('Could not persist the encrypted outbox.');
  }

  Future<void> _serialize(Future<void> Function() operation) {
    final result = _writeTail.then((_) => operation());
    _writeTail = result.catchError((Object _) {});
    return result;
  }

  bool _isAllowed(
    MessageDeliveryState current,
    MessageDeliveryState next,
  ) {
    if (current == next) return true;
    if (next == MessageDeliveryState.failed) {
      return current != MessageDeliveryState.delivered &&
          current != MessageDeliveryState.read;
    }
    if (current == MessageDeliveryState.failed) {
      return next == MessageDeliveryState.queuedLocally;
    }
    return next.index == current.index + 1;
  }
}

class QueuedMessage {
  const QueuedMessage({required this.message, required this.state});

  final EncryptedMessage message;
  final MessageDeliveryState state;

  QueuedMessage copyWith({MessageDeliveryState? state}) =>
      QueuedMessage(message: message, state: state ?? this.state);

  Map<String, Object> toJson() => {
        'id': message.id,
        'conversationId': message.conversationId,
        'senderId': message.senderId,
        'recipientId': message.recipientId,
        'ciphertext': base64Encode(message.ciphertext),
        'nonce': base64Encode(message.nonce),
        'keyId': message.keyId,
        'createdAt': message.createdAt.toIso8601String(),
        'state': state.name,
      };

  factory QueuedMessage.fromJson(Map<String, dynamic> json) {
    final stateName = json['state'] as String;
    final state = MessageDeliveryState.values.firstWhere(
      (value) => value.name == stateName,
      orElse: () => throw FormatException('Unknown delivery state: $stateName'),
    );
    return QueuedMessage(
      message: EncryptedMessage(
        id: json['id'] as String,
        conversationId: json['conversationId'] as String,
        senderId: json['senderId'] as String,
        recipientId: json['recipientId'] as String,
        ciphertext: base64Decode(json['ciphertext'] as String),
        nonce: base64Decode(json['nonce'] as String),
        keyId: json['keyId'] as String,
        createdAt: DateTime.parse(json['createdAt'] as String),
      ),
      state: state,
    );
  }
}
