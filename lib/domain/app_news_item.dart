class AppNewsItem {
  const AppNewsItem({
    required this.id,
    required this.title,
    required this.body,
    required this.publishedAt,
    this.imageUrl,
    this.actionUrl,
    this.expiresAt,
    this.category = 'Novedad',
  });

  final String id;
  final String title;
  final String body;
  final String category;
  final String? imageUrl;
  final String? actionUrl;
  final DateTime publishedAt;
  final DateTime? expiresAt;

  bool isVisibleAt(DateTime now) =>
      !publishedAt.isAfter(now) &&
      (expiresAt == null || expiresAt!.isAfter(now));

  factory AppNewsItem.fromJson(Map<String, dynamic> json) {
    final id = _requiredText(json, 'id');
    final title = _requiredText(json, 'title');
    final body = _requiredText(json, 'body');
    final publishedAt = DateTime.tryParse(_requiredText(json, 'publishedAt'));
    if (publishedAt == null) {
      throw const FormatException('publishedAt must be an ISO-8601 date.');
    }
    final expiresText = json['expiresAt'];
    final expiresAt = expiresText == null
        ? null
        : DateTime.tryParse(expiresText as String);
    if (expiresText != null && expiresAt == null) {
      throw const FormatException('expiresAt must be an ISO-8601 date or null.');
    }
    return AppNewsItem(
      id: id,
      title: title,
      body: body,
      category: (json['category'] as String?) ?? 'Novedad',
      imageUrl: _optionalHttpUrl(json['imageUrl']),
      actionUrl: _optionalHttpUrl(json['actionUrl']),
      publishedAt: publishedAt.toUtc(),
      expiresAt: expiresAt?.toUtc(),
    );
  }
}

String _requiredText(Map<String, dynamic> json, String key) {
  final value = json[key];
  if (value is! String || value.trim().isEmpty || value.length > 12000) {
    throw FormatException('Invalid $key in news item.');
  }
  return value.trim();
}

String? _optionalHttpUrl(dynamic value) {
  if (value == null || value == '') return null;
  if (value is! String) throw const FormatException('URL must be a string.');
  final uri = Uri.tryParse(value);
  if (uri == null || !uri.hasAuthority ||
      (uri.scheme != 'https' && uri.scheme != 'http')) {
    throw const FormatException('Only HTTP(S) URLs are allowed.');
  }
  return uri.toString();
}
