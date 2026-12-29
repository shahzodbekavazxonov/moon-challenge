/**
 * Unified matte brushed champagne bronze-gold SVG emblem renderer (bronze_v1).
 * Guarantees instant, crisp, zero-cost rendering in the exact same style
 * across all 9 core habits before/without custom R2 PNG uploads.
 */

const ICON_PATHS: Record<string, string> = {
  reading: `
    <path d="M26 36c6-3 14-3 22 0v32c-8-3-16-3-22 0V36z" />
    <path d="M74 36c-6-3-14-3-22 0v32c8-3 16-3 22 0V36z" />
    <line x1="50" y1="36" x2="50" y2="68" stroke="#6E512A" stroke-width="2"/>
  `,
  sport: `
    <rect x="24" y="42" width="10" height="16" rx="2" />
    <rect x="66" y="42" width="10" height="16" rx="2" />
    <rect x="34" y="36" width="8" height="28" rx="2" />
    <rect x="58" y="36" width="8" height="28" rx="2" />
    <rect x="42" y="47" width="16" height="6" rx="2" />
  `,
  water: `
    <path d="M50 22C38 40 31 50 31 60a19 19 0 0 0 38 0c0-10-7-20-19-38z" />
    <path d="M43 59a8 8 0 0 0 7 9" fill="none" stroke="#6E512A" stroke-width="2.5" stroke-linecap="round"/>
  `,
  wake_early: `
    <path d="M28 60a22 22 0 0 1 44 0z" />
    <line x1="20" y1="68" x2="80" y2="68" stroke="url(#gold)" stroke-width="4" stroke-linecap="round"/>
    <line x1="50" y1="22" x2="50" y2="30" stroke="url(#gold)" stroke-width="4" stroke-linecap="round"/>
    <line x1="29" y1="31" x2="34" y2="36" stroke="url(#gold)" stroke-width="4" stroke-linecap="round"/>
    <line x1="71" y1="31" x2="66" y2="36" stroke="url(#gold)" stroke-width="4" stroke-linecap="round"/>
  `,
  english: `
    <circle cx="50" cy="50" r="24" fill="none" stroke="url(#gold)" stroke-width="4"/>
    <ellipse cx="50" cy="50" rx="11" ry="24" fill="none" stroke="url(#gold)" stroke-width="3.5"/>
    <line x1="26" y1="50" x2="74" y2="50" stroke="url(#gold)" stroke-width="3.5"/>
    <line x1="30" y1="39" x2="70" y2="39" stroke="url(#gold)" stroke-width="2.5"/>
    <line x1="30" y1="61" x2="70" y2="61" stroke="url(#gold)" stroke-width="2.5"/>
  `,
  running: `
    <path d="M24 62l12-20 12 8 10-8 18 14c3 2 2 8-2 8H28c-4 0-6-1-4-2z" />
    <rect x="24" y="65" width="52" height="5" rx="2.5" />
  `,
  finance: `
    <ellipse cx="50" cy="64" rx="20" ry="7" />
    <ellipse cx="50" cy="52" rx="20" ry="7" />
    <ellipse cx="50" cy="40" rx="20" ry="7" />
  `,
  coding: `
    <path d="M38 35L24 50l14 15" fill="none" stroke="url(#gold)" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/>
    <path d="M62 35l14 15-14 15" fill="none" stroke="url(#gold)" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/>
    <line x1="55" y1="30" x2="45" y2="70" stroke="url(#gold)" stroke-width="4.5" stroke-linecap="round"/>
  `,
  discipline: `
    <path d="M58 26a25 25 0 1 0 18 39 20 20 0 1 1-18-39z" />
    <circle cx="67" cy="36" r="4" />
  `,
};

export function renderUnifiedEmblemSvg(slug: string): string {
  const inner = ICON_PATHS[slug] ?? ICON_PATHS.discipline;
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" width="256" height="256">
  <defs>
    <linearGradient id="gold" x1="15%" y1="10%" x2="85%" y2="90%">
      <stop offset="0%" stop-color="#E6C792"/>
      <stop offset="50%" stop-color="#C69D63"/>
      <stop offset="100%" stop-color="#7B5B2E"/>
    </linearGradient>
    <linearGradient id="bg" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#1A1918"/>
      <stop offset="100%" stop-color="#0D0D0F"/>
    </linearGradient>
  </defs>
  <rect x="3" y="3" width="94" height="94" rx="24" fill="url(#bg)" stroke="#C69D63" stroke-opacity="0.35" stroke-width="2"/>
  <g fill="url(#gold)" stroke="#6E512A" stroke-opacity="0.45" stroke-width="1">
    ${inner}
  </g>
</svg>`;
}
