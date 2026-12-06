-- EventSphere extra features (additive migration; no existing tables altered).
-- Apply to local database:
--   psql -d eventsphere -f sql/migrations/V2__extra_features.sql
-- Rollback:
--   psql -d eventsphere -f sql/migrations/V2__extra_features_down.sql

CREATE TABLE IF NOT EXISTS favorites (
    id SERIAL PRIMARY KEY,
    customer_id INTEGER NOT NULL,
    venue_id INTEGER NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (customer_id, venue_id),
    FOREIGN KEY (customer_id) REFERENCES customer_users(id) ON DELETE CASCADE,
    FOREIGN KEY (venue_id) REFERENCES venues(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS venue_blackouts (
    id SERIAL PRIMARY KEY,
    venue_id INTEGER NOT NULL,
    blackout_date DATE NOT NULL,
    reason VARCHAR(255),
    created_by_role VARCHAR(20) NOT NULL CHECK (created_by_role IN ('ADMIN', 'HOST')),
    created_by_id INTEGER NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (venue_id, blackout_date),
    FOREIGN KEY (venue_id) REFERENCES venues(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS waitlist (
    id SERIAL PRIMARY KEY,
    venue_id INTEGER NOT NULL,
    customer_id INTEGER NOT NULL,
    desired_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'WAITING' CHECK (status IN ('WAITING', 'NOTIFIED', 'CANCELLED')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (venue_id, customer_id, desired_date),
    FOREIGN KEY (venue_id) REFERENCES venues(id) ON DELETE CASCADE,
    FOREIGN KEY (customer_id) REFERENCES customer_users(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_favorites_customer ON favorites(customer_id);
CREATE INDEX IF NOT EXISTS idx_venue_blackouts_venue_date ON venue_blackouts(venue_id, blackout_date);
CREATE INDEX IF NOT EXISTS idx_waitlist_venue_date ON waitlist(venue_id, desired_date, status);
