# Arquitectura de NEXO RED

NEXO RED busca comunicación multiplataforma con arquitectura local-first. Cada cliente conserva su estado local y sincroniza cuando existe una ruta de red válida.

## Capas
1. Aplicación cliente Flutter.
2. Dominio: identidades, contactos, conversaciones, adjuntos y estados.
3. Persistencia local cifrada.
4. Seguridad: identidad criptográfica y cifrado extremo a extremo.
5. Transporte: Internet, conexiones locales compatibles y nodos autorizados.
6. Sincronización: colas persistentes, deduplicación y reintentos.

## Reglas
- Nunca inventar estados de envío, recepción o lectura.
- Comprobar las rutas antes de declararlas disponibles.
- Nodos repetidores requieren consentimiento, autenticación y revocación.
- Sin ruta física o nodo intermedio no se pueden transportar mensajes a distancia.

Esta versión solo contiene una interfaz inicial; las capas descritas son objetivos, no funciones ya implementadas.
