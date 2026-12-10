import { int, mysqlEnum, mysqlTable, text, timestamp, varchar } from "drizzle-orm/mysql-core";

export const users = mysqlTable("users", {
  id: int("id").autoincrement().primaryKey(),
  openId: varchar("openId", { length: 64 }).notNull().unique(),
  name: text("name"),
  email: varchar("email", { length: 320 }),
  loginMethod: varchar("loginMethod", { length: 64 }),
  role: mysqlEnum("role", ["user", "admin"]).default("user").notNull(),
  createdAt: timestamp("createdAt").defaultNow().notNull(),
  updatedAt: timestamp("updatedAt").defaultNow().onUpdateNow().notNull(),
  lastSignedIn: timestamp("lastSignedIn").defaultNow().notNull(),
});

export type User = typeof users.$inferSelect;
export type InsertUser = typeof users.$inferInsert;

export const specItems = mysqlTable("spec_items", {
  id: int("id").autoincrement().primaryKey(),
  stableKey: varchar("stableKey", { length: 120 }).notNull().unique(),
  domain: varchar("domain", { length: 120 }).notNull(),
  topic: varchar("topic", { length: 120 }).notNull(),
  title: varchar("title", { length: 255 }).notNull(),
  summary: text("summary").notNull(),
  requirements: text("requirements").notNull(),
  dependencies: text("dependencies").notNull(),
  acceptanceCriteria: text("acceptanceCriteria").notNull(),
  status: mysqlEnum("status", ["pending", "in_progress", "blocked", "completed"]).default("pending").notNull(),
  priority: mysqlEnum("priority", ["low", "medium", "high", "critical"]).default("medium").notNull(),
  owner: varchar("owner", { length: 120 }),
  evidence: text("evidence"),
  createdAt: timestamp("createdAt").defaultNow().notNull(),
  updatedAt: timestamp("updatedAt").defaultNow().onUpdateNow().notNull(),
});

export type SpecItem = typeof specItems.$inferSelect;
export type InsertSpecItem = typeof specItems.$inferInsert;

export const specLinks = mysqlTable("spec_links", {
  id: int("id").autoincrement().primaryKey(),
  itemId: int("itemId").notNull(),
  linkType: mysqlEnum("linkType", ["task", "code", "test", "evidence"]).notNull(),
  label: varchar("label", { length: 255 }).notNull(),
  url: text("url"),
  createdAt: timestamp("createdAt").defaultNow().notNull(),
});

export type SpecLink = typeof specLinks.$inferSelect;
