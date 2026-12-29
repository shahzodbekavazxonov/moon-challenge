import { Hono } from "hono";
import type { Env } from "../types";
import { handleTelegramUpdate, type TelegramUpdate } from "./handlers";

const telegramRoutes = new Hono<{ Bindings: Env }>();

telegramRoutes.post("/telegram", async (c) => {
  if (c.env.TELEGRAM_WEBHOOK_SECRET) {
    const incoming = c.req.header("X-Telegram-Bot-Api-Secret-Token");
    if (incoming !== c.env.TELEGRAM_WEBHOOK_SECRET) {
      return c.json({ error: "forbidden" }, 403);
    }
  }

  const update = (await c.req.json()) as TelegramUpdate;
  c.executionCtx.waitUntil(
    handleTelegramUpdate(c.env, update).catch((err: Error) => {
      console.error(
        JSON.stringify({ level: "error", scope: "telegram_webhook", message: err.message })
      );
    })
  );

  return c.json({ ok: true });
});

export { telegramRoutes };
