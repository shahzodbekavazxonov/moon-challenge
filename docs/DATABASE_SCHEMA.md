# Moon Challenge — Database Schema (Cloudflare D1 / SQLite)

All timestamps use **ISO-8601 UTC strings** (`YYYY-MM-DDTHH:mm:ss.sssZ`).  
All local calendar tracking dates use **`YYYY-MM-DD`** in the user's configured `timezone`.  
Primary keys use UUIDv7/UUIDv4 text strings so Android offline creation can safely generate IDs.

---

## 1. Tables

### `users`
| Column | Type | Notes |
| :--- | :--- | :--- |
| `id` | `TEXT PRIMARY KEY` | UUID |
| `display_name` | `TEXT NOT NULL` | User profile name |
| `locale` | `TEXT NOT NULL DEFAULT 'uz'` | `'uz' \| 'en' \| 'ru'` |
| `timezone` | `TEXT NOT NULL DEFAULT 'Asia/Tashkent'` | IANA timezone |
| `reminder_time` | `TEXT` | Local `'HH:mm'` (e.g., `'20:00'`) |
| `telegram_id` | `INTEGER UNIQUE` | Nullable until Telegram linked |
| `telegram_username` | `TEXT` | Optional cached handle |
| `google_sub` | `TEXT UNIQUE` | Optional Google Sign-In ID |
| `created_at` | `TEXT NOT NULL` | UTC |
| `updated_at` | `TEXT NOT NULL` | UTC |

### `emblems` (Unified AI Emblem Cache)
| Column | Type | Notes |
| :--- | :--- | :--- |
| `id` | `TEXT PRIMARY KEY` | UUID |
| `slug` | `TEXT NOT NULL UNIQUE` | Normalized key (e.g., `reading`, `running`, `water`) |
| `keywords_json` | `TEXT NOT NULL` | Multi-language match keywords JSON array |
| `style_version` | `TEXT NOT NULL DEFAULT 'bronze_v1'` | Locks visual consistency |
| `r2_key` | `TEXT NOT NULL` | R2 object key (`emblems/bronze_v1/reading.png`) |
| `source` | `TEXT NOT NULL` | `'library' \| 'ai_generated'` |
| `created_at` | `TEXT NOT NULL` | UTC |

### `challenges`
| Column | Type | Notes |
| :--- | :--- | :--- |
| `id` | `TEXT PRIMARY KEY` | UUID |
| `owner_id` | `TEXT NOT NULL REFERENCES users(id)` | Creator |
| `emblem_id` | `TEXT REFERENCES emblems(id)` | Auto-assigned emblem |
| `title` | `TEXT NOT NULL` | User's habit/challenge title |
| `description` | `TEXT` | Optional short description |
| `duration_days` | `INTEGER NOT NULL` | `7, 14, 21, 30, 60, 90, 365` |
| `start_date` | `TEXT NOT NULL` | `YYYY-MM-DD` |
| `scheduled_time` | `TEXT` | Optional `'HH:mm'` |
| `shields_total` | `INTEGER NOT NULL DEFAULT 2` | Streak Shields granted |
| `shields_used` | `INTEGER NOT NULL DEFAULT 0` | Streak Shields consumed |
| `invite_code` | `TEXT UNIQUE` | For group challenges |
| `is_group` | `INTEGER NOT NULL DEFAULT 0` | `0` solo, `1` group |
| `status` | `TEXT NOT NULL DEFAULT 'active'` | `'active' \| 'completed' \| 'archived'` |
| `created_at` | `TEXT NOT NULL` | UTC |
| `updated_at` | `TEXT NOT NULL` | UTC |

### `challenge_members`
| Column | Type | Notes |
| :--- | :--- | :--- |
| `challenge_id` | `TEXT NOT NULL REFERENCES challenges(id)` | |
| `user_id` | `TEXT NOT NULL REFERENCES users(id)` | |
| `role` | `TEXT NOT NULL DEFAULT 'member'` | `'owner' \| 'member'` |
| `joined_at` | `TEXT NOT NULL` | UTC |
| `PRIMARY KEY` | `(challenge_id, user_id)` | |

### `challenge_logs`
| Column | Type | Notes |
| :--- | :--- | :--- |
| `id` | `TEXT PRIMARY KEY` | UUID |
| `challenge_id` | `TEXT NOT NULL REFERENCES challenges(id)` | |
| `user_id` | `TEXT NOT NULL REFERENCES users(id)` | |
| `log_date` | `TEXT NOT NULL` | Local `YYYY-MM-DD` |
| `day_number` | `INTEGER NOT NULL` | `1..duration_days` |
| `status` | `TEXT NOT NULL` | `'done' \| 'shielded'` |
| `source` | `TEXT NOT NULL` | `'android' \| 'telegram'` |
| `created_at` | `TEXT NOT NULL` | UTC |
| `UNIQUE` | `(challenge_id, user_id, log_date)` | Idempotent daily check-in |

### `goals`
| Column | Type | Notes |
| :--- | :--- | :--- |
| `id` | `TEXT PRIMARY KEY` | UUID |
| `user_id` | `TEXT NOT NULL REFERENCES users(id)` | |
| `emblem_id` | `TEXT REFERENCES emblems(id)` | Unified emblem |
| `title` | `TEXT NOT NULL` | e.g., `1000 pages` |
| `target_value` | `REAL NOT NULL` | Numeric goal |
| `current_value` | `REAL NOT NULL DEFAULT 0` | Progress |
| `unit` | `TEXT NOT NULL` | e.g., `pages`, `km`, `uzs`, `lessons` |
| `target_date` | `TEXT` | Optional deadline `YYYY-MM-DD` |
| `status` | `TEXT NOT NULL DEFAULT 'active'` | `'active' \| 'completed' \| 'archived'` |
| `created_at` | `TEXT NOT NULL` | UTC |
| `updated_at` | `TEXT NOT NULL` | UTC |

### `focus_sessions`
| Column | Type | Notes |
| :--- | :--- | :--- |
| `id` | `TEXT PRIMARY KEY` | UUID |
| `user_id` | `TEXT NOT NULL REFERENCES users(id)` | |
| `challenge_id` | `TEXT REFERENCES challenges(id)` | Optional linked habit |
| `duration_seconds` | `INTEGER NOT NULL` | Completed focus duration |
| `completed_at` | `TEXT NOT NULL` | UTC |

### `share_cards`
| Column | Type | Notes |
| :--- | :--- | :--- |
| `id` | `TEXT PRIMARY KEY` | UUID |
| `challenge_id` | `TEXT NOT NULL REFERENCES challenges(id)` | |
| `user_id` | `TEXT NOT NULL REFERENCES users(id)` | |
| `locale` | `TEXT NOT NULL` | Language rendered into card |
| `r2_key` | `TEXT NOT NULL` | Stored share card asset |
| `created_at` | `TEXT NOT NULL` | UTC |

---

## 2. Key Indexes

```sql
CREATE INDEX idx_challenges_owner_status ON challenges(owner_id, status);
CREATE INDEX idx_logs_challenge_user ON challenge_logs(challenge_id, user_id, log_date);
CREATE INDEX idx_goals_user_status ON goals(user_id, status);
CREATE INDEX idx_members_user ON challenge_members(user_id);
CREATE INDEX idx_focus_user_date ON focus_sessions(user_id, completed_at);
```
