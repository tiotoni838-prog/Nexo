import 'package:flutter/foundation.dart';
import 'package:material_ui/material_ui.dart';
import 'package:package_info_plus/package_info_plus.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:url_launcher/url_launcher.dart';

import '../domain/app_release.dart';
import 'app_content_service.dart';

Future<void> checkForOptionalUpdate(BuildContext context) async {
  final service = AppContentService();
  try {
    if (!context.mounted) return;
    final info = await PackageInfo.fromPlatform();
    final release = await service.fetchLatestRelease(
      platform: nexoPlatformName(defaultTargetPlatform),
    );
    if (!context.mounted || release == null) return;
    final currentBuild = int.tryParse(info.buildNumber) ?? 0;
    final newer = compareVersions(release.version, info.version) > 0 ||
        (release.version == info.version && release.buildNumber > currentBuild);
    if (!newer) return;
    final preferences = await SharedPreferences.getInstance();
    final releaseKey = '${release.version}+${release.buildNumber}';
    if (preferences.getString('dismissed_release_version') == releaseKey ||
        !context.mounted) {
      return;
    }
    final choice = await showDialog<bool>(
      context: context,
      barrierDismissible: true,
      builder: (dialogContext) => AlertDialog(
        icon: const Icon(Icons.system_update_alt_rounded, size: 34),
        title: Text('NEXO RED ${release.version} está disponible'),
        content: SingleChildScrollView(
          child: Text(release.releaseNotes.isEmpty
              ? 'Hay una nueva versión disponible. Puedes actualizar ahora o seguir usando tu versión actual.'
              : '${release.releaseNotes}\\n\\nOrigen: ${release.source ?? 'Fuente no indicada'}'),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(dialogContext, false),
            child: const Text('Quedarme con esta versión'),
          ),
          FilledButton.icon(
            onPressed: () => Navigator.pop(dialogContext, true),
            icon: const Icon(Icons.download_rounded),
            label: const Text('Actualizar'),
          ),
        ],
      ),
    );
    if (choice == false) {
      await preferences.setString('dismissed_release_version', releaseKey);
    } else if (choice == true) {
      await launchUrl(
        Uri.parse(release.downloadUrl),
        mode: LaunchMode.externalApplication,
      );
    }
  } catch (_) {
    // Update checks are optional and must never block normal app startup.
  } finally {
    service.close();
  }
}

String nexoPlatformName(TargetPlatform platform) {
  if (kIsWeb) return 'web';
  switch (platform) {
    case TargetPlatform.android:
      return 'android';
    case TargetPlatform.iOS:
      return 'ios';
    case TargetPlatform.windows:
      return 'windows';
    case TargetPlatform.linux:
      return 'linux';
    case TargetPlatform.macOS:
      return 'macos';
    case TargetPlatform.fuchsia:
      return 'other';
  }
}
