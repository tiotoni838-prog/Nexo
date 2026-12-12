import 'dart:convert';

import 'package:http/http.dart' as http;

import '../domain/app_news_item.dart';
import '../domain/app_release.dart';

class AppContentService {
  AppContentService({http.Client? client, String? baseUrl})
      : _client = client ?? http.Client(),
        _baseUrl = (baseUrl ?? const String.fromEnvironment('NEXO_API_BASE_URL'))
            .trim().replaceFirst(RegExp(r'/+$'), '');

  static const _githubLatestRelease =
      'https://api.github.com/repos/tiotoni838-prog/Nexo/releases/tags/nexo-red-latest';

  static const _releaseAssets = <String, String>{
    'android': 'NEXO-RED-Android.apk',
    'windows': 'nexo-red-windows-setup.exe',
    'linux': 'nexo-red-linux-amd64.deb',
    'macos': 'nexo-red-macos.dmg',
    'web': 'nexo-red-web.zip',
  };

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
    if (!isConfigured) return _fetchPublicGitHubRelease(platform);
    final response = await _client
        .get(_endpoint('app/manifest', {'platform': platform}))
        .timeout(const Duration(seconds: 12));
    if (response.statusCode == 404) {
      return _fetchPublicGitHubRelease(platform);
    }
    if (response.statusCode != 200) {
      throw Exception('Release service returned HTTP ${response.statusCode}.');
    }
    final decoded = jsonDecode(response.body);
    if (decoded is! Map<String, dynamic>) {
      throw const FormatException('Invalid release manifest response.');
    }
    return AppRelease.fromJson(decoded);
  }

  Future<AppRelease?> _fetchPublicGitHubRelease(String platform) async {
    final expectedAsset = _releaseAssets[platform];
    if (expectedAsset == null) return null;

    final response = await _client.get(
      Uri.parse(_githubLatestRelease),
      headers: const {
        'Accept': 'application/vnd.github+json',
        'X-GitHub-Api-Version': '2022-11-28',
        'User-Agent': 'NEXO-RED-App',
      },
    ).timeout(const Duration(seconds: 12));
    if (response.statusCode == 404) return null;
    if (response.statusCode != 200) {
      throw Exception(
        'GitHub release service returned HTTP ${response.statusCode}.',
      );
    }

    final decoded = jsonDecode(response.body);
    if (decoded is! Map<String, dynamic>) {
      throw const FormatException('Invalid GitHub release response.');
    }
    final body = decoded['body'];
    if (body is! String) {
      throw const FormatException('GitHub release notes are missing.');
    }

    final version = RegExp(r'^NEXO_RED_VERSION=(\d+\.\d+\.\d+)
        .firstMatch(body)
        ?.group(1);
    final build = int.tryParse(
      RegExp(r'^NEXO_RED_BUILD=(\d+).firstMatch(body)?.group(1) ?? '',
    );
    if (version == null || build == null || build < 1) {
      throw const FormatException(
        'GitHub release is missing NEXO version metadata.',
      );
    }

    final assets = decoded['assets'];
    if (assets is! List) {
      throw const FormatException('GitHub release assets are missing.');
    }
    final asset = assets.whereType<Map<String, dynamic>>().firstWhere(
          (item) => item['name'] == expectedAsset,
          orElse: () => <String, dynamic>{},
        );
    final downloadUrl = asset['browser_download_url'];
    if (downloadUrl is! String || downloadUrl.isEmpty) return null;

    final published = decoded['published_at'];
    final publishedAt =
        published is String ? DateTime.tryParse(published) : null;
    final cleanNotes = body
        .replaceAll(RegExp(r'^NEXO_RED_(?:VERSION|BUILD)=.*\n?', multiLine: true), '')
        .trim();

    return AppRelease.fromJson({
      'version': version,
      'buildNumber': build,
      'downloadUrl': downloadUrl,
      'releaseNotes': cleanNotes,
      if (publishedAt != null) 'publishedAt': publishedAt.toUtc().toIso8601String(),
    });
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
, multiLine: true)
        .firstMatch(body)
        ?.group(1);
    final build = int.tryParse(
      RegExp(r'^NEXO_RED_BUILD=(\d+)$').firstMatch(body)?.group(1) ?? '',
    );
    if (version == null || build == null || build < 1) {
      throw const FormatException(
        'GitHub release is missing NEXO version metadata.',
      );
    }

    final assets = decoded['assets'];
    if (assets is! List) {
      throw const FormatException('GitHub release assets are missing.');
    }
    final asset = assets.whereType<Map<String, dynamic>>().firstWhere(
          (item) => item['name'] == expectedAsset,
          orElse: () => <String, dynamic>{},
        );
    final downloadUrl = asset['browser_download_url'];
    if (downloadUrl is! String || downloadUrl.isEmpty) return null;

    final published = decoded['published_at'];
    final publishedAt =
        published is String ? DateTime.tryParse(published) : null;
    final cleanNotes = body
        .replaceAll(RegExp(r'^NEXO_RED_(?:VERSION|BUILD)=.*\n?'), '')
        .trim();

    return AppRelease.fromJson({
      'version': version,
      'buildNumber': build,
      'downloadUrl': downloadUrl,
      'releaseNotes': cleanNotes,
      if (publishedAt != null) 'publishedAt': publishedAt.toUtc().toIso8601String(),
    });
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
, multiLine: true).firstMatch(body)?.group(1) ?? '',
    );
    if (version == null || build == null || build < 1) {
      throw const FormatException(
        'GitHub release is missing NEXO version metadata.',
      );
    }

    final assets = decoded['assets'];
    if (assets is! List) {
      throw const FormatException('GitHub release assets are missing.');
    }
    final asset = assets.whereType<Map<String, dynamic>>().firstWhere(
          (item) => item['name'] == expectedAsset,
          orElse: () => <String, dynamic>{},
        );
    final downloadUrl = asset['browser_download_url'];
    if (downloadUrl is! String || downloadUrl.isEmpty) return null;

    final published = decoded['published_at'];
    final publishedAt =
        published is String ? DateTime.tryParse(published) : null;
    final cleanNotes = body
        .replaceAll(RegExp(r'^NEXO_RED_(?:VERSION|BUILD)=.*\n?'), '')
        .trim();

    return AppRelease.fromJson({
      'version': version,
      'buildNumber': build,
      'downloadUrl': downloadUrl,
      'releaseNotes': cleanNotes,
      if (publishedAt != null) 'publishedAt': publishedAt.toUtc().toIso8601String(),
    });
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
, multiLine: true)
        .firstMatch(body)
        ?.group(1);
    final build = int.tryParse(
      RegExp(r'^NEXO_RED_BUILD=(\d+)$').firstMatch(body)?.group(1) ?? '',
    );
    if (version == null || build == null || build < 1) {
      throw const FormatException(
        'GitHub release is missing NEXO version metadata.',
      );
    }

    final assets = decoded['assets'];
    if (assets is! List) {
      throw const FormatException('GitHub release assets are missing.');
    }
    final asset = assets.whereType<Map<String, dynamic>>().firstWhere(
          (item) => item['name'] == expectedAsset,
          orElse: () => <String, dynamic>{},
        );
    final downloadUrl = asset['browser_download_url'];
    if (downloadUrl is! String || downloadUrl.isEmpty) return null;

    final published = decoded['published_at'];
    final publishedAt =
        published is String ? DateTime.tryParse(published) : null;
    final cleanNotes = body
        .replaceAll(RegExp(r'^NEXO_RED_(?:VERSION|BUILD)=.*\n?'), '')
        .trim();

    return AppRelease.fromJson({
      'version': version,
      'buildNumber': build,
      'downloadUrl': downloadUrl,
      'releaseNotes': cleanNotes,
      if (publishedAt != null) 'publishedAt': publishedAt.toUtc().toIso8601String(),
    });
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
