import 'dart:convert';

import 'package:shared_preferences/shared_preferences.dart';

import '../domain/contact.dart';

/// Local-only contact address book. Records are not authenticated or synced.
class ContactStore {
  ContactStore({SharedPreferences? preferences})
      : _preferencesOverride = preferences;

  static const _storageKey = 'nexo_red.contacts.v1';
  final SharedPreferences? _preferencesOverride;
  SharedPreferences? _preferences;
  Future<void> _writeTail = Future<void>.value();

  Future<SharedPreferences> get _prefs async {
    final override = _preferencesOverride;
    if (override != null) return override;
    return _preferences ??= await SharedPreferences.getInstance();
  }

  Future<List<NexoContact>> getAll() async {
    final raw = (await _prefs).getString(_storageKey);
    if (raw == null || raw.isEmpty) return const [];
    final decoded = jsonDecode(raw);
    if (decoded is! List) {
      throw const FormatException('Invalid contacts storage.');
    }
    final contacts = decoded
        .map((entry) {
          if (entry is! Map) {
            throw const FormatException('Invalid contact entry.');
          }
          return NexoContact.fromJson(Map<String, Object?>.from(entry));
        })
        .toList(growable: false);
    return List.unmodifiable(contacts);
  }

  Future<void> add(NexoContact contact) => _serialize(() async {
        _validate(contact);
        final prefs = await _prefs;
        final contacts = (await _readAll(prefs)).toList();
        if (contacts.any((item) => item.peerId == contact.peerId)) {
          throw StateError('This contact address already exists.');
        }
        contacts.add(contact);
        await _writeAll(contacts, prefs);
      });

  Future<void> update(NexoContact contact) => _serialize(() async {
        _validate(contact);
        final prefs = await _prefs;
        final contacts = (await _readAll(prefs)).toList();
        final index =
            contacts.indexWhere((item) => item.peerId == contact.peerId);
        if (index < 0) throw StateError('Contact not found.');
        contacts[index] = contact;
        await _writeAll(contacts, prefs);
      });

  Future<void> remove(String peerId) => _serialize(() async {
        final prefs = await _prefs;
        final contacts = (await _readAll(prefs))
            .where((item) => item.peerId != peerId)
            .toList();
        await _writeAll(contacts, prefs);
      });

  Future<List<NexoContact>> _readAll(SharedPreferences prefs) async {
    final raw = prefs.getString(_storageKey);
    if (raw == null || raw.isEmpty) return const [];
    final decoded = jsonDecode(raw);
    if (decoded is! List) {
      throw const FormatException('Invalid contacts storage.');
    }
    return decoded.map((entry) {
      if (entry is! Map) {
        throw const FormatException('Invalid contact entry.');
      }
      return NexoContact.fromJson(Map<String, Object?>.from(entry));
    }).toList();
  }

  Future<void> _writeAll(
    List<NexoContact> contacts,
    SharedPreferences prefs,
  ) async {
    final saved = await prefs.setString(
      _storageKey,
      jsonEncode(contacts.map((contact) => contact.toJson()).toList()),
    );
    if (!saved) throw StateError('Could not save contacts.');
  }

  void _validate(NexoContact contact) {
    if (contact.peerId.trim().isEmpty || contact.peerId.length > 160) {
      throw ArgumentError('Contact address must contain 1 to 160 characters.');
    }
    if (contact.displayName.trim().isEmpty ||
        contact.displayName.length > 40) {
      throw ArgumentError('Contact name must contain 1 to 40 characters.');
    }
  }

  Future<T> _serialize<T>(Future<T> Function() operation) {
    final result = _writeTail.then((_) => operation());
    _writeTail = result.then<void>((_) {}).catchError((Object _) {});
    return result;
  }
}
