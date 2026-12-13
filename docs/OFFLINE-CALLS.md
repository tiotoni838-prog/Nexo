# NEXO RED — llamadas locales sin Internet

## Estado
La aplicación todavía NO tiene llamadas verificadas en dispositivos reales. Ya existe un motor WebRTC en
`lib/services/webrtc_call_engine.dart`: prepara micrófono/cámara, crea ofertas y respuestas SDP,
intercambia candidatos ICE, mantiene candidatos recibidos antes del SDP y expone estados y pistas remotas.
`lib/services/nearby_call_coordinator.dart` conecta ese motor con Nearby, gestiona llamadas entrantes y
ordena los candidatos ICE antes/después del intercambio SDP. La pantalla `CallsPage` ya permite buscar
dispositivos, aprobar conexiones mediante PIN, iniciar llamadas de voz/vídeo, aceptar o rechazar llamadas,
activar/desactivar micrófono y cámara, cambiar cámara y colgar. La dependencia `flutter_webrtc` está añadida;
el script de CI configura permisos de cámara y micrófono. Aún falta confirmar que el código compile en todas
las plataformas y realizar pruebas físicas; la interfaz no demuestra por sí sola que una llamada haya conectado.

## Arquitectura objetivo

1. Los dos usuarios establecen una conexión Nearby y comparan el PIN. Esta
   comprobación autentica la conexión de transporte, no una identidad NEXO
   persistente; falta enlazar claves públicas y verificación SAS/QR.
2. El canal Nearby 1:1 con PIN de transporte transporta `offer`, `answer`,
   `iceCandidate`, `reject` y `hangup`; falta asociar el PIN a una identidad NEXO persistente.
3. `WebRtcCallEngine` crea una conexión con candidatos locales (host ICE),
   sin configurar STUN/TURN para el modo estrictamente local.
4. El audio/vídeo se transmite por una ruta IP local de suficiente capacidad:
   Wi-Fi local o Wi-Fi peer-to-peer compatible. La sesión Nearby solo actúa
   como señalización/control si el transporte de medios WebRTC usa esa ruta IP.
5. La pantalla muestra el estado de señalización y los estados de conexión de WebRTC. La llamada solo debe considerarse activa cuando el estado nativo confirme `connected`.

## Límites físicos y de plataforma

- Sin Internet no significa sin enlace. Los dos dispositivos necesitan estar
  cerca y disponer de una ruta local compatible, o una infraestructura/nodo
  intermedio que conecte ambos.
- BLE puede ayudar a descubrir y emparejar, pero no se debe prometer que BLE
  por sí solo sostenga una llamada A/V fiable.
- Sin STUN/TURN y sin señalización en la nube, las llamadas remotas a través de
  redes NAT distintas no pueden garantizarse. El modo offline está limitado a
  enlaces locales alcanzables.
- iOS y Android imponen permisos, restricciones de segundo plano, consumo y
  políticas de micrófono/cámara. La llamada puede necesitar permanecer en
  primer plano; esto debe verificarse en hardware real.
- La Web requiere permisos del navegador y no dispone del mismo acceso directo
  a radios que las apps nativas.

## Criterios para marcar llamadas como terminadas

- Pruebas físicas Android↔Android, Android↔iOS e iOS↔iOS en Wi-Fi local/P2P.
- Audio bidireccional, eco/ruido aceptables, mute, altavoz, auriculares y
  finalización en ambos extremos.
- Vídeo bidireccional, permisos, cambio de cámara y recuperación de pérdida
  temporal de enlace.
- Verificación de identidad y cifrado de medios; el cifrado de transporte
  Nearby no sustituye la autenticación permanente de identidad NEXO.
- Pruebas de llamada entrante, rechazo, ocupado, interrupción, bloqueo de
  pantalla, batería baja y revocación de permisos.
- Medición de latencia, jitter, pérdida de paquetes y consumo en dispositivos
  reales.

## Fuentes técnicas

- Google Nearby Connections permite descubrir y transferir bytes, archivos y
  streams entre dispositivos próximos sin Internet:
  https://developers.google.com/nearby/connections/overview
- El paquete Flutter `nearby` documenta sesiones y `sendStream` para
  Android, iOS, Windows, Linux y macOS:
  https://pub.dev/packages/nearby
- WebRTC necesita señalización para intercambiar SDP y candidatos ICE; el
  protocolo WebRTC no define por sí mismo ese canal:
  https://webrtc.org/getting-started/peer-connections
- Apple documenta Wi-Fi Aware para conexiones P2P sin punto de acceso ni
  Internet, sujeto a compatibilidad de dispositivos y sistema:
  https://developer.apple.com/documentation/wifiaware
