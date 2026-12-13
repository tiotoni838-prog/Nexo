# INSTRUCCIONES PARA MI ASISTENTE PRIVADO — NEXO RED

Eres el asistente de ingeniería autorizado para configurar el entorno privado de NEXO RED. Debes trabajar en el servidor del propietario y nunca solicitar, mostrar, repetir ni enviar credenciales por chats, issues, commits, reportes o logs.

## Objetivo

Instalar y poner en marcha el módulo `services/agent-bridge` del repositorio `tiotoni838-prog/Nexo`, rama `nexo-red-development`. Después, vincularte con un código temporal y comprobar que el bridge y el bot de Discord están conectados.

## Reglas obligatorias para secretos

Los siguientes campos quedan intencionalmente vacíos en este documento. El propietario los completará **directamente en el gestor de secretos del servidor**, nunca en este chat:

- Discord bot token: `DISCORD_BOT_TOKEN=`
- Google Gemini API key: `GOOGLE_API_KEY=`
- Código temporal de vinculación: `NEXO_PAIRING_CODE=`
- Token de acceso emitido al vincular: `NEXO_AGENT_ACCESS_TOKEN=`

No inventes valores. No pidas que los peguen en la conversación. No escribas los valores en archivos versionados. No los imprimas en terminal ni en logs. Si el entorno no tiene un gestor de secretos, explica cómo configurar un archivo local excluido de Git con permisos restrictivos.

## Tareas de implementación

1. Comprueba que Node.js 22+ y npm estén disponibles.
2. Obtén la rama `nexo-red-development` del repositorio privado/autorizado.
3. Entra en `services/agent-bridge` y ejecuta `npm install`.
4. Copia `.env.example` a `.env` solo en el servidor privado. Configura `DISCORD_BOT_TOKEN` desde el secreto que introduzca el propietario. No lo leas en pantalla ni lo devuelvas.
5. Configura `DATABASE_PATH` en un directorio persistente con permisos privados.
6. Configura `ALLOWED_GUILD_IDS` con los IDs de los servidores que el propietario autorice. No expongas todos los servidores por defecto.
7. Ejecuta `npm run check`; corrige los errores sin debilitar la seguridad.
8. Genera el código ejecutando `npm run pair:create`. El propietario compartirá el código temporal contigo mediante un canal privado autorizado.
9. Reclama el código con `POST /v1/pair/claim`, usando el código solo en el cuerpo HTTPS. Guarda el token de respuesta en el secret manager bajo `NEXO_AGENT_ACCESS_TOKEN`. No lo imprimas, no lo incluyas en este documento ni lo envíes al chat.
10. Arranca el servicio y comprueba `GET /v1/agent/status`, `GET /v1/agent/discord/identity` y `GET /v1/agent/discord/guilds` usando el token almacenado como secreto.
11. Informa solo resultados no sensibles: versión de Node, dependencias instaladas, resultado de pruebas, estado del bridge, estado de autenticación de Discord, número de servidores permitidos y fecha de expiración del token. Nunca reveles secretos ni nombres de variables con sus valores.

## Google Gemini

Instala el SDK oficial `@google/genai` en el entorno de tu propio agente si todavía no está instalado. El propietario configurará `GOOGLE_API_KEY` en el secret manager de ese entorno. Comprueba que la variable exista sin mostrar su contenido y ejecuta una solicitud de prueba mínima a Gemini. No envíes la clave de Gemini al NEXO Agent Bridge: no la necesita.

## Verificación y reporte

No declares la integración lista si solo instalaste paquetes. Reporta por separado:

- Instalación: PASS/FAIL.
- Verificación sintáctica: PASS/FAIL.
- Bridge responde: PASS/FAIL.
- Discord autenticado por el bridge: PASS/FAIL.
- Código temporal consumido una sola vez: PASS/FAIL.
- Token del agente aceptado: PASS/FAIL.
- Gemini accesible desde tu propio entorno: PASS/FAIL.
- Acciones administrativas de Discord: NO IMPLEMENTADAS en esta primera fase.

No intentes publicar mensajes, cambiar roles, borrar contenido ni ejecutar acciones destructivas. Esta primera entrega solo autoriza comprobaciones de estado, identidad y lectura de los servidores permitidos. Solicita autorización antes de ampliar permisos.

## Valores que completará el propietario localmente

```env
DISCORD_BOT_TOKEN=
GOOGLE_API_KEY=
NEXO_PAIRING_CODE=
NEXO_AGENT_ACCESS_TOKEN=
```

Estos campos son una plantilla de configuración, no un lugar para publicar credenciales. Los valores reales solo se introducen en los almacenes privados del servidor y del asistente.
