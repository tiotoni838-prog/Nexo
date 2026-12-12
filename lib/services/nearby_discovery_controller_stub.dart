/// Web fallback for Nearby discovery.
///
/// The nearby package intentionally has no Web implementation. Keep native
/// plugin imports out of the Web compilation graph.
class NearbyDiscoveryController {
  NearbyDiscoveryController({
    required String localPeerId,
    required String displayName,
  });

  Stream<List<dynamic>> get discoveredPeers => const Stream.empty();
  Stream<dynamic> get connectionRequests => const Stream.empty();
  Stream<dynamic> get peerStates => const Stream.empty();
  Stream<dynamic> get inboxEvents => const Stream.empty();

  Future<void> start() async {
    throw UnsupportedError('Nearby Bluetooth/LAN is not supported on Web.');
  }

  Future<bool> connect(dynamic peer) async => false;
  Future<void> acceptConnection(String peerId) async {}
  Future<void> rejectConnection(String peerId) async {}
  Future<void> stop() async {}
  Future<void> dispose() async {}
}
