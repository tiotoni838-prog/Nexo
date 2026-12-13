import 'dart:async';

import 'package:material_ui/material_ui.dart';
import 'package:flutter/services.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:flutter_webrtc/flutter_webrtc.dart';
import 'package:uuid/uuid.dart';

import 'domain/contact.dart';
import 'domain/device_identity.dart';
import 'services/nearby_discovery_controller_stub.dart'
    if (dart.library.io) 'services/nearby_discovery_controller.dart' as nearby_platform;
import 'storage/contact_store.dart';
import 'storage/device_identity_store.dart';
import 'storage/message_inbox_store.dart';
import 'pages/news_page.dart';
import 'pages/updates_page.dart';
import 'services/update_prompt.dart';
import 'services/nearby_call_coordinator_stub.dart'
    if (dart.library.io) 'services/nearby_call_coordinator.dart' as call_platform;

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await NexoAppearance.load();
  runApp(const NexoRedApp());
}

class NexoWallpaperTheme {
  const NexoWallpaperTheme({
    required this.name,
    required this.description,
    required this.primary,
    required this.background,
    required this.surface,
    required this.indicator,
    this.dark = false,
  });

  final String name;
  final String description;
  final Color primary;
  final Color background;
  final Color surface;
  final Color indicator;
  final bool dark;
}

class NexoAppearance {
  static const _wallpaperKey = 'nexo_red.appearance.wallpaper.v1';
  static final ValueNotifier<int> wallpaperIndex = ValueNotifier<int>(0);

  static const wallpapers = <NexoWallpaperTheme>[
    NexoWallpaperTheme(
      name: 'Brisa verde',
      description: 'Un fondo claro, fresco y tranquilo.',
      primary: Color(0xFF087E70),
      background: Color(0xFFF2F8F6),
      surface: Color(0xFFFFFFFF),
      indicator: Color(0xFFD9F1EA),
    ),
    NexoWallpaperTheme(
      name: 'Océano',
      description: 'Azules suaves con un estilo limpio.',
      primary: Color(0xFF28649A),
      background: Color(0xFFF1F6FB),
      surface: Color(0xFFFFFFFF),
      indicator: Color(0xFFDCEBFA),
    ),
    NexoWallpaperTheme(
      name: 'Lavanda',
      description: 'Un tono violeta suave y elegante.',
      primary: Color(0xFF7655A6),
      background: Color(0xFFF7F4FB),
      surface: Color(0xFFFFFFFF),
      indicator: Color(0xFFEAE1F6),
    ),
    NexoWallpaperTheme(
      name: 'Atardecer',
      description: 'Un fondo cálido con tonos rosados.',
      primary: Color(0xFFB65D62),
      background: Color(0xFFFBF4F2),
      surface: Color(0xFFFFFFFF),
      indicator: Color(0xFFF7E2DE),
    ),
    NexoWallpaperTheme(
      name: 'Negro puro',
      description: 'Negro AMOLED para reducir la luz de la pantalla.',
      primary: Color(0xFF8AB4F8),
      background: Color(0xFF000000),
      surface: Color(0xFF101010),
      indicator: Color(0xFF202B3A),
      dark: true,
    ),
    NexoWallpaperTheme(
      name: 'Grafito',
      description: 'Oscuro elegante con superficies de carbón.',
      primary: Color(0xFF9BA9C5),
      background: Color(0xFF111318),
      surface: Color(0xFF1C2028),
      indicator: Color(0xFF303847),
      dark: true,
    ),
    NexoWallpaperTheme(
      name: 'Medianoche azul',
      description: 'Azul profundo para usar de noche.',
      primary: Color(0xFF82B1FF),
      background: Color(0xFF07111F),
      surface: Color(0xFF101F33),
      indicator: Color(0xFF1D3554),
      dark: true,
    ),
    NexoWallpaperTheme(
      name: 'Rojo',
      description: 'Rojo intenso con una interfaz clara.',
      primary: Color(0xFFB3261E),
      background: Color(0xFFFFF5F4),
      surface: Color(0xFFFFFFFF),
      indicator: Color(0xFFF8DEDC),
    ),
    NexoWallpaperTheme(
      name: 'Dorado',
      description: 'Tonos cálidos dorados y crema.',
      primary: Color(0xFF8A6200),
      background: Color(0xFFFAF7EF),
      surface: Color(0xFFFFFFFF),
      indicator: Color(0xFFF1E4BE),
    ),
    NexoWallpaperTheme(
      name: 'Turquesa',
      description: 'Turquesa brillante y fresco.',
      primary: Color(0xFF006B68),
      background: Color(0xFFF0FAF9),
      surface: Color(0xFFFFFFFF),
      indicator: Color(0xFFCDEDEA),
    ),
  ];

  static NexoWallpaperTheme get current =>
      wallpapers[wallpaperIndex.value];

  static Future<void> load() async {
    final preferences = await SharedPreferences.getInstance();
    final saved = preferences.getInt(_wallpaperKey) ?? 0;
    wallpaperIndex.value =
        saved >= 0 && saved < wallpapers.length ? saved : 0;
  }

  static Future<void> setWallpaper(int index) async {
    if (index < 0 || index >= wallpapers.length) {
      throw RangeError.index(index, wallpapers, 'index');
    }
    final preferences = await SharedPreferences.getInstance();
    final saved = await preferences.setInt(_wallpaperKey, index);
    if (!saved) {
      throw StateError('No se pudo guardar el fondo seleccionado.');
    }
    wallpaperIndex.value = index;
  }
}

class NexoRedApp extends StatelessWidget {
  const NexoRedApp({super.key});

  @override
  Widget build(BuildContext context) => ValueListenableBuilder<int>(
        valueListenable: NexoAppearance.wallpaperIndex,
        builder: (context, index, _) {
          final wallpaper = NexoAppearance.wallpapers[index];
          final radius = BorderRadius.circular(18);
          return MaterialApp(
            title: 'NEXO RED',
            debugShowCheckedModeBanner: false,
            theme: ThemeData(
              useMaterial3: true,
              brightness: wallpaper.dark ? Brightness.dark : Brightness.light,
              colorScheme: ColorScheme.fromSeed(
                brightness: wallpaper.dark ? Brightness.dark : Brightness.light,
                seedColor: wallpaper.primary,
                surface: wallpaper.surface,
              ),
              scaffoldBackgroundColor: wallpaper.background,
              appBarTheme: AppBarTheme(
                backgroundColor: wallpaper.background,
                surfaceTintColor: Colors.transparent,
                elevation: 0,
                scrolledUnderElevation: 0,
                titleTextStyle: TextStyle(
                  color: wallpaper.primary,
                  fontSize: 20,
                  fontWeight: FontWeight.w800,
                ),
              ),
              cardTheme: CardThemeData(
                color: wallpaper.surface,
                elevation: 0,
                margin: const EdgeInsets.only(bottom: 10),
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(22),
                ),
              ),
              navigationBarTheme: NavigationBarThemeData(
                backgroundColor: wallpaper.surface,
                indicatorColor: wallpaper.indicator,
                elevation: 0,
              ),
              inputDecorationTheme: InputDecorationTheme(
                filled: true,
                fillColor: wallpaper.background,
                border: OutlineInputBorder(
                  borderRadius: radius,
                  borderSide: BorderSide.none,
                ),
                enabledBorder: OutlineInputBorder(
                  borderRadius: radius,
                  borderSide: BorderSide.none,
                ),
                focusedBorder: OutlineInputBorder(
                  borderRadius: radius,
                  borderSide: BorderSide(
                    color: wallpaper.primary,
                    width: 1.4,
                  ),
                ),
              ),
              filledButtonTheme: FilledButtonThemeData(
                style: FilledButton.styleFrom(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 18,
                    vertical: 14,
                  ),
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(16),
                  ),
                ),
              ),
            ),
            home: const HomeShell(),
          );
        },
      );
}

class HomeShell extends StatefulWidget {
  const HomeShell({super.key});
  @override
  State<HomeShell> createState() => _HomeShellState();
}

class _HomeShellState extends State<HomeShell> with WidgetsBindingObserver {
  int selected = 0;
  Timer? _updateTimer;
  bool _checkingUpdate = false;
  static const pages = [
    ChatsPage(),
    CallsPage(),
    ContactsPage(),
    NetworkPage(),
    NewsPage(),
    UpdatesPage(),
    SettingsPage(),
  ];
  static const labels = [
    'Chats',
    'Llamadas',
    'Contactos',
    'Red',
    'Noticias',
    'Actualizar',
    'Ajustes',
  ];
  static const icons = [
    Icons.chat_bubble_rounded,
    Icons.call_rounded,
    Icons.people_alt_rounded,
    Icons.hub_rounded,
    Icons.campaign_rounded,
    Icons.system_update_alt_rounded,
    Icons.settings_rounded,
  ];

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    WidgetsBinding.instance.addPostFrameCallback((_) => _checkForUpdates());
    _updateTimer = Timer.periodic(
      const Duration(hours: 1),
      (_) => _checkForUpdates(),
    );
  }

  Future<void> _checkForUpdates() async {
    if (_checkingUpdate || !mounted) { return; }
    _checkingUpdate = true;
    try {
      await checkForOptionalUpdate(context);
    } finally {
      _checkingUpdate = false;
    }
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      _checkForUpdates();
    }
  }

  @override
  void dispose() {
    _updateTimer?.cancel();
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final wide = MediaQuery.sizeOf(context).width >= 760;
    return Scaffold(
      body: SafeArea(child: Row(children: [
        if (wide) NavigationRail(
          selectedIndex: selected,
          onDestinationSelected: (v) => setState(() => selected = v),
          labelType: NavigationRailLabelType.all,
          destinations: List.generate(labels.length, (i) => NavigationRailDestination(icon: Icon(icons[i]), label: Text(labels[i]))),
        ),
        Expanded(child: pages[selected]),
      ])),
      appBar: wide ? null : AppBar(
        title: Text(labels[selected]),
        actions: [
          IconButton(
            tooltip: 'Actualizaciones',
            onPressed: () => setState(() => selected = 5),
            icon: const Icon(Icons.system_update_alt_rounded),
          ),
          IconButton(
            tooltip: 'Ajustes',
            onPressed: () => setState(() => selected = 6),
            icon: const Icon(Icons.settings_rounded),
          ),
        ],
      ),
      bottomNavigationBar: wide ? null : NavigationBar(
        selectedIndex: selected < 5 ? selected : 0,
        onDestinationSelected: (v) => setState(() => selected = v),
        destinations: List.generate(5, (i) => NavigationDestination(icon: Icon(icons[i]), label: labels[i])),
      ),
    );
  }
}

class PageFrame extends StatelessWidget {
  final String title, subtitle;
  final Widget child;
  const PageFrame({super.key, required this.title, required this.subtitle, required this.child});

  @override
  Widget build(BuildContext context) {
    final primary = Theme.of(context).colorScheme.primary;
    return ListView(
      padding: const EdgeInsets.fromLTRB(18, 18, 18, 32),
      children: [
        Container(
          clipBehavior: Clip.antiAlias,
          decoration: BoxDecoration(
            gradient: LinearGradient(
              begin: Alignment.topLeft,
              end: Alignment.bottomRight,
              colors: [primary, Color.lerp(primary, Colors.black, 0.28)!],
            ),
            borderRadius: BorderRadius.circular(28),
            boxShadow: [
              BoxShadow(
                color: primary.withValues(alpha: 0.20),
                blurRadius: 24,
                offset: const Offset(0, 10),
              ),
            ],
          ),
          child: Stack(
            children: [
              Positioned(
                right: -34,
                top: -48,
                child: Container(
                  width: 170,
                  height: 170,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    border: Border.all(color: Colors.white.withValues(alpha: 0.10), width: 24),
                  ),
                ),
              ),
              Padding(
                padding: const EdgeInsets.fromLTRB(22, 22, 22, 24),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Container(
                          width: 38,
                          height: 38,
                          decoration: BoxDecoration(
                            color: Colors.white.withValues(alpha: 0.16),
                            borderRadius: BorderRadius.circular(13),
                          ),
                          child: const Icon(Icons.hub_rounded, color: Colors.white, size: 22),
                        ),
                        const SizedBox(width: 10),
                        const Text(
                          'NEXO RED',
                          style: TextStyle(color: Colors.white, fontSize: 13, fontWeight: FontWeight.w900, letterSpacing: 2.2),
                        ),
                        const Spacer(),
                        Icon(Icons.auto_awesome_rounded, color: Colors.white.withValues(alpha: 0.8), size: 19),
                      ],
                    ),
                    const SizedBox(height: 24),
                    Text(
                      title,
                      style: const TextStyle(color: Colors.white, fontSize: 30, height: 1.05, fontWeight: FontWeight.w900, letterSpacing: -0.8),
                    ),
                    const SizedBox(height: 7),
                    Text(
                      subtitle,
                      style: TextStyle(color: Colors.white.withValues(alpha: 0.88), fontSize: 13, height: 1.4),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 22),
        child,
      ],
    );
  }
}

class ChatsPage extends StatefulWidget {
  const ChatsPage({super.key});

  @override
  State<ChatsPage> createState() => _ChatsPageState();
}

class _ChatsPageState extends State<ChatsPage> {
  late Future<List<InboxMessage>> _messages;
  late Future<DeviceIdentity> _identity;

  @override
  void initState() {
    super.initState();
    _identity = DeviceIdentityStore().getOrCreate();
    _messages = _loadMessages();
  }

  Future<List<InboxMessage>> _loadMessages() async {
    final identity = await DeviceIdentityStore().getOrCreate();
    return MessageInboxStore(localDeviceId: identity.deviceId).getAll();
  }

  void _refresh() => setState(() => _messages = _loadMessages());

  @override
  Widget build(BuildContext context) => PageFrame(
        title: 'Chats',
        subtitle: 'Tus mensajes y conversaciones.',
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            _MyNexoCodeCard(identity: _identity),
            const SizedBox(height: 14),
            const NoticeCard(),
            const SizedBox(height: 22),
            Row(
              children: [
                const Expanded(
                  child: Text('Tus conversaciones', style: TextStyle(fontSize: 20, fontWeight: FontWeight.bold)),
                ),
                IconButton(
                  tooltip: 'Actualizar',
                  onPressed: _refresh,
                  icon: const Icon(Icons.refresh_rounded),
                ),
              ],
            ),
            const SizedBox(height: 8),
            FutureBuilder<List<InboxMessage>>(
              future: _messages,
              builder: (context, snapshot) {
                if (snapshot.connectionState != ConnectionState.done) {
                  return const Center(child: Padding(
                    padding: EdgeInsets.all(28),
                    child: CircularProgressIndicator(),
                  ));
                }
                if (snapshot.hasError) {
                  return EmptyPanel(
                    icon: Icons.error_outline_rounded,
                    title: 'No se pudo cargar la bandeja',
                    detail: snapshot.error.toString(),
                  );
                }
                final messages = snapshot.data ?? const <InboxMessage>[];
                if (messages.isEmpty) {
                  return const EmptyPanel(
                    icon: Icons.forum_outlined,
                    title: 'Todavía no hay mensajes',
                    detail: 'Cuando recibas un sobre cifrado por una conexión cercana, aparecerá aquí.',
                  );
                }
                return Column(
                  children: messages.reversed.map((entry) => Card(
                    color: Theme.of(context).colorScheme.surface,
                    child: ListTile(
                      leading: const CircleAvatar(
                        child: Icon(Icons.lock_outline_rounded),
                      ),
                      title: const Text('Sobre cifrado recibido'),
                      subtitle: Text(
                        'ID: ${entry.envelope.message.id}\n'
                        'Remitente sin verificar · ${entry.envelope.message.ciphertext.length} bytes',
                      ),
                      isThreeLine: true,
                      trailing: const Icon(Icons.chevron_right_rounded),
                    ),
                  )).toList(),
                );
              },
            ),
            const SizedBox(height: 8),
            Text(
              'Los sobres se conservan cifrados. El contenido no se muestra hasta integrar y verificar el cifrado de extremo a extremo.',
              style: TextStyle(fontSize: 12, color: Theme.of(context).colorScheme.onSurfaceVariant, height: 1.4),
            ),
          ],
        ),
      );
}

class _MyNexoCodeCard extends StatelessWidget {
  const _MyNexoCodeCard({required this.identity});

  final Future<DeviceIdentity> identity;

  @override
  Widget build(BuildContext context) => Card(
        elevation: 0,
        color: Theme.of(context).colorScheme.secondaryContainer,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: FutureBuilder<DeviceIdentity>(
            future: identity,
            builder: (context, snapshot) {
              if (snapshot.connectionState != ConnectionState.done) {
                return const ListTile(
                  contentPadding: EdgeInsets.zero,
                  leading: CircularProgressIndicator(),
                  title: Text('Creando tu código NEXO...'),
                );
              }
              if (snapshot.hasError) {
                return ListTile(
                  contentPadding: EdgeInsets.zero,
                  leading: const Icon(Icons.error_outline_rounded),
                  title: const Text('No se pudo generar tu código'),
                  subtitle: Text(snapshot.error.toString()),
                );
              }
              final device = snapshot.data!;
              return Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Icon(Icons.qr_code_2_rounded, color: Theme.of(context).colorScheme.primary),
                      SizedBox(width: 9),
                      Expanded(
                        child: Text(
                          'Tu código de NEXO RED',
                          style: TextStyle(fontWeight: FontWeight.w800, fontSize: 16),
                        ),
                      ),
                      Chip(label: Text('Activo')),
                    ],
                  ),
                  const SizedBox(height: 8),
                  Text(
                    device.displayName,
                    style: TextStyle(color: Theme.of(context).colorScheme.onSecondaryContainer),
                  ),
                  const SizedBox(height: 8),
                  SelectableText(
                    device.deviceId,
                    style: TextStyle(
                      fontSize: 13,
                      letterSpacing: 0.3,
                      fontWeight: FontWeight.w700,
                      color: Theme.of(context).colorScheme.onSecondaryContainer,
                    ),
                  ),
                  const SizedBox(height: 10),
                  SizedBox(
                    width: double.infinity,
                    child: OutlinedButton.icon(
                      onPressed: () async {
                        final messenger = ScaffoldMessenger.of(context);
                        await Clipboard.setData(
                          ClipboardData(text: device.deviceId),
                        );
                        if (!context.mounted) return;
                        messenger.showSnackBar(
                          const SnackBar(content: Text('Tu código NEXO se copió.')),
                        );
                      },
                      icon: const Icon(Icons.copy_rounded),
                      label: const Text('Copiar mi código'),
                    ),
                  ),
                  Text(
                    'Comparte este código con alguien para identificar tu dispositivo. Por ahora no es una cuenta verificada ni permite enviar mensajes por sí solo.',
                    style: TextStyle(fontSize: 11, color: Theme.of(context).colorScheme.onSecondaryContainer, height: 1.35),
                  ),
                ],
              );
            },
          ),
        ),
      );
}

class CallsPage extends StatefulWidget {
  const CallsPage({super.key});

  @override
  State<CallsPage> createState() => _CallsPageState();
}

class _CallsPageState extends State<CallsPage> {
  nearby_platform.NearbyDiscoveryController? _nearby;
  call_platform.NearbyCallCoordinator? _coordinator;
  StreamSubscription<dynamic>? _peersSubscription;
  StreamSubscription<dynamic>? _requestsSubscription;
  StreamSubscription<dynamic>? _statesSubscription;
  StreamSubscription<dynamic>? _callsSubscription;
  final Set<String> _connectedPeerIds = {};
  final Set<String> _pinDialogs = {};
  final RTCVideoRenderer _localRenderer = RTCVideoRenderer();
  final RTCVideoRenderer _remoteRenderer = RTCVideoRenderer();
  List<dynamic> _peers = [];
  String _status = 'Preparando la identidad de este dispositivo...';
  bool _busy = false;
  bool _microphoneEnabled = true;
  bool _cameraEnabled = true;
  bool _renderersReady = false;
  String? _incomingDialogCallId;

  @override
  void initState() {
    super.initState();
    _initializeCalls();
  }

  Future<void> _initializeCalls() async {
    try {
      await _localRenderer.initialize();
      await _remoteRenderer.initialize();
      if (!mounted) return;
      setState(() => _renderersReady = true);
      final identity = await DeviceIdentityStore().getOrCreate();
      if (!mounted) return;
      final nearby = nearby_platform.NearbyDiscoveryController(
        localPeerId: identity.deviceId,
        displayName: identity.displayName,
      );
      final coordinator = call_platform.NearbyCallCoordinator(
        nearby: nearby,
        localDeviceId: identity.deviceId,
      );
      _nearby = nearby;
      _coordinator = coordinator;
      coordinator.start();
      _peersSubscription = nearby.discoveredPeers.listen((peers) {
        if (mounted) setState(() => _peers = List<dynamic>.from(peers));
      });
      _requestsSubscription = nearby.connectionRequests.listen(_showConnectionRequest);
      _statesSubscription = nearby.peerStates.listen(_handlePeerState);
      _callsSubscription = coordinator.events.listen(_handleCallEvent);
      if (mounted) {
        setState(() => _status = 'Listo. Busca dispositivos y conecta uno antes de llamar.');
      }
    } catch (error) {
      if (mounted) setState(() => _status = 'No se pudo preparar llamadas: $error');
    }
  }

  Future<void> _startDiscovery() async {
    final nearby = _nearby;
    if (nearby == null || _busy) return;
    setState(() {
      _busy = true;
      _status = 'Solicitando permisos y buscando dispositivos cercanos...';
    });
    try {
      await nearby.start();
      if (mounted) setState(() => _status = 'Búsqueda activa. El otro dispositivo también debe buscar.');
    } catch (error) {
      if (mounted) setState(() => _status = 'No se pudo iniciar Nearby: $error');
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _showConnectionRequest(dynamic request) async {
    if (!mounted) return;
    final nearby = _nearby;
    if (nearby == null) return;
    final accepted = await showDialog<bool>(
      context: context,
      barrierDismissible: false,
      builder: (dialogContext) => AlertDialog(
        title: const Text('Solicitud de conexión'),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Text('Dispositivo: ${request.peer.displayName}'),
            const SizedBox(height: 12),
            const Text('Compara este PIN con el que aparece en el otro dispositivo.'),
            const SizedBox(height: 12),
            SelectableText(
              request.authenticationPin,
              style: const TextStyle(fontSize: 28, fontWeight: FontWeight.bold, letterSpacing: 4),
            ),
          ],
        ),
        actions: [
          TextButton(onPressed: () => Navigator.pop(dialogContext, false), child: const Text('Rechazar')),
          FilledButton(onPressed: () => Navigator.pop(dialogContext, true), child: const Text('PIN coincide')),
        ],
      ),
    );
    if (!mounted) return;
    if (accepted == true) {
      await nearby.acceptConnection(request.peer.id);
    } else {
      await nearby.rejectConnection(request.peer.id);
    }
  }

  void _handlePeerState(dynamic update) {
    if (!mounted) return;
    final peerId = update.peer.id as String;
    final state = update.state.name as String;
    setState(() {
      if (state == 'connected') {
        _connectedPeerIds.add(peerId);
        _pinDialogs.remove(peerId);
        _status = 'Sesión Nearby conectada con ${update.peer.displayName}; identidad NEXO aún pendiente.';
      } else if (state == 'disconnected') {
        _connectedPeerIds.remove(peerId);
        _pinDialogs.remove(peerId);
        _status = 'Se desconectó ${update.peer.displayName}.';
      } else if (state == 'authenticating') {
        _status = 'Compara el PIN de seguridad con ${update.peer.displayName}.';
      }
    });
    if (state == 'authenticating' && _pinDialogs.add(peerId)) {
      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (!mounted) return;
        showDialog<void>(
          context: context,
          builder: (dialogContext) => AlertDialog(
            title: const Text('Verificación de seguridad'),
            content: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Text('Compara este PIN con ${update.peer.displayName}.'),
                const SizedBox(height: 12),
                SelectableText(
                  update.sasPin ?? 'PIN negociándose',
                  style: const TextStyle(fontSize: 28, fontWeight: FontWeight.bold, letterSpacing: 4),
                ),
              ],
            ),
            actions: [FilledButton(onPressed: () => Navigator.pop(dialogContext), child: const Text('Entendido'))],
          ),
        ).then((_) => _pinDialogs.remove(peerId));
      });
    }
  }

  void _handleCallEvent(dynamic event) {
    if (!mounted) return;
    if (event.error != null) {
      setState(() => _status = 'Error de llamada: ${event.error}');
      return;
    }
    if (event.incomingOffer != null) {
      _showIncomingCall(event.incomingOffer);
      return;
    }
    setState(() => _status = event.status ?? _status);
    _syncRenderers();
  }

  Future<void> _showIncomingCall(dynamic offer) async {
    if (!mounted || _incomingDialogCallId == offer.callId) return;
    _incomingDialogCallId = offer.callId as String;
    final accepted = await showDialog<bool>(
      context: context,
      barrierDismissible: false,
      builder: (dialogContext) => AlertDialog(
        title: const Text('Llamada entrante'),
        content: const Text('Un dispositivo cercano quiere iniciar una llamada. ¿Quieres responder?'),
        actions: [
          TextButton(onPressed: () => Navigator.pop(dialogContext, false), child: const Text('Rechazar')),
          FilledButton(onPressed: () => Navigator.pop(dialogContext, true), child: const Text('Responder')),
        ],
      ),
    );
    _incomingDialogCallId = null;
    if (!mounted) return;
    try {
      if (accepted == true) {
        await _coordinator?.acceptIncoming(offer, withVideo: true);
        _status = 'Aceptando llamada y conectando medios locales...';
      } else {
        await _coordinator?.rejectIncoming(offer);
        _status = 'Llamada rechazada.';
      }
      _syncRenderers();
    } catch (error) {
      _status = 'No se pudo procesar la llamada: $error';
    }
    if (mounted) setState(() {});
  }

  Future<void> _connect(dynamic peer) async {
    try {
      final result = await _nearby?.connect(peer);
      if (mounted) setState(() => _status = result == true
          ? 'Solicitud enviada a ${peer.displayName}. Compara el PIN en ambos dispositivos.'
          : 'No se pudo completar la solicitud de conexión.');
    } catch (error) {
      if (mounted) setState(() => _status = 'Error al conectar: $error');
    }
  }

  Future<void> _startCall(dynamic peer, {required bool video}) async {
    final coordinator = _coordinator;
    if (coordinator == null || coordinator.hasActiveCall || _busy) return;
    setState(() {
      _busy = true;
      _status = video ? 'Preparando videollamada...' : 'Preparando llamada de voz...';
    });
    try {
      await coordinator.startOutgoing(
        remoteDeviceId: peer.id as String,
        callId: const Uuid().v4(),
        withVideo: video,
      );
      _microphoneEnabled = true;
      _cameraEnabled = video;
      _syncRenderers();
      if (mounted) setState(() => _status = 'Llamando a ${peer.displayName}...');
    } catch (error) {
      if (mounted) setState(() => _status = 'No se pudo iniciar la llamada: $error');
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  void _syncRenderers() {
    if (!_renderersReady) return;
    final engine = _coordinator?.engine;
    _localRenderer.srcObject = engine?.localStream;
    _remoteRenderer.srcObject = engine?.remoteStream;
    if (mounted) setState(() {});
  }

  Future<void> _toggleMicrophone() async {
    final engine = _coordinator?.engine;
    if (engine == null) return;
    final next = !_microphoneEnabled;
    await engine.setMicrophoneEnabled(next);
    if (mounted) setState(() => _microphoneEnabled = next);
  }

  Future<void> _toggleCamera() async {
    final engine = _coordinator?.engine;
    if (engine == null) return;
    final next = !_cameraEnabled;
    await engine.setCameraEnabled(next);
    if (mounted) setState(() => _cameraEnabled = next);
  }

  Future<void> _switchCamera() async {
    try {
      await _coordinator?.engine?.switchCamera();
    } catch (error) {
      if (mounted) setState(() => _status = 'No se pudo cambiar la cámara: $error');
    }
  }

  Future<void> _hangUp() async {
    try {
      await _coordinator?.hangUp();
      if (_renderersReady) {
        _localRenderer.srcObject = null;
        _remoteRenderer.srcObject = null;
      }
      if (mounted) setState(() => _status = 'Llamada finalizada.');
    } catch (error) {
      if (mounted) setState(() => _status = 'Error al finalizar: $error');
    }
  }

  @override
  void dispose() {
    _peersSubscription?.cancel();
    _requestsSubscription?.cancel();
    _statesSubscription?.cancel();
    _callsSubscription?.cancel();
    final coordinator = _coordinator;
    final nearby = _nearby;
    if (coordinator != null) unawaited(coordinator.dispose());
    if (nearby != null) unawaited(nearby.dispose());
    unawaited(_localRenderer.dispose());
    unawaited(_remoteRenderer.dispose());
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final coordinator = _coordinator;
    final activeCall = coordinator?.hasActiveCall ?? false;
    return PageFrame(
      title: 'Llamadas',
      subtitle: 'Voz y vídeo entre dispositivos cercanos conectados.',
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  const Row(children: [
                    Icon(Icons.radar_rounded),
                    SizedBox(width: 10),
                    Expanded(child: Text('Conexión local', style: TextStyle(fontWeight: FontWeight.bold))),
                  ]),
                  const SizedBox(height: 8),
                  Text(_status, style: TextStyle(color: Theme.of(context).colorScheme.onSurfaceVariant)),
                  const SizedBox(height: 12),
                  FilledButton.icon(
                    onPressed: _busy ? null : _startDiscovery,
                    icon: const Icon(Icons.search_rounded),
                    label: const Text('Buscar dispositivos cercanos'),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 12),
          if (activeCall) ...[
            AspectRatio(
              aspectRatio: 16 / 9,
              child: ClipRRect(
                borderRadius: BorderRadius.circular(18),
                child: _renderersReady && _remoteRenderer.srcObject != null
                    ? RTCVideoView(_remoteRenderer)
                    : const ColoredBox(
                        color: Color(0xFF101820),
                        child: Center(child: Text('Esperando vídeo remoto...', style: TextStyle(color: Colors.white))),
                      ),
              ),
            ),
            const SizedBox(height: 8),
            if (_renderersReady && _localRenderer.srcObject != null)
              SizedBox(
                height: 110,
                child: Align(
                  alignment: Alignment.centerRight,
                  child: AspectRatio(aspectRatio: 4 / 3, child: RTCVideoView(_localRenderer)),
                ),
              ),
            const SizedBox(height: 12),
            Wrap(
              alignment: WrapAlignment.center,
              spacing: 10,
              children: [
                IconButton.filledTonal(
                  onPressed: _toggleMicrophone,
                  icon: Icon(_microphoneEnabled ? Icons.mic_rounded : Icons.mic_off_rounded),
                  tooltip: 'Micrófono',
                ),
                IconButton.filledTonal(
                  onPressed: _toggleCamera,
                  icon: Icon(_cameraEnabled ? Icons.videocam_rounded : Icons.videocam_off_rounded),
                  tooltip: 'Cámara',
                ),
                IconButton.filledTonal(onPressed: _switchCamera, icon: const Icon(Icons.cameraswitch_rounded), tooltip: 'Cambiar cámara'),
                IconButton.filled(
                  onPressed: _hangUp,
                  style: IconButton.styleFrom(backgroundColor: Theme.of(context).colorScheme.error, foregroundColor: Theme.of(context).colorScheme.onError),
                  icon: const Icon(Icons.call_end_rounded),
                  tooltip: 'Colgar',
                ),
              ],
            ),
          ] else ...[
            Text('Dispositivos encontrados (${_peers.length})', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 17)),
            const SizedBox(height: 8),
            if (_peers.isEmpty)
              const EmptyPanel(
                icon: Icons.devices_other_rounded,
                title: 'No hay dispositivos todavía',
                detail: 'Activa la búsqueda en ambos teléfonos. Deben estar cerca y tener una ruta de red local compatible.',
              )
            else
              ..._peers.map((peer) {
                final connected = _connectedPeerIds.contains(peer.id);
                return Card(
                  child: ListTile(
                    leading: const CircleAvatar(child: Icon(Icons.person_outline_rounded)),
                    title: Text(peer.displayName),
                    subtitle: Text(connected ? 'Sesión Nearby conectada; identidad pendiente de verificar' : 'Dispositivo cercano detectado'),
                    trailing: connected
                        ? Wrap(
                            spacing: 4,
                            children: [
                              IconButton(
                                onPressed: _busy ? null : () => _startCall(peer, video: false),
                                icon: const Icon(Icons.call_rounded),
                                tooltip: 'Llamada de voz',
                              ),
                              IconButton(
                                onPressed: _busy ? null : () => _startCall(peer, video: true),
                                icon: const Icon(Icons.video_call_rounded),
                                tooltip: 'Videollamada',
                              ),
                            ],
                          )
                        : FilledButton(onPressed: () => _connect(peer), child: const Text('Conectar')),
                  ),
                );
              }),
          ],
          const SizedBox(height: 10),
          const Text(
            'Las llamadas usan ICE local, sin STUN/TURN. Se necesita una ruta IP local compatible. El PIN protege la sesión Nearby, pero todavía no vincula una clave pública a la identidad NEXO; evita tratar al dispositivo como identidad verificada.',
            style: TextStyle(fontSize: 12, height: 1.4),
          ),
        ],
      ),
    );
  }
}

class ContactsPage extends StatefulWidget {
  const ContactsPage({super.key});

  @override
  State<ContactsPage> createState() => _ContactsPageState();
}

class _ContactsPageState extends State<ContactsPage> {
  final _store = ContactStore();
  late Future<List<NexoContact>> _contacts = _store.getAll();

  void _reload() => setState(() => _contacts = _store.getAll());

  Future<void> _addContact() async {
    final name = TextEditingController();
    final peerId = TextEditingController();
    final formKey = GlobalKey<FormState>();
    final accepted = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: const Text('Añadir contacto'),
        content: Form(
          key: formKey,
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              TextFormField(
                controller: name,
                autofocus: true,
                maxLength: 40,
                decoration: const InputDecoration(labelText: 'Nombre'),
                validator: (value) =>
                    value == null || value.trim().isEmpty
                        ? 'Escribe un nombre'
                        : null,
              ),
              TextFormField(
                controller: peerId,
                maxLength: 160,
                decoration: const InputDecoration(
                  labelText: 'Identificador del contacto',
                  hintText: 'Dirección o ID compartido',
                ),
                validator: (value) =>
                    value == null || value.trim().isEmpty
                        ? 'Escribe un identificador'
                        : null,
              ),
            ],
          ),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(dialogContext, false),
            child: const Text('Cancelar'),
          ),
          FilledButton(
            onPressed: () {
              if (formKey.currentState!.validate()) {
                Navigator.pop(dialogContext, true);
              }
            },
            child: const Text('Guardar'),
          ),
        ],
      ),
    );
    if (accepted != true || !mounted) {
      name.dispose();
      peerId.dispose();
      return;
    }
    try {
      await _store.add(NexoContact(
        peerId: peerId.text.trim(),
        displayName: name.text.trim(),
        addedAt: DateTime.now().toUtc(),
      ));
      if (!mounted) { return; }
      _reload();
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Contacto guardado en este dispositivo.')),
      );
    } catch (error) {
      if (!mounted) { return; }
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('No se pudo guardar: $error')),
      );
    } finally {
      name.dispose();
      peerId.dispose();
    }
  }

  Future<void> _removeContact(NexoContact contact) async {
    await _store.remove(contact.peerId);
    if (mounted) { _reload(); }
  }

  @override
  Widget build(BuildContext context) => PageFrame(
        title: 'Contactos',
        subtitle: 'Tu agenda local de NEXO RED.',
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            FilledButton.icon(
              onPressed: _addContact,
              icon: const Icon(Icons.person_add_alt_1_rounded),
              label: const Text('Añadir contacto'),
            ),
            const SizedBox(height: 16),
            FutureBuilder<List<NexoContact>>(
              future: _contacts,
              builder: (context, snapshot) {
                if (snapshot.connectionState != ConnectionState.done) {
                  return const Center(
                    child: Padding(
                      padding: EdgeInsets.all(30),
                      child: CircularProgressIndicator(),
                    ),
                  );
                }
                if (snapshot.hasError) {
                  return EmptyPanel(
                    icon: Icons.error_outline_rounded,
                    title: 'No se pudieron cargar los contactos',
                    detail: snapshot.error.toString(),
                  );
                }
                final contacts = snapshot.data ?? const <NexoContact>[];
                if (contacts.isEmpty) {
                  return const EmptyPanel(
                    icon: Icons.people_outline,
                    title: 'Todavía no tienes contactos',
                    detail:
                        'Pulsa Añadir contacto. Escribe el nombre y pega el ID que te compartió esa persona. Por ahora solo se guarda en este teléfono; todavía no envía invitaciones ni inicia chats.',
                  );
                }
                return Column(
                  children: contacts
                      .map((contact) => Card(
                            color: Theme.of(context).colorScheme.surface,
                            child: ListTile(
                              leading: const CircleAvatar(
                                child: Icon(Icons.person_outline_rounded),
                              ),
                              title: Text(contact.displayName),
                              subtitle: Text(
                                contact.peerId,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                              ),
                              trailing: IconButton(
                                tooltip: 'Eliminar contacto',
                                icon: const Icon(Icons.delete_outline_rounded),
                                onPressed: () => _removeContact(contact),
                              ),
                            ),
                          ))
                      .toList(),
                );
              },
            ),
            const SizedBox(height: 12),
            Text(
              'Los contactos se guardan localmente. Su identificador todavía no está verificado criptográficamente.',
              style: TextStyle(color: Theme.of(context).colorScheme.onSurfaceVariant, fontSize: 12),
            ),
          ],
        ),
      );
}

class NetworkPage extends StatefulWidget {
  const NetworkPage({super.key});

  @override
  State<NetworkPage> createState() => _NetworkPageState();
}

class _NetworkPageState extends State<NetworkPage> {
  nearby_platform.NearbyDiscoveryController? _controller;
  StreamSubscription<dynamic>? _peerSubscription;
  StreamSubscription<dynamic>? _requestSubscription;
  StreamSubscription<dynamic>? _stateSubscription;
  StreamSubscription<dynamic>? _inboxSubscription;
  List<dynamic> _peers = [];
  final Map<String, String?> _pendingPins = {};
  String _status = 'Preparando identidad del dispositivo...';
  bool _busy = false;

  @override
  void initState() {
    super.initState();
    _initialize();
  }

  Future<void> _initialize() async {
    try {
      final identity = await DeviceIdentityStore().getOrCreate();
      if (!mounted) { return; }
      final controller = nearby_platform.NearbyDiscoveryController(
        localPeerId: identity.deviceId,
        displayName: identity.displayName,
      );
      _controller = controller;
      _peerSubscription = controller.discoveredPeers.listen((peers) {
        if (mounted) { setState(() => _peers = peers); }
      });
      _requestSubscription = controller.connectionRequests.listen(
        _showIncomingRequest,
      );
      _inboxSubscription = controller.inboxEvents.listen((event) {
        if (!mounted) { return; }
        setState(() {
          if (event.error != null) {
            _status = 'Se recibió un paquete cercano no válido; no se guardó.';
          } else if (event.result?.name == 'inserted') {
            _status = 'Se guardó un sobre cifrado recibido. El remitente aún no está verificado.';
          } else if (event.result?.name == 'duplicate') {
            _status = 'Se ignoró un sobre repetido.';
          } else if (event.result?.name == 'wrongRecipient') {
            _status = 'Se ignoró un sobre dirigido a otro dispositivo.';
          }
        });
      });
      _stateSubscription = controller.peerStates.listen((update) {
        if (!mounted) { return; }
        setState(() {
          if (update.state.name == 'authenticating') {
            _pendingPins[update.peer.id] = update.sasPin;
            _status = 'Verifica el PIN con el otro dispositivo.';
          } else if (update.state.name == 'connected') {
            _pendingPins.remove(update.peer.id);
            _status = 'Sesión cercana conectada con ${update.peer.displayName}.';
          } else if (update.state.name == 'disconnected') {
            _pendingPins.remove(update.peer.id);
            _status = 'La sesión cercana se desconectó.';
          }
        });
      });
      if (mounted) { setState(() => _status = 'Listo para buscar dispositivos cercanos.'); }
    } catch (error) {
      if (mounted) { setState(() => _status = 'No se pudo preparar la red: $error'); }
    }
  }

  Future<void> _startNearby() async {
    final controller = _controller;
    if (controller == null || _busy) { return; }
    setState(() {
      _busy = true;
      _status = 'Solicitando permisos y buscando dispositivos...';
    });
    try {
      await controller.start();
      if (mounted) { setState(() => _status = 'Anunciando NEXO RED y buscando conexiones Bluetooth/Wi-Fi local.'); }
    } catch (error) {
      if (mounted) { setState(() => _status = 'No se pudo iniciar la conexión cercana: $error'); }
    } finally {
      if (mounted) { setState(() => _busy = false); }
    }
  }

  Future<void> _stopNearby() async {
    final controller = _controller;
    if (controller == null) { return; }
    try {
      await controller.stop();
      if (mounted) { setState(() => _status = 'Búsqueda y anuncio detenidos.'); }
    } catch (error) {
      if (mounted) { setState(() => _status = 'Error al detener la búsqueda: $error'); }
    }
  }

  Future<void> _connect(dynamic peer) async {
    final controller = _controller;
    if (controller == null) { return; }
    setState(() => _status = 'Solicitando conexión con ${peer.displayName}...');
    try {
      final connected = await controller.connect(peer);
      if (mounted && !connected) {
        setState(() => _status = 'La conexión fue rechazada o expiró.');
      }
    } catch (error) {
      if (mounted) { setState(() => _status = 'No se pudo conectar: $error'); }
    }
  }

  Future<void> _showIncomingRequest(dynamic request) async {
    if (!mounted) { return; }
    final controller = _controller;
    if (controller == null) { return; }
    final accepted = await showDialog<bool>(
      context: context,
      barrierDismissible: false,
      builder: (dialogContext) => AlertDialog(
        title: const Text('Solicitud de conexión cercana'),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text('Dispositivo: ${request.peer.displayName}'),
            const SizedBox(height: 12),
            const Text('Compara este PIN con el que aparece en el otro dispositivo.'),
            const SizedBox(height: 12),
            Center(
              child: SelectableText(
                request.authenticationPin,
                style: const TextStyle(fontSize: 28, fontWeight: FontWeight.bold, letterSpacing: 4),
              ),
            ),
          ],
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(dialogContext, false),
            child: const Text('Rechazar'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(dialogContext, true),
            child: const Text('PIN coincide, aceptar'),
          ),
        ],
      ),
    );
    if (!mounted) { return; }
    if (accepted == true) {
      await controller.acceptConnection(request.peer.id);
    } else {
      await controller.rejectConnection(request.peer.id);
    }
  }

  @override
  void dispose() {
    _peerSubscription?.cancel();
    _requestSubscription?.cancel();
    _stateSubscription?.cancel();
    _inboxSubscription?.cancel();
    final controller = _controller;
    if (controller != null) { unawaited(controller.dispose()); }
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => PageFrame(
        title: 'Red NEXO',
        subtitle: 'Conecta dispositivos cercanos incluso sin Internet.',
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Card(
              color: Theme.of(context).colorScheme.surface,
              child: Padding(
                padding: const EdgeInsets.all(16),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    const Row(
                      children: [
                        Icon(Icons.bluetooth_searching_rounded, color: Color(0xFF4268F5)),
                        SizedBox(width: 10),
                        Expanded(child: Text('Conexión cercana', style: TextStyle(fontWeight: FontWeight.bold, fontSize: 17))),
                      ],
                    ),
                    const SizedBox(height: 12),
                    Text(_status, style: TextStyle(color: Theme.of(context).colorScheme.onSurfaceVariant, height: 1.4)),
                    const SizedBox(height: 14),
                    FilledButton.icon(
                      onPressed: _busy || _controller == null ? null : _startNearby,
                      icon: _busy
                          ? const SizedBox(width: 18, height: 18, child: CircularProgressIndicator(strokeWidth: 2))
                          : const Icon(Icons.radar_rounded),
                      label: const Text('Buscar y anunciar NEXO RED'),
                    ),
                    OutlinedButton.icon(
                      onPressed: _controller == null ? null : _stopNearby,
                      icon: const Icon(Icons.stop_circle_outlined),
                      label: const Text('Detener búsqueda'),
                    ),
                  ],
                ),
              ),
            ),
            const SizedBox(height: 16),
            Text('Dispositivos encontrados (${_peers.length})', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
            const SizedBox(height: 8),
            if (_peers.isEmpty)
              const EmptyPanel(
                icon: Icons.devices_other_rounded,
                title: 'No hay dispositivos todavía',
                detail: 'Activa la búsqueda en ambos dispositivos. Deben estar cerca o compartir una red local.',
              )
            else
              ..._peers.map((peer) => Card(
                    color: Theme.of(context).colorScheme.surface,
                    child: ListTile(
                      leading: const CircleAvatar(child: Icon(Icons.devices_rounded)),
                      title: Text(peer.displayName),
                      subtitle: Text('Detectado por ${peer.discoveredVia.name}'),
                      trailing: FilledButton(
                        onPressed: () => _connect(peer),
                        child: const Text('Conectar'),
                      ),
                    ),
                  )),
            if (_pendingPins.isNotEmpty) ...[
              const SizedBox(height: 16),
              const Text('Verificación de conexión', style: TextStyle(fontWeight: FontWeight.bold)),
              ..._pendingPins.entries.map((entry) => ListTile(
                    leading: const Icon(Icons.verified_user_outlined),
                    title: Text('PIN: ${entry.value ?? 'Negociando...'}'),
                    subtitle: const Text('Compara el PIN en ambos dispositivos antes de aceptar.'),
                  )),
            ],
            const SizedBox(height: 16),
            const NoticeCard(),
            const SizedBox(height: 8),
            Text(
              'La conexión cercana transporta datos entre dispositivos. El cifrado de extremo a extremo de NEXO RED y la identidad criptográfica aún deben añadirse antes de usarla para conversaciones privadas.',
              style: TextStyle(fontSize: 12, color: Theme.of(context).colorScheme.onSurfaceVariant, height: 1.4),
            ),
          ],
        ),
      );
}

class SettingsPage extends StatefulWidget {
  const SettingsPage({super.key});

  @override
  State<SettingsPage> createState() => _SettingsPageState();
}

class _SettingsPageState extends State<SettingsPage> {
  final _identityStore = DeviceIdentityStore();
  late Future<DeviceIdentity> _identity;

  @override
  void initState() {
    super.initState();
    _identity = _identityStore.getOrCreate();
  }

  Future<void> _editProfile() async {
    final current = await _identity;
    if (!mounted) return;
    final controller = TextEditingController(text: current.displayName);
    final formKey = GlobalKey<FormState>();
    try {
      final accepted = await showDialog<bool>(
        context: context,
        builder: (dialogContext) => AlertDialog(
          title: const Text('Editar nombre'),
          content: Form(
            key: formKey,
            child: TextFormField(
              controller: controller,
              autofocus: true,
              maxLength: 40,
              decoration: const InputDecoration(
                labelText: 'Nombre que verán otros dispositivos',
              ),
              validator: (value) =>
                  value == null || value.trim().isEmpty
                      ? 'Escribe un nombre'
                      : null,
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(dialogContext, false),
              child: const Text('Cancelar'),
            ),
            FilledButton(
              onPressed: () {
                if (formKey.currentState!.validate()) {
                  Navigator.pop(dialogContext, true);
                }
              },
              child: const Text('Guardar'),
            ),
          ],
        ),
      );
      if (accepted != true || !mounted) return;
      final updated =
          await _identityStore.updateDisplayName(controller.text);
      if (!mounted) return;
      setState(() => _identity = Future.value(updated));
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Nombre del dispositivo actualizado.')),
      );
    } catch (error) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('No se pudo actualizar el nombre: $error')),
      );
    } finally {
      controller.dispose();
    }
  }

  Future<void> _chooseWallpaper() async {
    final selected = await showModalBottomSheet<int>(
      context: context,
      showDragHandle: true,
      builder: (sheetContext) => SafeArea(
        child: ListView(
          shrinkWrap: true,
          padding: const EdgeInsets.fromLTRB(18, 8, 18, 24),
          children: [
            const Text(
              'Colores y apariencia',
              style: TextStyle(fontSize: 21, fontWeight: FontWeight.w800),
            ),
            const SizedBox(height: 5),
            Text(
              'Elige una paleta de color. El tema se aplica a las superficies y textos de toda la aplicación.',
              style: TextStyle(color: Theme.of(context).colorScheme.onSurfaceVariant, height: 1.4),
            ),
            const SizedBox(height: 14),
            for (var i = 0; i < NexoAppearance.wallpapers.length; i++)
              Builder(
                builder: (context) {
                  final wallpaper = NexoAppearance.wallpapers[i];
                  final isSelected =
                      i == NexoAppearance.wallpaperIndex.value;
                  return Card(
                    color: wallpaper.background,
                    margin: const EdgeInsets.only(bottom: 10),
                    child: ListTile(
                      onTap: () => Navigator.pop(sheetContext, i),
                      leading: Container(
                        width: 48,
                        height: 48,
                        decoration: BoxDecoration(
                          color: wallpaper.surface,
                          borderRadius: BorderRadius.circular(15),
                          border: Border.all(
                            color: wallpaper.primary.withValues(alpha: 0.16),
                          ),
                        ),
                        child: Icon(
                          Icons.wallpaper_rounded,
                          color: wallpaper.primary,
                        ),
                      ),
                      title: Text(
                        wallpaper.name,
                        style: const TextStyle(fontWeight: FontWeight.w800),
                      ),
                      subtitle: Text(wallpaper.description),
                      trailing: isSelected
                          ? Icon(Icons.check_circle, color: wallpaper.primary)
                          : const Icon(Icons.chevron_right_rounded),
                    ),
                  );
                },
              ),
          ],
        ),
      ),
    );
    if (selected == null) return;
    try {
      await NexoAppearance.setWallpaper(selected);
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(
              'Fondo ${NexoAppearance.wallpapers[selected].name} aplicado.',
            ),
          ),
        );
      }
    } catch (error) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('No se pudo guardar el fondo: $error')),
        );
      }
    }
  }

  @override
  Widget build(BuildContext context) => PageFrame(
        title: 'Ajustes',
        subtitle: 'Personaliza tu espacio y administra tu dispositivo.',
        child: Column(
          children: [
            const DeviceIdentityPanel(),
            SettingTile(
              icon: Icons.person_outline_rounded,
              title: 'Perfil',
              detail: 'Editar el nombre de tu dispositivo',
              onTap: _editProfile,
            ),
            SettingTile(
              icon: Icons.wallpaper_rounded,
              title: 'Colores y apariencia',
              detail: 'Tema actual: ${NexoAppearance.current.name}',
              onTap: _chooseWallpaper,
            ),
            const SettingTile(
              icon: Icons.lock_outline_rounded,
              title: 'Privacidad y seguridad',
              detail: 'Permisos y funciones de protección',
            ),
            const SettingTile(
              icon: Icons.storage_outlined,
              title: 'Almacenamiento',
              detail: 'Archivos y datos guardados en este dispositivo',
            ),
            const SettingTile(
              icon: Icons.notifications_outlined,
              title: 'Notificaciones',
              detail: 'Preferencias de alertas',
            ),
            const SettingTile(
              icon: Icons.info_outline_rounded,
              title: 'Acerca de NEXO RED',
              detail: 'NEXO RED · versión 0.3.0',
            ),
          ],
        ),
      );
}

class NoticeCard extends StatelessWidget {
  const NoticeCard({super.key});
  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    return Container(
      padding: const EdgeInsets.all(17),
      decoration: BoxDecoration(
        color: colors.secondaryContainer,
        borderRadius: BorderRadius.circular(20),
      ),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Icon(Icons.info_outline_rounded, color: colors.primary),
          const SizedBox(width: 12),
          Expanded(
            child: Text(
              'Versión de desarrollo: puedes buscar dispositivos cercanos y verificar el PIN de conexión. El envío de mensajes y el intercambio autenticado de claves todavía no están integrados.',
              style: TextStyle(height: 1.4, color: colors.onSecondaryContainer),
            ),
          ),
        ],
      ),
    );
  }
}

class EmptyPanel extends StatelessWidget {
  final IconData icon;
  final String title, detail;
  const EmptyPanel({super.key, required this.icon, required this.title, required this.detail});
  @override
  Widget build(BuildContext context) => Container(
    width: double.infinity,
    padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 38),
    decoration: BoxDecoration(color: Theme.of(context).colorScheme.surface, borderRadius: BorderRadius.circular(22)),
    child: Column(children: [
      Icon(icon, size: 42, color: Theme.of(context).colorScheme.primary),
      const SizedBox(height: 14),
      Text(title, style: const TextStyle(fontSize: 17, fontWeight: FontWeight.w700)),
      const SizedBox(height: 7),
      Text(detail, textAlign: TextAlign.center, style: TextStyle(color: Theme.of(context).colorScheme.onSurfaceVariant, height: 1.4)),
    ]),
  );
}

class NetworkTile extends StatelessWidget {
  final IconData icon;
  final String name, detail;
  const NetworkTile({super.key, required this.icon, required this.name, required this.detail});
  @override
  Widget build(BuildContext context) => Card(
    color: Theme.of(context).colorScheme.surface,
    child: ListTile(
      leading: CircleAvatar(backgroundColor: Theme.of(context).colorScheme.secondaryContainer, child: Icon(icon, color: Theme.of(context).colorScheme.primary)),
      title: Text(name, style: const TextStyle(fontWeight: FontWeight.bold)),
      subtitle: Text(detail),
    ),
  );
}

class SettingTile extends StatelessWidget {
  final IconData icon;
  final String title, detail;
  final VoidCallback? onTap;

  const SettingTile({
    super.key,
    required this.icon,
    required this.title,
    required this.detail,
    this.onTap,
  });

  @override
  Widget build(BuildContext context) => Card(
        child: ListTile(
          onTap: onTap,
          contentPadding: const EdgeInsets.symmetric(
            horizontal: 18,
            vertical: 5,
          ),
          leading: CircleAvatar(
            backgroundColor: Theme.of(context).colorScheme.secondaryContainer,
            child: Icon(
              icon,
              color: Theme.of(context).colorScheme.primary,
            ),
          ),
          title: Text(title, style: const TextStyle(fontWeight: FontWeight.w800)),
          subtitle: Text(detail),
          trailing: onTap == null
              ? null
              : const Icon(Icons.chevron_right_rounded),
        ),
      );
}

class DeviceIdentityPanel extends StatefulWidget {
  const DeviceIdentityPanel({super.key});

  @override
  State<DeviceIdentityPanel> createState() => _DeviceIdentityPanelState();
}

class _DeviceIdentityPanelState extends State<DeviceIdentityPanel> {
  late final Future<DeviceIdentity> _identity =
      DeviceIdentityStore().getOrCreate();

  @override
  Widget build(BuildContext context) => Card(
        color: Theme.of(context).colorScheme.surface,
        margin: const EdgeInsets.only(bottom: 10),
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: FutureBuilder<DeviceIdentity>(
            future: _identity,
            builder: (context, snapshot) {
              if (snapshot.connectionState != ConnectionState.done) {
                return const ListTile(
                  leading: Icon(Icons.devices_other_rounded),
                  title: Text('Identidad de este dispositivo'),
                  subtitle: Text('Preparando identificador local...'),
                );
              }
              if (snapshot.hasError) {
                return ListTile(
                  leading: const Icon(Icons.error_outline_rounded,
                      color: Colors.red),
                  title: const Text('No se pudo cargar la identidad'),
                  subtitle: Text(snapshot.error.toString()),
                );
              }
              final identity = snapshot.data!;
              return Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Row(
                    children: [
                      Icon(Icons.devices_other_rounded,
                          color: Color(0xFF4268F5)),
                      SizedBox(width: 10),
                      Text('Identidad de este dispositivo',
                          style: TextStyle(fontWeight: FontWeight.bold)),
                    ],
                  ),
                  const SizedBox(height: 8),
                  Text(identity.displayName),
                  const SizedBox(height: 4),
                  Row(
                    children: [
                      Expanded(
                        child: SelectableText(
                          identity.deviceId,
                          style: TextStyle(
                              fontSize: 12, color: Theme.of(context).colorScheme.onSurfaceVariant),
                        ),
                      ),
                      IconButton(
                        tooltip: 'Copiar mi ID',
                        onPressed: () async {
                          final messenger = ScaffoldMessenger.of(context);
                          await Clipboard.setData(
                            ClipboardData(text: identity.deviceId),
                          );
                          if (!mounted) return;
                          messenger.showSnackBar(
                            const SnackBar(
                              content: Text('ID copiado. Compártelo solo con quien quieras añadir.'),
                            ),
                          );
                        },
                        icon: const Icon(Icons.copy_rounded),
                      ),
                    ],
                  ),
                  const SizedBox(height: 6),
                  Text(
                    'Este es tu ID para compartir con otro usuario. Es local a esta instalación; todavía no verifica identidades ni crea una cuenta.',
                    style: TextStyle(fontSize: 12, color: Theme.of(context).colorScheme.onSurfaceVariant),
                  ),
                ],
              );
            },
          ),
        ),
      );
}
