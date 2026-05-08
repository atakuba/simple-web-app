CREATE TABLE IF NOT EXISTS building_violations (
                                                   id BIGSERIAL PRIMARY KEY,
                                                   source_violation_id TEXT UNIQUE,
                                                   address TEXT NOT NULL,
                                                   address_key TEXT NOT NULL,
                                                   violation_date DATE NOT NULL,
                                                   violation_code TEXT,
                                                   violation_status TEXT,
                                                   violation_description TEXT,
                                                   violation_inspector_comments TEXT,
                                                   created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
    );

CREATE TABLE IF NOT EXISTS scofflaw_properties (
                                                   id BIGSERIAL PRIMARY KEY,
                                                   source_record_id TEXT,
                                                   address TEXT NOT NULL,
                                                   address_key TEXT NOT NULL UNIQUE,
                                                   created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
    );

CREATE TABLE IF NOT EXISTS property_comments (
                                                 id BIGSERIAL PRIMARY KEY,
                                                 address TEXT NOT NULL,
                                                 address_key TEXT NOT NULL,
                                                 author TEXT NOT NULL,
                                                 comment_text TEXT NOT NULL,
                                                 created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
    );

CREATE INDEX IF NOT EXISTS idx_building_violations_address_key
    ON building_violations(address_key);

CREATE INDEX IF NOT EXISTS idx_building_violations_address_key_date
    ON building_violations(address_key, violation_date DESC);

CREATE INDEX IF NOT EXISTS idx_building_violations_date
    ON building_violations(violation_date);

CREATE INDEX IF NOT EXISTS idx_scofflaw_properties_address_key
    ON scofflaw_properties(address_key);

CREATE INDEX IF NOT EXISTS idx_property_comments_address_key
    ON property_comments(address_key);