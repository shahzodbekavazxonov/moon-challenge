import { Hono } from "hono";
import { z } from "zod";
import { broadcastToUser } from "../durable-objects/UserSyncRoom";
import { resolveEmblemForTitle } from "../lib/emblems";
import { requireAuth } from "../middleware/auth";
import type { AppVariables, Env } from "../types";

const goalRoutes = new Hono<{ Bindings: Env; Variables: AppVariables }>();

goalRoutes.use("*", requireAuth);

const createGoalSchema = z.object({
  id: z.string().uuid().optional(),
  title: z.string().min(1).max(80),
  targetValue: z.number().positive(),
  currentValue: z.number().min(0).optional(),
  unit: z.string().min(1).max(24),
  targetDate: z
    .string()
    .regex(/^\d{4}-\d{2}-\d{2}$/)
    .optional(),
});

const patchGoalSchema = z.object({
  title: z.string().min(1).max(80).optional(),
  currentValue: z.number().min(0).optional(),
  status: z.enum(["active", "completed", "archived"]).optional(),
});

const focusSessionSchema = z.object({
  challengeId: z.string().uuid().optional(),
  durationSeconds: z.number().int().min(60).max(14_400),
});

goalRoutes.get("/goals", async (c) => {
  const user = c.get("user");
  const { results } = await c.env.DB.prepare(
    `SELECT g.*, e.slug AS emblem_slug, e.r2_key AS emblem_r2_key
     FROM goals g
     LEFT JOIN emblems e ON e.id = g.emblem_id
     WHERE g.user_id = ? AND g.status != 'archived'
     ORDER BY g.created_at DESC`
  )
    .bind(user.id)
    .all();

  return c.json({ items: results });
});

goalRoutes.post("/goals", async (c) => {
  const user = c.get("user");
  const body = createGoalSchema.safeParse(await c.req.json());
  if (!body.success) {
    return c.json({ error: "validation_error", details: body.error.flatten() }, 400);
  }

  const id = body.data.id ?? crypto.randomUUID();
  const now = new Date().toISOString();
  const emblem = await resolveEmblemForTitle(c.env.DB, body.data.title);
  const currentValue = body.data.currentValue ?? 0;

  await c.env.DB.prepare(
    `INSERT INTO goals
      (id, user_id, emblem_id, title, target_value, current_value, unit, target_date, status, created_at, updated_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'active', ?, ?)`
  )
    .bind(
      id,
      user.id,
      emblem.id,
      body.data.title.trim(),
      body.data.targetValue,
      currentValue,
      body.data.unit.trim(),
      body.data.targetDate ?? null,
      now,
      now
    )
    .run();

  return c.json(
    {
      id,
      title: body.data.title.trim(),
      targetValue: body.data.targetValue,
      currentValue,
      unit: body.data.unit.trim(),
      emblem: { id: emblem.id, slug: emblem.slug, r2Key: emblem.r2_key },
    },
    201
  );
});

goalRoutes.patch("/goals/:id", async (c) => {
  const user = c.get("user");
  const id = c.req.param("id");
  const body = patchGoalSchema.safeParse(await c.req.json());
  if (!body.success) return c.json({ error: "validation_error" }, 400);

  const current = await c.env.DB.prepare(
    `SELECT * FROM goals WHERE id = ? AND user_id = ?`
  )
    .bind(id, user.id)
    .first<{
      id: string;
      title: string;
      target_value: number;
      current_value: number;
      status: string;
    }>();

  if (!current) return c.json({ error: "not_found" }, 404);

  const nextValue = body.data.currentValue ?? current.current_value;
  const nextTitle = body.data.title?.trim() ?? current.title;
  const nextStatus =
    body.data.status ??
    (nextValue >= current.target_value ? "completed" : current.status);
  const now = new Date().toISOString();

  await c.env.DB.prepare(
    `UPDATE goals SET title = ?, current_value = ?, status = ?, updated_at = ? WHERE id = ?`
  )
    .bind(nextTitle, nextValue, nextStatus, now, id)
    .run();

  await broadcastToUser(c.env, user.id, {
    type: "goal.updated",
    payload: { goalId: id, currentValue: nextValue, status: nextStatus },
  });

  return c.json({ id, title: nextTitle, currentValue: nextValue, status: nextStatus });
});

goalRoutes.delete("/goals/:id", async (c) => {
  const user = c.get("user");
  const id = c.req.param("id");
  await c.env.DB.prepare(
    `UPDATE goals SET status = 'archived', updated_at = ? WHERE id = ? AND user_id = ?`
  )
    .bind(new Date().toISOString(), id, user.id)
    .run();

  return c.json({ deleted: true });
});

goalRoutes.post("/focus/sessions", async (c) => {
  const user = c.get("user");
  const body = focusSessionSchema.safeParse(await c.req.json());
  if (!body.success) return c.json({ error: "validation_error" }, 400);

  const id = crypto.randomUUID();
  const completedAt = new Date().toISOString();

  await c.env.DB.prepare(
    `INSERT INTO focus_sessions (id, user_id, challenge_id, duration_seconds, completed_at)
     VALUES (?, ?, ?, ?, ?)`
  )
    .bind(id, user.id, body.data.challengeId ?? null, body.data.durationSeconds, completedAt)
    .run();

  return c.json({ id, durationSeconds: body.data.durationSeconds, completedAt }, 201);
});

export { goalRoutes };
