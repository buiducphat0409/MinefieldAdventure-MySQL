-- Workbench quản trị, trên máy phục vụ MySQL của bản phát hành.
-- Mật khẩu ngẫu nhiên của hai tài khoản mới chỉ lưu trong cấu hình cục bộ.
-- IF NOT EXISTS bảo toàn mật khẩu và thuộc tính của tài khoản đã có.
CREATE USER IF NOT EXISTS 'minefield_release_app'@'127.0.0.1'
    IDENTIFIED BY RANDOM PASSWORD REQUIRE SSL;
CREATE USER IF NOT EXISTS 'minefield_release_recover'@'127.0.0.1'
    IDENTIFIED BY RANDOM PASSWORD REQUIRE SSL;

CREATE DATABASE IF NOT EXISTS `minefield_adventure_restore_release_candidate`
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS `minefield_adventure_deploy`
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

GRANT SELECT, INSERT, UPDATE, CREATE, REFERENCES, CREATE VIEW, SHOW VIEW, TRIGGER
    ON `minefield\_adventure\_restore\_release\_candidate`.* TO 'minefield_dev'@'127.0.0.1';

SELECT User, Host, ssl_type, account_locked FROM mysql.user
WHERE (User, Host) IN (('minefield_release_app', '127.0.0.1'), ('minefield_release_recover', '127.0.0.1'));
