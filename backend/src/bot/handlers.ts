import { broadcastToUser } from "../durable-objects/UserSyncRoom";
import { dayNumberBetween, localDateInTimezone } from "../lib/auth";
import { resolveEmblemForTitle } from "../lib/emblems";
import { normalizeLocale, t, type TranslationKey } from "../lib/i18n";
import { resolveCommunityUrl, resolveReleaseInfo, setSetting } from "../routes/public";
import type { Env, Locale, UserRow } from "../types";
import { TelegramClient } from "./telegramClient";

export interface TelegramUser {
  id: number;
  first_name?: string;
  username?: string;
  language_code?: string;
}

export interface TelegramMessage {
  message_id: number;
  chat: { id: number; type?: string; title?: string };
  from?: TelegramUser;
  text?: string;
}

export interface TelegramCallbackQuery {
  id: string;
  from: TelegramUser;
  message?: TelegramMessage;
  data?: string;
}

export interface TelegramUpdate {
  update_id: number;
  message?: TelegramMessage;
  callback_query?: TelegramCallbackQuery;
}

const ALLOWED_DURATIONS = [7, 14, 21, 30, 60, 90];

const PRESET_HABITS: Array<{ slug: string; labelKey: TranslationKey }> = [
  { slug: "reading", labelKey: "bot_preset_reading" },
  { slug: "sport", labelKey: "bot_preset_sport" },
  { slug: "water", labelKey: "bot_preset_water" },
  { slug: "wake_early", labelKey: "bot_preset_wake" },
  { slug: "english", labelKey: "bot_preset_english" },
  { slug: "running", labelKey: "bot_preset_run" },
];

async function getOrCreateTelegramUser(db: D1Database, tgUser: TelegramUser): Promise<UserRow> {
  const existing = await db
    .prepare("SELECT * FROM users WHERE telegram_id = ?")
    .bind(tgUser.id)
    .first<UserRow>();

  if (existing) return existing;

  const id = crypto.randomUUID();
  const now = new Date().toISOString();
  const locale = normalizeLocale(tgUser.language_code);
  const displayName = tgUser.first_name?.trim() || "Moon User";

  await db
    .prepare(
      `INSERT INTO users (id, display_name, locale, timezone, telegram_id, telegram_username, created_at, updated_at)
       VALUES (?, ?, ?, 'Asia/Tashkent', ?, ?, ?, ?)`
    )
    .bind(id, displayName, locale, tgUser.id, tgUser.username ?? null, now, now)
    .run();

  return {
    id,
    display_name: displayName,
    locale,
    timezone: "Asia/Tashkent",
    reminder_time: null,
    telegram_id: tgUser.id,
    telegram_username: tgUser.username ?? null,
    google_sub: null,
    created_at: now,
    updated_at: now,
  };
}

function languageKeyboard() {
  return {
    inline_keyboard: [
      [
        { text: "O‘zbekcha", callback_data: "lang:uz" },
        { text: "English", callback_data: "lang:en" },
        { text: "Русский", callback_data: "lang:ru" },
      ],
    ],
  };
}

function replyMenuKeyboard(locale: Locale) {
  return {
    keyboard: [
      [
        { text: `➕ ${t(locale, "bot_btn_new")}` },
        { text: `📅 ${t(locale, "bot_btn_today")}` },
      ],
      [
        { text: `💬 ${t(locale, "bot_btn_community")}` },
        { text: `📱 ${t(locale, "bot_btn_app")}` },
      ],
      [{ text: `🌐 ${t(locale, "bot_btn_lang")}` }],
    ],
    resize_keyboard: true,
    is_persistent: true,
  };
}

/**
 * Merges all challenges, memberships, logs, goals, and daily tasks from a previous
 * Telegram-linked account into the newly linked Android user account so reinstalling
 * or switching phones NEVER loses user data!
 */
async function mergeUserDataOnTelegramLink(
  db: D1Database,
  telegramId: number,
  targetUserId: string
): Promise<void> {
  const prev = await db
    .prepare("SELECT id FROM users WHERE telegram_id = ? AND id != ?")
    .bind(telegramId, targetUserId)
    .first<{ id: string }>();

  if (!prev) return;
  const oldId = prev.id;

  await db.batch([
    db.prepare("UPDATE challenges SET owner_id = ? WHERE owner_id = ?").bind(targetUserId, oldId),
    db.prepare(
      `INSERT OR IGNORE INTO challenge_members (challenge_id, user_id, role, joined_at)
       SELECT challenge_id, ?, role, joined_at FROM challenge_members WHERE user_id = ?`
    ).bind(targetUserId, oldId),
    db.prepare("DELETE FROM challenge_members WHERE user_id = ?").bind(oldId),
    db.prepare(
      `INSERT OR IGNORE INTO challenge_logs (id, challenge_id, user_id, log_date, day_number, status, source, created_at)
       SELECT id, challenge_id, ?, log_date, day_number, status, source, created_at FROM challenge_logs WHERE user_id = ?`
    ).bind(targetUserId, oldId),
    db.prepare("DELETE FROM challenge_logs WHERE user_id = ?").bind(oldId),
    db.prepare("UPDATE goals SET user_id = ? WHERE user_id = ?").bind(targetUserId, oldId),
    db.prepare("UPDATE daily_tasks SET user_id = ? WHERE user_id = ?").bind(targetUserId, oldId),
  ]);
}

function durationKeyboard(locale: Locale) {
  return {
    inline_keyboard: [
      [
        { text: t(locale, "challenge_duration_days", { days: 7 }), callback_data: "new_dur:7" },
        { text: t(locale, "challenge_duration_days", { days: 14 }), callback_data: "new_dur:14" },
        { text: t(locale, "challenge_duration_days", { days: 21 }), callback_data: "new_dur:21" },
      ],
      [
        { text: t(locale, "challenge_duration_days", { days: 30 }), callback_data: "new_dur:30" },
        { text: t(locale, "challenge_duration_days", { days: 60 }), callback_data: "new_dur:60" },
        { text: t(locale, "challenge_duration_days", { days: 90 }), callback_data: "new_dur:90" },
      ],
    ],
  };
}

function habitPresetKeyboard(locale: Locale, days: number) {
  const rows = [];
  for (let i = 0; i < PRESET_HABITS.length; i += 2) {
    const row = PRESET_HABITS.slice(i, i + 2).map((h) => ({
      text: t(locale, h.labelKey),
      callback_data: `new_pick:${days}:${h.slug}`,
    }));
    rows.push(row);
  }
  return { inline_keyboard: rows };
}

async function createChallengeFromBot(
  env: Env,
  user: UserRow,
  title: string,
  durationDays: number
): Promise<void> {
  const id = crypto.randomUUID();
  const now = new Date().toISOString();
  const startDate = localDateInTimezone(user.timezone);
  const emblem = await resolveEmblemForTitle(env.DB, title);

  await env.DB.batch([
    env.DB.prepare(
      `INSERT INTO challenges
        (id, owner_id, emblem_id, title, duration_days, start_date, shields_total, shields_used, is_group, status, created_at, updated_at)
       VALUES (?, ?, ?, ?, ?, ?, ?, 0, 0, 'active', ?, ?)`
    ).bind(
      id,
      user.id,
      emblem.id,
      title,
      durationDays,
      startDate,
      durationDays >= 30 ? 2 : 1,
      now,
      now
    ),
    env.DB.prepare(
      `INSERT INTO challenge_members (challenge_id, user_id, role, joined_at)
       VALUES (?, ?, 'owner', ?)`
    ).bind(id, user.id, now),
  ]);

  await broadcastToUser(env, user.id, {
    type: "challenge.created",
    payload: { challengeId: id, title, emblemSlug: emblem.slug },
  });
}

async function sendTodayList(
  db: D1Database,
  bot: TelegramClient,
  chatId: number,
  user: UserRow
): Promise<void> {
  const today = localDateInTimezone(user.timezone);
  const { results } = await db
    .prepare(
      `SELECT c.id, c.title, c.duration_days,
              EXISTS(
                SELECT 1 FROM challenge_logs l
                WHERE l.challenge_id = c.id AND l.user_id = ? AND l.log_date = ?
              ) AS done_today,
              (SELECT COUNT(*) FROM challenge_logs l2
               WHERE l2.challenge_id = c.id AND l2.user_id = ?) AS completed_days
       FROM challenges c
       JOIN challenge_members m ON m.challenge_id = c.id
       WHERE m.user_id = ? AND c.status = 'active'
       ORDER BY c.created_at DESC
       LIMIT 10`
    )
    .bind(user.id, today, user.id, user.id)
    .all<{
      id: string;
      title: string;
      duration_days: number;
      done_today: number;
      completed_days: number;
    }>();

  if (results.length === 0) {
    await bot.sendMessage(
      chatId,
      t(user.locale, "bot_no_active_challenges"),
      replyMenuKeyboard(user.locale)
    );
    return;
  }

  const keyboard = results.map((ch) => [
    {
      text: `${ch.done_today ? "✅ " : "○ "}${ch.title} (${ch.completed_days}/${ch.duration_days})`,
      callback_data: `checkin:${ch.id}`,
    },
  ]);

  await bot.sendMessage(
    chatId,
    t(user.locale, "bot_today_named", { name: user.display_name }),
    {
      inline_keyboard: keyboard,
    }
  );
}

export async function handleTelegramUpdate(env: Env, update: TelegramUpdate): Promise<void> {
  if (!env.TELEGRAM_BOT_TOKEN) return;
  const bot = new TelegramClient(env.TELEGRAM_BOT_TOKEN);

  // 1) Inline button callbacks
  if (update.callback_query) {
    const query = update.callback_query;
    const chatId = query.message?.chat.id;
    const data = query.data ?? "";
    const user = await getOrCreateTelegramUser(env.DB, query.from);

    if (data.startsWith("lang:")) {
      const nextLocale = normalizeLocale(data.slice(5)) as Locale;
      await env.DB.prepare("UPDATE users SET locale = ?, updated_at = ? WHERE id = ?")
        .bind(nextLocale, new Date().toISOString(), user.id)
        .run();

      await bot.answerCallbackQuery(query.id, t(nextLocale, "bot_language_updated"));
      if (chatId && query.message) {
        await bot.editMessageText(
          chatId,
          query.message.message_id,
          t(nextLocale, "bot_language_updated")
        );
        await bot.sendMessage(
          chatId,
          t(nextLocale, "bot_welcome"),
          replyMenuKeyboard(nextLocale)
        );
      }
      return;
    }

    if (data === "menu:new") {
      await bot.answerCallbackQuery(query.id);
      if (chatId) {
        await bot.sendMessage(
          chatId,
          t(user.locale, "bot_choose_duration"),
          durationKeyboard(user.locale)
        );
      }
      return;
    }

    if (data === "menu:today") {
      await bot.answerCallbackQuery(query.id);
      if (chatId) await sendTodayList(env.DB, bot, chatId, user);
      return;
    }

    if (data === "menu:lang") {
      await bot.answerCallbackQuery(query.id);
      if (chatId) {
        await bot.sendMessage(
          chatId,
          t(user.locale, "bot_choose_language"),
          languageKeyboard()
        );
      }
      return;
    }

    if (data.startsWith("new_dur:")) {
      const rawDays = Number(data.slice(8));
      const days = ALLOWED_DURATIONS.includes(rawDays) ? rawDays : 30;
      await env.DB.prepare(
        "UPDATE users SET pending_duration_days = ?, updated_at = ? WHERE id = ?"
      )
        .bind(days, new Date().toISOString(), user.id)
        .run();
      await bot.answerCallbackQuery(query.id);
      if (chatId) {
        await bot.sendMessage(
          chatId,
          t(user.locale, "bot_choose_habit", { days }),
          habitPresetKeyboard(user.locale, days)
        );
      }
      return;
    }

    if (data.startsWith("new_pick:")) {
      const [, daysStr, slug] = data.split(":");
      const rawDays = Number(daysStr);
      const days = ALLOWED_DURATIONS.includes(rawDays) ? rawDays : 30;
      const preset = PRESET_HABITS.find((h) => h.slug === slug);
      const title = preset ? t(user.locale, preset.labelKey) : t(user.locale, "bot_preset_reading");

      await env.DB.prepare("UPDATE users SET pending_duration_days = NULL WHERE id = ?")
        .bind(user.id)
        .run();
      await createChallengeFromBot(env, user, title, days);
      await bot.answerCallbackQuery(query.id, title);
      if (chatId) {
        await bot.sendMessage(
          chatId,
          t(user.locale, "bot_created_success", { title, days })
        );
        await sendTodayList(env.DB, bot, chatId, user);
      }
      return;
    }

    if (data.startsWith("checkin:")) {
      const challengeId = data.slice(8);
      const challenge = await env.DB.prepare(
        `SELECT c.id, c.title, c.start_date, c.duration_days, c.status
         FROM challenges c
         JOIN challenge_members m ON m.challenge_id = c.id
         WHERE c.id = ? AND m.user_id = ?`
      )
        .bind(challengeId, user.id)
        .first<{
          id: string;
          title: string;
          start_date: string;
          duration_days: number;
          status: string;
        }>();

      if (!challenge) {
        await bot.answerCallbackQuery(query.id);
        return;
      }

      const today = localDateInTimezone(user.timezone);
      const already = await env.DB.prepare(
        `SELECT 1 FROM challenge_logs WHERE challenge_id = ? AND user_id = ? AND log_date = ?`
      )
        .bind(challengeId, user.id, today)
        .first();

      if (already) {
        await bot.answerCallbackQuery(
          query.id,
          t(user.locale, "bot_already_checked_in_named", {
            name: user.display_name,
            title: challenge.title,
          })
        );
        return;
      }

      const dayNumber = Math.max(
        1,
        Math.min(challenge.duration_days, dayNumberBetween(challenge.start_date, today))
      );
      const now = new Date().toISOString();

      await env.DB.prepare(
        `INSERT INTO challenge_logs
          (id, challenge_id, user_id, log_date, day_number, status, source, created_at)
         VALUES (?, ?, ?, ?, ?, 'done', 'telegram', ?)`
      )
        .bind(crypto.randomUUID(), challengeId, user.id, today, dayNumber, now)
        .run();

      const countRow = await env.DB.prepare(
        `SELECT COUNT(*) AS cnt FROM challenge_logs WHERE challenge_id = ? AND user_id = ?`
      )
        .bind(challengeId, user.id)
        .first<{ cnt: number }>();

      const completedDays = countRow?.cnt ?? dayNumber;
      const isCompleted = completedDays >= challenge.duration_days;

      if (isCompleted && challenge.status !== "completed") {
        await env.DB.prepare(
          `UPDATE challenges SET status = 'completed', updated_at = ? WHERE id = ?`
        )
          .bind(now, challengeId)
          .run();
      }

      await broadcastToUser(env, user.id, {
        type: isCompleted ? "challenge.completed" : "challenge.logged",
        payload: {
          challengeId,
          logDate: today,
          dayNumber,
          completedDays,
          durationDays: challenge.duration_days,
          status: "done",
          source: "telegram",
        },
      });

      const msg = t(user.locale, "bot_checked_in_named", {
        name: user.display_name,
        title: challenge.title,
        day: completedDays,
        total: challenge.duration_days,
      });
      await bot.answerCallbackQuery(query.id, msg);
      if (chatId) await bot.sendMessage(chatId, msg);
      return;
    }

    await bot.answerCallbackQuery(query.id);
    return;
  }

  // 2) Text commands
  const message = update.message;
  if (!message?.from || !message.text) return;

  const chatId = message.chat.id;
  const isGroupChat = message.chat.type === "group" || message.chat.type === "supergroup";
  const text = message.text.trim();
  const user = await getOrCreateTelegramUser(env.DB, message.from);

  if (isGroupChat) {
    // Automatically resolve & cache community group invite link if available!
    const link = await bot.resolveChatInviteLink(chatId);
    if (link) {
      await setSetting(env.DB, "community_invite_url", link);
    }

    if (text.startsWith("/start") || text.startsWith("/group")) {
      await bot.sendMessage(
        chatId,
        t(user.locale, "bot_welcome_named", { name: user.display_name }),
        {
          inline_keyboard: [
            [{ text: `📅 ${t(user.locale, "bot_btn_today")}`, callback_data: "menu:today" }],
          ],
        }
      );
    }
    return;
  }

  // Allow owner/admin to set community invite link easily via "/setchat https://t.me/..."
  if (text.startsWith("/setchat ")) {
    const url = text.slice(9).trim();
    if (url.startsWith("https://t.me/")) {
      await setSetting(env.DB, "community_invite_url", url);
      await bot.sendMessage(chatId, `✅ Community chat saved: ${url}`, replyMenuKeyboard(user.locale));
      return;
    }
  }

  if (text.startsWith("/start")) {
    const param = text.split(/\s+/)[1];

    // 1-tap deep-link from Android app: t.me/moon_challengebot?start=link_<code>
    if (param?.startsWith("link_")) {
      const code = param.slice(5).trim();
      const row = await env.DB.prepare(
        `SELECT user_id, expires_at FROM telegram_link_codes WHERE code = ?`
      )
        .bind(code)
        .first<{ user_id: string; expires_at: string }>();

      if (!row || row.expires_at < new Date().toISOString()) {
        await bot.sendMessage(
          chatId,
          t(user.locale, "bot_linked_invalid"),
          replyMenuKeyboard(user.locale)
        );
        return;
      }

      const tgName = message.from.first_name?.trim() || "Moon User";
      await mergeUserDataOnTelegramLink(env.DB, message.from.id, row.user_id);
      await env.DB.batch([
        env.DB.prepare("UPDATE users SET telegram_id = NULL WHERE telegram_id = ?").bind(
          message.from.id
        ),
        env.DB.prepare(
          `UPDATE users SET telegram_id = ?, telegram_username = ?, display_name = ?, updated_at = ? WHERE id = ?`
        ).bind(
          message.from.id,
          message.from.username ?? null,
          tgName,
          new Date().toISOString(),
          row.user_id
        ),
        env.DB.prepare("DELETE FROM telegram_link_codes WHERE code = ?").bind(code),
      ]);

      await broadcastToUser(env, row.user_id, {
        type: "challenge.updated",
        payload: { telegramLinked: true, displayName: tgName },
      });

      await bot.sendMessage(
        chatId,
        t(user.locale, "bot_linked_success"),
        replyMenuKeyboard(user.locale)
      );
      return;
    }

    if (param === "community") {
      const communityUrl = await resolveCommunityUrl(env);
      await bot.sendMessage(
        chatId,
        t(user.locale, "bot_community_msg"),
        {
          inline_keyboard: [
            [{ text: `💬 ${t(user.locale, "bot_btn_community")}`, url: communityUrl }],
          ],
        }
      );
      return;
    }

    if (param?.startsWith("join_")) {
      const inviteCode = param.slice(5).trim().toUpperCase();
      const ch = await env.DB.prepare(
        `SELECT id, title, owner_id FROM challenges WHERE invite_code = ?`
      )
        .bind(inviteCode)
        .first<{ id: string; title: string; owner_id: string }>();

      if (ch) {
        await env.DB.prepare(
          `INSERT OR IGNORE INTO challenge_members (challenge_id, user_id, role, joined_at)
           VALUES (?, ?, 'member', ?)`
        )
          .bind(ch.id, user.id, new Date().toISOString())
          .run();

        await broadcastToUser(env, ch.owner_id, {
          type: "member.joined",
          payload: { challengeId: ch.id, memberId: user.id },
        });
      }
    }

    await bot.sendMessage(
      chatId,
      t(user.locale, "bot_welcome"),
      replyMenuKeyboard(user.locale)
    );
    await bot.sendMessage(
      chatId,
      t(user.locale, "bot_choose_language"),
      languageKeyboard()
    );
    return;
  }

  // Handle persistent Reply Keyboard button taps (in all 3 locales)
  if (text === `➕ ${t(user.locale, "bot_btn_new")}`) {
    await bot.sendMessage(
      chatId,
      t(user.locale, "bot_choose_duration"),
      durationKeyboard(user.locale)
    );
    return;
  }

  if (text === `📅 ${t(user.locale, "bot_btn_today")}`) {
    await sendTodayList(env.DB, bot, chatId, user);
    return;
  }

  if (text === `💬 ${t(user.locale, "bot_btn_community")}` || text === "/chat") {
    const communityUrl = await resolveCommunityUrl(env);
    await bot.sendMessage(chatId, t(user.locale, "bot_community_msg"), {
      inline_keyboard: [[{ text: `💬 ${t(user.locale, "bot_btn_community")}`, url: communityUrl }]],
    });
    return;
  }

  if (text === `📱 ${t(user.locale, "bot_btn_app")}` || text === "/app") {
    const release = await resolveReleaseInfo(env);
    await bot.sendMessage(chatId, `${t(user.locale, "bot_app_msg")}\n\nv${release.versionName}`, {
      inline_keyboard: [
        [{ text: `📥 APK (v${release.versionName})`, url: release.downloadUrl }],
        [{ text: `🌐 Web`, url: release.landingUrl }],
      ],
    });
    return;
  }

  if (text === `🌐 ${t(user.locale, "bot_btn_lang")}` || text === "/lang") {
    await bot.sendMessage(chatId, t(user.locale, "bot_choose_language"), languageKeyboard());
    return;
  }

  if (text === "/today") {
    await sendTodayList(env.DB, bot, chatId, user);
    return;
  }

  if (text.startsWith("/link")) {
    const code = text.split(/\s+/)[1]?.trim();
    if (!code) {
      await bot.sendMessage(chatId, t(user.locale, "bot_linked_invalid"));
      return;
    }

    const row = await env.DB.prepare(
      `SELECT user_id, expires_at FROM telegram_link_codes WHERE code = ?`
    )
      .bind(code)
      .first<{ user_id: string; expires_at: string }>();

    if (!row || row.expires_at < new Date().toISOString()) {
      await bot.sendMessage(chatId, t(user.locale, "bot_linked_invalid"));
      return;
    }

    await mergeUserDataOnTelegramLink(env.DB, message.from.id, row.user_id);
    await env.DB.batch([
      env.DB.prepare("UPDATE users SET telegram_id = NULL WHERE telegram_id = ?").bind(
        message.from.id
      ),
      env.DB.prepare(
        `UPDATE users SET telegram_id = ?, telegram_username = ?, updated_at = ? WHERE id = ?`
      ).bind(
        message.from.id,
        message.from.username ?? null,
        new Date().toISOString(),
        row.user_id
      ),
      env.DB.prepare("DELETE FROM telegram_link_codes WHERE code = ?").bind(code),
    ]);

    await bot.sendMessage(chatId, t(user.locale, "bot_linked_success"));
    return;
  }

  // Easy /new handling:
  // - "/new" alone -> interactive duration button picker
  // - "/new 30 Kitob" -> creates 30-day challenge
  // - "/new Kitob o'qish" -> smartly defaults to 30 days and creates immediately!
  if (text.startsWith("/new")) {
    const args = text.slice(4).trim();
    if (!args) {
      await bot.sendMessage(
        chatId,
        t(user.locale, "bot_choose_duration"),
        durationKeyboard(user.locale)
      );
      return;
    }

    const matchWithDays = args.match(/^(\d+)\s+(.+)$/);
    const durationDays = matchWithDays
      ? (ALLOWED_DURATIONS.includes(Number(matchWithDays[1])) ? Number(matchWithDays[1]) : 30)
      : 30;
    const title = (matchWithDays ? matchWithDays[2] : args).trim().slice(0, 80);

    await createChallengeFromBot(env, user, title, durationDays);
    await bot.sendMessage(
      chatId,
      t(user.locale, "bot_created_success", { title, days: durationDays })
    );
    await sendTodayList(env.DB, bot, chatId, user);
    return;
  }

  // Handle custom habit name typed after picking a duration button
  if (!text.startsWith("/") && user.pending_duration_days) {
    const days = ALLOWED_DURATIONS.includes(user.pending_duration_days)
      ? user.pending_duration_days
      : 30;
    const title = text.trim().slice(0, 80);

    await env.DB.prepare("UPDATE users SET pending_duration_days = NULL WHERE id = ?")
      .bind(user.id)
      .run();

    await createChallengeFromBot(env, user, title, days);
    await bot.sendMessage(
      chatId,
      t(user.locale, "bot_created_success", { title, days })
    );
    await sendTodayList(env.DB, bot, chatId, user);
  }
}
