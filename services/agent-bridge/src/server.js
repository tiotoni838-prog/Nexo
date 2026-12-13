import "dotenv/config";
import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import express from "express";
import helmet from "helmet";
import rateLimit from "express-rate-limit";
import Database from "better-sqlite3";
import { Client, GatewayIntentBits } from "discord.js";
import { z } from "zod";

const config = z.object({
  HOST: z.string().default("127.0.0.1"),
  PORT: z.coerce.number().int().min(1).max(65535).default(8787),
  DATABASE_PATH: z.string().default("./data/nexo-agent-bridge.sqlite"),
  PAIRING_CODE_TTL_SECONDS: z.coerce.number().int().min(60).max(1800).default(600),
  AGENT_TOKEN_TTL_DAYS: z.coerce.number().int().min(1).max(90).default(30),
  DISCORD_BOT_TOKEN: z.string().min(20),
  ALLOWED_GUILD_IDS: z.string().default("")
}).parse(process.env);

const dbPath = path.resolve(config.DATABASE_PATH);
fs.mkdirSync(path.dirname(dbPath), { recursive: true });
const db = new Database(dbPath);
db.pragma("journal_mode = WAL");
db.pragma("foreign_keys = ON");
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

const sha256 = (value) => crypto.createHash("sha256").update(value).digest("hex");
const randomBase64Url = (bytes = 32) => crypto.randomBytes(bytes).toString("base64url");
const allowedGuilds = new Set(config.ALLOWED_GUILD_IDS.split(",").map(x => x.trim()).filter(Boolean));

const discord = new Client({ intents: [GatewayIntentBits.Guilds] });
discord.on("error", () => console.error("[discord] client error; details suppressed"));
await discord.login(config.DISCORD_BOT_TOKEN);
console.log("[nexo-bridge] Discord bot authenticated; token value was not logged.");

const app = express();
app.disable("x-powered-by");
app.use(helmet());
app.use(express.json({ limit: "16kb" }));
app.use("/v1/pair", rateLimit({ windowMs: 60_000, limit: 8, standardHeaders: "draft-8", legacyHeaders: false }));
app.use("/v1/agent", rateLimit({ windowMs: 60_000, limit: 120, standardHeaders: "draft-8", legacyHeaders: false }));

function authenticateAgent(req, res, next) {
  const header = req.get("authorization") || "";
  const match = /^Bearer ([A-Za-z0-9_-]{40,})$/.exec(header);
  if (!match) return res.status(401).json({ error: "unauthorized" });
  const row = db.prepare("SELECT label, expires_at, revoked_at FROM agent_tokens WHERE token_hash = ?").get(sha256(match[1]));
  const now = Date.now();
  if (!row || row.revoked_at || row.expires_at <= now) return res.status(401).json({ error: "unauthorized" });
  req.agent = { label: row.label };
  next();
}

app.get("/health", (_req, res) => {
  res.json({ service: "nexo-red-agent-bridge", status: "online", version: "0.1.0", timestamp: new Date().toISOString() });
});

// One-time pairing claim. The conditional UPDATE is atomic in SQLite: only one
// concurrent claimant can consume a given code.
app.post("/v1/pair/claim", (req, res) => {
  const parsed = z.object({
    code: z.string().regex(/^[A-Z2-9]{8}$/),
    label: z.string().trim().min(2).max(60).default("NEXO assistant")
  }).safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ error: "invalid_request" });

  const codeHash = sha256(parsed.data.code);
  const now = Date.now();
  const consume = db.transaction(() => {
    const result = db.prepare(`
      UPDATE pairing_codes SET consumed_at = ?
      WHERE code_hash = ? AND consumed_at IS NULL AND expires_at > ?
    `).run(now, codeHash, now);
    if (result.changes !== 1) return null;
    const token = "nexo_agent_" + randomBase64Url(36);
    const expiresAt = now + config.AGENT_TOKEN_TTL_DAYS * 86_400_000;
    db.prepare("INSERT INTO agent_tokens (token_hash,label,created_at,expires_at) VALUES (?,?,?,?)")
      .run(sha256(token), parsed.data.label, now, expiresAt);
    return { token, expiresAt: new Date(expiresAt).toISOString() };
  });
  const result = consume();
  if (!result) return res.status(410).json({ error: "pairing_code_invalid_expired_or_used" });
  res.status(201).json({
    status: "paired",
    accessToken: result.token,
    tokenType: "Bearer",
    expiresAt: result.expiresAt,
    warning: "Save this token in the assistant's private secret store. It is shown only once."
  });
});

app.get("/v1/agent/status", authenticateAgent, (_req, res) => {
  res.json({
    status: "connected",
    bridge: "online",
    discord: discord.isReady() ? "authenticated" : "disconnected",
    assistant: "authorized",
    capabilities: ["status:read", "discord:identity:read", "discord:guilds:read"]
  });
});

app.get("/v1/agent/discord/identity", authenticateAgent, (_req, res) => {
  if (!discord.isReady() || !discord.user) return res.status(503).json({ error: "discord_not_ready" });
  res.json({ id: discord.user.id, username: discord.user.username, bot: discord.user.bot });
});

app.get("/v1/agent/discord/guilds", authenticateAgent, (_req, res) => {
  if (allowedGuilds.size === 0) {
    return res.status(403).json({ error: "guild_access_disabled", hint: "Set ALLOWED_GUILD_IDS on the private bridge host." });
  }
  const guilds = [...discord.guilds.cache.values()]
    .filter(guild => allowedGuilds.has(guild.id))
    .map(guild => ({ id: guild.id, name: guild.name }));
  res.json({ guilds });
});

app.post("/v1/agent/tokens/revoke-self", authenticateAgent, (req, res) => {
  const header = req.get("authorization") || "";
  const token = header.slice("Bearer ".length);
  db.prepare("UPDATE agent_tokens SET revoked_at = ? WHERE token_hash = ?").run(Date.now(), sha256(token));
  res.json({ revoked: true });
});

app.use((_req, res) => res.status(404).json({ error: "not_found" }));
app.listen(config.PORT, config.HOST, () => {
  console.log(`[nexo-bridge] listening on http://${config.HOST}:${config.PORT}`);
  console.log("[nexo-bridge] bind to localhost/private network; expose publicly only behind HTTPS and a firewall.");
});

async function shutdown() {
  try { await discord.destroy(); } finally { db.close(); process.exit(0); }
}
process.on("SIGINT", shutdown);
process.on("SIGTERM", shutdown);
