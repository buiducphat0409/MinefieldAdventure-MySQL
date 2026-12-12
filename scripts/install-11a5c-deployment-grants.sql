-- Mốc B2. Chỉ chạy sau khi runner báo thiếu trigger và đã tạo bảng ở cả hai schema.
-- Chạy trên cùng kết nối quản trị Workbench đến 127.0.0.1:3306.
-- Sau các grant ở đây, chạy install-11a5c-readiness-metadata.sql trong cùng phiên.

USE minefield_adventure_restore_lp_test;
DELIMITER $$
CREATE DEFINER='minefield_dev'@'127.0.0.1' TRIGGER IF NOT EXISTS keep_disqualified BEFORE UPDATE ON game_sessions FOR EACH ROW
BEGIN
    IF OLD.rank_eligible=0 AND NEW.rank_eligible=1 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='ineligible session';
    END IF;
END$$

CREATE DEFINER='minefield_dev'@'127.0.0.1' TRIGGER IF NOT EXISTS keep_rank_exclusion BEFORE UPDATE ON game_sessions FOR EACH ROW
BEGIN
    IF OLD.rank_exclusion IS NOT NULL AND NEW.rank_exclusion IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='excluded result';
    END IF;
END$$

CREATE DEFINER='minefield_dev'@'127.0.0.1' TRIGGER IF NOT EXISTS keep_admin_log_update BEFORE UPDATE ON admin_logs FOR EACH ROW
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='immutable audit'$$

CREATE DEFINER='minefield_dev'@'127.0.0.1' TRIGGER IF NOT EXISTS keep_admin_log_delete BEFORE DELETE ON admin_logs FOR EACH ROW
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='immutable audit'$$

DELIMITER ;

USE minefield_adventure_restore_lp_candidate;
DELIMITER $$
CREATE DEFINER='minefield_dev'@'127.0.0.1' TRIGGER IF NOT EXISTS keep_disqualified BEFORE UPDATE ON game_sessions FOR EACH ROW
BEGIN
    IF OLD.rank_eligible=0 AND NEW.rank_eligible=1 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='ineligible session';
    END IF;
END$$

CREATE DEFINER='minefield_dev'@'127.0.0.1' TRIGGER IF NOT EXISTS keep_rank_exclusion BEFORE UPDATE ON game_sessions FOR EACH ROW
BEGIN
    IF OLD.rank_exclusion IS NOT NULL AND NEW.rank_exclusion IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='excluded result';
    END IF;
END$$

CREATE DEFINER='minefield_dev'@'127.0.0.1' TRIGGER IF NOT EXISTS keep_admin_log_update BEFORE UPDATE ON admin_logs FOR EACH ROW
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='immutable audit'$$

CREATE DEFINER='minefield_dev'@'127.0.0.1' TRIGGER IF NOT EXISTS keep_admin_log_delete BEFORE DELETE ON admin_logs FOR EACH ROW
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='immutable audit'$$

DELIMITER ;

-- Phạm vi chính xác: minefield_adventure_restore_lp_test. UPDATE chỉ trên bảng có DML thực tế.
GRANT LOCK TABLES ON `minefield\_adventure\_restore\_lp\_test`.* TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`users` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`users` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`user_profiles` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`user_profiles` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`user_settings` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`user_settings` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT ON `minefield_adventure_restore_lp_test`.`game_modes` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`game_modes` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT ON `minefield_adventure_restore_lp_test`.`difficulty_levels` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`difficulty_levels` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, UPDATE ON `minefield_adventure_restore_lp_test`.`adventure_worlds` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`adventure_worlds` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`admin_logs` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`admin_logs` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`adventure_levels` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`adventure_levels` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE (`day`) ON `minefield_adventure_restore_lp_test`.`daily_challenges` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`daily_challenges` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`game_sessions` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`game_sessions` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`game_moves` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`game_moves` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE, DELETE ON `minefield_adventure_restore_lp_test`.`saved_games` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`saved_games` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`user_level_progress` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`user_level_progress` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, UPDATE ON `minefield_adventure_restore_lp_test`.`items` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`items` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, UPDATE ON `minefield_adventure_restore_lp_test`.`shop_items` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`shop_items` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`user_inventory` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`user_inventory` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`transactions` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`transactions` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`item_usage_logs` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`item_usage_logs` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, UPDATE ON `minefield_adventure_restore_lp_test`.`achievements` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`achievements` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`user_achievements` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`user_achievements` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`missions` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`missions` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_test`.`user_missions` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`user_missions` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`reward_claims` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_test`.`reward_claims` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT ON `minefield_adventure_restore_lp_test`.`schema_history` TO 'minefield_app'@'127.0.0.1', 'minefield_recover'@'127.0.0.1';
GRANT SELECT, SHOW VIEW ON `minefield_adventure_restore_lp_test`.`analytics_sessions` TO 'minefield_app'@'127.0.0.1', 'minefield_recover'@'127.0.0.1';

-- Phạm vi chính xác: minefield_adventure_restore_lp_candidate. UPDATE chỉ trên bảng có DML thực tế.
GRANT LOCK TABLES ON `minefield\_adventure\_restore\_lp\_candidate`.* TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`users` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`users` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`user_profiles` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`user_profiles` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`user_settings` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`user_settings` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT ON `minefield_adventure_restore_lp_candidate`.`game_modes` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`game_modes` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT ON `minefield_adventure_restore_lp_candidate`.`difficulty_levels` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`difficulty_levels` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`adventure_worlds` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`adventure_worlds` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`admin_logs` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`admin_logs` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`adventure_levels` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`adventure_levels` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE (`day`) ON `minefield_adventure_restore_lp_candidate`.`daily_challenges` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`daily_challenges` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`game_sessions` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`game_sessions` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`game_moves` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`game_moves` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE, DELETE ON `minefield_adventure_restore_lp_candidate`.`saved_games` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`saved_games` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`user_level_progress` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`user_level_progress` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`items` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`items` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`shop_items` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`shop_items` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`user_inventory` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`user_inventory` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`transactions` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`transactions` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`item_usage_logs` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`item_usage_logs` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`achievements` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`achievements` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`user_achievements` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`user_achievements` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`missions` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`missions` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_lp_candidate`.`user_missions` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`user_missions` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`reward_claims` TO 'minefield_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_lp_candidate`.`reward_claims` TO 'minefield_recover'@'127.0.0.1';
GRANT SELECT ON `minefield_adventure_restore_lp_candidate`.`schema_history` TO 'minefield_app'@'127.0.0.1', 'minefield_recover'@'127.0.0.1';
GRANT SELECT, SHOW VIEW ON `minefield_adventure_restore_lp_candidate`.`analytics_sessions` TO 'minefield_app'@'127.0.0.1', 'minefield_recover'@'127.0.0.1';

SELECT TABLE_SCHEMA, TABLE_NAME, DEFINER, SECURITY_TYPE FROM information_schema.VIEWS
WHERE TABLE_SCHEMA IN ('minefield_adventure_restore_lp_test', 'minefield_adventure_restore_lp_candidate')
    AND TABLE_NAME='analytics_sessions';
