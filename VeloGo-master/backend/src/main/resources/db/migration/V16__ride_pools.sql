CREATE TABLE IF NOT EXISTS ride_pools (
    id VARCHAR(36) PRIMARY KEY,
    origin_area VARCHAR(200) NOT NULL,
    destination_area VARCHAR(200) NOT NULL,
    departure_time TIMESTAMP NOT NULL,
    max_seats INT NOT NULL,
    available_seats INT NOT NULL,
    status VARCHAR(20) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_ride_pools_status_dep
    ON ride_pools(status, departure_time);
