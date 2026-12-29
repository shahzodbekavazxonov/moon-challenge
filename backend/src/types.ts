export type Locale = "uz" | "en" | "ru";

export interface Env {
  DB: D1Database;
  ASSETS?: R2Bucket;
  SYNC_ROOM: DurableObjectNamespace;
  APP_ENV: string;
  EMBLEM_STYLE_VERSION: string;
  JWT_SECRET: string;
  TELEGRAM_BOT_TOKEN?: string;
  TELEGRAM_WEBHOOK_SECRET?: string;
  GOOGLE_CLIENT_ID?: string;
  GEMINI_API_KEY?: string;
  COMMUNITY_CHAT_ID?: string;
  COMMUNITY_CHAT_URL?: string;
  APP_DOWNLOAD_URL?: string;
}

export interface AuthUser {
  id: string;
  locale: Locale;
  timezone: string;
}

export type SyncEventType =
  | "challenge.created"
  | "challenge.updated"
  | "challenge.logged"
  | "challenge.shield_used"
  | "challenge.completed"
  | "goal.updated"
  | "member.joined"
  | "member.nudged"
  | "ping"
  | "pong";

export interface SyncEvent<T = Record<string, unknown>> {
  type: SyncEventType;
  eventId: string;
  timestamp: string;
  payload: T;
}

export interface UserRow {
  id: string;
  display_name: string;
  locale: Locale;
  timezone: string;
  reminder_time: string | null;
  telegram_id: number | null;
  telegram_username: string | null;
  google_sub: string | null;
  pending_duration_days?: number | null;
  created_at: string;
  updated_at: string;
}

export interface EmblemRow {
  id: string;
  slug: string;
  keywords_json: string;
  style_version: string;
  r2_key: string;
  source: "library" | "ai_generated";
  created_at: string;
}

export type AppVariables = {
  user: AuthUser;
};
