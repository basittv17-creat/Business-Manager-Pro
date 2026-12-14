ALTER TABLE users ADD COLUMN google_subject TEXT;
CREATE UNIQUE INDEX IF NOT EXISTS users_google_subject ON users(organization_id,google_subject) WHERE google_subject IS NOT NULL;
CREATE TABLE IF NOT EXISTS google_verifications (
  token_hash TEXT PRIMARY KEY,
  expires INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS google_verifications_expiry ON google_verifications(expires);
