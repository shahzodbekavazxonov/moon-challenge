import fs from "node:fs";
import path from "node:path";

const I18N_DIR = path.resolve(process.cwd(), "shared/i18n");
const LOCALES = ["uz", "en", "ru"];
const ALLOW_IDENTICAL_KEYS = new Set(["app_name", "goals_percent", "profile_club_title"]);

const CYRILLIC_RE = /[\u0400-\u04FF]/;
const UZ_SPECIFIC_RE = /[oOgG][‘ʼ']/;
const PLACEHOLDER_RE = /\{([a-zA-Z0-9_]+)\}/g;

function extractPlaceholders(str) {
  return [...str.matchAll(PLACEHOLDER_RE)].map((m) => m[1]).sort();
}

const dicts = {};
for (const locale of LOCALES) {
  const filePath = path.join(I18N_DIR, `${locale}.json`);
  if (!fs.existsSync(filePath)) {
    console.error(`MISSING FILE: ${filePath}`);
    process.exit(1);
  }
  dicts[locale] = JSON.parse(fs.readFileSync(filePath, "utf8"));
}

const errors = [];
const baseKeys = Object.keys(dicts.uz);

for (const locale of LOCALES) {
  const keys = Object.keys(dicts[locale]);
  for (const key of baseKeys) {
    if (!Object.hasOwn(dicts[locale], key)) {
      errors.push(`[${locale}] Missing key: ${key}`);
    }
  }
  for (const key of keys) {
    if (!Object.hasOwn(dicts.uz, key)) {
      errors.push(`[${locale}] Extra key not in uz.json: ${key}`);
    }
    const val = dicts[locale][key];
    if (typeof val !== "string" || val.trim().length === 0) {
      errors.push(`[${locale}] Empty or non-string value for key: ${key}`);
      continue;
    }

    // Strict script isolation checks
    if ((locale === "uz" || locale === "en") && CYRILLIC_RE.test(val)) {
      errors.push(`[${locale}] Cyrillic leakage in "${key}": ${val}`);
    }
    if (locale === "ru" && UZ_SPECIFIC_RE.test(val)) {
      errors.push(`[${locale}] Uzbek apostrophe letter leakage in "${key}": ${val}`);
    }
    if (locale === "en" && /[‘’]/.test(val)) {
      errors.push(`[${locale}] Uzbek/typographic quote leakage in "${key}": ${val}`);
    }

    // Placeholder consistency check
    const expected = extractPlaceholders(dicts.uz[key]);
    const actual = extractPlaceholders(val);
    if (JSON.stringify(expected) !== JSON.stringify(actual)) {
      errors.push(
        `[${locale}] Placeholder mismatch in "${key}": expected [${expected.join(", ")}], got [${actual.join(", ")}]`
      );
    }
  }
}

// Check accidental cross-language duplication
for (const key of baseKeys) {
  if (ALLOW_IDENTICAL_KEYS.has(key)) continue;
  const pairs = [
    ["uz", "en"],
    ["uz", "ru"],
    ["en", "ru"],
  ];
  for (const [a, b] of pairs) {
    if (dicts[a][key] === dicts[b][key]) {
      errors.push(
        `[duplicate] "${key}" has identical text in ${a} and ${b}: "${dicts[a][key]}"`
      );
    }
  }
}

if (errors.length > 0) {
  console.error(`i18n validation FAILED with ${errors.length} issue(s):`);
  for (const err of errors) console.error("  - " + err);
  process.exit(1);
}

console.log(
  `i18n validation PASSED: ${baseKeys.length} keys × ${LOCALES.length} locales (${LOCALES.join(", ")}), 0 leakage issues.`
);
