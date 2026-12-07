ALTER TABLE user_subscriptions ADD COLUMN IF NOT EXISTS paused_at TIMESTAMP;
ALTER TABLE user_subscriptions ADD COLUMN IF NOT EXISTS next_renewal_date TIMESTAMP;

