# NEXO Frontier — Panel de Producción

React / Express / tRPC / Drizzle starter, adapted from the Sandbox web-db-user template.

- `pnpm dev`: development server; honors `PORT` (default 3000).
- `pnpm build` / `pnpm start`: build and serve `dist/index.js` and `dist/public/`.
- `pnpm db:migrate`: apply checked-in migrations. `pnpm db:push`: generate and apply new schema changes.
- `pnpm check` / `pnpm test`: types and application tests.

Start with the Webdev skill's default-template guide. Platform login, storage, payments and service contracts live in its shared references; read the relevant capability before extending its helper.

`server/_core/publicConfig.ts` exposes only named public runtime values. Private keys stay server-side. The platform serves managed `/manus-storage/` assets; the application does not register a second proxy.

Platform configuration is readable and editable through `webdev.config`. Default settings are initial values, not enforced constraints. The agent may modify the files, commands and configuration or follow the flexible guide for another stack.

## Panel NEXORA de producción

Este repositorio incluye una primera aplicación web para organizar la especificación de NEXO: FRONTIER. El panel permite explorar fichas representativas, buscar y filtrar requisitos, consultar el detalle, actualizar estados y prioridades, y visualizar el avance desde una base de datos persistente.

### Desarrollo local

```bash
pnpm install
pnpm db:migrate
pnpm dev
```

La interfaz se sirve en `http://localhost:3000`. La semilla inicial contiene 30 fichas representativas de los dominios del catálogo; la especificación completa continúa en los diez fragmentos `NEXO_FRONTIER_MEGA_SPEC.part*` y se podrá indexar por lotes en una fase posterior.
