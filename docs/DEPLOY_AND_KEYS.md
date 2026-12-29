# Deploy & API Keys Guide — Moon Challenge

## 1. Do I need Telegram & AI API keys?

| Service | Required? | Cost | Where to get it |
| :--- | :--- | :--- | :--- |
| **Telegram Bot Token** | **Yes** (for bot) | Free | Message `@BotFather` → `/newbot` |
| **Telegram Webhook Secret** | **Yes** (security) | Free | Any random 32+ char string you generate |
| **JWT Secret** | **Yes** (auth) | Free | Any random 32+ char string you generate |
| **AI Image API (`GEMINI_API_KEY`)** | **Optional** | Pay-per-use / free tier | Google AI Studio (only needed to generate brand-new custom emblems outside the 9 built-in bronze-gold SVG emblems) |

> **Never commit API keys or tokens into Git or Android source code.** Always store them using `wrangler secret put`.

---

## 2. Cloudflare Setup (Free Tier)

```bash
cd backend
npm install

# 1) Create D1 database & copy returned database_id into wrangler.jsonc
npx wrangler d1 create moon-challenge-db

# 2) Create R2 bucket for emblems & share cards
npx wrangler r2 bucket create moon-challenge-assets

# 3) Apply database schema & seed 9 core bronze-gold emblems
npx wrangler d1 migrations apply moon-challenge-db --remote

# 4) Store secrets securely
npx wrangler secret put JWT_SECRET
npx wrangler secret put TELEGRAM_BOT_TOKEN
npx wrangler secret put TELEGRAM_WEBHOOK_SECRET
# Optional (only when enabling dynamic AI emblem generation):
npx wrangler secret put GEMINI_API_KEY

# 5) Deploy Worker
npm run deploy
```

---

## 3. Connect Telegram Webhook

Replace `<WORKER_URL>`, `<TELEGRAM_BOT_TOKEN>`, and `<TELEGRAM_WEBHOOK_SECRET>`:

```bash
curl "https://api.telegram.org/bot<TELEGRAM_BOT_TOKEN>/setWebhook?url=https://<WORKER_URL>/webhooks/telegram&secret_token=<TELEGRAM_WEBHOOK_SECRET>"
```

---

## 4. Android App Setup

1. Update `API_BASE_URL` in `android/app/build.gradle.kts` to your deployed Worker URL.
2. Whenever you edit `shared/i18n/{uz,en,ru}.json`, run:
   ```bash
   node scripts/check_i18n.mjs
   node scripts/sync_android_strings.mjs
   ```
3. Open `android/` in **Android Studio** and run on a device or emulator.
