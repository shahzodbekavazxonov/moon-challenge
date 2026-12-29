import type { EmblemRow } from "../types";

export async function resolveEmblemForTitle(
  db: D1Database,
  title: string
): Promise<EmblemRow> {
  const normalized = title.toLowerCase();
  const { results } = await db
    .prepare("SELECT * FROM emblems ORDER BY source ASC, created_at ASC")
    .all<EmblemRow>();

  for (const emblem of results) {
    try {
      const keywords = JSON.parse(emblem.keywords_json) as string[];
      if (keywords.some((kw) => normalized.includes(kw.toLowerCase()))) {
        return emblem;
      }
    } catch {
      // Ignore malformed keyword entry and continue matching
    }
  }

  const fallback = results.find((e) => e.slug === "discipline") ?? results[0];
  if (fallback) return fallback;

  return {
    id: "emb_discipline",
    slug: "discipline",
    keywords_json: '["discipline"]',
    style_version: "bronze_v1",
    r2_key: "emblems/bronze_v1/discipline.png",
    source: "library",
    created_at: new Date().toISOString(),
  };
}
