import uz from "../../../shared/i18n/uz.json";
import en from "../../../shared/i18n/en.json";
import ru from "../../../shared/i18n/ru.json";
import type { Locale } from "../types";

export type TranslationKey = keyof typeof uz;

const DICTS: Record<Locale, Record<TranslationKey, string>> = {
  uz,
  en,
  ru,
};

export function normalizeLocale(input?: string | null): Locale {
  if (input === "en" || input === "ru" || input === "uz") return input;
  if (input?.startsWith("ru")) return "ru";
  if (input?.startsWith("en")) return "en";
  return "uz";
}

export function t(
  locale: Locale,
  key: TranslationKey,
  params?: Record<string, string | number>
): string {
  let text = DICTS[locale][key] ?? DICTS.uz[key];
  if (params) {
    for (const [k, v] of Object.entries(params)) {
      text = text.replaceAll(`{${k}}`, String(v));
    }
  }
  return text;
}
