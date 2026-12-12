-- TASK-011 additive identity upgrade. Existing UUIDs, hashes and relationships remain intact.
ALTER TABLE users ADD COLUMN username_normalized text;
ALTER TABLE users ADD COLUMN phone_normalized text;
ALTER TABLE users ADD COLUMN updated_at timestamptz;
UPDATE users SET updated_at = created_at;
ALTER TABLE users ALTER COLUMN updated_at SET DEFAULT clock_timestamp();
ALTER TABLE users ALTER COLUMN updated_at SET NOT NULL;
ALTER TABLE users ADD CONSTRAINT users_username_normalized_ck CHECK (username_normalized IS NULL OR username_normalized ~ '^[a-z][a-z0-9_.]{2,31}$');
ALTER TABLE users ADD CONSTRAINT users_phone_normalized_ck CHECK (phone_normalized IS NULL OR phone_normalized ~ '^\+84[35789][0-9]{8}$');
CREATE UNIQUE INDEX users_username_uq ON users(username_normalized) WHERE username_normalized IS NOT NULL;
CREATE UNIQUE INDEX users_phone_uq ON users(phone_normalized) WHERE phone_normalized IS NOT NULL;
