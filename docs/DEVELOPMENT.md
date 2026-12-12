# Desarrollo

## Requisitos

- Flutter SDK estable (Dart 3.13 o superior).
- Toolchains nativas: Android SDK/Gradle, Xcode para iOS/macOS, Visual Studio
  para Windows y GTK/Clang para Linux.
- Python 3 para configurar permisos nativos en proyectos generados.

## Preparación

Desde la raíz del repositorio:

```bash
flutter create --platforms=android,ios,web,windows,linux,macos .
python tool/configure_nearby_platforms.py
flutter pub get
dart format .
flutter analyze
flutter test
```

Para compilar iOS se requiere macOS y Xcode. Cada sistema anfitrión solo
compila las plataformas soportadas por sus herramientas nativas.

## Transporte cercano

La pantalla Red inicia descubrimiento Nearby híbrido y solicita permisos.
En Android 12+ se solicitan Bluetooth Scan/Connect/Advertise; Android 17
también requiere permiso de red local. En iOS se solicita Bluetooth. En
macOS se usan los entitlements generados por el script.

La conexión exige comparar el PIN/SAS en ambos dispositivos y aceptar la
solicitud. La bandeja guarda sobres cifrados entrantes; no los descifra ni
autentica una identidad permanente. No enviar texto plano por el adaptador.

## Web

Web utiliza una importación condicional que excluye la biblioteca Nearby
nativa. El cliente Web puede compilar, pero no ofrece la conexión Bluetooth
Nearby; necesita un transporte de Internet independiente.
