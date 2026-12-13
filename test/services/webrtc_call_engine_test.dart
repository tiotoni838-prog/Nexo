import 'package:flutter_test/flutter_test.dart';
import 'package:nexo_red/services/webrtc_call_engine.dart';

void main() {
  test('rejects invalid device identities before requesting media', () async {
    final engine = WebRtcCallEngine(
      localDeviceId: 'same-device',
      remoteDeviceId: 'same-device',
      callId: 'call-1',
    );

    await expectLater(engine.createOffer(), throwsArgumentError);
    await engine.dispose();
  });

  test('rejects operations after disposal', () async {
    final engine = WebRtcCallEngine(
      localDeviceId: 'local-device',
      remoteDeviceId: 'remote-device',
      callId: 'call-2',
    );
    await engine.dispose();

    await expectLater(engine.createOffer(), throwsStateError);
  });
}
