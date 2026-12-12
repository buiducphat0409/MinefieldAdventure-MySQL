ALTER TABLE adventure_worlds ADD COLUMN name_vi TEXT;
-- @next
ALTER TABLE adventure_worlds ADD COLUMN name_en TEXT;
-- @next
ALTER TABLE adventure_worlds ADD COLUMN description TEXT;
-- @next
ALTER TABLE adventure_worlds ADD COLUMN theme TEXT;
-- @next
ALTER TABLE adventure_levels ADD COLUMN draft INTEGER NOT NULL DEFAULT 0 CHECK(draft IN (0,1));
-- @next
ALTER TABLE adventure_levels ADD COLUMN validation_json TEXT CHECK(validation_json IS NULL OR json_valid(validation_json));
-- @next
ALTER TABLE adventure_levels ADD COLUMN no_guess INTEGER NOT NULL DEFAULT 0 CHECK(no_guess IN (0,1));
-- @next
ALTER TABLE adventure_levels ADD COLUMN publication_id INTEGER REFERENCES admin_logs(id);
-- @next
CREATE UNIQUE INDEX adventure_one_draft ON adventure_levels(level_key) WHERE draft=1;
-- @next
CREATE INDEX adventure_version_results ON game_sessions(user_id,level_id,elapsed_ms) WHERE campaign_edition=1 AND status='WON';
