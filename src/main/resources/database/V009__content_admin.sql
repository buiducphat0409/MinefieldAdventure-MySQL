ALTER TABLE items ADD COLUMN name_vi TEXT;
-- @next
ALTER TABLE items ADD COLUMN name_en TEXT;
-- @next
ALTER TABLE items ADD COLUMN description_vi TEXT;
-- @next
ALTER TABLE items ADD COLUMN description_en TEXT;
-- @next
ALTER TABLE user_achievements ADD COLUMN earned_rule_json TEXT CHECK(earned_rule_json IS NULL OR json_valid(earned_rule_json));
-- @next
UPDATE user_achievements SET earned_rule_json=(SELECT rule_json FROM achievements WHERE code=achievement)
WHERE unlocked_at IS NOT NULL;
-- @next
ALTER TABLE user_missions ADD COLUMN assigned_rule_json TEXT CHECK(assigned_rule_json IS NULL OR json_valid(assigned_rule_json));
-- @next
ALTER TABLE user_missions ADD COLUMN assigned_name TEXT;
-- @next
UPDATE user_missions SET assigned_rule_json=(SELECT rule_json FROM missions WHERE code=mission),
    assigned_name=(SELECT name FROM missions WHERE code=mission);
-- @next
CREATE INDEX achievement_admin_counts ON user_achievements(achievement,unlocked_at);
-- @next
CREATE INDEX mission_admin_counts ON user_missions(mission,state,period_start);
-- @next
CREATE INDEX purchase_admin_item ON transactions(item_code,created_at);
-- @next
CREATE INDEX usage_admin_item ON item_usage_logs(item_code,created_at);
