-- Chỉ chạy sau khi runner tạo đủ bảng ở candidate và báo bước trigger STARTED.
-- Ma trận DML dùng các quyền đã kiểm ở 11A.5c. Recovery chỉ có quyền trên candidate.

USE minefield_adventure_restore_release_candidate;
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

GRANT SELECT, UPDATE (locked, password_hash) ON `minefield_adventure`.`users` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure`.`user_profiles` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure`.`user_settings` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT ON `minefield_adventure`.`game_modes` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT ON `minefield_adventure`.`difficulty_levels` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, UPDATE ON `minefield_adventure`.`adventure_worlds` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure`.`admin_logs` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure`.`adventure_levels` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE (`day`) ON `minefield_adventure`.`daily_challenges` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure`.`game_sessions` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure`.`game_moves` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE, DELETE ON `minefield_adventure`.`saved_games` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure`.`user_level_progress` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, UPDATE ON `minefield_adventure`.`items` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, UPDATE ON `minefield_adventure`.`shop_items` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure`.`user_inventory` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure`.`transactions` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure`.`item_usage_logs` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, UPDATE ON `minefield_adventure`.`achievements` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure`.`user_achievements` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure`.`missions` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure`.`user_missions` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure`.`reward_claims` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT ON `minefield_adventure`.`schema_history` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, SHOW VIEW ON `minefield_adventure`.`analytics_sessions` TO 'minefield_release_app'@'127.0.0.1';
GRANT LOCK TABLES ON `minefield\_adventure\_restore\_release\_candidate`.* TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, UPDATE (locked, password_hash) ON `minefield_adventure_restore_release_candidate`.`users` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`users` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`user_profiles` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`user_profiles` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`user_settings` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`user_settings` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT ON `minefield_adventure_restore_release_candidate`.`game_modes` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`game_modes` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT ON `minefield_adventure_restore_release_candidate`.`difficulty_levels` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`difficulty_levels` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, UPDATE ON `minefield_adventure_restore_release_candidate`.`adventure_worlds` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`adventure_worlds` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`admin_logs` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`admin_logs` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`adventure_levels` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`adventure_levels` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE (`day`) ON `minefield_adventure_restore_release_candidate`.`daily_challenges` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`daily_challenges` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`game_sessions` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`game_sessions` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`game_moves` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`game_moves` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE, DELETE ON `minefield_adventure_restore_release_candidate`.`saved_games` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`saved_games` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`user_level_progress` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`user_level_progress` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, UPDATE ON `minefield_adventure_restore_release_candidate`.`items` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`items` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, UPDATE ON `minefield_adventure_restore_release_candidate`.`shop_items` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`shop_items` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`user_inventory` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`user_inventory` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`transactions` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`transactions` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`item_usage_logs` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`item_usage_logs` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, UPDATE ON `minefield_adventure_restore_release_candidate`.`achievements` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`achievements` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`user_achievements` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`user_achievements` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`missions` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`missions` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON `minefield_adventure_restore_release_candidate`.`user_missions` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`user_missions` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`reward_claims` TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, INSERT ON `minefield_adventure_restore_release_candidate`.`reward_claims` TO 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT ON `minefield_adventure_restore_release_candidate`.`schema_history` TO 'minefield_release_app'@'127.0.0.1', 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT, SHOW VIEW ON `minefield_adventure_restore_release_candidate`.`analytics_sessions` TO 'minefield_release_app'@'127.0.0.1', 'minefield_release_recover'@'127.0.0.1';

CREATE DEFINER='minefield_dev'@'127.0.0.1' FUNCTION IF NOT EXISTS
    `minefield_adventure_deploy`.`release_v001_triggers_json`()
RETURNS JSON READS SQL DATA SQL SECURITY DEFINER
RETURN (
    SELECT COALESCE(JSON_ARRAYAGG(JSON_OBJECT(
        'schema', TRIGGER_SCHEMA, 'name', TRIGGER_NAME, 'timing', ACTION_TIMING,
        'event', EVENT_MANIPULATION, 'table', EVENT_OBJECT_TABLE,
        'body', ACTION_STATEMENT, 'definer', DEFINER
    )), JSON_ARRAY())
    FROM information_schema.TRIGGERS
    WHERE TRIGGER_SCHEMA IN ('minefield_adventure', 'minefield_adventure_restore_release_candidate')
);

CREATE DEFINER='minefield_dev'@'127.0.0.1' FUNCTION IF NOT EXISTS
    `minefield_adventure_deploy`.`release_v001_objects_json`()
RETURNS JSON READS SQL DATA SQL SECURITY DEFINER
RETURN (
    SELECT COALESCE(JSON_ARRAYAGG(JSON_OBJECT('schema', inventory.object_schema, 'name', inventory.object_name)), JSON_ARRAY())
    FROM (
        SELECT TABLE_SCHEMA AS object_schema, TABLE_NAME AS object_name FROM information_schema.TABLES
        WHERE TABLE_SCHEMA IN ('minefield_adventure', 'minefield_adventure_restore_release_candidate')
        UNION ALL
        SELECT TRIGGER_SCHEMA, TRIGGER_NAME FROM information_schema.TRIGGERS
        WHERE TRIGGER_SCHEMA IN ('minefield_adventure', 'minefield_adventure_restore_release_candidate')
        UNION ALL
        SELECT ROUTINE_SCHEMA, ROUTINE_NAME FROM information_schema.ROUTINES
        WHERE ROUTINE_SCHEMA IN ('minefield_adventure', 'minefield_adventure_restore_release_candidate')
        UNION ALL
        SELECT EVENT_SCHEMA, EVENT_NAME FROM information_schema.EVENTS
        WHERE EVENT_SCHEMA IN ('minefield_adventure', 'minefield_adventure_restore_release_candidate')
    ) AS inventory
);

GRANT EXECUTE ON FUNCTION `minefield_adventure_deploy`.`release_v001_triggers_json` TO 'minefield_dev'@'127.0.0.1';
GRANT EXECUTE ON FUNCTION `minefield_adventure_deploy`.`release_v001_objects_json` TO 'minefield_dev'@'127.0.0.1';

CREATE OR REPLACE DEFINER='minefield_dev'@'127.0.0.1' SQL SECURITY DEFINER VIEW
    `minefield_adventure_deploy`.`release_v001_triggers` AS
SELECT entry.TRIGGER_SCHEMA, entry.TRIGGER_NAME, entry.ACTION_TIMING, entry.EVENT_MANIPULATION,
       entry.EVENT_OBJECT_TABLE, entry.ACTION_STATEMENT, entry.DEFINER
FROM JSON_TABLE(`minefield_adventure_deploy`.`release_v001_triggers_json`(), '$[*]' COLUMNS (
    TRIGGER_SCHEMA VARCHAR(64) PATH '$.schema',
    TRIGGER_NAME VARCHAR(64) PATH '$.name',
    ACTION_TIMING VARCHAR(6) PATH '$.timing',
    EVENT_MANIPULATION VARCHAR(6) PATH '$.event',
    EVENT_OBJECT_TABLE VARCHAR(64) PATH '$.table',
    ACTION_STATEMENT LONGTEXT PATH '$.body',
    DEFINER VARCHAR(288) PATH '$.definer'
)) AS entry;

CREATE OR REPLACE DEFINER='minefield_dev'@'127.0.0.1' SQL SECURITY DEFINER VIEW
    `minefield_adventure_deploy`.`release_v001_objects` AS
SELECT entry.object_schema, entry.object_name
FROM JSON_TABLE(`minefield_adventure_deploy`.`release_v001_objects_json`(), '$[*]' COLUMNS (
    object_schema VARCHAR(64) PATH '$.schema',
    object_name VARCHAR(64) PATH '$.name'
)) AS entry;

GRANT SELECT ON `minefield_adventure_deploy`.`release_v001_triggers`
    TO 'minefield_dev'@'127.0.0.1', 'minefield_release_app'@'127.0.0.1', 'minefield_release_recover'@'127.0.0.1';
GRANT SELECT ON `minefield_adventure_deploy`.`release_v001_objects`
    TO 'minefield_release_app'@'127.0.0.1', 'minefield_release_recover'@'127.0.0.1';

SELECT TRIGGER_SCHEMA, COUNT(*) AS trigger_count
FROM `minefield_adventure_deploy`.`release_v001_triggers` GROUP BY TRIGGER_SCHEMA;
SELECT object_schema, COUNT(*) AS object_count
FROM `minefield_adventure_deploy`.`release_v001_objects` GROUP BY object_schema;
SELECT ROUTINE_NAME, DEFINER, SECURITY_TYPE, SQL_DATA_ACCESS FROM information_schema.ROUTINES
WHERE ROUTINE_SCHEMA='minefield_adventure_deploy' AND ROUTINE_NAME IN ('release_v001_triggers_json', 'release_v001_objects_json');
SHOW GRANTS FOR 'minefield_release_app'@'127.0.0.1';
SHOW GRANTS FOR 'minefield_release_recover'@'127.0.0.1';
