# Plan — NEXO Frontier: Panel de Producción

## Objetivo

Construir una aplicación web en español que transforme la especificación de NEXO: FRONTIER en un espacio de trabajo navegable. El primer corte debe servir para explorar el catálogo, encontrar fichas relevantes, seguir su estado y preparar la trazabilidad hacia el futuro prototipo jugable.

## Alcance de la primera entrega

- Dashboard de avance con métricas de catálogo y distribución por estado, prioridad y dominio.
- Navegación jerárquica por los dominios de la especificación.
- Búsqueda de fichas por texto con filtros de dominio, tema, estado y prioridad.
- Vista de detalle para una ficha, con resumen, estado, prioridad, dependencias, responsable, evidencia y criterios de aceptación.
- Actualización de estado y prioridad desde el detalle, persistida en la base de datos.
- Catálogo inicial semilla basado en los diez dominios y temas descritos por `00_FILE_CATALOG.json`, con fichas representativas que dejan visible el flujo de trabajo sin empaquetar 100.000 Markdown en el cliente.
- Preparación de la estructura para enlazar cada requisito con tareas, código y pruebas.

## Enfoque de implementación

Se reutiliza el starter React + Express + tRPC + Drizzle del proyecto `web-db-user`. El frontend usa React, Wouter, Tailwind y componentes Radix existentes. El backend añade tablas `spec_items` y `spec_links`, seed idempotente y procedimientos tRPC para listar, resumir y actualizar fichas. El cliente mantiene filtros en la URL y conserva la selección de ficha al cambiar entre dashboard, catálogo y detalle.

La persistencia vive en la base MySQL gestionada por el proyecto. Las migraciones son aditivas y el seed solo inserta filas con claves estables ausentes. No se introducen secretos ni integraciones externas en esta fase.

## Estructura principal

- `client/src/pages/Home.tsx`: shell del panel, dashboard, catálogo, filtros y detalle.
- `client/src/index.css`: sistema visual Comando orbital, responsivo y accesible.
- `drizzle/schema.ts`: usuarios, fichas de especificación y enlaces de trazabilidad.
- `server/db.ts`: pool MySQL y consultas/seed del catálogo.
- `server/routers.ts`: procedimientos tRPC públicos del panel.
- `scripts/seed-spec.ts`: semilla idempotente para desarrollo y despliegue.
- `public/manus-routes.json`: rutas declaradas del frontend.

## Diseño aprobado: Comando orbital

### Movimiento de diseño

Interfaz oscura de control orbital, entre centro de operaciones y archivo técnico. La composición prioriza una barra lateral estable y un lienzo de trabajo amplio, con bloques densos y legibles en lugar de una cuadrícula decorativa.

### Principios

- Precisión visible: estados, contadores y filtros tienen jerarquía clara.
- Densidad controlada: mucha información, pero con aire y separación consistente.
- Contraste operacional: cian para navegación y progreso; ámbar para riesgo y atención.
- Trazabilidad: cada ficha muestra de dónde viene y hacia qué artefactos puede enlazar.

### Filosofía de color

El fondo azul casi negro reduce fatiga y hace que los datos parezcan instrumentos. El cian `#19D3C5` marca foco y avance; el ámbar `#F2B84B` identifica riesgo, bloqueos y decisiones pendientes. Gris azulado para texto secundario mantiene la interfaz técnica sin convertirla en un terminal.

### Paradigma de layout

Barra lateral vertical de navegación + cabecera de contexto + superficies apiladas. El dashboard usa una banda de métricas y paneles asimétricos; el catálogo combina lista densa y panel de detalle persistente.

### Elementos distintivos

- Marca NEXO con punto orbital cian y etiqueta `FRONTIER / OPS`.
- Retícula sutil y líneas de guía en las superficies.
- Chips de estado con borde, no pastillas grandes, para conservar sensación de consola.

### Interacción y animación

Los cambios de vista y paneles usan transiciones cortas de 160–220 ms. Los contadores aparecen con un desplazamiento mínimo; no hay animaciones continuas ni efectos que compitan con el contenido. Los estados de guardado muestran una confirmación breve y textual.

### Tipografía

Space Grotesk para títulos y navegación; Inter del sistema para lectura; cifras y claves de requisitos en una fuente monoespaciada del sistema. Los títulos son compactos, con mayúsculas selectivas y tracking amplio solo en etiquetas técnicas.

### Voz de marca

Directa, operativa y orientada a decisiones.
- CTA: `Abrir matriz`.
- Microcopy: `La siguiente decisión está a una búsqueda de distancia.`

### Wordmark y color de marca

Wordmark `NEXO` en peso alto con el punto orbital como firma. El color propio es el cian `#19D3C5`, reservado para foco, enlaces y progreso real.

## Dependencias y límites

La especificación completa permanece en el repositorio original como archivo ZIP dividido. Esta primera entrega no intenta cargar los 100.000 documentos en el bundle del navegador. La importación completa se podrá añadir como trabajo posterior mediante un índice generado en servidor, paginación y procesamiento incremental.
