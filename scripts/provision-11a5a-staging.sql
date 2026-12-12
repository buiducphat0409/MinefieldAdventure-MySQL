-- Chạy bằng tài khoản quản trị trên đúng máy MySQL thử.
-- Stage giữ ảnh 11A.1. Stage_fixture dành riêng cho nghiệm thu dữ liệu nghiệp vụ.
CREATE DATABASE IF NOT EXISTS `minefield_adventure_stage`
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS `minefield_adventure_stage_fixture`
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

GRANT SELECT, INSERT, UPDATE, CREATE, REFERENCES, CREATE VIEW, SHOW VIEW, TRIGGER
    ON `minefield\_adventure\_stage`.* TO 'minefield_dev'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE, CREATE, REFERENCES, CREATE VIEW, SHOW VIEW, TRIGGER
    ON `minefield\_adventure\_stage\_fixture`.* TO 'minefield_dev'@'127.0.0.1';
