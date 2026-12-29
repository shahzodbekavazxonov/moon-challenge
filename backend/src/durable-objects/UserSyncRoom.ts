import { DurableObject } from "cloudflare:workers";
import type { Env, SyncEvent } from "../types";

export class UserSyncRoom extends DurableObject<Env> {
  async fetch(request: Request): Promise<Response> {
    const url = new URL(request.url);

    // WebSocket upgrade from Android client
    if (request.headers.get("Upgrade") === "websocket") {
      const pair = new WebSocketPair();
      const [client, server] = Object.values(pair);
      this.ctx.acceptWebSocket(server);
      return new Response(null, { status: 101, webSocket: client });
    }

    // Internal broadcast triggered by REST API or Telegram Bot webhook
    if (request.method === "POST" && url.pathname === "/broadcast") {
      const event = (await request.json()) as SyncEvent;
      const serialized = JSON.stringify(event);
      const sockets = this.ctx.getWebSockets();
      let sent = 0;

      for (const ws of sockets) {
        try {
          ws.send(serialized);
          sent++;
        } catch {
          try {
            ws.close(1011, "Send failed");
          } catch {
            // Socket already closed
          }
        }
      }

      return Response.json({ ok: true, delivered: sent });
    }

    return new Response("Not Found", { status: 404 });
  }

  async webSocketMessage(ws: WebSocket, message: string | ArrayBuffer): Promise<void> {
    if (typeof message !== "string") return;
    try {
      const parsed = JSON.parse(message) as { type?: string };
      if (parsed.type === "ping") {
        ws.send(
          JSON.stringify({
            type: "pong",
            eventId: crypto.randomUUID(),
            timestamp: new Date().toISOString(),
            payload: {},
          } satisfies SyncEvent)
        );
      }
    } catch {
      // Ignore malformed client messages
    }
  }

  async webSocketClose(ws: WebSocket, code: number, reason: string): Promise<void> {
    try {
      ws.close(code, reason);
    } catch {
      // Already closed
    }
  }
}

export async function broadcastToUser(
  env: Env,
  userId: string,
  event: Omit<SyncEvent, "eventId" | "timestamp">
): Promise<void> {
  const id = env.SYNC_ROOM.idFromName(userId);
  const stub = env.SYNC_ROOM.get(id);
  const fullEvent: SyncEvent = {
    ...event,
    eventId: crypto.randomUUID(),
    timestamp: new Date().toISOString(),
  };

  await stub.fetch("https://sync.internal/broadcast", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(fullEvent),
  });
}
