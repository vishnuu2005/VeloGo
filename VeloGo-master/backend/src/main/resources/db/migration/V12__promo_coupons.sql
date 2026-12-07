CREATE TABLE IF NOT EXISTS promo_coupons (
    id VARCHAR(36) PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    discount_percent DECIMAL(5, 2) NOT NULL,
    max_discount DECIMAL(10, 2) NOT NULL,
    min_fare DECIMAL(10, 2) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    usage_limit INT NOT NULL,
    used_count INT NOT NULL DEFAULT 0
);

