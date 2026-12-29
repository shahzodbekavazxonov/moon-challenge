/**
 * Locked Master Style Prompt for Moon Challenge AI Emblems (v1).
 *
 * IMPORTANT: Never change material, lighting, palette, or background per habit.
 * Only the `subject` noun changes so every generated emblem feels like it came
 * from one unified luxury design system (zero cartoon vs realistic mixing).
 */
export const EMBLEM_STYLE_VERSION = "bronze_v1";

export const EMBLEM_MASTER_STYLE_V1 = [
  "A single minimalist sculpted 3D emblem icon centered inside a rounded dark obsidian glass square tile.",
  "Material: matte brushed champagne bronze-gold metal (#C69D63 to #E6C792 highlights, #6E512A shadows).",
  "Lighting: soft studio rim lighting from top-left, subtle warm inner reflection, gentle contact shadow.",
  "Style: luxury horology / architectural relief emblem, clean bold silhouette readable at 40x40px.",
  "Background: solid deep AMOLED obsidian charcoal (#0F0F12) with a hairline muted bronze border.",
  "Strictly forbidden: cartoon style, neon colors, text, letters, watermarks, cluttered details, multiple objects.",
].join(" ");

export function buildLockedEmblemPrompt(subject: string): string {
  const safeSubject = subject.trim().replace(/\s+/g, " ").slice(0, 60);
  return `Subject: ${safeSubject}. ${EMBLEM_MASTER_STYLE_V1}`;
}

export function slugifyHabitSubject(input: string): string {
  return input
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "_")
    .replace(/^_+|_+$/g, "")
    .slice(0, 32) || "discipline";
}
