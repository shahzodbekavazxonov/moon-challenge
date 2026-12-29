import { t } from "./i18n";
import type { Locale } from "../types";

function escapeXml(value: string): string {
  return value
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&apos;");
}

export interface ShareCardInput {
  locale: Locale;
  challengeTitle: string;
  durationDays: number;
  completedDays: number;
  emblemSlug: string;
}

/**
 * Generates a Story-ready 1080x1920 obsidian-gold achievement card SVG.
 * Uses only strictly localized strings from shared/i18n/{uz,en,ru}.json.
 */
export function renderCompletionShareCardSvg(input: ShareCardInput): string {
  const badge = escapeXml(
    t(input.locale, "challenge_completed_badge", { total: input.durationDays }).toUpperCase()
  );
  const progressTitle = escapeXml(
    t(input.locale, "challenge_completed_title", { total: input.durationDays }).toUpperCase()
  );
  const challengeTitle = escapeXml(input.challengeTitle);
  const stats = escapeXml(
    t(input.locale, "challenge_completed_stats", { streak: input.completedDays })
  );
  const brand = escapeXml(t(input.locale, "app_name").toUpperCase());

  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1080 1920" width="1080" height="1920">
  <defs>
    <radialGradient id="halo" cx="50%" cy="42%" r="36%">
      <stop offset="0%" stop-color="#D7C7B2" stop-opacity="0.34"/>
      <stop offset="55%" stop-color="#C69D63" stop-opacity="0.08"/>
      <stop offset="100%" stop-color="#050507" stop-opacity="0"/>
    </radialGradient>
    <radialGradient id="moon" cx="38%" cy="34%" r="65%">
      <stop offset="0%" stop-color="#F1EDE5"/>
      <stop offset="45%" stop-color="#CFC9BF"/>
      <stop offset="82%" stop-color="#8A857C"/>
      <stop offset="100%" stop-color="#53504B"/>
    </radialGradient>
    <linearGradient id="borderGold" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#E6C792" stop-opacity="0.55"/>
      <stop offset="50%" stop-color="#C69D63" stop-opacity="0.18"/>
      <stop offset="100%" stop-color="#E6C792" stop-opacity="0.45"/>
    </linearGradient>
    <filter id="softGlow" x="-20%" y="-20%" width="140%" height="140%">
      <feGaussianBlur stdDeviation="24" result="blur"/>
      <feMerge>
        <feMergeNode in="blur"/>
        <feMergeNode in="SourceGraphic"/>
      </feMerge>
    </filter>
  </defs>

  <rect width="1080" height="1920" fill="#050507"/>
  <rect x="64" y="110" width="952" height="1700" rx="56" fill="#0C0C0F" stroke="url(#borderGold)" stroke-width="3"/>
  <circle cx="540" cy="790" r="460" fill="url(#halo)"/>

  <text x="540" y="236" text-anchor="middle" fill="#C69D63" font-family="Inter, Arial, sans-serif" font-size="30" font-weight="600" letter-spacing="8">${brand}</text>
  <text x="540" y="294" text-anchor="middle" fill="#D8C4A5" font-family="Inter, Arial, sans-serif" font-size="24" letter-spacing="4">${badge}</text>

  <!-- Full Moon centerpiece -->
  <g filter="url(#softGlow)">
    <circle cx="540" cy="790" r="285" fill="url(#moon)"/>
  </g>
  <g opacity="0.24" fill="#4A4742">
    <circle cx="430" cy="690" r="56"/>
    <circle cx="620" cy="650" r="42"/>
    <circle cx="470" cy="860" r="72"/>
    <circle cx="655" cy="830" r="34"/>
    <circle cx="565" cy="740" r="24"/>
    <circle cx="380" cy="790" r="28"/>
  </g>
  <circle cx="540" cy="790" r="285" fill="none" stroke="#E6C792" stroke-opacity="0.35" stroke-width="3"/>

  <text x="540" y="1245" text-anchor="middle" fill="#FFFFFF" font-family="Inter, Arial, sans-serif" font-size="66" font-weight="700" letter-spacing="1">${progressTitle}</text>
  <text x="540" y="1335" text-anchor="middle" fill="#E6C792" font-family="Inter, Arial, sans-serif" font-size="44" font-weight="500">${challengeTitle}</text>

  <line x1="360" y1="1410" x2="720" y2="1410" stroke="#C69D63" stroke-opacity="0.35" stroke-width="2"/>
  <text x="540" y="1485" text-anchor="middle" fill="#B6AFA4" font-family="Inter, Arial, sans-serif" font-size="32" letter-spacing="2">${stats}</text>
  <text x="540" y="1720" text-anchor="middle" fill="#6F6B64" font-family="Inter, Arial, sans-serif" font-size="24" letter-spacing="5">MOON CHALLENGE • ${escapeXml(input.emblemSlug.toUpperCase())}</text>
</svg>`;
}
