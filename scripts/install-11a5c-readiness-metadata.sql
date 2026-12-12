-- Chạy bằng tài khoản quản trị trên 3306 sau install-11a5c-deployment-grants.sql.
-- INFORMATION_SCHEMA lọc hàng trigger theo phiên gọi qua view trực tiếp.
-- Hàm chỉ đọc dùng ngữ cảnh DEFINER và giới hạn đúng hai fixture 11A.5c.
CREATE DEFINER='minefield_dev'@'127.0.0.1' FUNCTION IF NOT EXISTS
    `minefield_adventure_deploy`.`v001_triggers_json`()
RETURNS JSON READS SQL DATA SQL SECURITY DEFINER
RETURN (
    SELECT COALESCE(JSON_ARRAYAGG(JSON_OBJECT(
        'schema', TRIGGER_SCHEMA, 'name', TRIGGER_NAME, 'timing', ACTION_TIMING,
        'event', EVENT_MANIPULATION, 'table', EVENT_OBJECT_TABLE,
        'body', ACTION_STATEMENT, 'definer', DEFINER
    )), JSON_ARRAY())
    FROM information_schema.TRIGGERS
    WHERE TRIGGER_SCHEMA IN ('minefield_adventure_restore_lp_test', 'minefield_adventure_restore_lp_candidate')
);

CREATE DEFINER='minefield_dev'@'127.0.0.1' FUNCTION IF NOT EXISTS
    `minefield_adventure_deploy`.`v001_objects_json`()
RETURNS JSON READS SQL DATA SQL SECURITY DEFINER
RETURN (
    SELECT COALESCE(JSON_ARRAYAGG(JSON_OBJECT('schema', inventory.object_schema, 'name', inventory.object_name)), JSON_ARRAY())
    FROM (
        SELECT TABLE_SCHEMA AS object_schema, TABLE_NAME AS object_name FROM information_schema.TABLES
        WHERE TABLE_SCHEMA IN ('minefield_adventure_restore_lp_test', 'minefield_adventure_restore_lp_candidate')
        UNION ALL
        SELECT TRIGGER_SCHEMA, TRIGGER_NAME FROM information_schema.TRIGGERS
        WHERE TRIGGER_SCHEMA IN ('minefield_adventure_restore_lp_test', 'minefield_adventure_restore_lp_candidate')
        UNION ALL
        SELECT ROUTINE_SCHEMA, ROUTINE_NAME FROM information_schema.ROUTINES
        WHERE ROUTINE_SCHEMA IN ('minefield_adventure_restore_lp_test', 'minefield_adventure_restore_lp_candidate')
        UNION ALL
        SELECT EVENT_SCHEMA, EVENT_NAME FROM information_schema.EVENTS
        WHERE EVENT_SCHEMA IN ('minefield_adventure_restore_lp_test', 'minefield_adventure_restore_lp_candidate')
    ) AS inventory
);

GRANT EXECUTE ON FUNCTION `minefield_adventure_deploy`.`v001_triggers_json` TO 'minefield_dev'@'127.0.0.1';
GRANT EXECUTE ON FUNCTION `minefield_adventure_deploy`.`v001_objects_json` TO 'minefield_dev'@'127.0.0.1';

CREATE OR REPLACE DEFINER='minefield_dev'@'127.0.0.1' SQL SECURITY DEFINER VIEW
    `minefield_adventure_deploy`.`v001_triggers` AS
SELECT entry.TRIGGER_SCHEMA, entry.TRIGGER_NAME, entry.ACTION_TIMING, entry.EVENT_MANIPULATION,
       entry.EVENT_OBJECT_TABLE, entry.ACTION_STATEMENT, entry.DEFINER
FROM JSON_TABLE(`minefield_adventure_deploy`.`v001_triggers_json`(), '$[*]' COLUMNS (
    TRIGGER_SCHEMA VARCHAR(64) PATH '$.schema',
    TRIGGER_NAME VARCHAR(64) PATH '$.name',
    ACTION_TIMING VARCHAR(6) PATH '$.timing',
    EVENT_MANIPULATION VARCHAR(6) PATH '$.event',
    EVENT_OBJECT_TABLE VARCHAR(64) PATH '$.table',
    ACTION_STATEMENT LONGTEXT PATH '$.body',
    DEFINER VARCHAR(288) PATH '$.definer'
)) AS entry;

CREATE OR REPLACE DEFINER='minefield_dev'@'127.0.0.1' SQL SECURITY DEFINER VIEW
    `minefield_adventure_deploy`.`v001_objects` AS
SELECT entry.object_schema, entry.object_name
FROM JSON_TABLE(`minefield_adventure_deploy`.`v001_objects_json`(), '$[*]' COLUMNS (
    object_schema VARCHAR(64) PATH '$.schema',
    object_name VARCHAR(64) PATH '$.name'
)) AS entry;

GRANT SELECT ON `minefield_adventure_deploy`.`v001_triggers`
    TO 'minefield_dev'@'127.0.0.1', 'minefield_app'@'127.0.0.1', 'minefield_recover'@'127.0.0.1';
GRANT SELECT ON `minefield_adventure_deploy`.`v001_objects`
    TO 'minefield_app'@'127.0.0.1', 'minefield_recover'@'127.0.0.1';

SELECT TRIGGER_SCHEMA, COUNT(*) AS trigger_count
FROM `minefield_adventure_deploy`.`v001_triggers` GROUP BY TRIGGER_SCHEMA;
SELECT object_schema, COUNT(*) AS object_count
FROM `minefield_adventure_deploy`.`v001_objects` GROUP BY object_schema;
SELECT ROUTINE_NAME, DEFINER, SECURITY_TYPE, SQL_DATA_ACCESS FROM information_schema.ROUTINES
WHERE ROUTINE_SCHEMA='minefield_adventure_deploy' AND ROUTINE_NAME IN ('v001_triggers_json', 'v001_objects_json');
SHOW GRANTS FOR 'minefield_app'@'127.0.0.1';
SHOW GRANTS FOR 'minefield_recover'@'127.0.0.1';
