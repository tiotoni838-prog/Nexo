# NEXO RED

**Comunicación multiplataforma. Un diseño propio, claro y personalizable.**

## Descargas oficiales

**[ABRIR LA PÁGINA DE DESCARGAS](https://github.com/tiotoni838-prog/Nexo/releases/tag/nexo-red-latest)**

En esa página se publican los instaladores de cada sistema. Los enlaces directos son:

| Dispositivo | Descarga |
|---|---|
| Android | [Descargar APK universal](https://github.com/tiotoni838-prog/Nexo/releases/download/nexo-red-latest/NEXO-RED-Android.apk) |
| Windows 10/11 x64 | [Descargar instalador EXE](https://github.com/tiotoni838-prog/Nexo/releases/download/nexo-red-latest/nexo-red-windows-setup.exe) |
| Linux Debian/Ubuntu x64 | [Descargar paquete DEB](https://github.com/tiotoni838-prog/Nexo/releases/download/nexo-red-latest/nexo-red-linux-amd64.deb) |
| macOS | [Descargar imagen DMG](https://github.com/tiotoni838-prog/Nexo/releases/download/nexo-red-latest/nexo-red-macos.dmg) |
| Web | [Paquete del sitio web](https://github.com/tiotoni838-prog/Nexo/releases/download/nexo-red-latest/nexo-red-web.zip) |

**Android:** descarga el archivo APK y ábrelo para instalarlo; no necesitas extraer ZIP.

**iPhone/iPad:** la compilación técnica de iOS existe, pero todavía no hay un instalador público firmado. Para instalar en un iPhone se necesita firma y distribución válidas de Apple, como TestFlight o App Store. No descargues un archivo iOS sin firma esperando que se instale.

## Qué es NEXO RED

NEXO RED está construida para Android, iPhone/iPad, Windows, Linux, macOS y Web. La meta es ofrecer chats, contactos, grupos, estados, llamadas y videollamadas mediante Internet, y aprovechar Bluetooth o redes Wi-Fi locales para comunicarse cuando no haya Internet y exista una ruta física disponible.

La aplicación tiene una identidad visual propia y opciones de personalización. No utiliza la marca ni los recursos visuales de WhatsApp.

## Estado de desarrollo

Las compilaciones de Android, iOS, Windows, Linux, macOS y Web se generan en GitHub Actions. El análisis automático y los tests del proyecto han pasado en la última ejecución confirmada de la rama de desarrollo.

Eso no significa que todas las funciones estén acabadas. La mensajería completa entre usuarios, grupos sincronizados, llamadas de audio y vídeo, multimedia, sincronización en Internet, identidad criptográfica y distribución iOS firmada todavía necesitan integración y pruebas reales. NEXO RED no debe presentarse como sustituto plenamente funcional de otros mensajeros hasta terminar esas partes.

## Noticias y actualizaciones

NEXO RED incluye el código del feed de noticias y del comprobador de actualizaciones. Para activarlos hace falta desplegar el Content API de Cloudflare y configurar sus secretos. El bot de Discord puede publicar noticias y versiones, pero necesita un hosting Node.js que permanezca en línea.

- [Código de desarrollo](https://github.com/tiotoni838-prog/Nexo/tree/nexo-red-development)
- [Guía de secretos de GitHub, Cloudflare y Discord](https://github.com/tiotoni838-prog/Nexo/blob/nexo-red-development/docs/SECRETS-SETUP.md)
- [Detalles de descargas y firma](https://github.com/tiotoni838-prog/Nexo/blob/nexo-red-development/docs/RELEASES.md)
- [Historial de versiones](https://github.com/tiotoni838-prog/Nexo/releases)
- [Comprobaciones automáticas](https://github.com/tiotoni838-prog/Nexo/actions)

**Nota:** la publicación actual es una prepublicación de desarrollo. Una compilación correcta verifica la generación del paquete, no demuestra por sí sola que llamadas, mensajería, seguridad o instalación en todos los dispositivos estén completas.
