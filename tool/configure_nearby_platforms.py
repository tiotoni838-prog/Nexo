#!/usr/bin/env python3
"""Apply the native permissions required by NEXO RED's Nearby transport.

Run after `flutter create`. Missing platform directories are intentionally
ignored so each platform-specific CI job can use the same script.
"""
from __future__ import annotations

import plistlib
import re
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ANDROID_NS = "http://schemas.android.com/apk/res/android"
ET.register_namespace("android", ANDROID_NS)



def android_manifest() -> None:
    path = ROOT / "android/app/src/main/AndroidManifest.xml"
    if not path.exists():
        return
    tree = ET.parse(path)
    root = tree.getroot()
    existing = {
        node.get(f"{{{ANDROID_NS}}}name")
        for node in root.findall("uses-permission")
    }
    permissions = [
        ("android.permission.INTERNET", {}),
        ("android.permission.CAMERA", {}),
        ("android.permission.RECORD_AUDIO", {}),
        ("android.permission.MODIFY_AUDIO_SETTINGS", {}),
        ("android.permission.ACCESS_NETWORK_STATE", {}),
        ("android.permission.ACCESS_WIFI_STATE", {}),
        ("android.permission.CHANGE_WIFI_MULTICAST_STATE", {}),
        ("android.permission.BLUETOOTH_SCAN", {"usesPermissionFlags": "neverForLocation"}),
        ("android.permission.BLUETOOTH_ADVERTISE", {}),
        ("android.permission.BLUETOOTH_CONNECT", {}),
        ("android.permission.BLUETOOTH", {"maxSdkVersion": "30"}),
        ("android.permission.BLUETOOTH_ADMIN", {"maxSdkVersion": "30"}),
        ("android.permission.ACCESS_FINE_LOCATION", {"maxSdkVersion": "30"}),
    ]
    for name, attributes in permissions:
        if name in existing:
            continue
        node = ET.Element("uses-permission")
        node.set(f"{{{ANDROID_NS}}}name", name)
        for key, value in attributes.items():
            node.set(f"{{{ANDROID_NS}}}{key}", value)
        root.insert(0, node)
    tree.write(path, encoding="utf-8", xml_declaration=True)


def android_minimum_sdk() -> None:
    """Declare Android 10 (API 29) as the minimum supported OS."""
    candidates = (
        ROOT / "android/app/build.gradle.kts",
        ROOT / "android/app/build.gradle",
    )
    for path in candidates:
        if not path.exists():
            continue
        source = path.read_text(encoding="utf-8")
        source = re.sub(
            r"minSdk\s*=\s*flutter\.minSdkVersion",
            "minSdk = 29",
            source,
        )
        source = re.sub(
            r"minSdkVersion\s+flutter\.minSdkVersion",
            "minSdkVersion 29",
            source,
        )
        path.write_text(source, encoding="utf-8")

def update_plist(path: Path, *, macos: bool = False) -> None:
    if not path.exists():
        return
    with path.open("rb") as stream:
        data = plistlib.load(stream)
    data["NSCameraUsageDescription"] = (
        "NEXO RED necesita la cámara para realizar videollamadas cuando tú lo permitas."
    )
    data["NSMicrophoneUsageDescription"] = (
        "NEXO RED necesita el micrófono para realizar llamadas cuando tú lo permitas."
    )
    data["NSBluetoothAlwaysUsageDescription"] = (
        "NEXO RED usa Bluetooth para encontrar dispositivos cercanos "
        "y enviar mensajes cuando no hay Internet."
    )
    data["NSBluetoothPeripheralUsageDescription"] = (
        "NEXO RED usa Bluetooth para permitir conexiones cercanas "
        "aprobadas por el usuario."
    )
    data["NSLocalNetworkUsageDescription"] = (
        "NEXO RED usa la red local para encontrar dispositivos cercanos "
        "y sincronizar mensajes sin salida a Internet."
    )
    services = set(data.get("NSBonjourServices", []))
    services.add("_nexo-red._tcp")
    data["NSBonjourServices"] = sorted(services)
    with path.open("wb") as stream:
        plistlib.dump(data, stream, sort_keys=True)




def enable_ios_bluetooth_permission() -> None:
    path = ROOT / "ios/Podfile"
    if not path.exists():
        return
    source = path.read_text(encoding="utf-8")
    marker = "    flutter_additional_ios_build_settings(target)\n"
    if marker not in source or "PERMISSION_BLUETOOTH=1" in source:
        return
    block = marker + """    target.build_configurations.each do |config|
      definitions = config.build_settings['GCC_PREPROCESSOR_DEFINITIONS'] ||= ['$(inherited)']
      definitions << 'PERMISSION_BLUETOOTH=1' unless definitions.include?('PERMISSION_BLUETOOTH=1')
    end
"""
    path.write_text(source.replace(marker, block), encoding="utf-8")


def apple_deployment_targets() -> None:
    targets = (
        (ROOT / "ios/Runner.xcodeproj/project.pbxproj", "IPHONEOS_DEPLOYMENT_TARGET", "13.0"),
        (ROOT / "macos/Runner.xcodeproj/project.pbxproj", "MACOSX_DEPLOYMENT_TARGET", "10.15"),
    )
    for path, setting, minimum in targets:
        if not path.exists():
            continue
        source = path.read_text(encoding="utf-8")
        source = re.sub(
            rf"({setting}\s*=\s*)[0-9.]+;",
            rf"\g<1>{minimum};",
            source,
        )
        path.write_text(source, encoding="utf-8")


def macos_entitlements() -> None:
    for name in ("DebugProfile.entitlements", "Release.entitlements"):
        path = ROOT / "macos/Runner" / name
        if not path.exists():
            continue
        with path.open("rb") as stream:
            data = plistlib.load(stream)
        data["com.apple.security.network.client"] = True
        data["com.apple.security.network.server"] = True
        data["com.apple.security.device.bluetooth"] = True
        with path.open("wb") as stream:
            plistlib.dump(data, stream, sort_keys=True)


if __name__ == "__main__":
    android_manifest()
    android_minimum_sdk()
    update_plist(ROOT / "ios/Runner/Info.plist")
    enable_ios_bluetooth_permission()
    update_plist(ROOT / "macos/Runner/Info.plist", macos=True)
    apple_deployment_targets()
    macos_entitlements()
    print("NEXO RED Nearby and WebRTC media permissions configured where applicable.")
