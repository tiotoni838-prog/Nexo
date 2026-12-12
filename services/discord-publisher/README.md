# NEXO RED Discord Publisher

Bot de Discord con comandos slash para publicar noticias y versiones oficiales
en la aplicación mediante NEXO RED Content API.

## Comandos

- /nexo noticia publicar: título, texto, categoría, imagen adjunta opcional,
  enlace HTTPS, fecha programada y fecha de expiración opcional.
- /nexo noticia eliminar: elimina una noticia por su ID.
- /nexo version publicar: versión, build, URL de descarga y notas para Android,
  iPhone/iPad, Windows, Linux o macOS.

Si no indicas expiración, la noticia permanece hasta que la elimines. Si
programas una fecha futura, no aparece en la aplicación hasta esa fecha.
Publicar una versión activa el aviso opcional en los clientes compatibles.

## Configuración

1. Crea una aplicación y un bot en Discord Developer Portal.
2. Invítalo con los scopes bot y applications.commands.
3. Instala Node.js 20+ y ejecuta npm install.
4. Configura estas variables de entorno sin subirlas a GitHub:
   - DISCORD_TOKEN
   - NEXO_CONTENT_API
   - NEXO_ADMIN_TOKEN
5. Ejecuta npm start y mantén el proceso en línea.

Restringe quién puede usar el bot mediante permisos de canal/roles de Discord.
El token de administración solo debe existir en el Worker y en el entorno
privado del bot. Nunca lo incluyas en la app Flutter.
