import 'dart:convert';

import 'package:shared_preferences/shared_preferences.dart';

import '../domain/message_envelope.dart';

enum InboxInsertResult { inserted, duplicate, wrongRecipient }

/// Temporary local inbox for versioned encrypted message envelopes.
///
/// Sender IDs and transport peer IDs are metadata only until a separate
/// cryptographic identity layer authenticates them.
class MessageInboxStore {
  MessageInboxStore({
    required this.localDeviceId,
    SharedPreferences? preferences,
    DateTime Function()? clock,
  })  : _preferencesOverride = preferences,
        _clock = clock ?? DateTime.now;

  static const _storageKey = 'nexo_red.encrypted_inbox.v1';
  static const maxMessages = 500;
  static const maxInboxBytes = 5 * 1024 * 1024;

  final String localDeviceId;
  final SharedPreferences? _preferencesOverride;
  final DateTime Function() _clock;
  SharedPreferences? _preferences;
  Future<void> _writeTail = Future<void>.value();

  Future<SharedPreferences> get _prefs async {
    final override = _preferencesOverride;
    if (override != null) return override;
    return _preferences ??= await SharedPreferences.getInstance();
  }

  Future<List<InboxMessage>> getAll() async {
    final prefs = await _prefs;
    final raw = prefs.getString(_storageKey);
    if (raw == null || raw.isEmpty) return const [];
    final decoded = jsonDecode(raw);
    if (decoded is! List) {
      throw const FormatException('Inbox data must be a JSON list.');
    }
    return decoded
        .whereType<Map<String, dynamic>>()
        .map(InboxMessage.fromJson)
        .toList(growable: false);
  }

  Future<InboxMessage?> getById(String messageId) async {
    for (final entry in await getAll()) {
      if (entry.envelope.message.id == messageId) return entry;
    }
    return null;
  }

  Future<InboxInsertResult> insert({
    required List<int> encodedEnvelope,
    required String transportPeerId,
  }) async {
    final envelope = MessageEnvelope.decode(encodedEnvelope);
    if (envelope.message.recipientId != localDeviceId) {
      return InboxInsertResult.wrongRecipient;
    }

    return _serialize(() async {
      final entries = (await getAll()).toList(growable: true);
      if (entries.any((entry) => entry.envelope.message.id == envelope.message.id)) {
        return InboxInsertResult.duplicate;
      }
      final currentBytes = entries.fold<int>(
        0,
        (total, entry) => total + entry.envelope.encode().length,
      );
      if (entries.length >= maxMessages ||
          currentBytes + envelope.encode().length > maxInboxBytes) {
        throw StateError('Inbox storage limit reached; export or remove messages before continuing.');
      }
      entries.add(InboxMessage(
        envelope: envelope,
        transportPeerId: transportPeerId,
        receivedAt: _clock().toUtc(),
      ));
      final prefs = await _prefs;
      final raw = jsonEncode(entries.map((entry) => entry.toJson()).toList());
      if (!await prefs.setString(_storageKey, raw)) {
        throw StateError('Could not persist the encrypted inbox.');
      }
      return InboxInsertResult.inserted;
    });
  }

  Future<void> remove(String messageId) => _serialize(() async {
        final entries = (await getAll()).toList(growable: true)
          ..removeWhere((entry) => entry.envelope.message.id == messageId);
        final prefs = await _prefs;
        final raw = jsonEncode(entries.map((entry) => entry.toJson()).toList());
        if (!await prefs.setString(_storageKey, raw)) {
          throw StateError('Could not update the encrypted inbox.');
        }
      });

  Future<void> _serialize<T>(Future<T> Function() operation) {
    final result = _writeTail.then((_) => operation());
    _writeTail = result.then<void>((_) {}, onError: (Object _, StackTrace __) {});
    return result;
  }
}

class InboxMessage {
  const InboxMessage({
    required this.envelope,
    required this.transportPeerId,
    required this.receivedAt,
  });

  final MessageEnvelope envelope;
  final String transportPeerId;
  final DateTime receivedAt;

  Map<String, Object?> toJson() => {
        'envelope': base64Encode(envelope.encode()),
        'transportPeerId': transportPeerId,
        'receivedAt': receivedAt.toUtc().toIso8601String(),
      };

  factory InboxMessage.fromJson(Map<String, dynamic> json) => InboxMessage(
        envelope: MessageEnvelope.decode(
          base64Decode(json['envelope'] as String),
        ),
        transportPeerId: json['transportPeerId'] as String,
        receivedAt: DateTime.parse(json['receivedAt'] as String).toUtc(),
      );
}
