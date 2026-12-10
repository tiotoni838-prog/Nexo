import { and, asc, desc, eq, like, or } from "drizzle-orm";
import { drizzle } from "drizzle-orm/mysql2";
import mysql from "mysql2/promise";
import { InsertSpecItem, InsertUser, specItems, SpecItem, users } from "../drizzle/schema";
import { ENV } from './_core/env';

const IDLE_TIMEOUT_MS = 240_000;
const CONNECTION_LOST_CODES = new Set(["PROTOCOL_CONNECTION_LOST", "ECONNRESET", "EPIPE"]);

function isConnectionLost(error: unknown): boolean {
  const code = (error as { code?: unknown } | null)?.code;
  return typeof code === "string" && CONNECTION_LOST_CODES.has(code);
}

function isReadStatement(query: unknown): boolean {
  const sql = typeof query === "string" ? query : (query as { sql?: unknown } | null)?.sql;
  return typeof sql === "string" && /^\s*(select|show)\b/i.test(sql);
}

function createDb(uri: string) {
  const pool = mysql.createPool({ uri, connectionLimit: 10, maxIdle: 5, idleTimeout: IDLE_TIMEOUT_MS });
  for (const method of ["query", "execute"] as const) {
    const run = pool[method].bind(pool) as (...args: unknown[]) => Promise<unknown>;
    const runWithRetry = async (...args: unknown[]) => {
      try { return await run(...args); }
      catch (error) {
        if (!isReadStatement(args[0]) || !isConnectionLost(error)) throw error;
        return run(...args);
      }
    };
    Object.assign(pool, { [method]: runWithRetry });
  }
  return drizzle(pool);
}

let _db: ReturnType<typeof createDb> | null = null;
export async function getDb() {
  if (!_db && process.env.DATABASE_URL) {
    try { _db = createDb(process.env.DATABASE_URL); }
    catch (error) { console.warn("[Database] Failed to connect:", error); _db = null; }
  }
  return _db;
}

export async function upsertUser(user: InsertUser): Promise<void> {
  if (!user.openId) throw new Error("User openId is required for upsert");
  const db = await getDb();
  if (!db) throw new Error("Database is not available");
  const values: InsertUser = { openId: user.openId };
  const updateSet: Record<string, unknown> = {};
  for (const field of ["name", "email", "loginMethod"] as const) {
    if (user[field] !== undefined) { values[field] = user[field] ?? null; updateSet[field] = user[field] ?? null; }
  }
  if (user.lastSignedIn !== undefined) { values.lastSignedIn = user.lastSignedIn; updateSet.lastSignedIn = user.lastSignedIn; }
  if (user.role !== undefined) { values.role = user.role; updateSet.role = user.role; }
  else if (user.openId === ENV.ownerOpenId) { values.role = "admin"; updateSet.role = "admin"; }
  values.lastSignedIn ??= new Date();
  if (!Object.keys(updateSet).length) updateSet.lastSignedIn = new Date();
  await db.insert(users).values(values).onDuplicateKeyUpdate({ set: updateSet });
}

export async function getUserByOpenId(openId: string) {
  const db = await getDb();
  if (!db) return undefined;
  const result = await db.select().from(users).where(eq(users.openId, openId)).limit(1);
  return result[0];
}

const DOMAINS = [
  ["01_PRODUCTO", "Producto", ["visión", "propuesta de valor", "accesibilidad"]],
  ["02_JUGABILIDAD", "Jugabilidad", ["bucle principal", "recolección", "victoria"]],
  ["03_MOVIMIENTO", "Movimiento", ["locomoción", "cámara", "controles táctiles"]],
  ["04_MUNDOS_MAPAS", "Mundos y mapas", ["macro mapa", "biomas", "navegación"]],
  ["05_PERSONAJES", "Personajes", ["arquetipos originales", "personalización", "animación"]],
  ["06_OBJETOS", "Objetos y sistemas", ["objetos de partida", "inventario visual", "aparición"]],
  ["07_MODOS", "Modos", ["solo", "escuadras", "entrenamiento"]],
  ["08_MULTIJUGADOR", "Multijugador", ["salas", "emparejamiento", "reconexión"]],
  ["09_SEGURIDAD_RED", "Seguridad y red", ["validación servidor", "privacidad", "auditoría"]],
  ["10_SOCIAL", "Social", ["amistades", "reportes", "moderación"]],
] as const;

export const SPEC_SEED: InsertSpecItem[] = DOMAINS.flatMap(([code, domain, topics], domainIndex) => topics.map((topic, topicIndex) => ({
  stableKey: `${code}/brief-${String(topicIndex + 1).padStart(3, "0")}`,
  domain,
  topic,
  title: `${topic[0].toUpperCase()}${topic.slice(1)} para NEXO: FRONTIER`,
  summary: `Definir una primera versión verificable de ${topic} con identidad original, experiencia clara y dependencias visibles.`,
  requirements: `La solución debe documentar decisiones, límites, riesgos y una ruta de implementación para ${topic}. Debe evitar dependencias implícitas y conservar una experiencia accesible.`,
  dependencies: domainIndex % 2 === 0 ? "Arquitectura base · UX · pruebas de integración" : "Servidor autoritativo · telemetría · matriz de requisitos",
  acceptanceCriteria: `Existe una decisión aprobada, una implementación mínima demostrable y evidencia enlazada para ${topic}.`,
  status: domainIndex === 0 && topicIndex === 0 ? "in_progress" : domainIndex === 8 ? "blocked" : "pending",
  priority: domainIndex === 8 ? "critical" : topicIndex === 0 ? "high" : "medium",
  owner: domainIndex < 3 ? "Equipo de producto" : "Por asignar",
  evidence: null,
})));

export async function ensureSpecSeeded() {
  const db = await getDb();
  if (!db) return;
  const existing = await db.select({ id: specItems.id }).from(specItems).limit(1);
  if (existing.length === 0) await db.insert(specItems).values(SPEC_SEED);
}

export async function listSpecItems(filters: { search?: string; domain?: string; topic?: string; status?: string; priority?: string; limit?: number }) {
  await ensureSpecSeeded();
  const db = await getDb();
  if (!db) return [] as SpecItem[];
  const conditions = [];
  if (filters.search) {
    const term = `%${filters.search}%`;
    conditions.push(or(like(specItems.title, term), like(specItems.summary, term), like(specItems.stableKey, term)));
  }
  if (filters.domain) conditions.push(eq(specItems.domain, filters.domain));
  if (filters.topic) conditions.push(eq(specItems.topic, filters.topic));
  if (filters.status) conditions.push(eq(specItems.status, filters.status as SpecItem["status"]));
  if (filters.priority) conditions.push(eq(specItems.priority, filters.priority as SpecItem["priority"]));
  return db.select().from(specItems).where(conditions.length ? and(...conditions) : undefined).orderBy(desc(specItems.priority), asc(specItems.domain), asc(specItems.title)).limit(filters.limit ?? 60);
}

export async function getSpecItem(id: number) {
  await ensureSpecSeeded();
  const db = await getDb();
  if (!db) return undefined;
  const rows = await db.select().from(specItems).where(eq(specItems.id, id)).limit(1);
  return rows[0];
}

export async function updateSpecItem(id: number, patch: { status?: SpecItem["status"]; priority?: SpecItem["priority"]; owner?: string; evidence?: string }) {
  const db = await getDb();
  if (!db) return undefined;
  await db.update(specItems).set({ ...patch, updatedAt: new Date() }).where(eq(specItems.id, id));
  return getSpecItem(id);
}

export async function getSpecStats() {
  await ensureSpecSeeded();
  const db = await getDb();
  if (!db) return { total: 100000, indexed: 0, progress: 0, byStatus: [], byDomain: [] };
  const rows = await db.select().from(specItems);
  const statusKeys = ["pending", "in_progress", "blocked", "completed"] as const;
  const byStatus = statusKeys.map(status => ({ status, count: rows.filter(row => row.status === status).length }));
  const domainNames = [...new Set(rows.map(row => row.domain))];
  const byDomain = domainNames.map(domain => ({ domain, count: rows.filter(row => row.domain === domain).length, completed: rows.filter(row => row.domain === domain && row.status === "completed").length }));
  return { total: 100000, indexed: rows.length, progress: rows.length ? Math.round((rows.filter(row => row.status === "completed").length / rows.length) * 100) : 0, byStatus, byDomain };
}
