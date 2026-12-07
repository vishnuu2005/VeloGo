-- Scheduled rides table for future ride bookings
CREATE TABLE IF NOT EXISTS scheduled_rides (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    pickup_location VARCHAR(500) NOT NULL,
    drop_location VARCHAR(500) NOT NULL,
    scheduled_time TIMESTAMP NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_scheduled_rides_user_time
    ON scheduled_rides(user_id, scheduled_time);

CREATE INDEX IF NOT EXISTS idx_scheduled_rides_status
    ON scheduled_rides(status);

