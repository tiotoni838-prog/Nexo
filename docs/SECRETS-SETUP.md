# Configuración segura de secretos para NEXO RED

Esta guía indica dónde se configura cada valor. **No envíes ningún token por el chat, no lo pegues en archivos del repositorio y no lo publiques en capturas de pantalla.**

## 1. Dónde se guardan

1. Abre https://github.com/tiotoni838-prog/Nexo.
2. Pulsa **Settings**.
3. En el menú izquierdo entra en **Secrets and variables** → **Actions**.
4. Para contraseñas y tokens, abre **Secrets** → **New repository secret**.
5. Para URLs e identificadores no secretos, abre **Variables** → **New repository variable**.

Los secretos no se pueden volver a leer completos después de guardarlos. Si uno se filtra, revócalo en el servicio que lo emitió y genera otro.

## 2. Firma Android para actualizaciones

Estos cuatro secretos permiten firmar futuras versiones con una clave Android permanente:

| Nombre exacto | Contenido |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Archivo JKS de firma convertido a una sola cadena Base64. |
| `ANDROID_KEYSTORE_PASSWORD` | Contraseña del archivo JKS. |
| `ANDROID_KEY_ALIAS` | Alias de la clave. |
| `ANDROID_KEY_PASSWORD` | Contraseña de la clave. |

La clave se genera una sola vez y debe guardarse con una copia de respaldo fuera de GitHub. No la regeneres para cada publicación. El workflow la utiliza en el runner y el archivo privado se elimina al terminar el trabajo. Los cuatro secretos son obligatorios para publicar APKs de Android: el pipeline ahora se detiene si faltan, en lugar de publicar un APK firmado con una clave temporal que no permite actualizar de forma fiable.

**Sobre el APK que ya instalaste:** si fue firmado con una clave temporal de depuración de un runner anterior de GitHub, no podrá actualizarse en el mismo paquete con la nueva clave permanente. Android comprueba la identidad de firma al actualizar una aplicación. Puede ser necesaria una única desinstalación e instalación de transición; desinstalar puede borrar los datos locales. Después se debe conservar siempre el mismo `applicationId` y el mismo keystore.

## 3. Desplegar el servicio de noticias y versiones

En Cloudflare crea primero:
- Un namespace de Workers KV para noticias y manifiestos.
- Un bucket de R2 para imágenes.

Después crea un API Token de Cloudflare con permisos para desplegar Workers, editar Workers KV y escribir en R2 para la cuenta correspondiente.

Añade estos **Secrets**:

| Nombre | Valor |
|---|---|
| `CLOUDFLARE_API_TOKEN` | Token API privado de Cloudflare. |
| `NEXO_ADMIN_TOKEN` | Token aleatorio largo de administración. |

Añade estas **Variables**:

| Nombre | Valor |
|---|---|
| `CLOUDFLARE_ACCOUNT_ID` | ID de 32 caracteres de tu cuenta Cloudflare. |
| `NEWS_KV_NAMESPACE_ID` | ID de 32 caracteres del namespace KV. |
| `NEXO_NEWS_R2_BUCKET` | Nombre exacto del bucket R2. |

Luego abre **Actions** → **Deploy NEXO RED Content API** → **Run workflow**. El workflow configura Wrangler, establece `NEXO_ADMIN_TOKEN` en el Worker como secreto `ADMIN_TOKEN` y despliega el servicio. Si falta algún identificador de Cloudflare, el job se omite; si faltan secretos privados, el despliegue falla mostrando el nombre del valor que falta, nunca su contenido.

Cuando el primer despliegue muestre la dirección HTTPS de tu Worker, añade la variable:

- `NEXO_API_BASE_URL`: la dirección del Worker, sin barra final.

Esa variable se inyecta en las siguientes compilaciones de NEXO RED. El mismo URL se utiliza para el bot como `NEXO_CONTENT_API`.

## 4. Bot de Discord: dónde pegar su token

El token del bot se obtiene en [Discord Developer Portal](https://discord.com/developers/applications) → tu aplicación → **Bot**.

El proceso actual del bot necesita estas variables en el entorno privado del servicio que lo mantenga conectado:

| Nombre | Tipo | Valor |
|---|---|---|
| `DISCORD_TOKEN` | Secreto | Token del bot de Discord. |
| `NEXO_CONTENT_API` | Variable | URL HTTPS del Worker. |
| `NEXO_ADMIN_TOKEN` | Secreto | El mismo token que configuraste como `ADMIN_TOKEN` en Cloudflare. |

**Importante:** el bot actual utiliza una conexión Gateway persistente. Debe ejecutarse en un hosting/proceso que permanezca activo. Guardar `DISCORD_TOKEN` en GitHub Actions no inicia el bot ni entrega ese secreto automáticamente a un proveedor externo. También debes introducirlo en la sección **Environment Variables / Secrets** del hosting donde se ejecute Node.js. GitHub Actions no debe utilizarse como alojamiento permanente para mantener un bot conectado 24/7.

No pegues el token en el código, en un issue, en Discord ni en este chat.

## 5. Protección

No compartas tokens, keystores, contraseñas, certificados ni perfiles de firma. Limita el acceso a Secrets a los colaboradores que realmente administren el proyecto. Si el token de Discord se expone, revócalo en Discord Developer Portal y crea uno nuevo; borrar el mensaje no invalida el token.
