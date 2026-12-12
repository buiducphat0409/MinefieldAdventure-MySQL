-- Hai schema dành riêng cho nghiệm thu. Schema đang phục vụ được giữ lại khi đổi đích.
CREATE DATABASE IF NOT EXISTS `minefield_adventure_restore_test`
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS `minefield_adventure_restore_candidate`
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

GRANT SELECT, INSERT, UPDATE, CREATE, REFERENCES, CREATE VIEW, SHOW VIEW, TRIGGER
    ON `minefield\_adventure\_restore\_test`.* TO 'minefield_dev'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE, CREATE, REFERENCES, CREATE VIEW, SHOW VIEW, TRIGGER
    ON `minefield\_adventure\_restore\_candidate`.* TO 'minefield_dev'@'127.0.0.1';
