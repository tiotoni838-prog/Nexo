# Conectar las noticias de NEXO RED con ChatGPT

## Qué se puede conectar

El bot de Discord y NEXO Content API ya comparten un secreto de administración. Para que ChatGPT pueda publicar noticias también, se puede crear un GPT personalizado y añadirle una Action basada en el contrato OpenAPI de este repositorio.

Esto **no conecta automáticamente el ChatGPT normal ni concede acceso a esta conversación**. El propietario debe configurar la Action en el creador de GPTs, introducir la URL real del Worker y guardar el token en el apartado privado de autenticación Bearer. La disponibilidad de crear GPTs/Actions depende del plan y de las funciones habilitadas en la cuenta.

## Generar un token real

No uses un token escrito en un chat ni uno inventado manualmente.

En un equipo de confianza con Node.js 20 o superior, descarga el repositorio y ejecuta:

```bash
node services/content-api/scripts/generate-admin-token.mjs
```

El programa genera 48 bytes aleatorios criptográficamente seguros y muestra el resultado una sola vez. Cópialo directamente a un gestor de contraseñas. No lo pegues en GitHub, Discord, capturas ni conversaciones.

## Guardarlo en Cloudflare

Desde la carpeta `services/content-api`, ejecuta:

```bash
npx wrangler secret put ADMIN_TOKEN
```

Cuando Wrangler lo solicite, pega el token generado. Después despliega el Worker:

```bash
npx wrangler deploy
```

El secreto `ADMIN_TOKEN` valida el bot de Discord y `CHATGPT_ADMIN_TOKEN` valida el acceso independiente del GPT. Ambos pueden administrar noticias, pero deben ser distintos.

## Compartirlo entre servicios sin publicarlo

Genera un segundo token independiente para ChatGPT y guárdalo en los campos privados correspondientes:
- Cloudflare Worker: `CHATGPT_ADMIN_TOKEN` (secreto independiente).
- Servicio privado del bot Discord: `NEXO_ADMIN_TOKEN` (el mismo valor que `ADMIN_TOKEN` en Cloudflare).
- GitHub Actions: Repository Secret `NEXO_ADMIN_TOKEN`, si el workflow de despliegue lo necesita.
- GPT personalizado: autenticación de la Action → API Key → Bearer, pegando el token en el campo secreto.

No pongas el token en el archivo OpenAPI. El archivo `docs/chatgpt-actions-openapi.yaml` solo contiene el contrato de la API. Sustituye `YOUR-NEXO-CONTENT-WORKER` por el host real del Worker desplegado.

## Configurar el GPT

1. Abre el creador de GPTs de ChatGPT, si tu cuenta tiene acceso.
2. Crea un GPT privado, por ejemplo **NEXO RED News Manager**.
3. En Actions, importa `docs/chatgpt-actions-openapi.yaml`.
4. Cambia el servidor por la URL HTTPS real de tu Worker.
5. En Authentication, elige API Key, Bearer y pega el secreto en el campo privado.
6. Prueba primero listar noticias; luego publica una noticia de prueba y elimínala.
7. Mantén el GPT privado y no compartas el GPT con otras personas.

El GPT tendrá permisos administrativos equivalentes al token: puede listar, publicar, editar y eliminar noticias. Por eso, solo debes añadir estas operaciones si entiendes ese alcance. No uses el token administrativo en un GPT público o compartido.

## Bot de Discord

El bot continúa usando:
- `DISCORD_TOKEN`: secreto independiente emitido por Discord Developer Portal.
- `NEXO_CONTENT_API`: URL HTTPS del Worker.
- `CHATGPT_ADMIN_TOKEN`: el mismo secreto administrativo del Worker.

El token de Discord no es el token de NEXO. Nunca se intercambian ni se pegan uno en el lugar del otro.

## Revocación

Si el token se comparte accidentalmente, genera uno nuevo, actualiza `ADMIN_TOKEN` y/o `CHATGPT_ADMIN_TOKEN` en Cloudflare, y sincroniza únicamente los servicios que usen el token rotado. El token anterior deja de servir después de que el Worker use el nuevo secreto.
