ALTER TABLE users ADD COLUMN verified_at INTEGER;
ALTER TABLE users ADD COLUMN must_change INTEGER NOT NULL DEFAULT 0 CHECK(must_change IN (0,1));
ALTER TABLE users ADD COLUMN generation INTEGER NOT NULL DEFAULT 0;
ALTER TABLE sessions ADD COLUMN refresh_hash TEXT;
ALTER TABLE sessions ADD COLUMN refresh_until INTEGER;
ALTER TABLE sessions ADD COLUMN generation INTEGER NOT NULL DEFAULT -1;
CREATE UNIQUE INDEX refresh_idx ON sessions(refresh_hash);
CREATE INDEX sessions_user ON sessions(user_id);
CREATE UNIQUE INDEX first_admin ON users(organization_id) WHERE role='ADMIN';
CREATE TABLE challenges(email TEXT NOT NULL, purpose TEXT NOT NULL, proof TEXT NOT NULL, expires INTEGER NOT NULL, PRIMARY KEY(email,purpose));
CREATE TABLE throttle(bucket TEXT PRIMARY KEY, until_ms INTEGER NOT NULL, hits INTEGER NOT NULL);
CREATE INDEX throttle_expiry ON throttle(until_ms);
CREATE TABLE assertions(n INTEGER NOT NULL CHECK(n=1));
CREATE TRIGGER audit_locked_update BEFORE UPDATE ON audit_logs BEGIN SELECT RAISE(ABORT,'immutable'); END;
CREATE TRIGGER audit_locked_delete BEFORE DELETE ON audit_logs BEGIN SELECT RAISE(ABORT,'immutable'); END;
CREATE INDEX invite_email ON invitations(organization_id,email,status);
CREATE TABLE cursors(org TEXT NOT NULL REFERENCES organizations(id),owner TEXT NOT NULL REFERENCES users(id),revision INTEGER NOT NULL,PRIMARY KEY(org,owner));
CREATE TABLE records(
 org TEXT NOT NULL REFERENCES organizations(id),owner TEXT NOT NULL REFERENCES users(id),
 uuid TEXT NOT NULL,local_id INTEGER NOT NULL,kind TEXT NOT NULL CHECK(kind IN ('Customer','Vendor','Stock','Sale','Expense','Payment','Receipt','Settings')),
 payload TEXT NOT NULL CHECK(json_valid(payload)),version INTEGER NOT NULL CHECK(version>=1),
 deleted INTEGER NOT NULL CHECK(deleted IN(0,1)),created_by TEXT NOT NULL REFERENCES users(id),
 updated_by TEXT NOT NULL REFERENCES users(id),created INTEGER NOT NULL,updated INTEGER NOT NULL,
 PRIMARY KEY(org,owner,uuid), UNIQUE(org,owner,local_id));
CREATE INDEX record_scope ON records(org,owner,deleted,kind);
CREATE TABLE operations(org TEXT NOT NULL,owner TEXT NOT NULL,op TEXT NOT NULL,fingerprint TEXT NOT NULL,revision INTEGER NOT NULL,PRIMARY KEY(org,owner,op));
CREATE VIEW vendors AS SELECT * FROM records WHERE kind='Vendor';
CREATE VIEW stock AS SELECT * FROM records WHERE kind='Stock';
CREATE VIEW purchases AS SELECT * FROM stock;
CREATE VIEW sales AS SELECT * FROM records WHERE kind='Sale';
CREATE VIEW expenses AS SELECT * FROM records WHERE kind='Expense';
CREATE VIEW payments AS SELECT * FROM records WHERE kind IN ('Payment','Receipt');
CREATE VIEW settings AS SELECT * FROM records WHERE kind='Settings';
