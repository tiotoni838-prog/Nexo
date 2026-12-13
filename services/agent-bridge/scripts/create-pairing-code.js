import "dotenv/config";
import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import Database from "better-sqlite3";

const databasePath = path.resolve(process.env.DATABASE_PATH || "./data/nexo-agent-bridge.sqlite");
const ttlSeconds = Number(process.env.PAIRING_CODE_TTL_SECONDS || 600);
if (!Number.isInteger(ttlSeconds) || ttlSeconds < 60 || ttlSeconds > 1800) {
  throw new Error("PAIRING_CODE_TTL_SECONDS must be between 60 and 1800.");
}
fs.mkdirSync(path.dirname(databasePath), { recursive: true });
const db = new Database(databasePath);
db.pragma("journal_mode = WAL");
db.exec(`
  CREATE TABLE IF NOT EXISTS pairing_codes (
    code_hash TEXT PRIMARY KEY,
    created_at INTEGER NOT NULL,
    expires_at INTEGER NOT NULL,
    consumed_at INTEGER
  );
  CREATE TABLE IF NOT EXISTS agent_tokens (
    token_hash TEXT PRIMARY KEY,
    label TEXT NOT NULL,
    created_at INTEGER NOT NULL,
    expires_at INTEGER NOT NULL,
    revoked_at INTEGER
  );
`);
const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
const bytes = crypto.randomBytes(8);
const code = [...bytes].map(byte => alphabet[byte % alphabet.length]).join("");
const now = Date.now();
const hash = crypto.createHash("sha256").update(code).digest("hex");
db.prepare("DELETE FROM pairing_codes WHERE expires_at <= ? OR consumed_at IS NOT NULL").run(now);
db.prepare("INSERT INTO pairing_codes (code_hash,created_at,expires_at) VALUES (?,?,?)")
  .run(hash, now, now + ttlSeconds * 1000);
db.close();
console.log("\nNEXO RED — CÓDIGO DE VINCULACIÓN (se muestra una sola vez)\n");
console.log(code);
console.log(`\nVence en ${ttlSeconds} segundos. Envíalo únicamente a tu asistente privado.`);
console.log("No es un token de Discord ni una API key. No lo publiques ni lo compartas en chats grupales.\n");
