# NEXO RED — Agent Bridge (primer módulo)

Servicio privado para vincular un asistente de IA con NEXO RED sin revelar el token de Discord al asistente. El bot mantiene el token de Discord dentro del proceso del bridge; el asistente recibe un token de acceso limitado y revocable.

## Qué incluye esta primera entrega

- Código de vinculación de 8 caracteres, generado localmente, con vencimiento configurable (10 minutos por defecto).
- Código almacenado como SHA-256; no se guarda en texto claro.
- Consumo atómico en SQLite: un código solo puede ser reclamado por un asistente.
- Token de agente aleatorio, mostrado una sola vez y almacenado únicamente como hash.
- Token de agente con vencimiento (30 días por defecto) y revocación propia.
- Endpoints de estado, identidad del bot y lectura de servidores permitidos.
- Discord token leído exclusivamente desde el entorno privado del bridge; nunca se devuelve por API ni se registra.
- Gemini permanece en el entorno del asistente: el bridge no necesita ni solicita su API key.

Esta es una base funcional de vinculación y comprobación, no un administrador completo de Discord. Las acciones de escritura/moderación deben añadirse por permisos explícitos y con confirmación.

## Requisitos

- Node.js 22 o superior.
- npm.
- Aplicación y bot creados en Discord Developer Portal.
- Un servidor privado persistente para ejecutar el proceso.
- Para exponer el servicio fuera de localhost: dominio HTTPS, proxy inverso y firewall. No expongas HTTP plano a Internet.

## Instalación

Desde esta carpeta:

```bash
npm install
cp .env.example .env
```

Edita `.env` **directamente en el servidor privado**. Rellena `DISCORD_BOT_TOKEN` allí; no lo pegues en GitHub, ChatGPT, Discord ni en el documento de instrucciones.

```bash
npm run pair:create
npm start
```

El comando `pair:create` muestra un código temporal. Entrégalo al asistente privado por el canal privado que controles.

## Vinculación del asistente

El asistente reclama el código enviando:

```http
POST /v1/pair/claim
Content-Type: application/json

{
  "code": "CODIGO_DE_8_CARACTERES",
  "label": "Mi asistente privado"
}
```

Respuesta de éxito (ejemplo de estructura; no es una credencial real):

```json
{
  "status": "paired",
  "accessToken": "nexo_agent_TOKEN_MOSTRADO_UNA_SOLA_VEZ",
  "tokenType": "Bearer",
  "expiresAt": "FECHA_ISO"
}
```

El asistente debe guardar `accessToken` en su almacén privado de secretos. Nunca debe imprimirlo ni devolverlo en mensajes, logs, reportes o archivos compartidos.

## Endpoints iniciales

- `GET /health`: salud pública mínima del proceso.
- `POST /v1/pair/claim`: reclama un código temporal de un solo uso.
- `GET /v1/agent/status`: verifica bridge, Discord y autorización.
- `GET /v1/agent/discord/identity`: identidad del bot, sin token.
- `GET /v1/agent/discord/guilds`: lista únicamente servidores incluidos en `ALLOWED_GUILD_IDS`.
- `POST /v1/agent/tokens/revoke-self`: revoca el token que hizo la solicitud.

Todas las rutas `/v1/agent/*` requieren `Authorization: Bearer <token-de-agente>`.

## Google Gemini

La clave de Gemini pertenece al entorno privado del asistente, no al bridge. El asistente puede instalar el SDK oficial `@google/genai` en su propio proyecto y guardar la clave como `GOOGLE_API_KEY` en su secret manager. No incluyas esa clave en el archivo de instrucciones, en el repositorio ni en las solicitudes al bridge.

## Prueba de conexión

Desde el entorno del asistente, con el token de agente guardado como secreto:

```bash
curl -fsS http://127.0.0.1:8787/v1/agent/status \
  -H "Authorization: Bearer $NEXO_AGENT_ACCESS_TOKEN"
```

Debe devolver `status: connected`, `bridge: online`, `discord: authenticated` y `assistant: authorized`. Si el asistente corre en otra máquina, sustituye localhost por el host privado y exige HTTPS.

## Límites y seguridad antes de producción

- Mantén el bridge en localhost o red privada; para acceso remoto usa HTTPS, firewall y autenticación adicional en el proxy.
- Usa un usuario de sistema sin privilegios y permisos restrictivos sobre `.env` y `data/`.
- No actives intents privilegiados de Discord si no son necesarios.
- Añade allowlist de servidores con `ALLOWED_GUILD_IDS`.
- No concedas permisos de administrador al bot si solo necesita leer.
- Configura copias de seguridad cifradas de la base SQLite.
- Rotación/revocación: elimina el token comprometido de la tabla o revócalo con su endpoint; rota también el token de Discord desde Developer Portal si se expuso.
- El endpoint de claim debe permanecer detrás de HTTPS cuando se use fuera de localhost.
- Esta primera versión no ofrece aún publicar mensajes, administrar roles, borrar canales ni operar NEXO RED completo.
