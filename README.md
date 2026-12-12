# NEXO RED

NEXO RED es un proyecto de comunicación multiplataforma con arquitectura local-first.

## Estado actual

Este repositorio incluye una aplicación Flutter inicial, identidad local de instalación, agenda local de contactos, cola de salida provisional, bandeja de entrada local de sobres cifrados, sobres versionados y una primera integración de transporte P2P Nearby para sesiones Bluetooth LE/red local. También incorpora descubrimiento híbrido y solicitud de permisos Bluetooth por plataforma. El transporte ya guarda los sobres entrantes en la bandeja local y la pantalla Chats los muestra como contenido cifrado no verificado. Todavía no hay descifrado y verificación de identidad E2E en las conversaciones, relay de Internet, llamadas o transferencia multimedia integrada. Ningún estado de entrega debe mostrarse como real hasta que exista confirmación verificable.

## Plataformas objetivo

- Android
- iOS
- Windows
- Linux
- macOS
- Web (mensajería por Internet; Nearby BLE no está disponible en Web)

La disponibilidad de funciones depende de APIs, permisos y restricciones de cada sistema operativo. En particular, iOS no permite ejecución continua arbitraria en segundo plano.

## Principios

- Arquitectura local-first y sincronización oportunista.
- Cifrado extremo a extremo antes de intercambiar contenido privado.
- Nodos y repetidores únicamente con consentimiento explícito.
- Store-and-forward solo cuando exista una ruta de red real.
- IA opcional, aislada de los mensajes privados por defecto.
- No borrar contenido del usuario automáticamente.

## Noticias y actualizaciones

La app incluye un centro de noticias y un cuadro de actualización opcional. El contenido se administra desde comandos slash de un bot de Discord y se distribuye mediante un Content API con almacenamiento de imágenes. Consulta `docs/NEWS-AND-UPDATES.md`, `services/discord-publisher/README.md` y `services/content-api/README.md` para configuración. El servicio debe desplegarse y la variable NEXO_API_BASE_URL debe configurarse en GitHub antes de que estas funciones remotas estén activas.

## Documentación

Consulta `docs/` para arquitectura, seguridad, compatibilidad, roadmap y desarrollo.

## Desarrollo

El cliente inicial usa Flutter. Consulta `docs/DEVELOPMENT.md` antes de compilar. Para artefactos descargables y las limitaciones de firma de iOS, revisa `docs/RELEASES.md`.

## Licencia

Pendiente de definir por el propietario del proyecto.
