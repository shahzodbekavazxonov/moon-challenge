-- Moon Challenge — Initial D1 Schema (v1)

CREATE TABLE IF NOT EXISTS users (
  id TEXT PRIMARY KEY,
  display_name TEXT NOT NULL,
  locale TEXT NOT NULL DEFAULT 'uz' CHECK (locale IN ('uz', 'en', 'ru')),
  timezone TEXT NOT NULL DEFAULT 'Asia/Tashkent',
  reminder_time TEXT,
  telegram_id INTEGER UNIQUE,
  telegram_username TEXT,
  google_sub TEXT UNIQUE,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS telegram_link_codes (
  code TEXT PRIMARY KEY,
  user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  expires_at TEXT NOT NULL,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS emblems (
  id TEXT PRIMARY KEY,
  slug TEXT NOT NULL UNIQUE,
  keywords_json TEXT NOT NULL,
  style_version TEXT NOT NULL DEFAULT 'bronze_v1',
  r2_key TEXT NOT NULL,
  source TEXT NOT NULL CHECK (source IN ('library', 'ai_generated')),
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS challenges (
  id TEXT PRIMARY KEY,
  owner_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  emblem_id TEXT REFERENCES emblems(id),
  title TEXT NOT NULL,
  description TEXT,
  duration_days INTEGER NOT NULL CHECK (duration_days IN (7, 14, 21, 30, 60, 90, 365)),
  start_date TEXT NOT NULL,
  scheduled_time TEXT,
  shields_total INTEGER NOT NULL DEFAULT 2,
  shields_used INTEGER NOT NULL DEFAULT 0,
  invite_code TEXT UNIQUE,
  is_group INTEGER NOT NULL DEFAULT 0,
  status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'completed', 'archived')),
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS challenge_members (
  challenge_id TEXT NOT NULL REFERENCES challenges(id) ON DELETE CASCADE,
  user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  role TEXT NOT NULL DEFAULT 'member' CHECK (role IN ('owner', 'member')),
  joined_at TEXT NOT NULL,
  PRIMARY KEY (challenge_id, user_id)
);

CREATE TABLE IF NOT EXISTS challenge_logs (
  id TEXT PRIMARY KEY,
  challenge_id TEXT NOT NULL REFERENCES challenges(id) ON DELETE CASCADE,
  user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  log_date TEXT NOT NULL,
  day_number INTEGER NOT NULL,
  status TEXT NOT NULL CHECK (status IN ('done', 'shielded')),
  source TEXT NOT NULL CHECK (source IN ('android', 'telegram')),
  created_at TEXT NOT NULL,
  UNIQUE (challenge_id, user_id, log_date)
);

CREATE TABLE IF NOT EXISTS goals (
  id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  emblem_id TEXT REFERENCES emblems(id),
  title TEXT NOT NULL,
  target_value REAL NOT NULL,
  current_value REAL NOT NULL DEFAULT 0,
  unit TEXT NOT NULL,
  target_date TEXT,
  status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'completed', 'archived')),
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS focus_sessions (
  id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  challenge_id TEXT REFERENCES challenges(id) ON DELETE SET NULL,
  duration_seconds INTEGER NOT NULL,
  completed_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS share_cards (
  id TEXT PRIMARY KEY,
  challenge_id TEXT NOT NULL REFERENCES challenges(id) ON DELETE CASCADE,
  user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  locale TEXT NOT NULL CHECK (locale IN ('uz', 'en', 'ru')),
  r2_key TEXT NOT NULL,
  created_at TEXT NOT NULL
);

-- Indexes
CREATE INDEX IF NOT EXISTS idx_challenges_owner_status ON challenges(owner_id, status);
CREATE INDEX IF NOT EXISTS idx_logs_challenge_user ON challenge_logs(challenge_id, user_id, log_date);
CREATE INDEX IF NOT EXISTS idx_goals_user_status ON goals(user_id, status);
CREATE INDEX IF NOT EXISTS idx_members_user ON challenge_members(user_id);
CREATE INDEX IF NOT EXISTS idx_focus_user_date ON focus_sessions(user_id, completed_at);

-- Seed unified bronze-gold emblem catalog (9 core habits)
INSERT OR IGNORE INTO emblems (id, slug, keywords_json, style_version, r2_key, source, created_at) VALUES
  ('emb_reading',    'reading',    '["kitob","o''qish","read","book","книга","читать","чтение"]', 'bronze_v1', 'emblems/bronze_v1/reading.png', 'library', '2026-12-28T00:00:00.000Z'),
  ('emb_sport',      'sport',      '["sport","gym","zal","workout","fitness","спорт","тренировка","зал"]', 'bronze_v1', 'emblems/bronze_v1/sport.png', 'library', '2026-12-28T00:00:00.000Z'),
  ('emb_water',      'water',      '["suv","water","drink","ichish","вода","гидратация"]', 'bronze_v1', 'emblems/bronze_v1/water.png', 'library', '2026-12-28T00:00:00.000Z'),
  ('emb_wake_early', 'wake_early', '["erta","turish","wake","morning","tong","ранний","подъем","утро"]', 'bronze_v1', 'emblems/bronze_v1/wake_early.png', 'library', '2026-12-28T00:00:00.000Z'),
  ('emb_english',    'english',    '["ingliz","english","til","language","ielts","английский","язык"]', 'bronze_v1', 'emblems/bronze_v1/english.png', 'library', '2026-12-28T00:00:00.000Z'),
  ('emb_running',    'running',    '["yugur","run","jog","km","cardio","бег","пробежка"]', 'bronze_v1', 'emblems/bronze_v1/running.png', 'library', '2026-12-28T00:00:00.000Z'),
  ('emb_finance',    'finance',    '["moliya","pul","save","money","budget","финансы","деньги","копить"]', 'bronze_v1', 'emblems/bronze_v1/finance.png', 'library', '2026-12-28T00:00:00.000Z'),
  ('emb_coding',     'coding',     '["dastur","kod","code","coding","program","программирование","код"]', 'bronze_v1', 'emblems/bronze_v1/coding.png', 'library', '2026-12-28T00:00:00.000Z'),
  ('emb_discipline', 'discipline', '["intizom","odat","focus","discipline","moon","дисциплина","привычка","фокус"]', 'bronze_v1', 'emblems/bronze_v1/discipline.png', 'library', '2026-12-28T00:00:00.000Z');
