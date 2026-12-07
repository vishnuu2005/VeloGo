CREATE TABLE IF NOT EXISTS lost_item_reports (
    id VARCHAR(36) PRIMARY KEY,
    ride_id VARCHAR(36),
    user_id VARCHAR(36) NOT NULL,
    item_description VARCHAR(1000) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_lost_item_reports_user
    ON lost_item_reports(user_id, created_at);

CREATE INDEX IF NOT EXISTS idx_lost_item_reports_ride
    ON lost_item_reports(ride_id);

