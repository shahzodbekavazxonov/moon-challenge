import { Hono } from "hono";
import { z } from "zod";
import { resolveEmblemForTitle } from "../lib/emblems";
import { buildLockedEmblemPrompt, EMBLEM_STYLE_VERSION } from "../lib/emblemStyle";
import { renderUnifiedEmblemSvg } from "../lib/emblemSvg";
import { renderCompletionShareCardSvg } from "../lib/shareCard";
import { normalizeLocale } from "../lib/i18n";
import { requireAuth } from "../middleware/auth";
import type { AppVariables, Env } from "../types";

const emblemRoutes = new Hono<{ Bindings: Env; Variables: AppVariables }>();

const resolveSchema = z.object({
  title: z.string().min(1).max(80),
});

// Public cached emblem asset (serves R2 PNG if uploaded, else unified bronze-gold SVG)
emblemRoutes.get("/emblems/:slug", async (c) => {
  const slug = c.req.param("slug").replace(/[^a-z0-9_]/gi, "").toLowerCase();
  const r2Key = `emblems/${EMBLEM_STYLE_VERSION}/${slug}.png`;

  if (c.env.ASSETS) {
    const stored = await c.env.ASSETS.get(r2Key);
    if (stored) {
      return new Response(stored.body, {
        headers: {
          "Content-Type": "image/png",
          "Cache-Control": "public, max-age=86400",
        },
      });
    }
  }

  return new Response(renderUnifiedEmblemSvg(slug), {
    headers: {
      "Content-Type": "image/svg+xml; charset=utf-8",
      "Cache-Control": "public, max-age=86400",
    },
  });
});

// Resolve habit title to a unified bronze-gold emblem (+ locked prompt preview for AI pipeline)
emblemRoutes.post("/emblems/resolve", requireAuth, async (c) => {
  const body = resolveSchema.safeParse(await c.req.json());
  if (!body.success) return c.json({ error: "validation_error" }, 400);

  const emblem = await resolveEmblemForTitle(c.env.DB, body.data.title);
  return c.json({
    id: emblem.id,
    slug: emblem.slug,
    styleVersion: EMBLEM_STYLE_VERSION,
    url: `/v1/emblems/${emblem.slug}`,
    lockedPrompt: buildLockedEmblemPrompt(body.data.title),
    source: emblem.source,
  });
});

// Generate and cache localized completion share card in R2
emblemRoutes.post("/challenges/:id/share-card", requireAuth, async (c) => {
  const user = c.get("user");
  const challengeId = c.req.param("id");
  const locale = normalizeLocale(c.req.query("locale") ?? user.locale);

  const row = await c.env.DB.prepare(
    `SELECT c.id, c.title, c.duration_days,
            COALESCE(e.slug, 'discipline') AS emblem_slug,
            (SELECT COUNT(*) FROM challenge_logs l
             WHERE l.challenge_id = c.id AND l.user_id = ?) AS completed_days
     FROM challenges c
     JOIN challenge_members m ON m.challenge_id = c.id
     LEFT JOIN emblems e ON e.id = c.emblem_id
     WHERE c.id = ? AND m.user_id = ?`
  )
    .bind(user.id, challengeId, user.id)
    .first<{
      id: string;
      title: string;
      duration_days: number;
      emblem_slug: string;
      completed_days: number;
    }>();

  if (!row) return c.json({ error: "not_found" }, 404);

  const svg = renderCompletionShareCardSvg({
    locale,
    challengeTitle: row.title,
    durationDays: row.duration_days,
    completedDays: row.completed_days,
    emblemSlug: row.emblem_slug,
  });

  const r2Key = `share-cards/${challengeId}/${user.id}/${locale}.svg`;
  if (c.env.ASSETS) {
    await c.env.ASSETS.put(r2Key, svg, {
      httpMetadata: { contentType: "image/svg+xml; charset=utf-8" },
    });
  }

  await c.env.DB.prepare(
    `INSERT INTO share_cards (id, challenge_id, user_id, locale, r2_key, created_at)
     VALUES (?, ?, ?, ?, ?, ?)`
  )
    .bind(crypto.randomUUID(), challengeId, user.id, locale, r2Key, new Date().toISOString())
    .run();

  return c.json({
    challengeId,
    locale,
    url: `/v1/share-cards/${challengeId}/${user.id}/${locale}`,
    contentType: "image/svg+xml",
  }, 201);
});

emblemRoutes.get("/share-cards/:challengeId/:userId/:locale", async (c) => {
  const challengeId = c.req.param("challengeId");
  const userId = c.req.param("userId");
  const locale = normalizeLocale(c.req.param("locale"));
  const r2Key = `share-cards/${challengeId}/${userId}/${locale}.svg`;

  if (c.env.ASSETS) {
    const stored = await c.env.ASSETS.get(r2Key);
    if (stored) {
      return new Response(stored.body, {
        headers: {
          "Content-Type": "image/svg+xml; charset=utf-8",
          "Cache-Control": "public, max-age=3600",
        },
      });
    }
  }

  // Fallback: render directly from D1 if R2 is not yet enabled
  const row = await c.env.DB.prepare(
    `SELECT c.title, c.duration_days,
            COALESCE(e.slug, 'discipline') AS emblem_slug,
            (SELECT COUNT(*) FROM challenge_logs l
             WHERE l.challenge_id = c.id AND l.user_id = ?) AS completed_days
     FROM challenges c
     LEFT JOIN emblems e ON e.id = c.emblem_id
     WHERE c.id = ?`
  )
    .bind(userId, challengeId)
    .first<{
      title: string;
      duration_days: number;
      emblem_slug: string;
      completed_days: number;
    }>();

  if (!row) return c.json({ error: "not_found" }, 404);

  const svg = renderCompletionShareCardSvg({
    locale,
    challengeTitle: row.title,
    durationDays: row.duration_days,
    completedDays: row.completed_days,
    emblemSlug: row.emblem_slug,
  });

  return new Response(svg, {
    headers: {
      "Content-Type": "image/svg+xml; charset=utf-8",
      "Cache-Control": "public, max-age=3600",
    },
  });
});

export { emblemRoutes };
