-- Bảo toàn toàn bộ dòng thử nghiệm theo namespace riêng, kể cả best/attempts và FK cũ.
UPDATE user_level_progress SET level_key='trial:' || level_key;
-- @next
ALTER TABLE game_sessions ADD COLUMN campaign_edition INTEGER NOT NULL DEFAULT 0 CHECK(campaign_edition IN (0,1));
-- @next
ALTER TABLE game_sessions ADD COLUMN campaign_result TEXT CHECK(campaign_result IS NULL OR json_valid(campaign_result));
