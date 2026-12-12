# Compatibilidad

Plataformas objetivo: Android, iOS/iPadOS 13+, Windows, Linux, macOS 10.15+ y Web.

## Transporte Nearby actual

La primera integración usa sesiones seguras 1:1 de la biblioteca `nearby`:
TCP/mDNS en LAN y BLE GATT, con estrategia híbrida. La biblioteca declara
soporte de sesiones para Android, iOS, macOS, Windows y Linux.

- Android: BLE central/periférico y sesiones LAN; requiere permisos Bluetooth
  de ejecución y permisos locales del sistema. La solicitud nativa
  ACCESS_LOCAL_NETWORK se incorporará junto con la migración a targetSdk 37.
- iPhone/iPad: BLE y LAN; la publicidad BLE y ciertas tareas en segundo plano
  tienen límites de iOS.
- Windows: BLE y LAN, sujeto al adaptador Bluetooth y permisos del sistema.
- macOS: BLE y LAN; requiere permisos y entitlements de red/Bluetooth.
- Linux: BLE central y LAN; el modo periférico BLE no está disponible en la
  matriz de la biblioteca.
- Web: el cliente Flutter puede compilar para Web, pero la biblioteca Nearby
  no ofrece BLE/broadcast en navegador. La versión Web usa un stub para el
  transporte cercano y necesitará un transporte de Internet independiente.

## Restricciones

No se promete soporte universal para todas las versiones históricas. Cada
lanzamiento publicará versiones mínimas verificadas y limitaciones conocidas.

Android y desktop pueden permitir tareas de red bajo permisos y políticas del
sistema. iOS restringe la ejecución continua arbitraria, por lo que las
funciones de nodo deben adaptarse a sus APIs. El transporte debe probarse con
dispositivos físicos y no solo con simuladores.
