# Google Play Release Checklist — Moon Challenge

## 1. Brand & Copyright Safety
- [ ] App name is **Moon Challenge** (distinct from any existing third-party tracker apps).
- [ ] Original app icon & feature graphic (obsidian + bronze-gold moon emblem).
- [ ] Replace placeholder moon graphics with **NASA SVS public-domain** lunar textures and credit NASA in the About screen.
- [ ] Confirm zero copied text, icons, or layout assets from competing apps.

## 2. Android Technical Readiness
- [ ] Generate release keystore (`.jks`) and keep backup outside Git.
- [ ] Set real production `API_BASE_URL` in `android/app/build.gradle.kts`.
- [ ] Build signed App Bundle (`./gradlew bundleRelease`).
- [ ] Test R8 minified build on a real Android device.
- [ ] Verify language switching (`O‘zbekcha` / `English` / `Русский`) has zero mixed strings.

## 3. Google Play Policy & Data Safety
- [ ] Host `docs/PRIVACY_POLICY.md` at a public HTTPS URL.
- [ ] Provide account deletion URL / in-app flow (`Profile → Delete account` → `DELETE /v1/me`).
- [ ] Declare `PACKAGE_USAGE_STATS` and `SYSTEM_ALERT_WINDOW` clearly for **Digital Wellbeing / Focus Mode** (do **not** add `AccessibilityService`).
- [ ] Upload screenshots for phone (1080×1920) showing `Bugun`, `Chellenj`, `Maqsad`, `Fokus`, and `Profil`.
