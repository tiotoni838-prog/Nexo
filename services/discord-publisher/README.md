# NEXO RED Discord Publisher

Bot de Discord para administrar noticias y publicar manifiestos de versión en
NEXO RED Content API. Requiere Node.js 20 o superior y mantiene una conexión
persistente con Discord.

## Comandos

- `/nexo noticia publicar`: título, texto, categoría, imagen adjunta,
  enlace HTTPS, fecha programada y expiración opcional.
- `/nexo noticia listar`: muestra las últimas noticias con sus IDs.
- `/nexo noticia editar`: modifica únicamente los campos indicados; conserva
  los demás. Permite reemplazar imagen, cambiar/quitar el enlace y ajustar fechas.
- `/nexo noticia eliminar`: elimina la noticia y su imagen administrada.
- `/nexo version publicar`: publica versión, build, descarga HTTPS y notas
  para Android, iOS, Windows, Linux, macOS o Web.

Discord limita los comandos a administradores mediante permisos por defecto y
el bot vuelve a comprobar el permiso al ejecutar cada operación. Las imágenes
JPEG, PNG y WebP se descargan exclusivamente desde la CDN oficial de Discord,
se limitan a 5 MB y se copian al almacenamiento de NEXO RED; no se guardan
enlaces temporales de adjuntos.

Las fechas deben ser ISO-8601. La expiración debe ser posterior a la fecha de
publicación. Las URL de enlaces y descargas deben usar HTTPS. Las llamadas a
Content API tienen timeout configurable y los errores se devuelven al
administrador sin exponer tokens.

## Configuración

1. Crea una aplicación y un bot en Discord Developer Portal.
2. Invítalo con los scopes `bot` y `applications.commands`.
3. Instala Node.js 20+ y ejecuta `npm install`.
4. Copia `.env.example` a `.env` en el servidor privado del bot y configura:
   - `DISCORD_TOKEN`
   - `NEXO_CONTENT_API`
   - `NEXO_ADMIN_TOKEN` (el mismo secreto configurado en Cloudflare Worker)
   - `NEXO_API_TIMEOUT_MS` (opcional; por defecto 12000 ms, rango 3000–30000)
5. Ejecuta `npm run check` para validar sintaxis y `npm start` para iniciar.

Mantén el proceso en un host persistente (por ejemplo, un servicio Node.js o
contenedor con reinicio automático). Configura los secretos en el gestor privado
del host; nunca los subas al repositorio ni los compartas en Discord.

## Seguridad y operación

- Usa HTTPS para Content API y conserva `NEXO_ADMIN_TOKEN` privado.
- Limita el acceso al bot y al canal de administración a personal de confianza.
- Rota el token de administración si sospechas que fue expuesto.
- Supervisa los logs del host y configura reinicio automático y alertas de caída.
- El bot no puede publicar si el Worker, KV/R2 o sus secretos no están
  desplegados y configurados correctamente.
