import 'package:flutter_test/flutter_test.dart';
import 'package:nexo_red/domain/app_news_item.dart';
import 'package:nexo_red/domain/app_release.dart';

void main() {
  group('AppNewsItem', () {
    final now = DateTime.utc(2026, 12, 12, 12);
    test('keeps an announcement without expiry visible', () {
      final item = AppNewsItem.fromJson({
        'id': 'news-1', 'title': 'Novedad', 'body': 'Texto del anuncio',
        'publishedAt': '2026-12-12T10:00:00Z', 'expiresAt': null,
      });
      expect(item.isVisibleAt(now), isTrue);
    });
    test('hides scheduled and expired announcements', () {
      final scheduled = AppNewsItem(id: 'scheduled', title: 'Programada',
        body: 'Aún no', publishedAt: now.add(const Duration(hours: 1)));
      final expired = AppNewsItem(id: 'expired', title: 'Caducada',
        body: 'Ya no', publishedAt: now.subtract(const Duration(days: 2)),
        expiresAt: now);
      expect(scheduled.isVisibleAt(now), isFalse);
      expect(expired.isVisibleAt(now), isFalse);
    });
    test('rejects non-HTTPS image links', () {
      expect(() => AppNewsItem.fromJson({
        'id': 'news-2', 'title': 'Insegura', 'body': 'Texto',
        'publishedAt': now.toIso8601String(),
        'imageUrl': 'javascript:alert(1)',
      }), throwsFormatException);
    });
  });

  group('AppRelease', () {
    test('accepts a valid HTTPS release manifest', () {
      final release = AppRelease.fromJson({
        'version': '1.2.0', 'buildNumber': 12,
        'downloadUrl': 'https://downloads.example.com/nexo.apk',
        'releaseNotes': 'Correcciones',
      });
      expect(release.version, '1.2.0');
      expect(isReleaseNewer(release, currentVersion: '1.1.9',
        currentBuild: 11), isTrue);
    });
    test('detects a newer build of the same version', () {
      const release = AppRelease(version: '1.2.0', buildNumber: 13,
        downloadUrl: 'https://downloads.example.com/nexo.apk',
        releaseNotes: '');
      expect(isReleaseNewer(release, currentVersion: '1.2.0',
        currentBuild: 12), isTrue);
    });
    test('does not offer an older release', () {
      const release = AppRelease(version: '1.2.0', buildNumber: 12,
        downloadUrl: 'https://downloads.example.com/nexo.apk',
        releaseNotes: '');
      expect(isReleaseNewer(release, currentVersion: '1.2.0',
        currentBuild: 12), isFalse);
    });
    test('orders prereleases below stable releases', () {
      expect(compareVersions('2.0.0-beta.2', '2.0.0-beta.10'), lessThan(0));
      expect(compareVersions('2.0.0-alpha', '2.0.0-beta'), lessThan(0));
      expect(compareVersions('2.0.0-rc.1', '2.0.0'), lessThan(0));
      expect(compareVersions('2.0.0', '2.0.0-rc.9'), greaterThan(0));
    });
    test('ignores build metadata when comparing precedence', () {
      expect(compareVersions('1.4.0+build.12', '1.4.0+build.13'), 0);
    });
    test('rejects malformed version identifiers', () {
      expect(() => AppRelease.fromJson({
        'version': '1.2', 'buildNumber': 12,
        'downloadUrl': 'https://downloads.example.com/nexo.apk',
        'releaseNotes': '',
      }), throwsFormatException);
    });
    test('rejects non-HTTPS download URLs', () {
      expect(() => AppRelease.fromJson({
        'version': '1.2.0', 'buildNumber': 12,
        'downloadUrl': 'http://downloads.example.com/nexo.apk',
        'releaseNotes': '',
      }), throwsFormatException);
    });
  });
}
