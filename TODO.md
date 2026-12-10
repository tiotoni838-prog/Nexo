# TODO — NEXO Frontier: Panel de Producción

## Catálogo operativo navegable

- [ ] La aplicación presenta la estructura de la especificación por dominios y temas.
- [ ] La navegación muestra fichas representativas con clave, título, dominio, tema y resumen.
- [ ] El catálogo deja preparado el reemplazo de la semilla por una importación paginada de los 100.000 documentos.

## Búsqueda, filtros y detalle

- [ ] Se puede buscar por texto en título, resumen y clave.
- [ ] Se puede filtrar por dominio, tema, estado y prioridad.
- [ ] Cada ficha se abre en una vista de detalle con metadatos, dependencias, responsable, evidencia y criterios de aceptación.
- [ ] El estado seleccionado y la ficha activa se conservan al cambiar entre las vistas principales.

## Seguimiento persistente

- [ ] Se pueden actualizar los estados pendiente, en progreso, bloqueado y completado.
- [ ] Se pueden asignar prioridades baja, media, alta y crítica.
- [ ] Los cambios de seguimiento se guardan en la base de datos gestionada y sobreviven a una recarga.
- [ ] El esquema incluye enlaces preparados para conectar requisitos con tareas, código y pruebas.

## Tablero de avance

- [ ] El dashboard muestra totales, avance, bloqueos y distribución por dominio y estado.
- [ ] Las métricas se calculan desde los registros persistidos, no desde valores fijos del cliente.
- [ ] Las vistas vacías, errores de carga y guardados muestran mensajes claros en español.

## Base para el prototipo jugable

- [ ] El panel deja visible la relación entre requisitos y futuros artefactos del prototipo.
- [ ] La estructura de proyecto documenta cómo añadir enlaces a código, pruebas y evidencias en una fase posterior.
