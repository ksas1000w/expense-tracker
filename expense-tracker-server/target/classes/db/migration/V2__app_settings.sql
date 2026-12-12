-- Fix: monthly budget had no storage; a single-row settings table keyed by name.
CREATE TABLE app_settings (
    id BIGSERIAL PRIMARY KEY,
    setting_key VARCHAR(50) NOT NULL UNIQUE,
    setting_value NUMERIC(12,2) NOT NULL CHECK (setting_value >= 0),
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO app_settings (setting_key, setting_value)
VALUES ('monthly_budget', 0)
ON CONFLICT (setting_key) DO NOTHING;
