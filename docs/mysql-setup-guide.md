# Cài đặt MySQL cho Minefield Adventure

## Catalog phát hành 11A.6

Dùng cặp catalog và hai account phát hành riêng theo tài liệu 0.8.0. Chuẩn bị baseline candidate bằng runner giữa hai bước Workbench. [Hướng dẫn triển khai](mysql-release-0.8.0.md).

## Hai profile triển khai 11A.5c

Cài tài khoản runtime và recovery, chạy Foundation rồi cài trigger/grant ở hai fixture theo [quy trình Workbench và cấu hình local](mysql-deployment-accounts.md#trình-tự-workbench-và-foundation).

## Catalog recovery 11A.5b

Chạy script provision cho hai catalog recovery local, chạy runner rồi cài trigger nếu gặp 1419. Giữ các schema nghiệm thu sẵn có khi thử restore. [Quyền và lệnh](mysql-backup-restore.md#provision-và-lệnh-vận-hành).

## Staging import 11A.5a

Hai selector staging dùng cấu hình local hiện có. Tạo schema bằng script provision và chạy stage-migrate. Khi 1419, người vận hành cài trigger đúng catalog rồi chạy lại. [Quyền và lệnh](mysql-data-migration.md#vận-hành-bằng-java-17).

## Profile kiểm thử 11A.3a

Sau khi V001 READY, mvn -Pmysql-it test chạy các suite fixture MySQL thật. Hai tài khoản game smoke được quản lý cục bộ trong schema test. [Hướng dẫn smoke](demo-guide.md).

## 1. Chuẩn bị máy Windows của thành viên

Cài JDK 17, Maven và MySQL Community Server 8.0.46 x64. Cài MySQL Workbench để chạy SQL quản trị. Dùng MySQL Installer hoặc gói máy chủ Windows chính thức, đăng ký MySQL làm dịch vụ Windows và khởi động dịch vụ. Dự án kiểm thử qua TCP loopback 127.0.0.1:3306. [Hướng dẫn cài MySQL trên Windows](https://dev.mysql.com/doc/refman/8.0/en/windows-installation.html).

Mở Workbench, dùng kết nối quản trị trên máy đó và kiểm tra phiên bản, cổng cùng chế độ cấp quyền hiện tại.

~~~sql
SELECT VERSION(), @@port, @@partial_revokes;
~~~

## 2. Tạo hai schema và tài khoản dự án

Các lệnh sau dành cho một máy mới. Nếu schema hoặc tài khoản đã tồn tại, kiểm tra chúng và quyền hiện có trước khi dùng lại.

~~~sql
CREATE DATABASE minefield_adventure CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin;
CREATE DATABASE minefield_adventure_test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin;
CREATE USER 'minefield_dev'@'127.0.0.1' IDENTIFIED BY RANDOM PASSWORD;
~~~

Lưu mật khẩu MySQL tạo vào kho thông tin của thành viên. Các câu GRANT dưới đây tương ứng với partial_revokes=OFF. Khi máy đã bật partial_revokes, dùng tên schema nguyên văn trong dấu backtick vì MySQL xử lý dấu gạch dưới theo nghĩa ký tự. [Quy tắc GRANT theo schema](https://dev.mysql.com/doc/refman/8.0/en/grant.html).

~~~sql
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES, CREATE VIEW, SHOW VIEW, TRIGGER
ON `minefield\_adventure`.* TO 'minefield_dev'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES, CREATE VIEW, SHOW VIEW, TRIGGER
ON `minefield\_adventure\_test`.* TO 'minefield_dev'@'127.0.0.1';
SHOW GRANTS FOR 'minefield_dev'@'127.0.0.1';
~~~

Tài khoản minefield_dev phục vụ migration và phát triển trong hai schema. Tài khoản quản trị vận hành tạo schema, cấp quyền và cài trigger khi cần. PLAYER và ADMIN là vai trò của game trong bảng users. Tách tài khoản runtime theo quyền tối thiểu trước khi phát hành 0.8.0.

## 3. Cấu hình và xác minh JDBC

Tại thư mục dự án, sao chép config/migration.example.properties sang config/migration.local.properties nếu chưa có file local. Điền DB_PASSWORD riêng của máy. Các khóa mẫu chọn 127.0.0.1, cổng 3306, hai schema trên và minefield_dev. File local được Git ignore. Mật khẩu chỉ đi qua cấu hình JDBC. Connector/J 9.7.0 được Maven quản lý.

~~~powershell
java -version
mvn -version
git check-ignore -v -- config/migration.local.properties
mvn -B -ntp -DskipTests package
$cp = "target/minefield-adventure.jar;target/lib/*"
java -cp $cp com.minefield.database.MySqlFoundation probe test
java -cp $cp com.minefield.database.MySqlFoundation probe main
~~~

Probe in phiên bản, tài khoản đã xác thực, schema, quyền, charset, collation và trạng thái TLS. Với loopback, REQUIRED yêu cầu TLS. VERIFY_IDENTITY kiểm thêm CA và SAN của máy chủ. Chi tiết về truststore và thứ tự ưu tiên cấu hình có trong [nền tảng MySQL](mysql-foundation.md).

## 4. Khởi tạo test rồi khởi tạo main

1. Chạy `java -cp $cp com.minefield.database.MySqlFoundation migrate test`. Nếu gặp 1419 ở bước triggers, dùng kết nối quản trị mở và chạy toàn bộ [script trigger test](../scripts/install-v001-triggers-test.sql) trong MySQL Workbench. Chạy lại migrate test để kiểm cấu trúc và khép checkpoint.
2. Khi thấy `MySQL V001 READY minefield_adventure_test`, chạy `mvn -B -ntp -Pmysql-it test`. Suite 11A.2 dùng MySQL 8.0.46, xác minh danh tính minefield_dev@127.0.0.1 và giới hạn fixture ghi vào minefield_adventure_test.
3. Khi suite đạt, dùng probe main và kiểm main trống trên máy mới. Chạy `java -cp $cp com.minefield.database.MySqlFoundation migrate main`. Nếu gặp 1419, chạy toàn bộ [script trigger chính](../scripts/install-v001-triggers-main.sql) trong Workbench. Chạy lại migrate main để nhận READY.
4. Dùng Workbench kiểm cả hai schema có 24 bảng gồm schema_history, 168 cột bảng, 63 index, view analytics_sessions, seed tiếng Việt và 4 trigger với DEFINER là minefield_dev@127.0.0.1. Bảng schema_history phải có đủ 26 bước DONE.

~~~sql
SHOW TRIGGERS FROM minefield_adventure_test;
SHOW TRIGGERS FROM minefield_adventure;
SELECT version, state, COUNT(*) FROM minefield_adventure_test.schema_history GROUP BY version, state;
SELECT version, state, COUNT(*) FROM minefield_adventure.schema_history GROUP BY version, state;
~~~

Hai script dùng CREATE TRIGGER IF NOT EXISTS và có thể chạy lại khi một số trigger đã cài. Migration xác minh lại định nghĩa trước khi báo READY. Sau READY, chạy lại migration và kiểm thử qua minefield_dev. Dùng script tương ứng với đúng schema đang chờ. Với tên schema hoặc tài khoản tùy chỉnh, dùng trigger-sql của CLI trong checkpoint STARTED để xuất DDL đúng theo cấu hình. [Quy tắc binary logging của MySQL](https://dev.mysql.com/doc/refman/8.0/en/stored-programs-logging.html).

Trong Eclipse, import dự án dưới dạng Existing Maven Projects, chọn JDK 17 và chạy Maven Update Project. Nếu chạy probe qua Run Configuration, chọn Main class com.minefield.database.MySqlFoundation, Program arguments probe test và Working directory tại gốc dự án. Launcher Swing 0.7.0 hiện dùng SQLite trong giai đoạn chuyển DAO.
