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
    RegExp(r'^\d+\.\d+\.\d+(?:-[0-9A-Za-z.-]+)?(?:\+[0-9A-Za-z.-]+)?$')
        .hasMatch(value);

int compareVersions(String left, String right) {
  final leftParts = _parseVersion(left);
  final rightParts = _parseVersion(right);

  for (var i = 0; i < 3; i++) {
    final result = leftParts.core[i].compareTo(rightParts.core[i]);
    if (result != 0) return result;
  }

  final a = leftParts.prerelease;
  final b = rightParts.prerelease;
  if (a.isEmpty && b.isEmpty) return 0;
  if (a.isEmpty) return 1;
  if (b.isEmpty) return -1;

  for (var i = 0; i < a.length && i < b.length; i++) {
    final leftId = a[i];
    final rightId = b[i];
    if (leftId == rightId) continue;
    final leftNumeric = int.tryParse(leftId);
    final rightNumeric = int.tryParse(rightId);
    if (leftNumeric != null && rightNumeric != null) {
      return leftNumeric.compareTo(rightNumeric);
    }
    if (leftNumeric != null) return -1;
    if (rightNumeric != null) return 1;
    return leftId.compareTo(rightId);
  }
  return a.length.compareTo(b.length);
}

({List<int> core, List<String> prerelease}) _parseVersion(String value) {
  final withoutBuildMetadata = value.split('+').first;
  final pieces = withoutBuildMetadata.split('-');
  final core = pieces.first.split('.').map(int.parse).toList();
  final prerelease =
      pieces.length > 1 ? pieces.sublist(1).join('-').split('.') : <String>[];
  return (core: core, prerelease: prerelease);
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
