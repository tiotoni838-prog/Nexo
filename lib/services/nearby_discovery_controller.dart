import 'package:nearby/nearby.dart';

import '../storage/message_inbox_store.dart';
import 'nearby_inbox_receiver.dart';
import 'nearby_permission_gate.dart';

/// Owns the user-visible lifecycle of local peer discovery and advertising.
///
/// Incoming connection requests are exposed to the UI. The UI must display
/// [ConnectionRequest.authenticationPin] and obtain user approval
/// before calling [acceptConnection].
class NearbyDiscoveryController {
  NearbyDiscoveryController({
    required String localPeerId,
    required String displayName,
    NearbyService? service,
    NearbyPermissionGate? permissionGate,
  })  : _localPeerId = localPeerId,
        _permissionGate = permissionGate ?? NearbyPermissionGate(),
        _service = service ??
            NearbyService(
              localPeerId: localPeerId,
              localDisplayName: displayName,
            );

  static const serviceId = 'nexo-red';

  final NearbyService _service;
  final String _localPeerId;
  final NearbyPermissionGate _permissionGate;
  late final NearbyInboxReceiver _inboxReceiver = NearbyInboxReceiver(
    payloads: _service.payloadReceivedStream,
    inbox: MessageInboxStore(localDeviceId: _localPeerId),
  );

  Stream<List<Peer>> get discoveredPeers => _service.discoveredPeersStream;

  Stream<ConnectionRequest> get connectionRequests =>
      _service.connectionRequestsStream;

  Stream<PeerConnectionStateUpdate> get peerStates => _service.peerStateStream;

  Stream<InboxReceiveEvent> get inboxEvents => _inboxReceiver.events;

  List<Peer> get connectedPeers => _service.connectedPeers;

  bool get isAdvertising => _service.isAdvertising;

  bool get isDiscovering => _service.isDiscovering;

  Future<void> start() async {
    final granted = await _permissionGate.requestForNearby();
    if (!granted) {
      throw StateError('Bluetooth permission was not granted or this platform does not support Nearby.');
    }
    _inboxReceiver.start();
    try {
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
    } catch (_) {
      await _inboxReceiver.stop();
      try {
        await _service.stopDiscovery();
      } catch (_) {}
      try {
        await _service.stopAdvertising();
      } catch (_) {}
      rethrow;
    }
  }

  Future<bool> connect(Peer peer) => _service.requestConnection(peer);

  /// Call only after the user has compared the PIN on both devices.
  Future<void> acceptConnection(String peerId) =>
      _service.acceptConnection(peerId);

  Future<void> rejectConnection(String peerId) =>
      _service.rejectConnection(peerId, reason: 'User declined');

  Future<void> stop() async {
    await _inboxReceiver.stop();
    await _service.stopDiscovery();
    await _service.stopAdvertising();
  }

  Future<void> dispose() async {
    await _inboxReceiver.dispose();
    await _service.dispose();
  }
}
