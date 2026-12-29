import { Hono } from "hono";
import { TelegramClient } from "../bot/telegramClient";
import type { AppVariables, Env } from "../types";

export const DEFAULT_LANDING_URL = "https://moon-challenge-api.uzbking2118.workers.dev";
export const DEFAULT_APK_URL =
  "https://moon-challenge-api.uzbking2118.workers.dev/MoonChallenge-release.apk";
export const DEFAULT_COMMUNITY_CHAT_ID = "-1005918710036";

export async function getSetting(db: D1Database, key: string): Promise<string | null> {
  try {
    const row = await db
      .prepare("SELECT value FROM app_settings WHERE key = ?")
      .bind(key)
      .first<{ value: string }>();
    return row?.value ?? null;
  } catch {
    return null;
  }
}

export async function setSetting(db: D1Database, key: string, value: string): Promise<void> {
  try {
    await db
      .prepare(
        `INSERT INTO app_settings (key, value, updated_at) VALUES (?, ?, ?)
         ON CONFLICT(key) DO UPDATE SET value = excluded.value, updated_at = excluded.updated_at`
      )
      .bind(key, value, new Date().toISOString())
      .run();
  } catch {
    // ignore if migration not applied yet
  }
}

export async function resolveCommunityUrl(env: Env): Promise<string> {
  if (env.COMMUNITY_CHAT_URL && env.COMMUNITY_CHAT_URL.startsWith("http")) {
    return env.COMMUNITY_CHAT_URL;
  }
  const cached = await getSetting(env.DB, "community_invite_url");
  if (cached && cached.startsWith("http")) {
    return cached;
  }

  if (env.TELEGRAM_BOT_TOKEN) {
    const bot = new TelegramClient(env.TELEGRAM_BOT_TOKEN);
    const chatId = env.COMMUNITY_CHAT_ID || DEFAULT_COMMUNITY_CHAT_ID;
    const link = await bot.resolveChatInviteLink(chatId);
    if (link) {
      await setSetting(env.DB, "community_invite_url", link);
      return link;
    }
  }

  // Fallback opens bot community deep-link which guides or connects users
  return "https://t.me/moon_challengebot?start=community";
}

export async function resolveReleaseInfo(env: Env) {
  const versionCode = Number((await getSetting(env.DB, "latest_version_code")) ?? "2");
  const versionName = (await getSetting(env.DB, "latest_version_name")) ?? "1.1.0";
  const downloadUrl =
    (await getSetting(env.DB, "latest_apk_url")) ??
    env.APP_DOWNLOAD_URL ??
    DEFAULT_APK_URL;
  const landingUrl = (await getSetting(env.DB, "landing_url")) ?? DEFAULT_LANDING_URL;
  const communityUrl = await resolveCommunityUrl(env);

  return {
    versionCode,
    versionName,
    downloadUrl,
    landingUrl,
    communityUrl,
    botUrl: "https://t.me/moon_challengebot",
  };
}

const publicRoutes = new Hono<{ Bindings: Env; Variables: AppVariables }>();

publicRoutes.get("/v1/community", async (c) => {
  const inviteUrl = await resolveCommunityUrl(c.env);
  return c.json({
    ok: true,
    inviteUrl,
    botUrl: "https://t.me/moon_challengebot",
  });
});

publicRoutes.get("/v1/app-release", async (c) => {
  const info = await resolveReleaseInfo(c.env);
  return c.json({ ok: true, ...info });
});

export { publicRoutes };
