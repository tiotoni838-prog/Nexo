# NEXO RED

**Una plataforma de comunicación multiplataforma, local-first y con identidad propia.**

NEXO RED está diseñada para Android, iPhone/iPad, Windows, Linux, macOS y Web. Su objetivo es combinar comunicación por Internet con conexiones cercanas cuando no exista Internet, siempre que haya una ruta física disponible (Bluetooth, Wi-Fi local o LAN).

## Descargar NEXO RED

**[ABRIR DESCARGAS OFICIALES](https://github.com/tiotoni838-prog/Nexo/releases/tag/nexo-red-latest)**

Los paquetes se publican como archivos separados en GitHub Releases. No descargues el ZIP de Actions para instalar Android.

| Plataforma | Archivo |
|---|---|
| Android | [NEXO-RED-Android.apk](https://github.com/tiotoni838-prog/Nexo/releases/download/nexo-red-latest/NEXO-RED-Android.apk) |
| Windows 10/11 x64 | [nexo-red-windows-setup.exe](https://github.com/tiotoni838-prog/Nexo/releases/download/nexo-red-latest/nexo-red-windows-setup.exe) |
| Linux Debian/Ubuntu x64 | [nexo-red-linux-amd64.deb](https://github.com/tiotoni838-prog/Nexo/releases/download/nexo-red-latest/nexo-red-linux-amd64.deb) |
| macOS | [nexo-red-macos.dmg](https://github.com/tiotoni838-prog/Nexo/releases/download/nexo-red-latest/nexo-red-macos.dmg) |
| Web | [nexo-red-web.zip](https://github.com/tiotoni838-prog/Nexo/releases/download/nexo-red-latest/nexo-red-web.zip) |

### iPhone y iPad

La compilación para iOS existe, pero todavía no hay un instalador público que se pueda tocar e instalar en un iPhone. Apple exige firma y un perfil de distribución válido. El archivo interno sin firma no es una aplicación instalable. La publicación para iOS se habilitará al completar la firma y el canal de distribución autorizado (TestFlight/App Store o distribución empresarial válida).

## Estado real de las funciones

La compilación multiplataforma ya genera paquetes de Android, iOS (compilación interna), Windows, Linux, macOS y Web. Eso no significa que todas las funciones de comunicación estén acabadas.

Ya existen identidad local del dispositivo, agenda local, estructura de sobres cifrados, cola local, almacenamiento de bandeja de entrada y una primera base de transporte cercano. Todavía faltan integrar y verificar en dispositivos reales la mensajería completa entre usuarios, el intercambio seguro de claves e identidad, grupos sincronizados, llamadas de audio y video, multimedia, sincronización por Internet y distribución iOS firmada.

No se anuncian como funcionales botones o servicios que todavía no están conectados.

## Noticias y actualizaciones desde Discord

NEXO RED incluye una base de noticias y manifiestos de versión. El bot de Discord puede publicar novedades, programar anuncios y publicar las URL de las nuevas versiones. Para activarlo hay que desplegar el Content API y ejecutar el bot en un servicio que permanezca en línea.

- [Guía de secretos y configuración](docs/SECRETS-SETUP.md)
- [Guía de noticias y actualizaciones](docs/NEWS-AND-UPDATES.md)
- [Configuración del bot de Discord](services/discord-publisher/README.md)
- [Configuración del Content API](services/content-api/README.md)

## Documentación

- [Arquitectura](docs/ARCHITECTURE.md)
- [Mensajería sin Internet](docs/OFFLINE-TRANSPORT.md)\n- [Llamadas locales sin Internet](docs/OFFLINE-CALLS.md)
- [Compatibilidad](docs/COMPATIBILITY.md)
- [Descargas, firma y publicación](docs/RELEASES.md)
- [Hoja de ruta](docs/ROADMAP.md)
- [Seguridad y privacidad](docs/SECURITY-AND-PRIVACY.md)

## Seguridad y actualizaciones

Las actualizaciones Android instaladas encima de una versión anterior requieren el mismo identificador de paquete y la misma clave de firma. El repositorio ahora admite configurar una clave persistente mediante secretos de GitHub; hay que cargarla antes de distribuir la primera versión actualizable estable. Si el APK que ya tienes fue firmado con una clave temporal, puede ser necesaria una instalación de transición.

No envíes tokens, contraseñas, certificados ni archivos de firma por el chat o dentro del código público. Usa los secretos del servicio correspondiente.

## Desarrollo

NEXO RED usa Flutter y tiene workflows para formato, análisis, pruebas y paquetes multiplataforma. Las compilaciones se ejecutan automáticamente al actualizar la rama `nexo-red-development`.

**Aviso:** una compilación correcta verifica que el proyecto se pudo compilar en los runners de CI; no sustituye las pruebas de llamadas, mensajería, seguridad, compatibilidad ni instalación real en dispositivos.
