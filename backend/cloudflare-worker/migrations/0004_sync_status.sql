-- Per-device sync health. Contains counts/revisions only; no customer or business payloads.
CREATE TABLE IF NOT EXISTS sync_status (
 org TEXT NOT NULL REFERENCES organizations(id),
 owner TEXT NOT NULL REFERENCES users(id),
 device TEXT NOT NULL,
 pending_count INTEGER NOT NULL CHECK(pending_count>=0),
 local_revision INTEGER NOT NULL CHECK(local_revision>=0),
 state TEXT NOT NULL CHECK(state IN ('PENDING','SYNCED')),
 updated_at INTEGER NOT NULL,
 PRIMARY KEY(org,owner,device)
);
CREATE INDEX IF NOT EXISTS idx_sync_status_owner ON sync_status(org,owner,state);
