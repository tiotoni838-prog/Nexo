import 'message.dart';

/// Runtime capabilities reported by a real platform adapter.
class TransportCapabilities {
  const TransportCapabilities({
    required this.transportId,
    required this.supportsDiscovery,
    required this.supportsBackgroundOperation,
    required this.maxPayloadBytes,
  });

  final String transportId;
  final bool supportsDiscovery;
  final bool supportsBackgroundOperation;
  final int maxPayloadBytes;
}

/// Acceptance means only that the local adapter accepted the bytes.
class TransportSendResult {
  const TransportSendResult({
    required this.accepted,
    this.transportReceiptId,
    this.failureCode,
  });

  final bool accepted;
  final String? transportReceiptId;
  final String? failureCode;
}

/// Contract for Bluetooth, local Wi-Fi and Internet transport adapters.
/// No adapter is available until real platform operations are implemented.
abstract interface class TransportAdapter {
  String get id;
  Future<TransportCapabilities> inspectCapabilities();
  Future<TransportSendResult> send(EncryptedMessage message);
  Future<void> close();
}
