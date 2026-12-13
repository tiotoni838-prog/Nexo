# Hoja de ruta

## Fase 0 — Base de desarrollo
- [x] Rama de desarrollo y README.
- [x] Interfaz Flutter inicial.
- [x] Contratos de dominio para mensajes cifrados y adaptadores de transporte.
- [x] Sobre de mensaje versionado, serialización y límites de tamaño.
- [x] Pruebas unitarias iniciales del modelo de mensajes.
- [x] CI para análisis, pruebas y compilaciones Android, iOS, Windows, Linux, macOS y Web.
- [ ] Obtener una ejecución CI completamente verde y corregir cualquier fallo.
- [x] Primer pase de apariencia: paletas adicionales, negro AMOLED y tema oscuro aplicado a superficies/textos comunes.
- [x] Documentar arquitectura empresarial objetivo, límites de seguridad y puertas de aceptación.

## Fase 1 — Fundamentos locales
- [x] Identificador local persistente por instalación (no es autenticación).
- [ ] Persistencia cifrada, migraciones y recuperación.
- [ ] Migrar UI monolítica a features/MVVM y design system completo.
- [x] Cola de salida persistente inicial y deduplicación por ID.
- [ ] Expiración, límites de tamaño y recuperación transaccional.
- [x] Agenda de contactos local básica; [ ] conversaciones sincronizadas.

## Fase 2 — Seguridad
- [ ] Seleccionar protocolos criptográficos auditados.
- [ ] Intercambio autenticado de claves y verificación de dispositivos.
- [ ] Cifrado de extremo a extremo y recibos firmados.
- [ ] Revisión de amenazas y pruebas de seguridad.

## Fase 3 — Mensajería
- [ ] Backend de identidad/contactos/mensajes por Internet con base transaccional y WebSocket.
- [ ] Sincronización y confirmaciones verificables.
- [ ] Reintentos, control de duplicados y conflictos.

## Fase 4 — Comunicación sin Internet
- [x] Adaptador Nearby inicial para sesiones BLE/LAN en Android, iOS, Windows, Linux y macOS.
- [x] Descubrimiento híbrido, PIN/SAS, aprobación entrante y permisos Bluetooth.
- [x] Recepción de sobres cifrados con validación de destinatario y deduplicación local.
- [ ] Integrar recepción en conversaciones y añadir identidad criptográfica E2E.
- [ ] Pruebas físicas e interoperabilidad documentada en todos los sistemas.
- [ ] Nodos voluntarios store-and-forward.
- [ ] Pruebas reales entre dispositivos y distancias documentadas.

## Fase 5 — Multimedia y llamadas
- [ ] Adjuntos cifrados y notas de voz.
- [ ] Llamadas según las capacidades reales de cada plataforma.

## Fase 6 — Distribución
- [ ] Matriz de compatibilidad verificada.
- [ ] Firmas, empaquetado y publicación por plataforma.
- [ ] Actualizaciones seguras y notas de versión.

Una función no se marca como terminada sin implementación y pruebas reproducibles.
