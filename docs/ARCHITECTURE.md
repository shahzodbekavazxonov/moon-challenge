# Moon Challenge — System Architecture

> **Brand:** Moon Challenge  
> **Platforms:** Android (Kotlin + Jetpack Compose) & Telegram Bot (Webhook)  
> **Core Principles:** Fast (Edge-first), Free-tier friendly (Zero idle server cost), Real-time sync, Strict multi-language isolation (`uz` / `en` / `ru`), Google Play compliant.

---

## 1. High-Level Architecture

```mermaid
flowchart LR
    Android["Android App\n(Kotlin + Jetpack Compose + Room)"]
    Telegram["Telegram Bot API\n(Webhook)"]
    Worker["Cloudflare Worker\n(Hono + TypeScript)"]
    DO["Durable Object\n(UserSyncRoom WebSocket)"]
    D1["Cloudflare D1\n(SQLite Database)"]
    R2["Cloudflare R2\n(AI Emblems & Share Cards)"]
    Cron["Cloudflare Cron Trigger\n(Daily Reminders)"]
    AI["Image Generation API\n(Locked Bronze-Gold Style)"]

    Android <-->|HTTPS REST + WSS| Worker
    Telegram <-->|Webhook POST| Worker
    Worker <-->|Hibernated WebSocket| DO
    Worker <-->|SQL Queries| D1
    Worker <-->|Read/Write PNG/SVG| R2
    Worker -->|On Cache Miss Only| AI
    Cron --> Worker
```

### Why this stack?
| Requirement | Solution | Benefit |
| :--- | :--- | :--- |
| **Fast** | Cloudflare Workers (Edge) | Global low latency, zero cold-start sleep |
| **Free** | Workers + D1 + R2 + DO free tiers | No monthly VPS bill for MVP & early growth |
| **Real-time** | Durable Objects WebSocket Hibernation | Instant Telegram Bot ↔ Android sync |
| **Offline-safe** | Room DB + Sync Queue on Android | Works without internet, reconciles on reconnect |
| **Unified Codebase** | Single TS Worker for API + Bot + Cron | Lower maintenance, shared validation & types |

---

## 2. Monorepo Structure

```text
Challenge/
├── docs/
│   ├── ARCHITECTURE.md      # System overview & design rules
│   ├── DATABASE_SCHEMA.md   # D1 SQL schema & invariants
│   └── API_CONTRACT.md      # REST, WebSocket, and Bot contracts
├── shared/
│   └── i18n/
│       ├── uz.json          # Pure Uzbek (Latin) dictionary
│       ├── en.json          # Pure English dictionary
│       └── ru.json          # Pure Russian dictionary
├── scripts/
│   └── check_i18n.mjs       # Strict multi-language validator
├── backend/                 # Phase 2–4: Cloudflare Worker (API, Bot, AI Emblems)
└── android/                 # Phase 5–7: Kotlin + Jetpack Compose app
```

---

## 3. Core Product Features (Moon Challenge vs Clones)

1. **Flexible Moon Cycles:** `7`, `14`, `21`, `30`, `60`, `90`, `365` days (not limited to 30).
2. **Real NASA Public-Domain Moon Assets:** Uses NASA Scientific Visualization Studio (SVS) public-domain lunar maps/imagery — 100% copyright-safe for Google Play commercial release.
3. **Unified AI Emblem Pipeline:**
   - Locked master style prompt: *sculpted matte brushed champagne bronze-gold 3D emblem on dark obsidian glass background, consistent lighting and camera angle*.
   - Cached library first (`emblems` table + R2); AI generation runs only when a genuinely new habit keyword appears.
4. **Completion Share Card:** Server-rendered SVG/PNG card when a cycle completes (`30 / 30` etc.), optimized for Telegram & Instagram Stories.
5. **Streak Shield:** Configurable grace days (default 2 per 30-day cycle) so a single missed day does not reset progress.
6. **Group Challenges:** Invite link (`t.me/<bot>?start=join_<code>`) for friends or Telegram groups with live leaderboard and nudge action.
7. **Telegram ↔ Android Real-Time Sync:** Checking a habit in Telegram broadcasts a `challenge.logged` event to the user's Durable Object room, updating Android immediately over WebSocket.

---

## 4. Strict Multi-Language (i18n) Rules

- Single source of truth: `shared/i18n/{uz,en,ru}.json`.
- Zero hardcoded user-facing strings in backend bot replies or Android Compose UI.
- Every locale must have the exact same key set and `{placeholder}` variables.
- Automated script `scripts/check_i18n.mjs` verifies:
  - No missing or extra keys
  - No empty values
  - No Cyrillic characters inside `uz.json` or `en.json`
  - No Uzbek-specific apostrophe letters (`o‘`, `g‘`) inside `en.json` or `ru.json`
  - No accidentally copied strings across languages (except explicit allowlist such as `"Moon Challenge"`)

---

## 5. Google Play & Legal Compliance Checklist

- Original brand name: **Moon Challenge** (no reference to third-party app names).
- Original visual layout, iconography, and typography.
- **Public-domain Moon texture** sourced from NASA SVS (credited in app About screen).
- User data deletion endpoint (`DELETE /v1/me`) required by Google Play policy.
- Privacy Policy & Terms URL placeholders prepared before Phase 7 release.
