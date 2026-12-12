import 'package:device_info_plus/device_info_plus.dart';
import 'package:flutter/foundation.dart';
import 'package:permission_handler/permission_handler.dart';

/// Requests only the Bluetooth permissions required by the current OS.
///
/// Local-network permission prompts are owned by the operating system and
/// appear when Nearby first performs local discovery.
class NearbyPermissionGate {
  NearbyPermissionGate({DeviceInfoPlugin? deviceInfo})
      : _deviceInfo = deviceInfo ?? DeviceInfoPlugin();

  final DeviceInfoPlugin _deviceInfo;

  Future<bool> requestForNearby() async {
    if (kIsWeb) return false;

    switch (defaultTargetPlatform) {
      case TargetPlatform.android:
        final android = await _deviceInfo.androidInfo;
        if (android.version.sdkInt >= 37) {
          final statuses = await [
            Permission.bluetoothScan,
            Permission.bluetoothConnect,
            Permission.bluetoothAdvertise,
            Permission.accessLocalNetwork,
          ].request();
          return statuses.values.every((status) => status.isGranted);
        }
        if (android.version.sdkInt >= 31) {
          final statuses = await [
            Permission.bluetoothScan,
            Permission.bluetoothConnect,
            Permission.bluetoothAdvertise,
          ].request();
          return statuses.values.every((status) => status.isGranted);
        }
        final location = await Permission.locationWhenInUse.request();
        return location.isGranted;

      case TargetPlatform.iOS:
        final bluetooth = await Permission.bluetooth.request();
        return bluetooth.isGranted;

      case TargetPlatform.fuchsia:
      case TargetPlatform.linux:
      case TargetPlatform.macOS:
      case TargetPlatform.windows:
        // Desktop OS permissions are enforced by native APIs and, on macOS,
        // by the app's entitlements. Do not request unrelated permissions.
        return true;
    }
  }
}
