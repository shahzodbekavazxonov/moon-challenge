import { TelegramClient } from "../bot/telegramClient";
import { localDateInTimezone } from "../lib/auth";
import { t } from "../lib/i18n";
import type { Env, Locale } from "../types";

function localHourInTimezone(timezone: string, date: Date): number {
  try {
    const hourStr = new Intl.DateTimeFormat("en-GB", {
      timeZone: timezone,
      hour: "2-digit",
      hour12: false,
    }).format(date);
    return Number(hourStr) % 24;
  } catch {
    return date.getUTCHours();
  }
}

export async function sendHourlyReminders(env: Env, now = new Date()): Promise<void> {
  if (!env.TELEGRAM_BOT_TOKEN) return;
  const bot = new TelegramClient(env.TELEGRAM_BOT_TOKEN);

  const { results: users } = await env.DB.prepare(
    `SELECT id, locale, timezone, reminder_time, telegram_id
     FROM users
     WHERE telegram_id IS NOT NULL AND reminder_time IS NOT NULL`
  ).all<{
    id: string;
    locale: Locale;
    timezone: string;
    reminder_time: string;
    telegram_id: number;
  }>();

  for (const user of users) {
    const targetHour = Number(user.reminder_time.slice(0, 2));
    if (localHourInTimezone(user.timezone, now) !== targetHour) continue;

    const today = localDateInTimezone(user.timezone, now);
    const pending = await env.DB.prepare(
      `SELECT COUNT(*) AS cnt
       FROM challenges c
       JOIN challenge_members m ON m.challenge_id = c.id
       WHERE m.user_id = ? AND c.status = 'active'
         AND NOT EXISTS (
           SELECT 1 FROM challenge_logs l
           WHERE l.challenge_id = c.id AND l.user_id = ? AND l.log_date = ?
         )`
    )
      .bind(user.id, user.id, today)
      .first<{ cnt: number }>();

    if ((pending?.cnt ?? 0) > 0) {
      await bot.sendMessage(user.telegram_id, t(user.locale, "bot_reminder_daily"));
    }
  }
}
