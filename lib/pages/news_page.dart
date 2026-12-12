import 'package:material_ui/material_ui.dart';
import 'package:url_launcher/url_launcher.dart';

import '../domain/app_news_item.dart';
import '../services/app_content_service.dart';

class NewsPage extends StatefulWidget {
  const NewsPage({super.key});

  @override
  State<NewsPage> createState() => _NewsPageState();
}

class _NewsPageState extends State<NewsPage> {
  final _service = AppContentService();
  late Future<List<AppNewsItem>> _news;

  @override
  void initState() {
    super.initState();
    _news = _service.fetchNews();
  }

  @override
  void dispose() {
    _service.close();
    super.dispose();
  }

  void _refresh() => setState(() => _news = _service.fetchNews());

  @override
  Widget build(BuildContext context) => ListView(
        padding: const EdgeInsets.fromLTRB(22, 24, 22, 32),
        children: [
          Text('Noticias de NEXO RED',
              style: Theme.of(context).textTheme.headlineMedium?.copyWith(
                    fontWeight: FontWeight.w800,
                  )),
          const SizedBox(height: 5),
          const Text('Novedades, anuncios y lo que viene.',
              style: TextStyle(color: Colors.blueGrey)),
          const SizedBox(height: 22),
          Row(
            children: [
              const Expanded(
                child: Text('Centro de noticias',
                    style:
                        TextStyle(fontSize: 19, fontWeight: FontWeight.bold)),
              ),
              IconButton(
                onPressed: _refresh,
                tooltip: 'Actualizar noticias',
                icon: const Icon(Icons.refresh_rounded),
              ),
            ],
          ),
          FutureBuilder<List<AppNewsItem>>(
            future: _news,
            builder: (context, snapshot) {
              if (snapshot.connectionState != ConnectionState.done) {
                return const Padding(
                  padding: EdgeInsets.all(32),
                  child: Center(child: CircularProgressIndicator()),
                );
              }
              if (snapshot.hasError) {
                return const _NewsEmpty(
                  icon: Icons.wifi_off_rounded,
                  title: 'Noticias no disponibles',
                  detail:
                      'No se pudo conectar con el servicio de noticias. Inténtalo de nuevo cuando tengas conexión.',
                );
              }
              final items = snapshot.data ?? const <AppNewsItem>[];
              if (items.isEmpty) {
                return _NewsEmpty(
                  icon: Icons.campaign_outlined,
                  title: 'Todavía no hay noticias',
                  detail: _service.isConfigured
                      ? 'Cuando se publique un anuncio aparecerá aquí.'
                      : 'El canal oficial de noticias se activará al conectar el servicio de NEXO RED.',
                );
              }
              return Column(
                children: items.map((item) {
                  return Card(
                    clipBehavior: Clip.antiAlias,
                    color: Colors.white,
                    margin: const EdgeInsets.only(bottom: 14),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        if (item.imageUrl != null)
                          Image.network(
                            item.imageUrl!,
                            height: 190,
                            fit: BoxFit.cover,
                            errorBuilder: (_, __, ___) => const SizedBox(
                              height: 70,
                              child: Center(
                                child: Icon(Icons.image_not_supported_outlined),
                              ),
                            ),
                          ),
                        Padding(
                          padding: const EdgeInsets.all(16),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                item.category.toUpperCase(),
                                style: const TextStyle(
                                  color: Color(0xFF4268F5),
                                  fontSize: 11,
                                  fontWeight: FontWeight.bold,
                                  letterSpacing: 1,
                                ),
                              ),
                              const SizedBox(height: 7),
                              Text(item.title,
                                  style: const TextStyle(
                                      fontSize: 18,
                                      fontWeight: FontWeight.bold)),
                              const SizedBox(height: 8),
                              Text(item.body,
                                  style: const TextStyle(height: 1.5)),
                              const SizedBox(height: 10),
                              Text(
                                item.publishedAt
                                    .toLocal()
                                    .toString()
                                    .split('.')
                                    .first,
                                style: const TextStyle(
                                    color: Colors.blueGrey, fontSize: 12),
                              ),
                              if (item.actionUrl != null) ...[
                                const SizedBox(height: 10),
                                Align(
                                  alignment: Alignment.centerLeft,
                                  child: TextButton.icon(
                                    onPressed: () => launchUrl(
                                      Uri.parse(item.actionUrl!),
                                      mode: LaunchMode.externalApplication,
                                    ),
                                    icon: const Icon(Icons.open_in_new_rounded),
                                    label: const Text('Más información'),
                                  ),
                                ),
                              ],
                            ],
                          ),
                        ),
                      ],
                    ),
                  );
                }).toList(),
              );
            },
          ),
        ],
      );
}

class _NewsEmpty extends StatelessWidget {
  const _NewsEmpty({
    required this.icon,
    required this.title,
    required this.detail,
  });

  final IconData icon;
  final String title;
  final String detail;

  @override
  Widget build(BuildContext context) => Container(
        width: double.infinity,
        padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 38),
        decoration: BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.circular(22),
        ),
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
