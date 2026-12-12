-- Mốc B1. Chạy trên kết nối quản trị Workbench đến 127.0.0.1:3306.
-- Kết quả tạo account mới có mật khẩu ngẫu nhiên. Lưu trực tiếp vào file local
-- tương ứng ở máy này, không lưu result grid, không gửi vào chat.
-- IF NOT EXISTS giữ nguyên mật khẩu và thuộc tính của account đã tồn tại.
CREATE USER IF NOT EXISTS 'minefield_app'@'127.0.0.1'
    IDENTIFIED BY RANDOM PASSWORD REQUIRE SSL;
CREATE USER IF NOT EXISTS 'minefield_recover'@'127.0.0.1'
    IDENTIFIED BY RANDOM PASSWORD REQUIRE SSL;

CREATE DATABASE IF NOT EXISTS `minefield_adventure_restore_lp_test`
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS `minefield_adventure_restore_lp_candidate`
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS `minefield_adventure_deploy`
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

GRANT SELECT, INSERT, UPDATE, CREATE, REFERENCES, CREATE VIEW, SHOW VIEW, TRIGGER
    ON `minefield\_adventure\_restore\_lp\_test`.* TO 'minefield_dev'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE, CREATE, REFERENCES, CREATE VIEW, SHOW VIEW, TRIGGER
    ON `minefield\_adventure\_restore\_lp\_candidate`.* TO 'minefield_dev'@'127.0.0.1';

-- Không in thông tin xác thực. Kiểm đủ hai account và hai grant migration.
SELECT User, Host, ssl_type, account_locked FROM mysql.user
WHERE (User, Host) IN (('minefield_app', '127.0.0.1'), ('minefield_recover', '127.0.0.1'));
SHOW GRANTS FOR 'minefield_dev'@'127.0.0.1';
