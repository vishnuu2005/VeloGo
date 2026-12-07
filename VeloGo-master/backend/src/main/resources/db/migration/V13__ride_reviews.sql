CREATE TABLE IF NOT EXISTS ride_reviews (
    id VARCHAR(36) PRIMARY KEY,
    ride_id VARCHAR(36) NOT NULL UNIQUE,
    driver_id VARCHAR(36) NOT NULL,
    rider_id VARCHAR(36) NOT NULL,
    rating INT NOT NULL,
    tags VARCHAR(300),
    comment VARCHAR(1000),
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_ride_reviews_driver
    ON ride_reviews(driver_id);

