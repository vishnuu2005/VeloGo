CREATE TABLE IF NOT EXISTS ride_waypoints (
    id VARCHAR(36) PRIMARY KEY,
    booking_id VARCHAR(36) NOT NULL,
    stop_order INT NOT NULL,
    address VARCHAR(500) NOT NULL,
    leg_distance_km DECIMAL(8, 2)
);

CREATE INDEX IF NOT EXISTS idx_ride_waypoints_booking_order
    ON ride_waypoints(booking_id, stop_order);

