#!/usr/bin/env python3
"""Configure a persistent Android release key from CI secrets.

The keystore and key.properties are created only on the runner. When secrets
are absent the script intentionally leaves Flutter's generated debug signing
configuration untouched; that build is not suitable for in-place upgrades.
"""
from __future__ import annotations

import base64
import os
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ANDROID = ROOT / "android"
KEYSTORE = ANDROID / "app" / "nexo-release.jks"
PROPERTIES = ANDROID / "key.properties"


def main() -> int:
    names = (
        "ANDROID_KEYSTORE_BASE64",
        "ANDROID_KEYSTORE_PASSWORD",
        "ANDROID_KEY_ALIAS",
        "ANDROID_KEY_PASSWORD",
    )
    values = {name: os.environ.get(name, "").strip() for name in names}
    present = [bool(value) for value in values.values()]
    if not any(present):
        print(
            "::error::Android release signing is mandatory. Configure all four "
            "ANDROID_KEYSTORE_* secrets before publishing. Refusing to create "
            "a release APK signed with a temporary runner debug key."
        )
        return 1
    if not all(present):
        missing = ", ".join(name for name, value in values.items() if not value)
        print(f"::error::Missing Android signing secrets: {missing}")
        return 1

    gradle = ANDROID / "app" / "build.gradle.kts"
    if not gradle.exists():
        gradle = ANDROID / "app" / "build.gradle"
    if not gradle.exists():
        print("::error::Flutter Android Gradle file was not generated.")
        return 1

    try:
        raw = base64.b64decode(values["ANDROID_KEYSTORE_BASE64"], validate=True)
    except Exception:
        print("::error::ANDROID_KEYSTORE_BASE64 is not valid Base64.")
        return 1
    if len(raw) < 1024:
        print("::error::The Android keystore is unexpectedly small.")
        return 1

    KEYSTORE.parent.mkdir(parents=True, exist_ok=True)
    KEYSTORE.write_bytes(raw)
    PROPERTIES.write_text(
        "\n".join(
            (
                f"storePassword={values['ANDROID_KEYSTORE_PASSWORD']}",
                f"keyPassword={values['ANDROID_KEY_PASSWORD']}",
                f"keyAlias={values['ANDROID_KEY_ALIAS']}",
                "storeFile=nexo-release.jks",
                "",
            )
        ),
        encoding="utf-8",
    )

    source = gradle.read_text(encoding="utf-8")
    if "NEXO_PERSISTENT_SIGNING_CONFIGURED" in source:
        print("Persistent Android signing is already configured.")
        return 0

    imports = "import java.io.FileInputStream\nimport java.util.Properties\n"
    if not source.startswith("import java.io.FileInputStream"):
        source = imports + source
    declaration = """
// NEXO_PERSISTENT_SIGNING_CONFIGURED
val nexoKeystoreProperties = Properties()
val nexoKeystorePropertiesFile = rootProject.file("key.properties")
if (nexoKeystorePropertiesFile.exists()) {
    FileInputStream(nexoKeystorePropertiesFile).use {
        nexoKeystoreProperties.load(it)
    }
}
"""
    android_match = re.search(r"(?m)^android\s*\{", source)
    if not android_match:
        print("::error::Could not find the Android Gradle configuration block.")
        return 1
    source = source[:android_match.start()] + declaration + "\n" + source[android_match.start():]

    if gradle.suffix == ".kts":
        signing_block = """
    signingConfigs {
        create("release") {
            keyAlias = nexoKeystoreProperties["keyAlias"] as String
            keyPassword = nexoKeystoreProperties["keyPassword"] as String
            storeFile = file(nexoKeystoreProperties["storeFile"] as String)
            storePassword = nexoKeystoreProperties["storePassword"] as String
        }
    }
"""
        source = re.sub(
            r"(?m)^android\s*\{",
            lambda match: match.group(0) + signing_block,
            source,
            count=1,
        )
        old = 'signingConfig = signingConfigs.getByName("debug")'
        if old not in source:
            print("::error::Could not find Flutter's default Android release signing line.")
            return 1
        source = source.replace(
            old,
            'signingConfig = signingConfigs.getByName("release")',
            1,
        )
    else:
        signing_block = """
    signingConfigs {
        release {
            keyAlias nexoKeystoreProperties['keyAlias']
            keyPassword nexoKeystoreProperties['keyPassword']
            storeFile file(nexoKeystoreProperties['storeFile'])
            storePassword nexoKeystoreProperties['storePassword']
        }
    }
"""
        source = re.sub(
            r"(?m)^android\s*\{",
            lambda match: match.group(0) + signing_block,
            source,
            count=1,
        )
        old = "signingConfig signingConfigs.debug"
        if old not in source:
            print("::error::Could not find Flutter's default Android release signing line.")
            return 1
        source = source.replace(old, "signingConfig signingConfigs.release", 1)

    gradle.write_text(source, encoding="utf-8")
    print("Persistent Android release signing configured on this runner.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
