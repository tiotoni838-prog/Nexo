import 'dart:convert';

import 'package:http/http.dart' as http;

import '../domain/app_news_item.dart';
import '../domain/app_release.dart';

class AppContentService {
  AppContentService({http.Client? client, String? baseUrl})
      : _client = client ?? http.Client(),
        _baseUrl = (baseUrl ?? const String.fromEnvironment('NEXO_API_BASE_URL'))
            .trim().replaceFirst(RegExp(r'/+$'), '');

  final http.Client _client;
  final String _baseUrl;

  bool get isConfigured => _baseUrl.isNotEmpty;

  Uri _endpoint(String path, [Map<String, String>? query]) {
    final base = Uri.parse(_baseUrl);
    return base.replace(
      path: '${base.path}/v1/$path'.replaceAll(RegExp(r'/+'), '/'),
      queryParameters: query,
    );
  }

  Future<AppRelease?> fetchLatestRelease({required String platform}) async {
    if (!isConfigured) return null;
    final response = await _client
        .get(_endpoint('app/manifest', {'platform': platform}))
        .timeout(const Duration(seconds: 12));
    if (response.statusCode == 404) return null;
    if (response.statusCode != 200) {
      throw Exception('Release service returned HTTP ${response.statusCode}.');
    }
    final decoded = jsonDecode(response.body);
    if (decoded is! Map<String, dynamic>) {
      throw const FormatException('Invalid release manifest response.');
    }
    return AppRelease.fromJson(decoded);
  }

  Future<List<AppNewsItem>> fetchNews() async {
    if (!isConfigured) return const [];
    final response = await _client
        .get(_endpoint('news'))
        .timeout(const Duration(seconds: 12));
    if (response.statusCode != 200) {
      throw Exception('News service returned HTTP ${response.statusCode}.');
    }
    final decoded = jsonDecode(response.body);
    if (decoded is! Map<String, dynamic> || decoded['items'] is! List) {
      throw const FormatException('Invalid news feed response.');
    }
    final now = DateTime.now().toUtc();
    final items = (decoded['items'] as List)
        .map((item) {
          if (item is! Map<String, dynamic>) {
            throw const FormatException('Invalid news item.');
          }
          return AppNewsItem.fromJson(item);
        })
        .where((item) => item.isVisibleAt(now))
        .toList()
      ..sort((a, b) => b.publishedAt.compareTo(a.publishedAt));
    return items;
  }

  void close() => _client.close();
}
