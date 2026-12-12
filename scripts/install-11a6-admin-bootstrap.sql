-- Workbench quản trị. Chạy sau khi cả hai catalog V001 READY và đã cài grant phát hành.
-- Procedure kế thừa transaction của client, chỉ chèn PLAYER vào đúng hai catalog.
DELIMITER $$
CREATE DEFINER='minefield_dev'@'127.0.0.1' PROCEDURE IF NOT EXISTS
    minefield_adventure_deploy.register_release_player(
        IN p_catalog VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin,
        IN p_username VARCHAR(32),
        IN p_digest VARCHAR(255)
    )
    MODIFIES SQL DATA SQL SECURITY DEFINER
BEGIN
    CASE p_catalog
        WHEN 'minefield_adventure' THEN
            INSERT INTO minefield_adventure.users(username, password_hash, role)
                VALUES(p_username, p_digest, 'PLAYER');
        WHEN 'minefield_adventure_restore_release_candidate' THEN
            INSERT INTO minefield_adventure_restore_release_candidate.users(username, password_hash, role)
                VALUES(p_username, p_digest, 'PLAYER');
        ELSE
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Invalid registration catalog';
    END CASE;
    SELECT LAST_INSERT_ID() AS user_id;
END$$
DELIMITER ;

GRANT EXECUTE ON PROCEDURE minefield_adventure_deploy.register_release_player
    TO 'minefield_dev'@'127.0.0.1', 'minefield_release_app'@'127.0.0.1';

-- Gỡ quyền mức bảng từ checkpoint cũ. IF EXISTS hỗ trợ cả cài mới và chạy lại.
REVOKE IF EXISTS INSERT, UPDATE ON minefield_adventure.users FROM 'minefield_release_app'@'127.0.0.1';
REVOKE IF EXISTS INSERT, UPDATE ON minefield_adventure_restore_release_candidate.users
    FROM 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, UPDATE (locked, password_hash) ON minefield_adventure.users
    TO 'minefield_release_app'@'127.0.0.1';
GRANT SELECT, UPDATE (locked, password_hash) ON minefield_adventure_restore_release_candidate.users
    TO 'minefield_release_app'@'127.0.0.1';

SELECT ROUTINE_SCHEMA, ROUTINE_NAME, ROUTINE_TYPE, DEFINER, SECURITY_TYPE, SQL_DATA_ACCESS
FROM information_schema.ROUTINES
WHERE ROUTINE_SCHEMA='minefield_adventure_deploy' AND ROUTINE_NAME='register_release_player';
SHOW GRANTS FOR 'minefield_release_app'@'127.0.0.1';
SHOW GRANTS FOR 'minefield_release_recover'@'127.0.0.1';
