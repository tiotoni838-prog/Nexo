# Investigación técnica y decisiones para NEXO RED

**Revisión:** 13 de diciembre de 2026  
**Alcance:** mensajería privada, funcionamiento offline, llamadas, sincronización, seguridad móvil y distribución multiplataforma.

Este documento separa estándares publicados, recomendaciones técnicas y decisiones aún pendientes. No declara implementadas funciones que solo están propuestas.

## 1. Identidad y cifrado de extremo a extremo

### Hallazgos verificados

- Signal publica especificaciones de X3DH/PQXDH para establecer secretos compartidos y Double Ratchet para renovar claves por mensaje y limitar el daño de una filtración.
- IETF RFC 9420 (MLS) define establecimiento asíncrono de claves de grupo, con forward secrecy y post-compromise security, para grupos de dos a miles de clientes.
- El repositorio `signalapp/libsignal` implementa partes del protocolo Signal, pero su licencia es AGPL-3.0 y el propio proyecto declara que el uso fuera de Signal no está soportado y que sus API pueden cambiar.

### Decisión recomendada

1. No diseñar algoritmos criptográficos propios.
2. Mantener el cifrado AES-GCM actual como primitiva de cifrado de contenido únicamente; no tratar una clave compartida manualmente como protocolo E2E completo.
3. Hacer una evaluación formal de bibliotecas compatibles con Flutter y con la licencia elegida antes de seleccionar la implementación de Double Ratchet/PQXDH.
4. Evaluar MLS como capa de grupos, con pruebas de interoperabilidad y revisión criptográfica independiente.
5. Cada instalación debe tener claves de identidad persistentes guardadas en almacenamiento seguro del sistema. El UUID actual solo identifica una instalación y no prueba quién es el usuario.
6. Añadir verificación de dispositivos por QR/SAS, huellas visibles, rotación de claves, revocación y recuperación segura.
7. Nunca aceptar el campo `senderId` de un sobre como identidad verificada sin validar su firma o sesión criptográfica.

## 2. Almacenamiento local y modo offline

Flutter recomienda que los repositorios sean la fuente única de verdad y combinen fuentes locales y remotas. Las escrituras offline deben persistirse primero localmente y sincronizarse después con reintentos.

### Decisión recomendada

- Migrar bandeja, cola, contactos, conversaciones, recibos y adjuntos a SQLite mediante Drift.
- Usar transacciones, índices, migraciones versionadas y restricciones de unicidad.
- Cifrar la base de datos o sus campos sensibles y guardar las claves en Keychain/Keystore o mecanismos equivalentes; SharedPreferences no es una bóveda de secretos.
- Usar un patrón transactional outbox: registrar el mensaje y el evento de envío en una misma transacción.
- Implementar reintentos con backoff exponencial y jitter, deduplicación por ID, expiración, límites de almacenamiento y recuperación tras cierre inesperado.
- Distinguir claramente estados: guardado local, enviado al transporte, recibido por servidor/dispositivo, entregado al destinatario y leído. La finalización de un envío Nearby no equivale a entrega verificada.
- Para sincronización concurrente, usar cursores/versiones y reglas explícitas de conflicto; no sobrescribir mensajes por reloj local.

## 3. Transporte y comunicación sin Internet

Nearby puede ayudar a descubrir y transportar datos entre dispositivos próximos, pero no crea por sí solo una ruta IP de audio/vídeo ni una red global.

### Decisión recomendada

- Mantener adaptadores independientes para Nearby, LAN/Wi-Fi y backend Internet.
- Probar matriz real por plataforma, fabricante, versión del sistema, permisos y radios disponibles.
- Mantener consentimiento explícito para emparejamiento y mostrar claramente el PIN/SAS.
- Añadir identidad de extremo a extremo por encima de la autenticación de transporte.
- Diseñar store-and-forward solo con nodos voluntarios, datos cifrados, cuotas, caducidad, revocación y consentimiento.
- No prometer comunicación mundial sin Internet: si los dispositivos no comparten un enlace físico o una ruta autorizada, no existe transporte posible.

## 4. Llamadas y multimedia

WebRTC separa señalización, negociación SDP, candidatos ICE y medios. La señalización Nearby existente no es el transporte de medios.

### Decisión recomendada

- Mantener WebRTC para audio/vídeo en tiempo real.
- Configurar ICE local para LAN/offline; añadir STUN/TURN opcional para conectividad entre redes con Internet. TURN necesita infraestructura, ancho de banda y controles contra abuso.
- No afirmar que ICE local atraviesa NAT o conecta redes aisladas.
- Implementar gestión del ciclo de vida, permisos, audio route, altavoz/auriculares, cámara, reconexión y finalización.
- Evaluar integración con Android Telecom/ConnectionService y CallKit en Apple si se quiere experiencia de llamadas entrantes del sistema.
- En Android moderno, revisar los tipos y permisos de foreground service para cámara/micrófono; los servicios que usan permisos while-in-use tienen restricciones al iniciarse desde segundo plano.
- En iOS, respetar PushKit/CallKit y requisitos de notificaciones/VoIP de Apple antes de prometer llamadas entrantes con la app cerrada.

## 5. Mensajes y notificaciones push

- Push es una señal para despertar o avisar a la aplicación, no el almacenamiento fiable del mensaje.
- FCM requiere configuración por plataforma y manejadores de segundo plano; Apple puede retrasar o limitar notificaciones silenciosas.
- El servidor debe almacenar mensajes cifrados hasta que el destinatario confirme recepción, con retención definida.
- Las notificaciones no deben contener texto privado en claro por defecto.
- Al abrir la aplicación, sincronizar desde el último cursor confirmado; nunca confiar solo en el contenido del push.

## 6. Backend y escalabilidad

El Content API actual es un servicio de noticias y manifiestos, no un backend de mensajería.

Arquitectura objetivo separada:
- API de identidad/dispositivos y directorio de claves públicas/prekeys.
- API de mensajes cifrados y recibos.
- WebSocket para presencia y entrega en tiempo real, con fallback a polling.
- Base transaccional para usuarios, dispositivos, mensajes, membresías y cursores.
- Cola de trabajos para entrega/reintentos y notificaciones.
- Almacenamiento de objetos para adjuntos cifrados.
- Rate limiting, cuotas, protección anti-spam, auditoría operativa sin registrar contenido privado.
- Observabilidad con métricas y logs sin secretos ni texto de mensajes.

## 7. Seguridad y calidad

Usar OWASP MASVS y MASTG como línea base para:
- almacenamiento y protección de secretos;
- criptografía y gestión de claves;
- autenticación y autorización;
- TLS y seguridad de red;
- privacidad, permisos y exposición entre aplicaciones;
- resistencia, dependencias y actualizaciones.

Antes de producción:
- threat model y revisión independiente;
- fuzzing de parsers de sobres y señales;
- pruebas de replay, duplicados, mensajes fuera de orden, corrupción y límites;
- análisis de dependencias y licencias;
- pruebas automatizadas y de hardware por sistema operativo;
- proceso de divulgación y respuesta a vulnerabilidades.

## 8. Plataformas y publicación

- Android: APK/AAB firmado con clave persistente; permisos de ejecución; restricciones de servicios en segundo plano.
- iOS/iPadOS: firma, provisioning, capacidades, APNs y distribución TestFlight/App Store.
- Windows/macOS/Linux: instaladores firmados cuando sea posible, permisos de red/audio/cámara y actualizador seguro.
- Web: no prometer Nearby Bluetooth uniforme; implementar transporte Web compatible, Web Push y restricciones del navegador.
- Cada artefacto debe estar asociado a una versión, commit, SBOM y resultados de CI.

## 9. Puertas de aceptación para declarar NEXO terminado

NEXO RED no se declara completo hasta que se cumplan todas:
1. CI verde para análisis, pruebas y builds de todas las plataformas anunciadas.
2. Mensajería real de dos cuentas/dispositivos, con E2E, persistencia, recibos y sincronización tras desconexión.
3. Pruebas de seguridad de identidad, claves, revocación y almacenamiento.
4. Llamadas de audio/vídeo probadas en hardware real y redes documentadas.
5. Pruebas offline entre dispositivos compatibles sin Internet, con límites honestos.
6. Distribución firmada y actualizable en cada plataforma.
7. Documentación, privacidad, licencias, soporte y proceso de recuperación.

## Fuentes técnicas

- Signal X3DH: https://signal.org/docs/specifications/x3dh/
- Signal Double Ratchet: https://signal.org/docs/specifications/doubleratchet/
- libsignal, licencia y límites de uso: https://github.com/signalapp/libsignal
- IETF RFC 9420 MLS: https://www.rfc-editor.org/rfc/rfc9420.html
- Flutter offline-first: https://docs.flutter.dev/app-architecture/design-patterns/offline-first
- Flutter architecture: https://docs.flutter.dev/app-architecture/guide
- Drift/SQLite: https://pub.dev/packages/drift
- Firebase Messaging Flutter: https://firebase.google.com/docs/cloud-messaging/flutter/receive-messages
- Apple background notifications: https://developer.apple.com/documentation/usernotifications/pushing-background-updates-to-your-app
- Android foreground service restrictions: https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start
- OWASP MASVS: https://mas.owasp.org/MASVS/
