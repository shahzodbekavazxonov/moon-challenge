import { Hono } from "hono";
import { z } from "zod";
import { TelegramClient } from "../bot/telegramClient";
import { broadcastToUser } from "../durable-objects/UserSyncRoom";
import { dayNumberBetween, generateInviteCode, localDateInTimezone } from "../lib/auth";
import { resolveEmblemForTitle } from "../lib/emblems";
import { t } from "../lib/i18n";
import { requireAuth } from "../middleware/auth";
import type { AppVariables, Env, Locale } from "../types";

const challengeRoutes = new Hono<{ Bindings: Env; Variables: AppVariables }>();

const ALLOWED_DURATIONS = [7, 14, 21, 30, 60, 90, 365] as const;

const createChallengeSchema = z.object({
  id: z.string().uuid().optional(),
  title: z.string().min(1).max(80),
  description: z.string().max(240).optional(),
  durationDays: z.number().refine((v): v is (typeof ALLOWED_DURATIONS)[number] =>
    ALLOWED_DURATIONS.includes(v as (typeof ALLOWED_DURATIONS)[number])
  ),
  startDate: z
    .string()
    .regex(/^\d{4}-\d{2}-\d{2}$/)
    .optional(),
  scheduledTime: z
    .string()
    .regex(/^([01]\d|2[0-3]):[0-5]\d$/)
    .optional(),
  isGroup: z.boolean().optional(),
});

const checkInSchema = z.object({
  logDate: z
    .string()
    .regex(/^\d{4}-\d{2}-\d{2}$/)
    .optional(),
  source: z.enum(["android", "telegram"]).optional(),
  toggle: z.boolean().optional(),
});

const patchChallengeSchema = z.object({
  title: z.string().min(1).max(80).optional(),
  scheduledTime: z
    .string()
    .regex(/^([01]\d|2[0-3]):[0-5]\d$/)
    .nullable()
    .optional(),
});

const joinSchema = z.object({
  inviteCode: z.string().min(4).max(16),
});

challengeRoutes.use("*", requireAuth);

challengeRoutes.get("/challenges", async (c) => {
  const user = c.get("user");
  const today = localDateInTimezone(user.timezone);
  const { results } = await c.env.DB.prepare(
    `SELECT c.*, e.slug AS emblem_slug, e.r2_key AS emblem_r2_key,
            (SELECT COUNT(*) FROM challenge_logs l
             WHERE l.challenge_id = c.id AND l.user_id = ?) AS completed_days,
            EXISTS(SELECT 1 FROM challenge_logs l2
                   WHERE l2.challenge_id = c.id AND l2.user_id = ? AND l2.log_date = ?) AS done_today
     FROM challenges c
     JOIN challenge_members m ON m.challenge_id = c.id
     LEFT JOIN emblems e ON e.id = c.emblem_id
     WHERE m.user_id = ? AND c.status != 'archived'
     ORDER BY c.created_at DESC`
  )
    .bind(user.id, user.id, today, user.id)
    .all();

  return c.json({ items: results });
});

challengeRoutes.post("/challenges", async (c) => {
  const user = c.get("user");
  const body = createChallengeSchema.safeParse(await c.req.json());
  if (!body.success) {
    return c.json({ error: "validation_error", details: body.error.flatten() }, 400);
  }

  const now = new Date().toISOString();
  const id = body.data.id ?? crypto.randomUUID();
  const startDate = body.data.startDate ?? localDateInTimezone(user.timezone);
  const emblem = await resolveEmblemForTitle(c.env.DB, body.data.title);
  const inviteCode = body.data.isGroup ? generateInviteCode() : null;
  const shieldsTotal = body.data.durationDays >= 30 ? 2 : 1;

  await c.env.DB.batch([
    c.env.DB.prepare(
      `INSERT OR IGNORE INTO challenges
        (id, owner_id, emblem_id, title, description, duration_days, start_date, scheduled_time,
         shields_total, shields_used, invite_code, is_group, status, created_at, updated_at)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, ?, 'active', ?, ?)`
    ).bind(
      id,
      user.id,
      emblem.id,
      body.data.title.trim(),
      body.data.description?.trim() ?? null,
      body.data.durationDays,
      startDate,
      body.data.scheduledTime ?? null,
      shieldsTotal,
      inviteCode,
      body.data.isGroup ? 1 : 0,
      now,
      now
    ),
    c.env.DB.prepare(
      `INSERT OR IGNORE INTO challenge_members (challenge_id, user_id, role, joined_at)
       VALUES (?, ?, 'owner', ?)`
    ).bind(id, user.id, now),
  ]);

  await broadcastToUser(c.env, user.id, {
    type: "challenge.created",
    payload: { challengeId: id, title: body.data.title.trim(), emblemSlug: emblem.slug },
  });

  return c.json(
    {
      id,
      title: body.data.title.trim(),
      durationDays: body.data.durationDays,
      startDate,
      shieldsTotal,
      inviteCode,
      emblem: { id: emblem.id, slug: emblem.slug, r2Key: emblem.r2_key },
    },
    201
  );
});

challengeRoutes.get("/challenges/:id", async (c) => {
  const user = c.get("user");
  const challengeId = c.req.param("id");

  const challenge = await c.env.DB.prepare(
    `SELECT c.*, e.slug AS emblem_slug, e.r2_key AS emblem_r2_key
     FROM challenges c
     JOIN challenge_members m ON m.challenge_id = c.id
     LEFT JOIN emblems e ON e.id = c.emblem_id
     WHERE c.id = ? AND m.user_id = ?`
  )
    .bind(challengeId, user.id)
    .first();

  if (!challenge) return c.json({ error: "not_found" }, 404);

  const { results: logs } = await c.env.DB.prepare(
    `SELECT log_date, day_number, status, source, created_at
     FROM challenge_logs
     WHERE challenge_id = ? AND user_id = ?
     ORDER BY day_number ASC`
  )
    .bind(challengeId, user.id)
    .all();

  return c.json({ challenge, logs });
});

challengeRoutes.patch("/challenges/:id", async (c) => {
  const user = c.get("user");
  const challengeId = c.req.param("id");
  const body = patchChallengeSchema.safeParse(await c.req.json());
  if (!body.success) return c.json({ error: "validation_error" }, 400);

  const existing = await c.env.DB.prepare(
    `SELECT title, scheduled_time FROM challenges WHERE id = ? AND owner_id = ?`
  )
    .bind(challengeId, user.id)
    .first<{ title: string; scheduled_time: string | null }>();

  if (!existing) return c.json({ error: "not_found" }, 404);

  const nextTitle = body.data.title?.trim() ?? existing.title;
  const nextTime =
    body.data.scheduledTime !== undefined ? body.data.scheduledTime : existing.scheduled_time;

  await c.env.DB.prepare(
    `UPDATE challenges SET title = ?, scheduled_time = ?, updated_at = ? WHERE id = ? AND owner_id = ?`
  )
    .bind(nextTitle, nextTime, new Date().toISOString(), challengeId, user.id)
    .run();

  return c.json({ ok: true, title: nextTitle });
});

challengeRoutes.post("/challenges/:id/check-in", async (c) => {
  const user = c.get("user");
  const challengeId = c.req.param("id");
  const raw = await c.req.json().catch(() => ({}));
  const body = checkInSchema.safeParse(raw);
  if (!body.success) {
    return c.json({ error: "validation_error", details: body.error.flatten() }, 400);
  }

  const challenge = await c.env.DB.prepare(
    `SELECT c.* FROM challenges c
     JOIN challenge_members m ON m.challenge_id = c.id
     WHERE c.id = ? AND m.user_id = ?`
  )
    .bind(challengeId, user.id)
    .first<{ id: string; start_date: string; duration_days: number; status: string }>();

  if (!challenge) return c.json({ error: "not_found" }, 404);

  const logDate = body.data.logDate ?? localDateInTimezone(user.timezone);
  const rawDay = dayNumberBetween(challenge.start_date, logDate);
  const dayNumber = Math.max(1, Math.min(challenge.duration_days, rawDay));
  const now = new Date().toISOString();
  const source = body.data.source ?? "android";

  const existingLog = await c.env.DB.prepare(
    `SELECT id FROM challenge_logs WHERE challenge_id = ? AND user_id = ? AND log_date = ?`
  )
    .bind(challengeId, user.id, logDate)
    .first<{ id: string }>();

  let doneToday = true;
  if (existingLog && body.data.toggle) {
    await c.env.DB.prepare(
      `DELETE FROM challenge_logs WHERE challenge_id = ? AND user_id = ? AND log_date = ?`
    )
      .bind(challengeId, user.id, logDate)
      .run();
    doneToday = false;
  } else if (!existingLog) {
    await c.env.DB.prepare(
      `INSERT OR IGNORE INTO challenge_logs
        (id, challenge_id, user_id, log_date, day_number, status, source, created_at)
       VALUES (?, ?, ?, ?, ?, 'done', ?, ?)`
    )
      .bind(crypto.randomUUID(), challengeId, user.id, logDate, dayNumber, source, now)
      .run();
    doneToday = true;
  }

  const countRow = await c.env.DB.prepare(
    `SELECT COUNT(*) AS cnt FROM challenge_logs WHERE challenge_id = ? AND user_id = ?`
  )
    .bind(challengeId, user.id)
    .first<{ cnt: number }>();

  const completedDays = countRow?.cnt ?? 0;
  const isCompleted = completedDays >= challenge.duration_days;

  if (isCompleted && challenge.status !== "completed") {
    await c.env.DB.prepare(
      `UPDATE challenges SET status = 'completed', updated_at = ? WHERE id = ?`
    )
      .bind(now, challengeId)
      .run();
  } else if (!isCompleted && challenge.status === "completed") {
    await c.env.DB.prepare(
      `UPDATE challenges SET status = 'active', updated_at = ? WHERE id = ?`
    )
      .bind(now, challengeId)
      .run();
  }

  await broadcastToUser(c.env, user.id, {
    type: isCompleted ? "challenge.completed" : "challenge.logged",
    payload: {
      challengeId,
      logDate,
      dayNumber,
      completedDays,
      durationDays: challenge.duration_days,
      doneToday,
      status: doneToday ? "done" : "undone",
      source,
    },
  });

  return c.json({
    challengeId,
    logDate,
    dayNumber,
    completedDays,
    doneToday,
    completed: isCompleted,
  });
});

challengeRoutes.post("/challenges/:id/shield", async (c) => {
  const user = c.get("user");
  const challengeId = c.req.param("id");
  const body = z
    .object({ logDate: z.string().regex(/^\d{4}-\d{2}-\d{2}$/) })
    .safeParse(await c.req.json());

  if (!body.success) return c.json({ error: "validation_error" }, 400);

  const challenge = await c.env.DB.prepare(
    `SELECT * FROM challenges WHERE id = ? AND owner_id = ?`
  )
    .bind(challengeId, user.id)
    .first<{
      id: string;
      start_date: string;
      duration_days: number;
      shields_total: number;
      shields_used: number;
    }>();

  if (!challenge) return c.json({ error: "not_found" }, 404);
  if (challenge.shields_used >= challenge.shields_total) {
    return c.json({ error: "no_shields_left" }, 409);
  }

  const dayNumber = Math.max(
    1,
    Math.min(challenge.duration_days, dayNumberBetween(challenge.start_date, body.data.logDate))
  );
  const now = new Date().toISOString();

  await c.env.DB.batch([
    c.env.DB.prepare(
      `INSERT OR IGNORE INTO challenge_logs
        (id, challenge_id, user_id, log_date, day_number, status, source, created_at)
       VALUES (?, ?, ?, ?, ?, 'shielded', 'android', ?)`
    ).bind(crypto.randomUUID(), challengeId, user.id, body.data.logDate, dayNumber, now),
    c.env.DB.prepare(
      `UPDATE challenges SET shields_used = shields_used + 1, updated_at = ? WHERE id = ?`
    ).bind(now, challengeId),
  ]);

  await broadcastToUser(c.env, user.id, {
    type: "challenge.shield_used",
    payload: { challengeId, logDate: body.data.logDate, dayNumber },
  });

  return c.json({
    challengeId,
    logDate: body.data.logDate,
    shieldsLeft: challenge.shields_total - challenge.shields_used - 1,
  });
});

challengeRoutes.post("/challenges/join", async (c) => {
  const user = c.get("user");
  const body = joinSchema.safeParse(await c.req.json());
  if (!body.success) return c.json({ error: "validation_error" }, 400);

  const challenge = await c.env.DB.prepare(
    `SELECT id, title, owner_id FROM challenges WHERE invite_code = ?`
  )
    .bind(body.data.inviteCode.trim().toUpperCase())
    .first<{ id: string; title: string; owner_id: string }>();

  if (!challenge) return c.json({ error: "invite_not_found" }, 404);

  await c.env.DB.prepare(
    `INSERT OR IGNORE INTO challenge_members (challenge_id, user_id, role, joined_at)
     VALUES (?, ?, 'member', ?)`
  )
    .bind(challenge.id, user.id, new Date().toISOString())
    .run();

  await broadcastToUser(c.env, challenge.owner_id, {
    type: "member.joined",
    payload: { challengeId: challenge.id, memberId: user.id },
  });

  return c.json({ joined: true, challengeId: challenge.id, title: challenge.title });
});

challengeRoutes.get("/challenges/:id/leaderboard", async (c) => {
  const user = c.get("user");
  const challengeId = c.req.param("id");

  const member = await c.env.DB.prepare(
    `SELECT 1 FROM challenge_members WHERE challenge_id = ? AND user_id = ?`
  )
    .bind(challengeId, user.id)
    .first();

  if (!member) return c.json({ error: "forbidden" }, 403);

  const { results } = await c.env.DB.prepare(
    `SELECT u.id, u.display_name,
            COUNT(l.id) AS completed_days
     FROM challenge_members m
     JOIN users u ON u.id = m.user_id
     LEFT JOIN challenge_logs l
       ON l.challenge_id = m.challenge_id AND l.user_id = m.user_id
     WHERE m.challenge_id = ?
     GROUP BY u.id, u.display_name
     ORDER BY completed_days DESC, u.display_name ASC`
  )
    .bind(challengeId)
    .all();

  return c.json({ challengeId, leaderboard: results });
});

// Hard Mode accountability: alerts group members via Telegram & WebSocket after repeated snoozes
challengeRoutes.post("/challenges/:id/snooze-alert", async (c) => {
  const user = c.get("user");
  const challengeId = c.req.param("id");
  const body = z
    .object({ snoozeCount: z.number().int().min(1).max(20).default(3) })
    .safeParse(await c.req.json().catch(() => ({})));

  const snoozeCount = body.success ? body.data.snoozeCount : 3;

  const sender = await c.env.DB.prepare(
    `SELECT display_name FROM users WHERE id = ?`
  )
    .bind(user.id)
    .first<{ display_name: string }>();

  const { results: peers } = await c.env.DB.prepare(
    `SELECT u.id, u.locale, u.telegram_id
     FROM challenge_members m
     JOIN users u ON u.id = m.user_id
     WHERE m.challenge_id = ? AND u.id != ?`
  )
    .bind(challengeId, user.id)
    .all<{ id: string; locale: Locale; telegram_id: number | null }>();

  const bot = c.env.TELEGRAM_BOT_TOKEN
    ? new TelegramClient(c.env.TELEGRAM_BOT_TOKEN)
    : null;

  let notified = 0;
  for (const peer of peers) {
    await broadcastToUser(c.env, peer.id, {
      type: "member.nudged",
      payload: {
        challengeId,
        fromUserId: user.id,
        fromName: sender?.display_name ?? "Moon User",
        snoozeCount,
      },
    });
    if (bot && peer.telegram_id) {
      await bot.sendMessage(
        peer.telegram_id,
        t(peer.locale, "bot_snooze_alert", {
          name: sender?.display_name ?? "Moon User",
          count: snoozeCount,
        })
      );
    }
    notified++;
  }

  return c.json({ ok: true, notified, snoozeCount });
});

export { challengeRoutes };
