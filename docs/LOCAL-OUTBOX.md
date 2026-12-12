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

## Despacho hacia transportes

OutboxDispatcher toma los mensajes en estado queuedLocally y prueba los
adaptadores registrados en el orden configurado. Un resultado accepted significa
únicamente que el adaptador local aceptó el contenido; no demuestra que el
dispositivo remoto lo recibió.

Cuando un adaptador acepta un mensaje, el dispatcher no intenta enviarlo por
una segunda ruta, incluso si falla la escritura local del nuevo estado. Esta
regla evita provocar duplicados conocidos al cambiar de transporte después de
una aceptación ambigua. El informe separa los mensajes aceptados, diferidos y
los fallos al persistir el estado. Los recibos del peer y la deduplicación
remota siguen siendo necesarios para una entrega fiable.

Los datos almacenados son ciphertext, pero SharedPreferences no proporciona
por sí solo cifrado de datos en reposo. La seguridad del contenido depende de
que el cifrado de extremo a extremo ocurra antes de llamar a enqueue. No guardar
claves privadas, tokens ni texto plano en esta cola.

Un registro persistido en estado queuedLocally no significa que se haya enviado.
Solo los eventos verificados de los adaptadores y los recibos autenticados
pueden avanzar el estado de entrega.
