# NEXO RED — transporte sin Internet

## Objetivo

Permitir que dos dispositivos intercambien mensajes cifrados sin Internet
cuando exista una ruta física compatible. «Sin Internet» no significa «sin
ninguna conexión»: se necesita Bluetooth, una red Wi-Fi local, Wi-Fi peer-to-peer,
un nodo intermedio u otro enlace real.

## Implementación actual

- Contrato común `TransportAdapter` y cola de salida local.
- Sobre JSON versionado con límites estrictos para ciphertext y nonce.
- Adaptador `NearbySessionTransport` que envía sobres por sesiones 1:1 ya
  establecidas mediante la biblioteca Nearby.
- Controlador de descubrimiento híbrido (mDNS/LAN + BLE), anuncios, conexiones
  y verificación PIN/SAS con aprobación explícita.
- Puerta de permisos Bluetooth para Android/iOS y configuración nativa de
  Android, iOS y macOS aplicada por CI.
- Receptor de payloads Nearby que valida los sobres, comprueba el destinatario
  local y los guarda en una bandeja cifrada/ciphertext-only provisional con
  deduplicación por ID.
- Pantalla Red conectada al descubrimiento, PIN y estado de recepción.

El envío de un sobre todavía requiere que otra capa produzca un
`EncryptedMessage` válido. No se permite enviar texto plano por este adaptador.
La sesión Nearby cifra/autentica el enlace según su protocolo y el PIN/SAS
verificado; no sustituye una identidad criptográfica permanente de NEXO RED.

## Reglas obligatorias

- Guardar un mensaje localmente no significa que fue enviado.
- La aceptación del adaptador no significa que el destinatario lo recibió.
- Solo un recibo autenticado y verificado puede avanzar el estado de entrega.
- El contenido privado se cifra antes de entrar en cualquier adaptador.
- No usar los canales de broadcast sin cifrar para mensajes privados.
- Los IDs de dispositivo y senderId del sobre no demuestran identidad.
- Los nodos repetidores son voluntarios, revocables y no pueden leer el contenido.
- No se promete alcance ni funcionamiento en segundo plano sin pruebas reales.

## Etapas siguientes

1. Elegir e integrar una implementación Signal Protocol mantenida y compatible
   con las licencias del producto; implementar sus stores persistentes seguros.
2. Vincular identidades mediante QR/SAS, establecer sesiones E2E y persistir
   estado criptográfico durable antes de liberar ciphertext.
3. Integrar conversaciones: cifrar antes de encolar, descifrar después de
   autenticar, mostrar mensajes y verificar recibos.
4. Probar interoperabilidad física entre Android, iPhone/iPad, Windows, Linux
   y macOS. Linux puede operar como central BLE, no periférico con la biblioteca
   Nearby actual. Web necesita un transporte Internet separado.
5. Añadir Internet relay opcional y nodos store-and-forward con consentimiento,
   cuotas, expiración, protección contra spam y revocación.
6. Pruebas de campo: pérdida de conexión, duplicados, reloj incorrecto, batería
   baja, permisos denegados, reinicio e incompatibilidad.

## Límites por plataforma

- Android: requiere permisos y las reglas cambian según la versión; Android 17
  requiere además ACCESS_LOCAL_NETWORK para el acceso a LAN.
- iOS/iPadOS: BLE y LAN disponibles con restricciones de fondo y ciclo de vida.
- Windows: BLE y LAN sujetos a hardware y permisos.
- Linux: BLE central y LAN; el modo periférico BLE no está disponible.
- macOS: BLE y LAN sujetos a permisos y entitlements.
- Web: el navegador limita radios y segundo plano; Nearby no ofrece BLE para Web.

## Estados de entrega

`queuedLocally` indica que el sobre permanece en el dispositivo.
`acceptedByTransport` indica que un adaptador aceptó el payload localmente.
Ninguno de estos estados significa entregado. Solo un recibo autenticado y
verificado puede marcar entrega o lectura.
