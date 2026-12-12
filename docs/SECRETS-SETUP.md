# Configuración segura de secretos para NEXO RED

Esta guía indica dónde configurar cada valor. **No envíes ningún token al chat, no lo pegues en un archivo del repositorio y no lo publiques en una captura de pantalla.**

## 1. Dónde se guardan los secretos de GitHub

1. Abre el repositorio: https://github.com/tiotoni838-prog/Nexo
2. Entra en **Settings**.
3. En el menú lateral abre **Secrets and variables** → **Actions**.
4. Para contraseñas y tokens, usa la pestaña **Secrets** → **New repository secret**.
5. Para direcciones públicas y nombres de configuración no secretos, usa **Variables** → **New repository variable**.

Los secretos no se muestran completos después de guardarlos. Si se filtra uno, revócalo en el servicio que lo emitió y crea otro.

## 2. Secretos de Android (para actualizaciones compatibles)

Estos cuatro secretos permiten firmar futuras versiones Android con la misma clave:

| Nombre exacto | Qué valor contiene |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Archivo JKS de firma convertido a una sola cadena Base64. |
| `ANDROID_KEYSTORE_PASSWORD` | Contraseña del JKS. |
| `ANDROID_KEY_ALIAS` | Alias elegido al crear la clave. |
| `ANDROID_KEY_PASSWORD` | Contraseña de la clave. |

La clave se genera una sola vez y se guarda en un lugar seguro con una copia de respaldo. No la regeneres para cada actualización. El workflow solo la usa durante la compilación y no la guarda en el repositorio.

Si no tienes un keystore existente, no inventes los valores ni reutilices una contraseña pública. Crea la clave en un equipo de confianza y guarda una copia segura antes de cargarla. La pérdida de esa clave puede impedir futuras actualizaciones de la app instalada.

**Aviso sobre tu APK de prueba:** si aquel APK fue firmado con una clave temporal creada por GitHub Actions, la nueva clave persistente no coincide y Android puede rechazar la actualización en el sitio. En ese caso necesitarás una instalación de transición. Desinstalar puede borrar el identificador local y los datos que solo estén guardados en ese teléfono.

## 3. Noticias y versiones: Content API

Variables del repositorio (pestaña **Variables**):

| Nombre | Valor |
|---|---|
| `NEXO_API_BASE_URL` | URL HTTPS pública del Content API, sin barra final. |

Secretos del repositorio (pestaña **Secrets**):

| Nombre | Valor |
|---|---|
| `CLOUDFLARE_API_TOKEN` | Token de Cloudflare con permisos para desplegar Workers y gestionar los recursos de este proyecto. |
| `NEXO_ADMIN_TOKEN` | Token aleatorio largo de administración. Debe coincidir con el secreto `ADMIN_TOKEN` del Worker y con el entorno privado del bot. |

El Content API también requiere un namespace de Cloudflare KV y un bucket R2. La configuración de sus identificadores se documenta en `services/content-api/README.md`. No pegues el token administrativo en la app Flutter.

## 4. Bot de Discord

- `DISCORD_TOKEN`: token del bot generado en Discord Developer Portal → tu aplicación → Bot.
- `NEXO_CONTENT_API`: dirección HTTPS del Content API.
- `NEXO_ADMIN_TOKEN`: el mismo token administrativo configurado en el Worker.

`DISCORD_TOKEN` y `NEXO_ADMIN_TOKEN` son secretos, nunca variables públicas. `NEXO_CONTENT_API` es una URL y no es secreto.

**Dónde colocarlos para que el bot funcione:** el proceso Node.js necesita recibir esas variables en el servicio donde esté ejecutándose. Si el bot se aloja en un proveedor externo, configura los valores en la sección Environment Variables / Secrets de ese proveedor. Guardarlos solamente en GitHub Settings no hace que un servicio externo los reciba.

El bot actual usa una conexión de Discord en tiempo real y debe permanecer en línea. GitHub Actions no es un alojamiento permanente: un workflow termina y no puede mantener el bot conectado 24/7. No uses un workflow temporal como sustituto de un servidor siempre activo.

## 5. Protección del token de Discord

No compartas el token con nadie, ni siquiera con administradores que no necesiten controlar el bot. Si lo publicas accidentalmente, vuelve a Discord Developer Portal y genera un token nuevo. No basta con borrar el mensaje donde lo pegaste.
