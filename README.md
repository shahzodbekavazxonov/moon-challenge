<div align="center">
  <img src="docs/screenshots/icon.png" alt="Moon Challenge Icon" width="120" height="120" />
  <h1>Moon Challenge</h1>
  <p><strong>Universal Daily Habit, Goal, App-Blocking Focus &amp; 3D Lunar Challenge Ecosystem</strong></p>

  <p>
    <img src="https://img.shields.io/badge/Android-Kotlin%20%2B%20Jetpack%20Compose-38BDF8?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin Jetpack Compose" />
    <img src="https://img.shields.io/badge/Edge%20API-Cloudflare%20Workers%20%2B%20Hono-F38020?style=for-the-badge&logo=cloudflare&logoColor=white" alt="Cloudflare Workers" />
    <img src="https://img.shields.io/badge/Database-D1%20SQLite%20%2B%20Durable%20Objects-10B981?style=for-the-badge" alt="D1 + Durable Objects" />
    <img src="https://img.shields.io/badge/Bot-%40moon__challengebot-26A5E4?style=for-the-badge&logo=telegram&logoColor=white" alt="Telegram Bot" />
  </p>

  <p>
    <a href="https://moon-challenge-api.uzbking2118.workers.dev/">🌐 Live Portal</a> •
    <a href="https://moon-challenge-api.uzbking2118.workers.dev/MoonChallenge-release.apk">📥 Download Signed APK (2.9 MB)</a> •
    <a href="https://t.me/moon_challengebot">🤖 Telegram Bot</a> •
    <a href="https://t.me/+uRO6QmM_k3hhYTZi">💬 Community Chat</a>
  </p>
</div>

---

## Visual Showcases (4 Adaptive Themes • 60 FPS GPU UI)

### Cosmic Sapphire
![Cosmic Sapphire UI](docs/screenshots/sapphire.jpg)

### Velvet Aurora (OLED) &amp; Arctic Pearl (Daylight)
| Velvet Aurora | Arctic Pearl (Light Mode) |
| :---: | :---: |
| ![Velvet Aurora UI](docs/screenshots/aurora.jpg) | ![Arctic Pearl UI](docs/screenshots/arctic.jpg) |

---

## Key Features

- **Bugun (Chronos Mission Deck):** Daily mission planner with a 60 FPS GPU-rotating atomic orbital disc, 7-day magnetic progress rings, laser timeline rail, inline search, interactive full-month calendar, and cloud D1 sync.
- **Chellenj (3D Lunar Observatory):** 7, 14, 21, 30, 60, and 90-day challenges rendered on a photorealistic HD Moon with 3D Saturn-style orbital rings, a 6×5 check-in matrix, and a **1080×1920 Story Share Card** generator.
- **Fokus (Zero-Gravity Reactor &amp; App Blocker):** 360° plasma timer (`Focus`, `Stopwatch`, `Break`) backed by a foreground `UsageStatsManager` + `SYSTEM_ALERT_WINDOW` overlay service that blocks Instagram, YouTube, TikTok, or any user-selected app during active sessions.
- **Maqsad (Constellation Milestone Deck):** Long-term numeric goals (e.g., *1,000 pages*, *100 km running*) with automatic daily pace calculation, circular gauges, 1-tap `+pace` boost, and calendar deadline picker.
- **4 Live Themes &amp; 3 Strict Locales:** Instant switching between **Emerald Titanium**, **Cosmic Sapphire**, **Velvet Aurora**, and **Arctic Pearl Light**, plus strict `O‘zbekcha` / `Русский` / `English` localization (`scripts/check_i18n.mjs`).
- **Wellness &amp; Smart Anti-Snooze Alarm:** Exact wake-up alarm requiring a math puzzle to dismiss, guided `4-7-8` / `Box` breathing coach, and live 5-prayer daily horizon schedule.
- **Telegram Bot &amp; Reinstall Cloud Restore:** `@moon_challengebot` syncs in real time via **Cloudflare Durable Objects WebSockets** and automatically restores challenges, goals, and daily tasks when re-linking on a new phone.

---

## System Architecture

```mermaid
flowchart LR
    Android["Android App\n(Kotlin + Jetpack Compose)"] <-->|HTTPS REST + WSS| Worker["Cloudflare Worker\n(Hono + TypeScript)"]
    Telegram["Telegram Bot API\n(@moon_challengebot)"] <-->|Webhook POST| Worker
    Worker <-->|WebSocket Hibernation| DO["Durable Object\n(UserSyncRoom)"]
    Worker <-->|SQL Queries| D1["Cloudflare D1\n(SQLite)"]
    Worker -->|Static Portal & APK| Assets["Workers Assets\n(web/)"]
    Cron["Hourly Cron Trigger"] --> Worker
```

---

## Repository Structure

```text
Challenge/
├── android/          # Native Kotlin + Jetpack Compose app (Release R8 signed)
├── backend/          # Cloudflare Workers (Hono API, D1 migrations, Durable Object, Telegram Bot)
├── shared/i18n/      # Single source of truth for uz / en / ru translations
├── scripts/          # i18n leakage validator & Android strings.xml generator
├── web/              # Live 3-language showcase & APK download portal
└── docs/             # Architecture, DB schema, API contract, screenshots & portfolio posts
```

---

## Local Development &amp; Build

```bash
# 1. Validate & sync 3-language translations
node scripts/check_i18n.mjs
node scripts/sync_android_strings.mjs

# 2. Deploy Cloudflare Worker + D1 migrations
cd backend
npx wrangler d1 migrations apply moon-challenge-db --remote
npx wrangler deploy

# 3. Build Android APK
cd ../android
./gradlew :app:assembleRelease
```
