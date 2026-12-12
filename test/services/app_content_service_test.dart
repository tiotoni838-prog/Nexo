import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:nexo_red/services/app_content_service.dart';

void main() {
  test('loads visible news and excludes scheduled or expired items', () async {
    final client = MockClient((request) async {
      expect(request.url.path, '/v1/news');
      return http.Response(
        jsonEncode({
          'items': [
            {
              'id': 'visible',
              'title': 'Visible',
              'body': 'Published',
              'publishedAt': '2026-12-12T00:00:00Z',
              'expiresAt': null,
            },
            {
              'id': 'scheduled',
              'title': 'Scheduled',
              'body': 'Future',
              'publishedAt': '2099-01-01T00:00:00Z',
              'expiresAt': null,
            },
            {
              'id': 'expired',
              'title': 'Expired',
              'body': 'Past expiry',
              'publishedAt': '2026-12-01T00:00:00Z',
              'expiresAt': '2026-12-02T00:00:00Z',
            },
          ],
        }),
        200,
      );
    });
    final service = AppContentService(
      client: client,
      baseUrl: 'https://content.example.test',
    );

    final items = await service.fetchNews();

    expect(items.map((item) => item.id), ['visible']);
    service.close();
  });

  test('requests a release manifest for the requested platform', () async {
    final client = MockClient((request) async {
      expect(request.url.path, '/v1/app/manifest');
      expect(request.url.queryParameters['platform'], 'android');
      return http.Response(
        jsonEncode({
          'version': '0.2.0',
          'buildNumber': 2,
          'downloadUrl': 'https://downloads.example.test/nexo.apk',
          'releaseNotes': 'Actualización',
        }),
        200,
      );
    });
    final service = AppContentService(
      client: client,
      baseUrl: 'https://content.example.test',
    );

    final release = await service.fetchLatestRelease(platform: 'android');

    expect(release?.version, '0.2.0');
    expect(release?.buildNumber, 2);
    service.close();
  });

  test('keeps app startup independent when API is not configured', () async {
    final service = AppContentService(baseUrl: '');

    expect(service.isConfigured, isFalse);
    expect(await service.fetchNews(), isEmpty);
    expect(await service.fetchLatestRelease(platform: 'ios'), isNull);
    service.close();
  });
}
