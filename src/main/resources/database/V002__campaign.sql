ALTER TABLE user_level_progress ADD COLUMN wins INTEGER NOT NULL DEFAULT 0 CHECK(wins>=0);
-- @next
ALTER TABLE user_level_progress ADD COLUMN best_moves INTEGER CHECK(best_moves>=0);
-- @next
ALTER TABLE user_level_progress ADD COLUMN first_win_at TEXT;
-- @next
ALTER TABLE game_sessions ADD COLUMN campaign_stars INTEGER CHECK(campaign_stars BETWEEN 1 AND 3);
