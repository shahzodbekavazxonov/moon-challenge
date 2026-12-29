-- Moon Challenge — Cloud Daily Tasks & Release/Community Settings (v3)

CREATE TABLE IF NOT EXISTS daily_tasks (
  id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  title TEXT NOT NULL,
  icon_slug TEXT NOT NULL DEFAULT 'target',
  scheduled_time TEXT,
  repeat_days_json TEXT NOT NULL DEFAULT '[1,2,3,4,5,6,7]',
  completed_dates_json TEXT NOT NULL DEFAULT '[]',
  status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'archived')),
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_daily_tasks_user_status ON daily_tasks(user_id, status);

CREATE TABLE IF NOT EXISTS app_settings (
  key TEXT PRIMARY KEY,
  value TEXT NOT NULL,
  updated_at TEXT NOT NULL
);
