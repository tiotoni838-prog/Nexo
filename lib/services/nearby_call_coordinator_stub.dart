import 'dart:async';

import '../domain/call_signal.dart';

class CallCoordinatorEvent {
  const CallCoordinatorEvent({this.incomingOffer, this.status, this.error});
  final CallSignal? incomingOffer;
  final String? status;
  final Object? error;
}

/// Web fallback: browser calls are unavailable until a Web signaling transport
/// is configured; the native Nearby radio plugin is not available on Web.
class NearbyCallCoordinator {
  NearbyCallCoordinator({required dynamic nearby, required this.localDeviceId});

  final String localDeviceId;
  final Stream<CallCoordinatorEvent> events = const Stream.empty();
  bool get hasActiveCall => false;
  dynamic get engine => null;

  void start() {}

  Future<void> startOutgoing({
    required String remoteDeviceId,
    required String callId,
    bool withVideo = true,
  }) async {
    throw UnsupportedError('Las llamadas cercanas no están disponibles en Web.');
  }

  Future<void> acceptIncoming(CallSignal offer, {bool withVideo = true}) async {
    throw UnsupportedError('Las llamadas cercanas no están disponibles en Web.');
  }

  Future<void> rejectIncoming(CallSignal offer, {String reason = 'declined'}) async {
    throw UnsupportedError('Las llamadas cercanas no están disponibles en Web.');
  }

  Future<void> hangUp() async {}

  Future<void> dispose() async {}
}
