import { Hono } from "hono";
import { cors } from "hono/cors";
import { telegramRoutes } from "./bot/webhook";
import { sendHourlyReminders } from "./cron/reminders";
import { UserSyncRoom } from "./durable-objects/UserSyncRoom";
import { verifyJwt } from "./lib/auth";
import { authRoutes } from "./routes/auth";
import { challengeRoutes } from "./routes/challenges";
import { emblemRoutes } from "./routes/emblems";
import { goalRoutes } from "./routes/goals";
import { publicRoutes } from "./routes/public";
import { taskRoutes } from "./routes/tasks";
import type { AppVariables, Env } from "./types";

const app = new Hono<{ Bindings: Env; Variables: AppVariables }>();

app.use("*", cors());

app.get("/health", (c) =>
  c.json({
    ok: true,
    service: "moon-challenge-api",
    env: c.env.APP_ENV,
    timestamp: new Date().toISOString(),
  })
);

// Real-time WebSocket upgrade routed to the authenticated user's Durable Object room
app.get("/v1/ws", async (c) => {
  if (c.req.header("Upgrade") !== "websocket") {
    return c.json({ error: "expected_websocket" }, 426);
  }

  const token =
    c.req.query("token") ??
    c.req.header("Authorization")?.replace(/^Bearer\s+/i, "");

  if (!token) return c.json({ error: "unauthorized" }, 401);

  const user = await verifyJwt(token, c.env.JWT_SECRET);
  if (!user) return c.json({ error: "invalid_token" }, 401);

  const roomId = c.env.SYNC_ROOM.idFromName(user.id);
  const stub = c.env.SYNC_ROOM.get(roomId);
  return stub.fetch(c.req.raw);
});

app.route("/", publicRoutes);
app.route("/v1", authRoutes);
app.route("/v1", challengeRoutes);
app.route("/v1", emblemRoutes);
app.route("/v1", goalRoutes);
app.route("/v1", taskRoutes);
app.route("/webhooks", telegramRoutes);

app.onError((err, c) => {
  console.error(JSON.stringify({ level: "error", message: err.message, stack: err.stack }));
  return c.json({ error: "internal_error" }, 500);
});

app.notFound((c) => c.json({ error: "not_found" }, 404));

export default {
  fetch: app.fetch,
  async scheduled(_controller: ScheduledController, env: Env, ctx: ExecutionContext) {
    ctx.waitUntil(sendHourlyReminders(env));
  },
} satisfies ExportedHandler<Env>;

export { UserSyncRoom };
