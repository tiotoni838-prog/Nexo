/// A locally saved contact record.
///
/// [peerId] is an address supplied by the user, not proof of identity.
/// A contact remains unverified until a future authenticated key exchange.
class NexoContact {
  const NexoContact({
    required this.peerId,
    required this.displayName,
    required this.addedAt,
    this.isVerified = false,
  });

  final String peerId;
  final String displayName;
  final DateTime addedAt;
  final bool isVerified;

  NexoContact copyWith({String? displayName, bool? isVerified}) =>
      NexoContact(
        peerId: peerId,
        displayName: displayName ?? this.displayName,
        addedAt: addedAt,
        isVerified: isVerified ?? this.isVerified,
      );

  Map<String, Object?> toJson() => {
        'peerId': peerId,
        'displayName': displayName,
        'addedAt': addedAt.toUtc().toIso8601String(),
        'isVerified': isVerified,
      };

  factory NexoContact.fromJson(Map<String, Object?> json) {
    final peerId = json['peerId'];
    final displayName = json['displayName'];
    final addedAt = json['addedAt'];
    final isVerified = json['isVerified'];
    if (peerId is! String ||
        displayName is! String ||
        addedAt is! String ||
        (isVerified != null && isVerified is! bool)) {
      throw const FormatException('Invalid contact record.');
    }
    final parsedDate = DateTime.tryParse(addedAt);
    if (parsedDate == null) {
      throw const FormatException('Invalid contact timestamp.');
    }
    return NexoContact(
      peerId: peerId,
      displayName: displayName,
      addedAt: parsedDate.toUtc(),
      isVerified: isVerified as bool? ?? false,
    );
  }
}
