import { z } from "zod";
import { COOKIE_NAME } from "@shared/const";
import { getSessionCookieOptions } from "./_core/cookies";
import { systemRouter } from "./_core/systemRouter";
import { publicProcedure, router } from "./_core/trpc";
import { getSpecItem, getSpecStats, listSpecItems, updateSpecItem } from "./db";

const statusSchema = z.enum(["pending", "in_progress", "blocked", "completed"]);
const prioritySchema = z.enum(["low", "medium", "high", "critical"]);

export const appRouter = router({
  system: systemRouter,
  auth: router({
    me: publicProcedure.query(opts => opts.ctx.user),
    logout: publicProcedure.mutation(({ ctx }) => {
      const cookieOptions = getSessionCookieOptions(ctx.req);
      ctx.res.clearCookie(COOKIE_NAME, { ...cookieOptions, maxAge: -1 });
      return { success: true } as const;
    }),
  }),
  spec: router({
    stats: publicProcedure.query(() => getSpecStats()),
    list: publicProcedure.input(z.object({
      search: z.string().optional(), domain: z.string().optional(), topic: z.string().optional(),
      status: statusSchema.optional(), priority: prioritySchema.optional(), limit: z.number().min(1).max(100).default(60),
    })).query(({ input }) => listSpecItems(input)),
    get: publicProcedure.input(z.object({ id: z.number() })).query(({ input }) => getSpecItem(input.id)),
    update: publicProcedure.input(z.object({
      id: z.number(), status: statusSchema.optional(), priority: prioritySchema.optional(), owner: z.string().optional(), evidence: z.string().optional(),
    })).mutation(({ input }) => {
      const { id, ...patch } = input;
      return updateSpecItem(id, patch);
    }),
  }),
});

export type AppRouter = typeof appRouter;
