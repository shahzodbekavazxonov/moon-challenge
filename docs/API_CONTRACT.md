# Moon Challenge — API & Real-Time Contract

Base URL: `/v1`  
Auth: `Authorization: Bearer <jwt>` (short-lived access token + refresh flow)  
Content-Type: `application/json`

---

## 1. Auth & Profile

| Method | Endpoint | Purpose |
| :--- | :--- | :--- |
| `POST` | `/v1/auth/telegram` | Verify Telegram `initData` or bot link code and issue JWT |
| `POST` | `/v1/auth/google` | Verify Google Sign-In ID token (Android) and issue JWT |
| `POST` | `/v1/auth/link-telegram` | Generate one-time 6-digit code to connect Android ↔ Telegram |
| `GET` | `/v1/me` | Fetch current user profile & preferences |
| `PATCH` | `/v1/me` | Update `display_name`, `locale`, `timezone`, `reminder_time` |
| `DELETE` | `/v1/me` | Delete user account & all personal data (Google Play requirement) |

---

## 2. Challenges & Logs

| Method | Endpoint | Purpose |
| :--- | :--- | :--- |
| `GET` | `/v1/challenges` | List active/completed challenges with progress & emblem URL |
| `POST` | `/v1/challenges` | Create challenge (auto-assigns unified emblem) |
| `GET` | `/v1/challenges/:id` | Details + 30/N-day log matrix + members |
| `PATCH` | `/v1/challenges/:id` | Edit title, scheduled time, or archive |
| `POST` | `/v1/challenges/:id/check-in` | Mark today (or specified date) as `'done'` (idempotent) |
| `POST` | `/v1/challenges/:id/shield` | Apply Streak Shield for a missed date |
| `POST` | `/v1/challenges/join` | Join a group challenge by `invite_code` |
| `GET` | `/v1/challenges/:id/leaderboard` | Group challenge ranking & streak stats |
| `POST` | `/v1/challenges/:id/nudge` | Send reminder notification to a group member via Bot |

---

## 3. Goals & Focus

| Method | Endpoint | Purpose |
| :--- | :--- | :--- |
| `GET` | `/v1/goals` | List active goals |
| `POST` | `/v1/goals` | Create goal with auto-assigned emblem |
| `PATCH` | `/v1/goals/:id` | Update progress (`current_value`) or title |
| `DELETE` | `/v1/goals/:id` | Archive/delete goal |
| `POST` | `/v1/focus/sessions` | Save completed focus timer session |

---

## 4. AI Emblems & Share Cards

| Method | Endpoint | Purpose |
| :--- | :--- | :--- |
| `POST` | `/v1/emblems/resolve` | Match habit title to cached bronze-gold emblem or generate a new one |
| `GET` | `/v1/emblems/:slug` | Redirect/serve cached emblem asset from R2 |
| `POST` | `/v1/challenges/:id/share-card` | Generate/retrieve completed cycle share card in user's locale |

---

## 5. Real-Time WebSocket Protocol

Endpoint: `GET /v1/ws` (upgraded to WebSocket inside user's Durable Object `UserSyncRoom`).

### Event Envelope
```json
{
  "type": "challenge.logged",
  "eventId": "uuid",
  "timestamp": "2026-12-28T15:50:00.000Z",
  "payload": {
    "challengeId": "uuid",
    "logDate": "2026-12-28",
    "dayNumber": 17,
    "status": "done",
    "source": "telegram"
  }
}
```

### Supported Events
- `challenge.created`
- `challenge.updated`
- `challenge.logged`
- `challenge.shield_used`
- `challenge.completed`
- `goal.updated`
- `member.joined`
- `member.nudged`
- `ping` / `pong`

---

## 6. Telegram Bot Webhook

Endpoint: `POST /webhooks/telegram` (verified via `X-Telegram-Bot-Api-Secret-Token` header).

### Core Commands
- `/start` — Welcome + language picker (`O‘zbekcha` / `English` / `Русский`)
- `/today` — Inline keyboard list of today's challenges (1-tap check-in)
- `/new` — Quick challenge creation wizard
- `/link <code>` — Link Telegram account to Android app
- `/lang` — Switch language anytime
- `/groups` — Create or view group challenge invite link
