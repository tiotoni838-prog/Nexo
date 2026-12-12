# Investigación técnica: mensajería conectada y desconectada

Fecha de revisión: 2026-12-12.

Este documento registra patrones observados en proyectos y documentación pública.
No implica que NEXO RED ya implemente estas funciones.

## Referencias estudiadas

### Briar
Briar sincroniza directamente dispositivos y puede utilizar Bluetooth, Wi-Fi o
Internet. Su documentación destaca el almacenamiento local, cifrado de extremo
a extremo, sincronización entre pares y buzón para usuarios que no están en línea
al mismo tiempo.

Referencia: https://briarproject.org/how-it-works/

Lecciones para NEXO RED:
- Mantener una copia local de las conversaciones.
- Sincronizar de forma oportunista cuando reaparece una ruta.
- No depender de un servidor central para el intercambio cercano.
- Cifrar el contenido y proteger también los metadatos.
- Diseñar colas y recibos que toleren retrasos, duplicados y desconexiones.

### Flutter package nearby
La documentación pública de `nearby` 0.2.0 describe sesiones 1:1 con TCP en
red local y BLE GATT, con estrategia híbrida que prefiere TCP y puede recurrir
a BLE. También describe PIN/SAS de verificación, envío de bytes, archivos y
flujos en Android, iOS, macOS, Windows y Linux.

Referencia: https://pub.dev/packages/nearby

Advertencias identificadas en su documentación:
- Sus canales de broadcast son datagramas sin cifrado ni autenticación.
- La publicidad BLE en iOS/macOS tiene restricciones de primer plano.
- Linux no ofrece el modo periférico BLE descrito.
- Web no tiene soporte para las funciones BLE/broadcast del paquete.
- La conexión autenticada debe hacerse con sesiones y verificación PIN/SAS;
  no se debe tratar un broadcast o un nombre de dispositivo como identidad.

Esta biblioteca es candidata para una prueba de transporte nativo, no una
garantía de compatibilidad universal. Debe validarse en hardware real y revisar
licencia, versiones, permisos y ciclo de vida antes de adoptarla como base.

### Flutter
Flutter mantiene soporte de compilación para Android, iOS, web, Windows,
macOS y Linux desde una base de código, pero las funciones de radio y segundo
plano dependen de APIs nativas de cada plataforma.

Referencia: https://docs.flutter.dev/resources/faq

## Modelo de conectividad de NEXO RED

NEXO RED debe tener varios transportes independientes detrás de una misma cola:

1. Internet: entrega remota mediante un servicio relay opcional y sincronización.
2. Red local: TCP/LAN y descubrimiento local cuando los dispositivos comparten
   una red, aunque esa red no tenga salida a Internet.
3. Proximidad: Bluetooth Low Energy para descubrimiento y sesiones de bajo
   ancho de banda.
4. Wi-Fi peer-to-peer: enlaces locales donde el sistema operativo y el hardware
   lo permitan.
5. Store-and-forward: nodos voluntarios que guardan temporalmente sobres
   cifrados y los reenvían cuando aparece una ruta.

El motor de mensajes no debe depender de un transporte concreto. Cada adaptador
debe informar capacidades reales, disponibilidad, tamaño máximo y restricciones
de segundo plano.

## Límite físico fundamental

«Sin Internet, sin Wi-Fi de acceso y sin datos móviles» sí puede funcionar
cuando existe otro medio físico disponible, por ejemplo Bluetooth, una conexión
Wi-Fi peer-to-peer o un nodo intermedio que forme parte de la red.

«Sin Internet, sin Wi-Fi, sin Bluetooth, sin radio, sin cable y sin ningún nodo
intermedio» no permite enviar información a otro dispositivo. Ninguna app puede
transmitir mensajes a distancia sin un canal físico de comunicación.

Por eso, la interfaz debe distinguir:
- Sin Internet, pero con enlace local disponible.
- Sin ruta directa, pero con nodos repetidores detectados.
- Sin ninguna ruta disponible: mensaje guardado localmente y pendiente.

Nunca debe mostrar «enviado», «entregado» o «leído» hasta recibir la confirmación
correspondiente y verificable.

## Compatibilidad y expectativas

| Plataforma | Objetivo de transporte cercano | Restricción que debe respetarse |
|---|---|---|
| Android | BLE, Wi-Fi/LAN, P2P según dispositivo | Permisos, batería y límites de segundo plano |
| iPhone/iPad | BLE y conectividad peer-to-peer aprobada por Apple | APIs y modos de fondo controlados por iOS |
| Windows | BLE y LAN | Adaptadores, permisos y capacidades del hardware |
| macOS | BLE y LAN | Entitlements, permisos y ciclo de vida |
| Linux | BLE central y LAN | BlueZ, permisos del sistema; periférico puede no estar disponible |
| Web | Internet y LAN compatible | No asumir acceso universal a Bluetooth ni ejecución persistente |

## Requisitos antes de producción

- Elegir y documentar un protocolo E2E auditado; no inventar criptografía.
- Verificar claves y dispositivos mediante QR, SAS o mecanismo equivalente.
- Autenticar y cifrar cada sesión punto a punto.
- Mantener la cola local cifrada con almacenamiento transaccional.
- Añadir límites de tamaño, expiración, deduplicación y control de reintentos.
- Firmar recibos y verificar su asociación con mensaje, emisor y destinatario.
- Obtener permisos explícitos antes de convertir un dispositivo en repetidor.
- Ejecutar pruebas entre dispositivos físicos de todas las familias soportadas.
- No prometer funcionamiento continuo en segundo plano cuando el sistema lo impida.

## Primera integración nativa: Nearby session transport

Se incorporó `nearby: ^0.2.0` y el adaptador
`NearbySessionTransport`. El adaptador envía el sobre versionado de un mensaje
ya cifrado a través de una sesión Nearby establecida. No inicia automáticamente
el descubrimiento ni acepta conexiones entrantes; esa decisión debe permanecer
bajo control explícito del usuario.

Reglas de seguridad de esta integración:
- Usar sesiones `SecurityMode.pinVerification` y comparar el PIN/SAS en ambos
  dispositivos antes de aceptar la conexión.
- No usar `SecurityMode.autoAccept` para conversaciones privadas.
- No usar `BroadcastChannel` para mensajes privados: esos datagramas no están
  cifrados ni autenticados por Nearby.
- El ID/nombre anunciado por Bluetooth no prueba la identidad de un contacto.
- La finalización de `sendBytes` solo indica aceptación por la sesión local;
  no se convierte en confirmación de entrega ni de lectura.
- El contenido que entra al adaptador debe estar cifrado por la capa de mensajes
  antes de construir el sobre.

Configuración nativa necesaria antes de habilitar el transporte:
- Android: permisos Bluetooth, red local y multicast indicados por la
  documentación del paquete; solicitar permisos de ejecución en versiones que
  lo requieran.
- iOS/iPadOS: descripciones de uso Bluetooth y red local, y servicio Bonjour
  `_nexo-red._tcp` en `NSBonjourServices`.
- macOS: los mismos permisos, más entitlements de cliente/servidor de red y
  Bluetooth.
- Windows/Linux: instalar los componentes y permisos de Bluetooth del sistema;
  Linux opera como central BLE, no como periférico según la matriz del paquete.

El paquete Nearby no soporta Web para BLE/broadcast. La compilación web debe
mantener este adaptador fuera del grafo de imports de la plataforma web mediante
imports condicionales y un stub que informe transporte no disponible. La
disponibilidad real debe probarse con dispositivos físicos de cada plataforma.

La aplicación también incluye una puerta de permisos en tiempo de ejecución:
Android 12+ solicita Bluetooth Scan/Connect/Advertise; Android anterior solicita
ubicación mientras se usa (requisito del sistema para el escaneo BLE antiguo);
iOS solicita el permiso Bluetooth. En escritorio se respetan los permisos y
entitlements administrados por el sistema. La configuración nativa se aplica
durante los workflows mediante `tool/configure_nearby_platforms.py`.
