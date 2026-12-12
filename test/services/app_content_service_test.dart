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

  test('checks the public GitHub release when the content API is not configured', () async {
    final client = MockClient((request) async {
      expect(request.url.toString(),
          'https://api.github.com/repos/tiotoni838-prog/Nexo/releases/tags/nexo-red-latest');
      expect(request.headers['User-Agent'], 'NEXO-RED-App');
      return http.Response(
        jsonEncode({
          'body': 'Descarga NEXO RED.\\nNEXO_RED_VERSION=0.3.0\\nNEXO_RED_BUILD=3',
          'published_at': '2026-12-12T22:00:00Z',
          'assets': [
            {
              'name': 'NEXO-RED-Android.apk',
              'browser_download_url':
                  'https://github.com/tiotoni838-prog/Nexo/releases/download/nexo-red-latest/NEXO-RED-Android.apk',
            },
          ],
        }),
        200,
      );
    });
    final service = AppContentService(client: client, baseUrl: '');

    expect(service.isConfigured, isFalse);
    expect(await service.fetchNews(), isEmpty);
    final release = await service.fetchLatestRelease(platform: 'android');
    expect(release?.version, '0.3.0');
    expect(release?.buildNumber, 3);
    expect(release?.downloadUrl,
        'https://github.com/tiotoni838-prog/Nexo/releases/download/nexo-red-latest/NEXO-RED-Android.apk');
    service.close();
  });

  test('does not offer an unsigned iOS release from public GitHub assets', () async {
    final client = MockClient((request) async {
      fail('iOS must not request an unsigned public installer.');
    });
    final service = AppContentService(client: client, baseUrl: '');
    expect(await service.fetchLatestRelease(platform: 'ios'), isNull);
    service.close();
  });
}
