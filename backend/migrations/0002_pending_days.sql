-- Store pending duration when creating a challenge via Telegram bot guided flow
ALTER TABLE users ADD COLUMN pending_duration_days INTEGER;
