# Seguridad y privacidad

## Estado implementado

Las sesiones Nearby usan el protocolo autenticado de la biblioteca y el modo
PIN/SAS. La aplicación muestra el PIN en ambos extremos y exige aprobación
explícita para solicitudes entrantes. Cada payload entrante se vincula al
peerId proporcionado por Nearby: el senderId del sobre y de la señal de llamada
debe coincidir con el peer de la sesión. Los sobres se validan por versión,
tamaño y destinatario, y se deduplican por ID. Esta comprobación vincula el
mensaje a la sesión autenticada actual; no sustituye una identidad NEXO
persistente ni la verificación criptográfica de cuenta/dispositivo.

Esto protege el enlace cercano cuando los usuarios verifican correctamente el
mismo PIN, pero no sustituye una identidad criptográfica permanente de NEXO
RED. El identificador de instalación y el campo senderId del sobre no son
pruebas de identidad.

La cola de salida y la bandeja de entrada guardan ciphertext/sobres, no texto
plano. Sin embargo, SharedPreferences no cifra los datos en reposo y no ofrece
transacciones; el almacenamiento actual es provisional.

## Requisitos antes de producción

- Adoptar un protocolo E2E mantenido y revisado, con acuerdo de claves,
  forward secrecy, recuperación y manejo de múltiples dispositivos.
- Persistir de forma durable y cifrada las claves, sesiones y prekeys.
- Verificar dispositivos mediante QR/SAS y mantener revocación de identidad.
- Firmar y verificar recibos de entrega y lectura.
- Proteger metadatos y limitar abuso, spam, replay y denegación de servicio.
- Revisar dependencias, licencias, código nativo y actualizaciones de seguridad.
- Ejecutar pruebas independientes y pruebas de interoperabilidad en hardware.

La IA será opcional y separada del motor de comunicación. No leerá
conversaciones privadas por defecto. Ningún archivo personal se eliminará
automáticamente.

Los nodos solo retransmitirán datos cifrados con consentimiento explícito,
autenticación y posibilidad de revocación. No se accederá a redes o
infraestructura ajena sin autorización.
