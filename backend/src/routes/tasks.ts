import { Hono } from "hono";
import { z } from "zod";
import { broadcastToUser } from "../durable-objects/UserSyncRoom";
import { requireAuth } from "../middleware/auth";
import type { AppVariables, Env } from "../types";

const taskRoutes = new Hono<{ Bindings: Env; Variables: AppVariables }>();

const upsertTaskSchema = z.object({
  id: z.string().min(4).max(64).optional(),
  title: z.string().min(1).max(100),
  iconSlug: z.string().min(1).max(40).optional(),
  scheduledTime: z
    .string()
    .regex(/^([01]\d|2[0-3]):[0-5]\d$/)
    .nullable()
    .optional(),
  repeatDays: z.array(z.number().int().min(1).max(7)).min(1).max(7).optional(),
  completedDates: z.array(z.string().regex(/^\d{4}-\d{2}-\d{2}$/)).max(400).optional(),
});

const patchTaskSchema = z.object({
  title: z.string().min(1).max(100).optional(),
  iconSlug: z.string().min(1).max(40).optional(),
  scheduledTime: z
    .string()
    .regex(/^([01]\d|2[0-3]):[0-5]\d$/)
    .nullable()
    .optional(),
  repeatDays: z.array(z.number().int().min(1).max(7)).min(1).max(7).optional(),
  completedDates: z.array(z.string().regex(/^\d{4}-\d{2}-\d{2}$/)).max(400).optional(),
});

taskRoutes.use("*", requireAuth);

taskRoutes.get("/tasks", async (c) => {
  const user = c.get("user");
  const { results } = await c.env.DB.prepare(
    `SELECT id, title, icon_slug, scheduled_time, repeat_days_json, completed_dates_json, created_at, updated_at
     FROM daily_tasks
     WHERE user_id = ? AND status = 'active'
     ORDER BY created_at DESC`
  )
    .bind(user.id)
    .all<{
      id: string;
      title: string;
      icon_slug: string;
      scheduled_time: string | null;
      repeat_days_json: string;
      completed_dates_json: string;
    }>();

  const items = results.map((r) => ({
    id: r.id,
    title: r.title,
    iconSlug: r.icon_slug,
    scheduledTime: r.scheduled_time,
    repeatDays: safeParseJson<number[]>(r.repeat_days_json, [1, 2, 3, 4, 5, 6, 7]),
    completedDates: safeParseJson<string[]>(r.completed_dates_json, []),
  }));

  return c.json({ items });
});

taskRoutes.post("/tasks", async (c) => {
  const user = c.get("user");
  const body = upsertTaskSchema.safeParse(await c.req.json());
  if (!body.success) {
    return c.json({ error: "validation_error", details: body.error.flatten() }, 400);
  }

  const now = new Date().toISOString();
  const id = body.data.id ?? crypto.randomUUID();
  const repeatJson = JSON.stringify(body.data.repeatDays ?? [1, 2, 3, 4, 5, 6, 7]);
  const completedJson = JSON.stringify(body.data.completedDates ?? []);

  await c.env.DB.prepare(
    `INSERT INTO daily_tasks
      (id, user_id, title, icon_slug, scheduled_time, repeat_days_json, completed_dates_json, status, created_at, updated_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, 'active', ?, ?)
     ON CONFLICT(id) DO UPDATE SET
      title = excluded.title,
      icon_slug = excluded.icon_slug,
      scheduled_time = excluded.scheduled_time,
      repeat_days_json = excluded.repeat_days_json,
      completed_dates_json = excluded.completed_dates_json,
      status = 'active',
      updated_at = excluded.updated_at
     WHERE daily_tasks.user_id = excluded.user_id`
  )
    .bind(
      id,
      user.id,
      body.data.title.trim(),
      body.data.iconSlug ?? "target",
      body.data.scheduledTime ?? null,
      repeatJson,
      completedJson,
      now,
      now
    )
    .run();

  await broadcastToUser(c.env, user.id, {
    type: "challenge.updated",
    payload: { taskId: id },
  });

  return c.json({ id }, 201);
});

taskRoutes.patch("/tasks/:id", async (c) => {
  const user = c.get("user");
  const taskId = c.req.param("id");
  const body = patchTaskSchema.safeParse(await c.req.json());
  if (!body.success) {
    return c.json({ error: "validation_error", details: body.error.flatten() }, 400);
  }

  const existing = await c.env.DB.prepare(
    `SELECT * FROM daily_tasks WHERE id = ? AND user_id = ?`
  )
    .bind(taskId, user.id)
    .first<{
      title: string;
      icon_slug: string;
      scheduled_time: string | null;
      repeat_days_json: string;
      completed_dates_json: string;
    }>();

  if (!existing) return c.json({ error: "not_found" }, 404);

  const now = new Date().toISOString();
  await c.env.DB.prepare(
    `UPDATE daily_tasks
     SET title = ?, icon_slug = ?, scheduled_time = ?, repeat_days_json = ?, completed_dates_json = ?, updated_at = ?
     WHERE id = ? AND user_id = ?`
  )
    .bind(
      body.data.title?.trim() ?? existing.title,
      body.data.iconSlug ?? existing.icon_slug,
      body.data.scheduledTime !== undefined ? body.data.scheduledTime : existing.scheduled_time,
      body.data.repeatDays ? JSON.stringify(body.data.repeatDays) : existing.repeat_days_json,
      body.data.completedDates
        ? JSON.stringify(body.data.completedDates)
        : existing.completed_dates_json,
      now,
      taskId,
      user.id
    )
    .run();

  return c.json({ ok: true });
});

taskRoutes.delete("/tasks/:id", async (c) => {
  const user = c.get("user");
  const taskId = c.req.param("id");
  await c.env.DB.prepare(
    `UPDATE daily_tasks SET status = 'archived', updated_at = ? WHERE id = ? AND user_id = ?`
  )
    .bind(new Date().toISOString(), taskId, user.id)
    .run();
  return c.json({ ok: true });
});

function safeParseJson<T>(raw: string | null | undefined, fallback: T): T {
  if (!raw) return fallback;
  try {
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

export { taskRoutes };
