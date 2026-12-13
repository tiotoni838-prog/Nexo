# NEXO RED — Arquitectura empresarial objetivo

**Estado:** diseño objetivo; no describe funciones ya desplegadas.  
**Cliente:** Flutter para Android, iOS, Windows, macOS, Linux y Web.

## 1. Principios de producto

- Una identidad NEXO pertenece a una cuenta, no a una instalación ni a un teléfono.
- El ID público es un localizador numérico de ocho dígitos. No es contraseña, secreto, clave criptográfica ni prueba de identidad.
- Cada cuenta puede registrar varios dispositivos; cada dispositivo conserva claves propias y puede revocarse.
- El QR de contacto contiene una tarjeta de identidad verificable y una huella/fingerprint; nunca contiene tokens de sesión ni claves privadas.
- Los mensajes y adjuntos se cifran en el cliente. El backend almacena y reenvía ciphertext y metadatos mínimos.
- Los estados de enviado, aceptado por transporte, entregado y leído son estados distintos. La interfaz no los mezcla.
- El modo sin Internet solo funciona cuando existe una ruta física disponible (LAN/Bluetooth/Wi-Fi Direct) o un nodo voluntario previamente autorizado. No promete comunicación global sin una ruta.
- Cada capacidad se anuncia desde un registro de capacidades por plataforma; la UI no presenta acciones que el dispositivo no pueda ejecutar.

## 2. Arquitectura por capas

### Cliente Flutter

Adoptar separación por feature y MVVM:
- **Views:** widgets de presentación, sin lógica de negocio.
- **ViewModels:** estado de pantalla y comandos de usuario.
- **Domain:** entidades, políticas y casos de uso puros.
- **Repositories:** fuente de verdad, caché, reintentos y sincronización.
- **Services/adapters:** HTTP, WebSocket, base local, cámara/QR, notificaciones, audio/vídeo y transporte cercano.

Estructura destino:

```text
lib/
  app/                 # bootstrap, router, dependency injection
  core/                # errors, result, logging redacted, capabilities
  design_system/       # tokens, themes, components, typography
  features/
    identity/
    contacts/
    conversations/
    calls/
    discovery/
    settings/
    updates/
  data/
    local/             # DB cifrada, migrations, outbox/inbox
    remote/            # REST, WebSocket, upload
    repositories/
  platform/            # adapters por sistema operativo
```

No mantener nuevas funcionalidades dentro de un único `main.dart`. Migrar pantalla por pantalla con pruebas para evitar una reescritura que rompa la versión existente.

### Backend de producción

Separar el servicio de noticias/actualizaciones existente del backend de mensajería.

Componentes propuestos (requieren despliegue y secretos configurados):
- **API HTTPS:** registro, sesiones, perfil, contactos, dispositivos, prekeys y manifests de capacidades.
- **Base relacional (D1/PostgreSQL):** identidades, reserva única del ID de ocho dígitos, dispositivos, relaciones de contacto, invitaciones, bloqueos y metadatos de entrega.
- **WebSocket / Durable Objects o servicio equivalente:** presencia efímera, señalización de llamadas y notificación de mensajes pendientes.
- **Almacenamiento de objetos:** adjuntos cifrados, con límites, expiración y URLs firmadas.
- **Relay/cola:** solo ciphertext, límites antiabuso, idempotencia y expiración. No guardar texto claro.
- **Observabilidad:** métricas sin contenido de mensajes, trazas con IDs aleatorios, alertas y auditoría de acciones administrativas.

No usar KV como base de datos transaccional para reservar IDs, aceptar invitaciones o actualizar estados concurrentes.

## 3. Identidad, ID y QR

1. El cliente crea una clave de identidad en almacenamiento seguro del sistema operativo.
2. El servidor registra la cuenta y reserva un ID numérico de ocho dígitos mediante restricción UNIQUE y reintentos ante colisión.
3. El usuario puede vincular varios dispositivos con un proceso autenticado y revocable.
4. La tarjeta QR contiene versión del formato, ID NEXO, clave pública/fingerprint y un nonce de invitación firmado con expiración. No contiene secretos.
5. Al escanear, el segundo usuario ve el nombre y fingerprint, confirma explícitamente y crea una solicitud de contacto.
6. La relación solo se establece cuando el destinatario acepta. Bloquear/revocar invalida el acceso futuro.

El ID corto es fácil de adivinar; por eso los endpoints de búsqueda necesitan rate limiting, respuestas anti-enumeración y consentimiento. La autenticación depende de credenciales y claves, nunca del ID.

## 4. Mensajería y cifrado

- Evaluar e implementar un protocolo mantenido y revisado, preferentemente MLS (RFC 9420) para conversaciones de dos o más miembros, con perfiles criptográficos interoperables.
- No diseñar un protocolo criptográfico propio ni reutilizar una clave estática global.
- El backend distribuye material público de establecimiento de sesión y almacena ciphertext; nunca recibe claves privadas ni texto claro.
- Base local transaccional cifrada para conversaciones, inbox, outbox y deduplicación.
- Idempotency key por mensaje; recibos firmados y estados separados: queued, accepted_by_transport, delivered, read, failed.
- Reintentos con backoff, expiración, límites de tamaño, protección anti-replay y sincronización multi-dispositivo.
- Exportación/recuperación de cuenta debe diseñarse sin debilitar el secreto E2E.

## 5. Llamadas

- WebRTC para audio/vídeo en tiempo real.
- Backend de señalización intercambia ofertas, respuestas y candidatos ICE; no procesa el contenido de las llamadas.
- STUN/TURN gestionado y protegido con credenciales temporales; TURN es necesario para redes NAT restrictivas.
- Permisos, estados de llamada, reconexión, silencio, altavoz, cámara, rechazo y finalización.
- Cifrado de transporte WebRTC y evaluación de cifrado E2E de medios para llamadas de grupo.
- Web, Android, iOS y escritorio deben declarar sus capacidades reales. No marcar llamada como conectada antes de completar la negociación y comprobar el medio.

## 6. Seguridad y privacidad

- Threat model para suplantación, robo de cuenta, enumeración de IDs, replay, spam, abuso de relay, pérdida de dispositivo, malware cliente y compromiso del servidor.
- TLS moderno en tránsito; claves privadas protegidas por Android Keystore/iOS Keychain/Secure Enclave cuando esté disponible.
- Almacenamiento local cifrado y migraciones probadas.
- Tokens de acceso breves, refresh token rotatorio y revocación de sesiones.
- Rate limits por cuenta, dispositivo, IP y operación; límites de payload; protección de abuso y bloqueo.
- Secretos solo en el backend/CI, nunca en el APK o bundle web.
- Logs redactados; no registrar texto, claves, QR completos ni tokens.
- Revisión de dependencias/licencias, análisis estático, SBOM, escaneo de secretos y pruebas de seguridad.
- Revisión externa antes de anunciar cifrado E2E como auditado o seguro para uso sensible.

## 7. Diseño visual y accesibilidad

- Sistema visual único con tokens de color, tipografía, espaciado, elevación, radios y estados.
- Temas claro, negro AMOLED y oscuro; contraste accesible y modo de alto contraste.
- Paletas seleccionables; el tema se aplica a todas las superficies, tarjetas, diálogos, barras, textos e iconos.
- Fondos personales opcionales, locales por defecto, con selección/crop y acción de quitar.
- Diseño responsive: navegación inferior en móvil, rail/sidebar en pantallas grandes.
- Estados vacíos, carga, error, offline, permisos denegados y función no compatible diseñados de forma explícita.
- Cada botón debe ejecutar una acción comprobable; retirar o deshabilitar acciones sin implementación.

## 8. Compatibilidad y publicación

- Matriz de SO/versión/arquitectura, permisos y capacidades por release.
- Android: definir minSdk/targetSdk, probar ARM64 y dispositivos de referencia; APK universal o splits documentados; firma persistente para actualizaciones.
- iOS: build firmado y distribución mediante TestFlight/App Store; un ZIP de simulador no es instalable en un iPhone.
- Windows: instalador firmado y prueba en Windows soportado.
- macOS: firma, notarización y DMG.
- Linux: paquetes por arquitectura/distribución y dependencias documentadas.
- Web: HTTPS, configuración CSP, compatibilidad de navegador y PWA si se valida.
- Cada release publica checksums, SBOM, notas, manifiestos, versión y matriz de compatibilidad.
- No publicar un paquete como estable hasta que CI y pruebas smoke específicas de esa plataforma pasen.

## 9. Puertas de aceptación

Una función solo cambia a **disponible** cuando cumple todos estos puntos:
1. Implementación cliente + backend + persistencia (cuando aplique).
2. Pruebas unitarias, integración y contrato API.
3. Prueba entre dos cuentas y dos dispositivos físicos para mensajería/contactos.
4. Prueba de permisos, reconexión, offline/online y errores.
5. Revisión de seguridad y privacidad aplicable.
6. Compilación y smoke test en cada plataforma que la anuncia.
7. Evidencia de CI/release y documentación actualizada.

## 10. Fuentes técnicas de referencia

- Flutter — Guide to app architecture: https://docs.flutter.dev/app-architecture/guide
- Flutter — Architectural overview: https://docs.flutter.dev/resources/architectural-overview
- OWASP — Mobile Application Security Cheat Sheet: https://cheatsheetseries.owasp.org/cheatsheets/Mobile_Application_Security_Cheat_Sheet.html
- OWASP MASTG — Authentication and session management: https://mas.owasp.org/MASTG/0x04e-Testing-Authentication-and-Session-Management/
- IETF RFC 9750 — The Messaging Layer Security (MLS) Architecture: https://www.rfc-editor.org/rfc/rfc9750.html

Este documento define el destino técnico y sus controles; no afirma que los componentes propuestos ya estén desplegados.
