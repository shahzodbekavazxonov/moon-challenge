import fs from "node:fs";
import path from "node:path";

const ROOT = process.cwd();
const I18N_DIR = path.join(ROOT, "shared", "i18n");
const RES_DIR = path.join(ROOT, "android", "app", "src", "main", "res");

const LOCALE_TARGETS = [
  { locale: "en", dir: "values" }, // default Android fallback
  { locale: "en", dir: "values-en" },
  { locale: "uz", dir: "values-uz" },
  { locale: "ru", dir: "values-ru" },
];

function escapeAndroidXml(str) {
  return str
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', '\\"')
    .replaceAll("'", "\\'")
    .replaceAll("%", "%%");
}

function toAndroidFormatString(raw) {
  const escaped = escapeAndroidXml(raw);
  // Keep named placeholders clean as %1$s / %2$s for Android getString(...)
  const seen = [];
  return escaped.replace(/\{([a-zA-Z0-9_]+)\}/g, (_match, name) => {
    let idx = seen.indexOf(name);
    if (idx === -1) {
      seen.push(name);
      idx = seen.length - 1;
    }
    return `%${idx + 1}$s`;
  });
}

for (const { locale, dir } of LOCALE_TARGETS) {
  const jsonPath = path.join(I18N_DIR, `${locale}.json`);
  const dict = JSON.parse(fs.readFileSync(jsonPath, "utf8"));

  const lines = [
    '<?xml version="1.0" encoding="utf-8"?>',
    `<!-- AUTO-GENERATED from shared/i18n/${locale}.json. Do not edit manually. -->`,
    "<resources>",
  ];

  for (const [key, value] of Object.entries(dict)) {
    lines.push(`    <string name="${key}">${toAndroidFormatString(value)}</string>`);
  }

  lines.push("</resources>");
  lines.push("");

  const outDir = path.join(RES_DIR, dir);
  fs.mkdirSync(outDir, { recursive: true });
  fs.writeFileSync(path.join(outDir, "strings.xml"), lines.join("\n"), "utf8");
  console.log(`Generated ${path.join(dir, "strings.xml")} (${Object.keys(dict).length} keys)`);
}
