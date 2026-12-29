import { Hono } from "hono";
import { z } from "zod";
import { generateSixDigitCode, signJwt } from "../lib/auth";
import { normalizeLocale } from "../lib/i18n";
import { requireAuth } from "../middleware/auth";
import type { AppVariables, Env, UserRow } from "../types";

const authRoutes = new Hono<{ Bindings: Env; Variables: AppVariables }>();

const guestSchema = z.object({
  displayName: z.string().min(1).max(60),
  locale: z.enum(["uz", "en", "ru"]).optional(),
  timezone: z.string().min(2).max(60).optional(),
});

const updateProfileSchema = z.object({
  displayName: z.string().min(1).max(60).optional(),
  locale: z.enum(["uz", "en", "ru"]).optional(),
  timezone: z.string().min(2).max(60).optional(),
  reminderTime: z
    .string()
    .regex(/^([01]\d|2[0-3]):[0-5]\d$/)
    .nullable()
    .optional(),
});

// Fast onboarding endpoint for Android development/guest sessions
authRoutes.post("/auth/guest", async (c) => {
  const body = guestSchema.safeParse(await c.req.json());
  if (!body.success) {
    return c.json({ error: "validation_error", details: body.error.flatten() }, 400);
  }

  const now = new Date().toISOString();
  const id = crypto.randomUUID();
  const locale = normalizeLocale(body.data.locale);
  const timezone = body.data.timezone ?? "Asia/Tashkent";

  await c.env.DB.prepare(
    `INSERT INTO users (id, display_name, locale, timezone, created_at, updated_at)
     VALUES (?, ?, ?, ?, ?, ?)`
  )
    .bind(id, body.data.displayName.trim(), locale, timezone, now, now)
    .run();

  const token = await signJwt({ id, locale, timezone }, c.env.JWT_SECRET);
  return c.json({
    token,
    user: { id, displayName: body.data.displayName.trim(), locale, timezone },
  }, 201);
});

// Generate 6-digit code to link Android account with Telegram Bot
authRoutes.post("/auth/link-telegram", requireAuth, async (c) => {
  const user = c.get("user");
  const code = generateSixDigitCode();
  const now = new Date();
  const expiresAt = new Date(now.getTime() + 10 * 60 * 1000).toISOString();

  await c.env.DB.prepare(
    `DELETE FROM telegram_link_codes WHERE user_id = ? OR expires_at < ?`
  )
    .bind(user.id, now.toISOString())
    .run();

  await c.env.DB.prepare(
    `INSERT INTO telegram_link_codes (code, user_id, expires_at, created_at)
     VALUES (?, ?, ?, ?)`
  )
    .bind(code, user.id, expiresAt, now.toISOString())
    .run();

  return c.json({ code, expiresAt });
});

authRoutes.get("/me", requireAuth, async (c) => {
  const auth = c.get("user");
  const user = await c.env.DB.prepare(
    `SELECT id, display_name, locale, timezone, reminder_time, telegram_id, telegram_username, created_at, updated_at
     FROM users WHERE id = ?`
  )
    .bind(auth.id)
    .first<UserRow>();

  if (!user) return c.json({ error: "not_found" }, 404);
  return c.json({
    id: user.id,
    displayName: user.display_name,
    locale: user.locale,
    timezone: user.timezone,
    reminderTime: user.reminder_time,
    telegramLinked: user.telegram_id !== null,
    telegramUsername: user.telegram_username,
  });
});

authRoutes.patch("/me", requireAuth, async (c) => {
  const auth = c.get("user");
  const body = updateProfileSchema.safeParse(await c.req.json());
  if (!body.success) {
    return c.json({ error: "validation_error", details: body.error.flatten() }, 400);
  }

  const now = new Date().toISOString();
  const current = await c.env.DB.prepare("SELECT * FROM users WHERE id = ?")
    .bind(auth.id)
    .first<UserRow>();
  if (!current) return c.json({ error: "not_found" }, 404);

  const displayName = body.data.displayName?.trim() ?? current.display_name;
  const locale = body.data.locale ?? current.locale;
  const timezone = body.data.timezone ?? current.timezone;
  const reminderTime =
    body.data.reminderTime !== undefined ? body.data.reminderTime : current.reminder_time;

  await c.env.DB.prepare(
    `UPDATE users SET display_name = ?, locale = ?, timezone = ?, reminder_time = ?, updated_at = ?
     WHERE id = ?`
  )
    .bind(displayName, locale, timezone, reminderTime, now, auth.id)
    .run();

  return c.json({ id: auth.id, displayName, locale, timezone, reminderTime });
});

// Required by Google Play Data Safety policy
authRoutes.delete("/me", requireAuth, async (c) => {
  const auth = c.get("user");
  await c.env.DB.prepare("DELETE FROM users WHERE id = ?").bind(auth.id).run();
  return c.json({ deleted: true });
});

export { authRoutes };
