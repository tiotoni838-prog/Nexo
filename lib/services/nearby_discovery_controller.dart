import 'package:nearby/nearby.dart';

/// Owns the user-visible lifecycle of local peer discovery and advertising.
///
/// Incoming connection requests are exposed to the UI. The UI must display
/// [NearbyConnectionRequest.authenticationPin] and obtain user approval
/// before calling [acceptConnection].
class NearbyDiscoveryController {
  NearbyDiscoveryController({
    required String localPeerId,
    required String displayName,
    NearbyService? service,
  })  : _service = service ??
            NearbyService(
              localPeerId: localPeerId,
              localDisplayName: displayName,
            );

  static const serviceId = 'nexo-red';

  final NearbyService _service;

  Stream<List<Peer>> get discoveredPeers => _service.discoveredPeersStream;

  Stream<NearbyConnectionRequest> get connectionRequests =>
      _service.connectionRequestsStream;

  Future<void> start() async {
    await _service.startAdvertising(
      options: const AdvertisingOptions(
        serviceId: serviceId,
        strategy: DiscoveryStrategy.hybrid,
        securityMode: SecurityMode.pinVerification,
      ),
    );
    await _service.startDiscovery(
      options: const DiscoveryOptions(
        serviceId: serviceId,
        strategy: DiscoveryStrategy.hybrid,
      ),
    );
  }

  Future<bool> connect(Peer peer) => _service.requestConnection(peer);

  /// Call only after the user has compared the PIN on both devices.
  Future<void> acceptConnection(String peerId) =>
      _service.acceptConnection(peerId);

  Future<void> rejectConnection(String peerId) =>
      _service.rejectConnection(peerId, reason: 'User declined');

  Future<void> stop() async {
    await _service.stopDiscovery();
    await _service.stopAdvertising();
  }

  Future<void> dispose() => _service.dispose();
}
