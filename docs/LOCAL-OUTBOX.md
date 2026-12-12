# NEXO RED — cola local de mensajes

## Implementación actual

La primera cola persistente usa SharedPreferences y serializa únicamente:
identificadores, marcas de tiempo, estado, nonce e información cifrada del
mensaje. No debe recibir texto plano ni archivos multimedia sin cifrar.

Incluye:
- Inserción idempotente por identificador de mensaje.
- Recuperación de mensajes después de reiniciar la aplicación.
- Estados explícitos y transiciones secuenciales.
- Reintento de mensajes marcados como fallidos.
- Eliminación individual y limpieza de la cola.

## Límites conocidos

SharedPreferences es almacenamiento clave-valor, no una base de datos
transaccional. Esta implementación es adecuada como primera prueba de concepto,
pero no como almacenamiento definitivo de una aplicación de mensajería a gran
escala. Antes de producción se debe migrar a SQLite/Drift con transacciones,
índices, migraciones, límites de tamaño y pruebas de recuperación.

Los datos almacenados son ciphertext, pero SharedPreferences no proporciona
por sí solo cifrado de datos en reposo. La seguridad del contenido depende de
que el cifrado de extremo a extremo ocurra antes de llamar a enqueue. No guardar
claves privadas, tokens ni texto plano en esta cola.

Un registro persistido en estado queuedLocally no significa que se haya enviado.
Solo los eventos verificados de los adaptadores y los recibos autenticados
pueden avanzar el estado de entrega.
