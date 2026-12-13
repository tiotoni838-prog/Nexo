class AppRelease {
  const AppRelease({
    required this.version,
    required this.buildNumber,
    required this.downloadUrl,
    required this.releaseNotes,
    this.publishedAt,
    this.source,
  });

  final String version;
  final int buildNumber;
  final String downloadUrl;
  final String releaseNotes;
  final DateTime? publishedAt;
  final String? source;

  factory AppRelease.fromJson(Map<String, dynamic> json) {
    final version = json['version'];
    final build = json['buildNumber'];
    final url = json['downloadUrl'];
    final notes = json['releaseNotes'] ?? '';
    if (version is! String || !_validVersion(version) ||
        build is! int || build < 1 ||
        url is! String || notes is! String || notes.length > 12000) {
      throw const FormatException('Invalid app release manifest.');
    }
    final uri = Uri.tryParse(url);
    if (uri == null || uri.scheme != 'https' || !uri.hasAuthority) {
      throw const FormatException('Release downloadUrl must use HTTPS.');
    }
    final source = json['source'];
    if (source != null && (source is! String || source.length > 200)) {
      throw const FormatException('Invalid release source.');
    }
    final published = json['publishedAt'];
    final publishedAt = published == null
        ? null
        : DateTime.tryParse(published as String);
    if (published != null && publishedAt == null) {
      throw const FormatException('Invalid publishedAt in release manifest.');
    }
    return AppRelease(
      version: version,
      buildNumber: build,
      downloadUrl: uri.toString(),
      releaseNotes: notes,
      publishedAt: publishedAt?.toUtc(),
      source: source as String?,
    );
  }
}

bool _validVersion(String value) =>
    RegExp(r'^\d+\.\d+\.\d+(?:[-+][0-9A-Za-z.-]+)?$').hasMatch(value);

int compareVersions(String left, String right) {
  List<int> parts(String value) => value
      .split(RegExp(r'[-+]'))
      .first
      .split('.')
      .map(int.parse)
      .toList();
  final a = parts(left);
  final b = parts(right);
  for (var i = 0; i < 3; i++) {
    final result = a[i].compareTo(b[i]);
    if (result != 0) return result;
  }
  return 0;
}

bool isReleaseNewer(
  AppRelease release, {
  required String currentVersion,
  required int currentBuild,
}) {
  final comparison = compareVersions(release.version, currentVersion);
  return comparison > 0 ||
      (comparison == 0 && release.buildNumber > currentBuild);
}
