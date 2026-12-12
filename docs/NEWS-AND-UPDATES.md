# Noticias y actualizaciones de NEXO RED

## Experiencia de la persona usuaria

- La sección Noticias muestra anuncios oficiales con texto, categoría, imagen,
  fecha y enlace opcional.
- Las noticias futuras no aparecen hasta su fecha de publicación.
- Una noticia con fecha de expiración deja de aparecer al llegar esa fecha.
- Una noticia sin expiración permanece publicada hasta que un administrador
  la elimine desde Discord.
- La app consulta el manifiesto correspondiente al sistema operativo.
- Cuando hay una versión más reciente, aparece un cuadro opcional con las
  notas y dos decisiones: actualizar o quedarse con la versión instalada.
- Si la persona elige quedarse, la app continúa funcionando y no repite el
  mismo aviso para esa versión/build. Una publicación posterior vuelve a
  activar el aviso.
- La sección Actualizar permite comprobar manualmente y descargar la versión
  más reciente. Cuando no hay una versión nueva, muestra que el dispositivo
  está al día y no ofrece un botón de descarga.
- Los fallos de Internet nunca bloquean el inicio ni el uso local de la app.

## Flujo de publicación

Discord administrator
  -> Discord slash command
  -> NEXO RED Content API (token privado)
  -> Cloudflare KV (noticias/manifiestos)
  -> Cloudflare R2 (imágenes)
  -> clientes NEXO RED

El bot y el Worker mantienen el secreto de administración. La app solo recibe
datos públicos; nunca contiene el token de Discord ni el token administrativo.

## Comandos Discord

- /nexo noticia publicar: título, texto, categoría, imagen adjunta, enlace,
  fecha futura opcional y fecha de expiración opcional.
- /nexo noticia eliminar: elimina el anuncio y su imagen guardada.
- /nexo version publicar: plataforma, versión, número de build, URL HTTPS del
  paquete y notas de versión.

Los comandos solo se permiten a miembros con permiso Administrator. Las
imágenes se copian desde el adjunto de Discord al bucket R2, no se conserva
una URL temporal de Discord.

## Configuración de compilación

Después de publicar los paquetes, el workflow añade metadatos de versión legibles por la aplicación a la publicación pública de GitHub. Por eso la comprobación de actualizaciones funciona incluso antes de desplegar Cloudflare: si el Content API no está configurado, la app consulta la publicación `nexo-red-latest` y obtiene la versión, el build y el instalador correspondiente.\n\nCuando el Content API está configurado, el workflow también puede registrar automáticamente los manifiestos Android, Windows, Linux y macOS usando `NEXO_API_BASE_URL` y `NEXO_ADMIN_TOKEN`. iOS no se registra hasta disponer de un paquete firmado e instalable.\n\nEl cliente Flutter recibe la URL pública del Worker mediante el define
NEXO_API_BASE_URL. Los workflows usan la variable de repositorio de GitHub
con ese nombre. Sin ella, las noticias muestran que el servicio aún no está configurado, pero la comprobación de versiones continúa mediante GitHub Releases.

## Límites de instalación

El cuadro de actualización abre el enlace de descarga del sistema operativo;
no instala silenciosamente ni sustituye la elección del usuario. Android
puede abrir un APK compatible, Windows/macOS/Linux reciben sus paquetes y Web
abre el destino publicado. iPhone/iPad requieren distribución iOS firmada y
un canal válido de instalación (por ejemplo TestFlight/App Store o un método
empresarial autorizado); un IPA sin firma no se instala directamente.
