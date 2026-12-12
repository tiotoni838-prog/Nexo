# NEXO RED — transporte sin Internet

## Objetivo

Permitir que dos dispositivos intercambien mensajes cifrados sin Internet
cuando exista una ruta física compatible. «Sin Internet» no significa «sin
ninguna conexión»: se necesita Bluetooth, una red Wi-Fi local, Wi-Fi Direct,
un nodo intermedio u otro enlace real.

## Reglas obligatorias

- Guardar un mensaje localmente no significa que fue enviado.
- La aceptación del adaptador no significa que el destinatario lo recibió.
- Solo un recibo autenticado y verificado puede avanzar el estado de entrega.
- El contenido privado se cifra antes de entrar en cualquier adaptador.
- Los nodos repetidores son voluntarios, revocables y no pueden leer el contenido.
- No se promete alcance ni funcionamiento en segundo plano sin pruebas reales.

## Etapas de implementación

1. Modelo de dominio: mensajes cifrados, estados explícitos y contrato común.
   Esta etapa introduce contratos, no un transporte real.
2. Persistencia local: base transaccional, cola de salida, deduplicación,
   migraciones y recuperación después de reiniciar.
3. Identidad y seguridad: identidad por dispositivo, intercambio autenticado
   de claves, cifrado de extremo a extremo y recibos verificados. Se debe
   seleccionar un protocolo auditado; no se diseñará criptografía propia.
4. Enlace directo: adaptadores de proximidad probados por sistema operativo.
   Bluetooth y Wi-Fi Direct tienen diferencias entre Android, iOS y escritorio.
5. Reenvío opcional: nodos store-and-forward con consentimiento, cuotas,
   expiración, protección contra spam y revocación.
6. Pruebas de campo: pérdida de conexión, duplicados, reloj incorrecto,
   batería baja, permisos denegados, reinicio e incompatibilidad.

## Límites por plataforma

- Android: requiere permisos y las reglas cambian según la versión.
- iOS: APIs de proximidad y segundo plano restringidas; no se puede prometer
  retransmisión continua.
- Windows, Linux y macOS: soporte sujeto a hardware, controladores y APIs.
- Web: el navegador limita radios y segundo plano; no equivale a una app nativa.

## Estado verificable

El modelo de dominio y la interfaz TransportAdapter existen. Todavía no hay
adaptadores Bluetooth, Wi-Fi Direct o P2P implementados. Por eso la aplicación
aún no puede enviar mensajes sin Internet. No se debe mostrar «conectado»,
«enviado» o «entregado» hasta implementar y probar la ruta correspondiente.
