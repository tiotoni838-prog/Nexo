# NEXO RED

NEXO RED es un proyecto de comunicación multiplataforma con arquitectura local-first.

## Estado actual

Este repositorio comienza con una base de arquitectura y una aplicación Flutter inicial. La aplicación ya incluye identidad local de instalación, agenda local de contactos, cola de salida provisional y un formato versionado para sobres cifrados. Todavía no implementa envío real, cifrado de extremo a extremo, llamadas, transferencia multimedia ni transporte P2P. Ningún estado de entrega debe mostrarse como real hasta que exista confirmación verificable.

## Plataformas objetivo

- Android
- iOS
- Windows
- Linux
- macOS
- Web (objetivo posterior, sujeto a compatibilidad de funciones)

La disponibilidad de funciones depende de APIs, permisos y restricciones de cada sistema operativo. En particular, iOS no permite ejecución continua arbitraria en segundo plano.

## Principios

- Arquitectura local-first y sincronización oportunista.
- Cifrado extremo a extremo antes de intercambiar contenido privado.
- Nodos y repetidores únicamente con consentimiento explícito.
- Store-and-forward solo cuando exista una ruta de red real.
- IA opcional, aislada de los mensajes privados por defecto.
- No borrar contenido del usuario automáticamente.

## Documentación

Consulta `docs/` para arquitectura, seguridad, compatibilidad, roadmap y desarrollo.

## Desarrollo

El cliente inicial usa Flutter. Consulta `docs/DEVELOPMENT.md` antes de compilar. Para artefactos descargables y las limitaciones de firma de iOS, revisa `docs/RELEASES.md`.

## Licencia

Pendiente de definir por el propietario del proyecto.
