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

## Componentes locales implementados
- Identificador aleatorio persistente por instalación, sin valor de autenticación.
- Agenda local de contactos con validación y deduplicación por dirección.
- Cola local de sobres ya cifrados y codec de sobre versionado con límites de tamaño.
- La agenda y la identidad usan SharedPreferences como almacenamiento provisional; todavía no equivalen a una base de datos cifrada/transaccional.

## Componentes todavía no conectados
No hay actualmente un protocolo de cifrado E2E propio, servidor relay de Internet ni recepción integrada que valide y persista mensajes entrantes. El adaptador Nearby existe, pero aún debe conectarse al flujo de conversación y probarse en hardware real. La Web no dispone de transporte BLE Nearby. La interfaz debe mantener como no disponibles las funciones que aún no estén conectadas y verificadas.
