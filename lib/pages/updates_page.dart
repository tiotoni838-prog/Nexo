import 'package:flutter/foundation.dart';
import 'package:material_ui/material_ui.dart';
import 'package:package_info_plus/package_info_plus.dart';
import 'package:url_launcher/url_launcher.dart';

import '../domain/app_release.dart';
import '../services/app_content_service.dart';
import '../services/update_prompt.dart';

class UpdatesPage extends StatefulWidget {
  const UpdatesPage({super.key});

  @override
  State<UpdatesPage> createState() => _UpdatesPageState();
}

class _UpdatesPageState extends State<UpdatesPage> {
  final _service = AppContentService();
  late Future<PackageInfo> _current;
  Future<AppRelease?>? _latest;

  @override
  void initState() {
    super.initState();
    _current = PackageInfo.fromPlatform();
    _latest = _service.fetchLatestRelease(
      platform: nexoPlatformName(defaultTargetPlatform),
    );
  }

  @override
  void dispose() {
    _service.close();
    super.dispose();
  }

  void _check() {
    setState(() {
      _latest = _service.fetchLatestRelease(
        platform: nexoPlatformName(defaultTargetPlatform),
      );
    });
  }

  @override
  Widget build(BuildContext context) => ListView(
        padding: const EdgeInsets.fromLTRB(22, 24, 22, 32),
        children: [
          Text('Actualizaciones',
              style: Theme.of(context).textTheme.headlineMedium?.copyWith(
                    fontWeight: FontWeight.w800,
                  )),
          const SizedBox(height: 5),
          const Text('Tú decides cuándo instalar una nueva versión.',
              style: TextStyle(color: Colors.blueGrey)),
          const SizedBox(height: 22),
          FutureBuilder<PackageInfo>(
            future: _current,
            builder: (context, snapshot) => Card(
              color: Colors.white,
              child: Padding(
                padding: const EdgeInsets.all(18),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    const Icon(Icons.verified_outlined,
                        color: Color(0xFF4268F5), size: 32),
                    const SizedBox(height: 10),
                    const Text('Tu versión instalada',
                        style: TextStyle(fontWeight: FontWeight.bold)),
                    Text(
                      snapshot.hasData
                          ? '${snapshot.data!.version}+${snapshot.data!.buildNumber}'
                          : 'Comprobando...',
                      style: const TextStyle(
                          fontSize: 22, fontWeight: FontWeight.w800),
                    ),
                    const SizedBox(height: 8),
                    const Text(
                      'Las actualizaciones son opcionales. Si eliges quedarte, podrás seguir usando tu versión actual.',
                      style:
                          TextStyle(color: Colors.blueGrey, height: 1.4),
                    ),
                  ],
                ),
              ),
            ),
          ),
          const SizedBox(height: 12),
          Row(
            mainAxisAlignment: MainAxisAlignment.end,
            children: [
              TextButton.icon(
                onPressed: _check,
                icon: const Icon(Icons.refresh_rounded),
                label: const Text('Comprobar de nuevo'),
              ),
            ],
          ),
          if (_latest != null)
            FutureBuilder<AppRelease?>(
              future: _latest,
              builder: (context, snapshot) {
                if (snapshot.connectionState != ConnectionState.done) {
                  return const Padding(
                    padding: EdgeInsets.all(24),
                    child: Center(child: CircularProgressIndicator()),
                  );
                }
                if (snapshot.hasError) {
                  return const _UpdateMessage(
                    icon: Icons.cloud_off_rounded,
                    title: 'No se pudo comprobar',
                    detail:
                        'Comprueba tu conexión e inténtalo de nuevo.',
                  );
                }
                final release = snapshot.data;
                if (release == null) {
                  return const _UpdateMessage(
                    icon: Icons.info_outline_rounded,
                    title: 'No hay versiones publicadas',
                    detail: 'Vuelve a comprobar más adelante.',
                  );
                }
                return FutureBuilder<PackageInfo>(
                  future: _current,
                  builder: (context, infoSnapshot) {
                    if (!infoSnapshot.hasData) {
                      return const LinearProgressIndicator();
                    }
                    final info = infoSnapshot.data!;
                    final currentBuild = int.tryParse(info.buildNumber) ?? 0;
                    final newer = isReleaseNewer(
                      release,
                      currentVersion: info.version,
                      currentBuild: currentBuild,
                    );
                    if (!newer) {
                      return _UpdateMessage(
                        icon: Icons.check_circle_outline_rounded,
                        title: 'Ya tienes la última versión',
                        detail:
                            'La versión ${release.version} está instalada.',
                      );
                    }
                    return Card(
                      color: Colors.white,
                      child: Padding(
                        padding: const EdgeInsets.all(18),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.stretch,
                          children: [
                            Text('Disponible: ${release.version}',
                                style: const TextStyle(
                                    fontSize: 19,
                                    fontWeight: FontWeight.bold)),
                            const SizedBox(height: 8),
                            Text(release.releaseNotes),
                            const SizedBox(height: 10),
                            Text(
                              'Origen de la actualización: ${release.source ?? 'Fuente no indicada'}',
                              style: Theme.of(context).textTheme.bodySmall?.copyWith(
                                    color: Colors.blueGrey,
                                  ),
                            ),
                            const SizedBox(height: 14),
                            FilledButton.icon(
                              onPressed: () => launchUrl(
                                Uri.parse(release.downloadUrl),
                                mode: LaunchMode.externalApplication,
                              ),
                              icon: const Icon(Icons.download_rounded),
                              label: const Text('Descargar actualización'),
                            ),
                          ],
                        ),
                      ),
                    );
                  },
                );
              },
            ),
        ],
      );
}

class _UpdateMessage extends StatelessWidget {
  const _UpdateMessage({
    required this.icon,
    required this.title,
    required this.detail,
  });

  final IconData icon;
  final String title;
  final String detail;

  @override
  Widget build(BuildContext context) => Container(
        padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 38),
        decoration: BoxDecoration(
            color: Colors.white, borderRadius: BorderRadius.circular(22)),
        child: Column(
          children: [
            Icon(icon, size: 42, color: const Color(0xFF7182B7)),
            const SizedBox(height: 14),
            Text(title,
                style:
                    const TextStyle(fontSize: 17, fontWeight: FontWeight.w700)),
            const SizedBox(height: 7),
            Text(detail,
                textAlign: TextAlign.center,
                style: const TextStyle(
                    color: Colors.blueGrey, height: 1.4)),
          ],
        ),
      );
}
