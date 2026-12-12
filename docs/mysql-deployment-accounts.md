# Tài khoản triển khai và quyền MySQL · 11A.5c

## Kế tiếp ở 11A.6

Cặp phát hành dùng hai account dành riêng và view metadata có phạm vi tách biệt. Ở 11A.6, runtime phát hành chỉ UPDATE hai cột cần thiết trên `users` và đăng ký qua procedure chỉ tạo PLAYER. Bootstrap Admin dùng account vận hành. Hướng dẫn bên dưới mô tả fixture 11A.5c. [Phạm vi quyền phát hành](mysql-release-0.8.0.md).

## Phạm vi và tài khoản

Mốc này dùng `minefield_adventure_restore_lp_test` và `minefield_adventure_restore_lp_candidate` để nghiệm thu trên MySQL 8.0.46 tại `127.0.0.1:3306`. Schema `minefield_adventure_deploy` chứa view metadata phục vụ xác minh. Sáu schema đã nghiệm thu và các ảnh SQLite là nguồn so sánh. Cấp quyền cho schema triển khai chính thuộc bước chuyển launcher ở 11A.6.

| Tài khoản SQL | Tuyến sử dụng | Phạm vi và quyền |
|---|---|---|
| `root` | Người vận hành Workbench | Tạo account/schema mới, cấp quyền theo bảng và cài V001 trigger khi MySQL báo 1419. |
| `minefield_dev@127.0.0.1` | Foundation, migration, import, kiểm thử cũ và DEFINER | Thêm `SELECT, INSERT, UPDATE, CREATE, REFERENCES, CREATE VIEW, SHOW VIEW, TRIGGER` trên mỗi schema fixture mới. Quyền trước đây dùng cho sáu schema giữ nguyên. |
| `minefield_app@127.0.0.1` | GameFrame, JDBC nghiệp vụ, backup và audit ADMIN | DML theo bảng ở hai schema fixture. Đọc `schema_history`, `analytics_sessions` và view metadata. Không có quyền DDL. |
| `minefield_recover@127.0.0.1` | Nạp archive vào candidate qua maintenance | Đọc V001, `INSERT` trên 23 bảng nghiệp vụ, `UPDATE` trên 8 bảng seed, `LOCK TABLES` tại đúng hai schema. Đọc view metadata. Credential chỉ được đọc khi người vận hành mở profile recovery. |

Backup dùng cùng account runtime vì snapshot JDBC đọc 23 bảng trong transaction InnoDB và Service ghi một audit. Nạp archive dùng account riêng vì cần chèn hàng vào tất cả bảng và có thể phải cập nhật seed. `MySqlDataMapping.rows` dùng khóa `FOR UPDATE` trên candidate. `LOCK TABLES` đáp ứng điều kiện quyền của locking read mà không cần thêm UPDATE/DELETE cho các bảng lịch sử. Restore không gọi lệnh `LOCK TABLES` hay tắt FK. [MySQL 8.0 locking reads](https://dev.mysql.com/doc/refman/8.0/en/innodb-locking-reads.html).

## Ma trận DML runtime theo SQL

Mỗi bảng bên dưới có `SELECT`. Các quyền ghi liệt kê được đối chiếu với SQL của DAO và kiểm toán 29 nhóm giao dịch 11A.4. Grant giữ theo bảng để phục vụ truy vấn khóa hàng, upsert và nhiều nhánh prepared statement. Các giới hạn nghiệp vụ theo owner, role, revision, receipt và trạng thái terminal tiếp tục được kiểm tại Service/DAO và V001.

| Bảng hoặc view | Runtime ghi | Căn cứ SQL |
|---|---|---|
| `users`, `user_profiles`, `user_settings` | INSERT, UPDATE | `AccountDao` tạo ba bản ghi account, ghi hồ sơ/mật khẩu, upsert settings. `AdminDao` khóa/mở khóa. `EconomyDao` cập nhật Gold/XP. |
| `game_sessions` | INSERT, UPDATE | `GameDao`, `AdventureDao`, `CampaignDao`, `StatisticsDao`, `ProgressionDao`, `AdminDao` mở phiên và ghi revision, kết quả, phần thưởng, tiến trình hoặc loại xếp hạng. |
| `daily_challenges` | INSERT, UPDATE (`day`) | `GameService.daily` tạo lịch theo ngày. Quyền cột chỉ phục vụ nhánh `ON DUPLICATE KEY UPDATE day=day`. |
| `game_moves` | INSERT | `GameDao`, `AdventureDao` nối log lệnh; Replay đọc lại. |
| `saved_games` | INSERT, UPDATE, DELETE | Hai DAO gameplay upsert slot và bỏ slot khi kết thúc. |
| `user_level_progress` | INSERT, UPDATE | `CampaignDao` upsert và ghi tiến trình. |
| `adventure_levels` | INSERT, UPDATE | `AdventureAdminDao` tạo draft, validate, publish và retire phiên bản. |
| `adventure_worlds` | UPDATE | `AdventureAdminDao` sửa metadata chương. SQL seed chương của `CampaignDao` thuộc SQLite. |
| `items`, `shop_items`, `achievements` | UPDATE | `ContentAdminDao` sửa danh mục từ Administration. |
| `missions` | INSERT, UPDATE | `ContentAdminDao` thêm hoặc cập nhật nhiệm vụ. |
| `user_inventory`, `user_achievements`, `user_missions` | INSERT, UPDATE | `EconomyDao`, `ProgressionDao` mua/dùng, upsert tiến độ và nhận thưởng. |
| `transactions`, `item_usage_logs`, `reward_claims`, `admin_logs` | INSERT | `EconomyDao` ghi biên nhận và `AdminDao` nối audit. UPDATE và DELETE bị từ chối. |
| `game_modes`, `difficulty_levels`, `schema_history` | Chỉ đọc | Danh mục, archive và readiness. |
| `analytics_sessions` | Chỉ đọc và SHOW VIEW | Analytics, Leaderboard, Administration và `SHOW CREATE TABLE` để xác minh định nghĩa chuẩn. |
| `minefield_adventure_deploy.v001_triggers`, `v001_objects` | Chỉ đọc | Định nghĩa trigger và kiểm kê bảng, view, trigger, routine, event trên cặp fixture. |

`minefield_recover` cập nhật seed ở `game_modes`, `difficulty_levels`, `items`, `shop_items`, `achievements`, `missions`, `adventure_worlds`, `adventure_levels`. `MySqlBackupArchive.restore` chỉ chấp nhận đích còn nguyên seed hoặc dữ liệu đã khớp archive. `MySqlDataMigration.apply` sinh SQL từ metadata đã xác minh theo thứ tự FK. Restore, rollback, journal, lease và tạo archive bảo vệ giữ cùng quy trình 11A.5b. Không cấp CREATE, ALTER, DROP, REFERENCES, INDEX, TRIGGER, CREATE VIEW, CREATE USER hay GRANT OPTION cho hai account triển khai. [Định nghĩa quyền MySQL](https://dev.mysql.com/doc/refman/8.0/en/privileges-provided.html).

## Trình tự Workbench và Foundation

1. Người vận hành xem và chạy [provision-11a5c-deployment-accounts.sql](../scripts/provision-11a5c-deployment-accounts.sql). Nếu account mới, MySQL sinh mật khẩu ngẫu nhiên trong phiên Workbench. Lưu trực tiếp theo [mẫu runtime](../config/runtime.example.properties) và [mẫu recovery](../config/recovery.example.properties) thành `config/runtime.local.properties` và `config/recovery.local.properties`. `IF NOT EXISTS` bảo toàn thuộc tính và mật khẩu nếu account đã có. Chỉ giữ bí mật trong file local được ACL bảo vệ. [MySQL CREATE USER](https://dev.mysql.com/doc/refman/8.0/en/create-user.html).
2. Trên Java 17 với JAR và thư mục `lib`, đặt `$cp = 'target/minefield-adventure.jar;target/lib/*'`. Chạy `java -cp $cp com.minefield.database.MySqlFoundation stage-migrate minefield_adventure_restore_lp_test` và lặp lại với `minefield_adventure_restore_lp_candidate`. Nếu gặp 1419, xác nhận 24 bảng, 1 view, 25 `DONE` và bước 26 `STARTED` trên cả hai.
3. Người vận hành chạy [install-11a5c-deployment-grants.sql](../scripts/install-11a5c-deployment-grants.sql) sau khi cả hai đã có các bảng để cài tám trigger và cấp quyền theo bảng. Trong cùng phiên Workbench, chạy [install-11a5c-readiness-metadata.sql](../scripts/install-11a5c-readiness-metadata.sql) để cài hai view và hàm metadata. Mỗi fixture dự kiến có 4 trigger và 29 đối tượng trong inventory. Chạy lại runner đến READY, rồi chạy `java -cp $cp com.minefield.Main --mysql-runtime-check`. Với Eclipse, dùng JavaSE-17, working directory gốc repo, Main class và Program Arguments tương ứng.

Ngày 01/12/2026, Workbench đã cài tám trigger và grant theo bảng. Runner tiếp tục từ 25 `DONE` và 1 `STARTED` đến 26 `DONE` trên cả hai fixture. Hai view bản đầu chỉ trả 25 đối tượng mỗi fixture từ phiên hạn quyền. Sau khi cài script readiness, đã xác minh trực tiếp trên 3306 rằng cả hai profile đọc 29 đối tượng, 4 trigger mỗi fixture và grant khớp 53/55 dòng. [Biên bản](test-results.md#11a5c--deployment-accounts).

## Trigger, view và readiness

`keep_admin_log_update` và `keep_admin_log_delete` chặn sửa/xóa audit. `keep_disqualified` và `keep_rank_exclusion` chặn bật lại điều kiện đã mất vĩnh viễn. Trigger chạy dưới DEFINER `minefield_dev@127.0.0.1`. `analytics_sessions` là `SQL SECURITY INVOKER`, đọc bằng quyền `minefield_app`. Các file V001, checksum và định nghĩa của sáu schema trước được giữ nguyên.

MySQL chỉ hiện hàng `information_schema.TRIGGERS` cho ngữ cảnh có quyền TRIGGER trên bảng. Trên MySQL 8.0.46, truy vấn qua view trực tiếp vẫn bị lọc theo phiên hạn quyền. Hai hàm `v001_triggers_json()` và `v001_objects_json()` dùng `READS SQL DATA` và `SQL SECURITY DEFINER`, truy vấn hai schema cố định rồi trả JSON. Hai view cũ dùng `JSON_TABLE` để giữ nguyên tên cột và trả metadata trực tiếp. Chỉ `minefield_dev` có `EXECUTE` trên hai hàm. `minefield_app` và `minefield_recover` chỉ cần SELECT trên view như trước. Đã kiểm `v001_objects` nhìn thấy cả bảng mà account gọi không có quyền đọc. `MySqlMigration.verifyReady()` kiểm `CURRENT_USER()`, inventory, 26 checkpoint liên tục, checksum, canonical DDL, timing, event, bảng, body và DEFINER từng trigger. Hàm và view điều hành nằm ngoài baseline V001. [Metadata trigger](https://dev.mysql.com/doc/refman/8.0/en/information-schema-triggers-table.html) · [Quyền stored object](https://dev.mysql.com/doc/refman/8.0/en/stored-objects-security.html).

## Cấu hình, TLS và launcher

| Launcher | Profile và hành vi |
|---|---|
| `--mysql-runtime-check` | Kiểm V001 qua `runtime.local.properties`, báo mã lỗi khởi động và thoát. |
| `--mysql-runtime-test` | Mở GameFrame bằng runtime trên fixture ban đầu. |
| `--mysql-runtime-recovery <route-directory>` | Dùng runtime cho đăng nhập, nghiệp vụ, snapshot và audit. Dùng `recovery.local.properties` khi mở tùy chọn này và chuyển factory đó chỉ cho bước nạp candidate. Endpoint của hai file phải khớp. |
| Foundation và `--mysql-test` / `--mysql-recovery` hiện có | Tiếp tục dùng `migration.local.properties` và lựa chọn cũ phục vụ phát triển. |

`MySqlConfig.loadRuntime()` và `loadRecovery()` nhận đường dẫn riêng qua thuộc tính `minefield.mysql.runtime.config` và `minefield.mysql.recovery.config`. File đặt `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_TEST_NAME`, `DB_USER`, `DB_PASSWORD`, chế độ TLS và timeout mili giây. `DB_CONNECT_TIMEOUT_MS` mặc định 5000, `DB_SOCKET_TIMEOUT_MS` mặc định 20000. Hai launcher hạn quyền dùng file cục bộ rõ ràng. Chỉ profile phát triển nhận `DB_*` từ môi trường theo cơ chế cũ. Không truyền mật khẩu làm tham số Java. Khởi động MySQL tường minh dừng lỗi nếu config, quyền hoặc READY sai. Launcher mặc định vẫn chọn SQLite trong 11A.5c.

Các JVM chạy recovery dùng chung một thư mục route cục bộ. Thư mục chứa mốc đổi đích, khóa liên JVM, audit journal và archive bảo vệ. Đặt file cấu hình, archive và route ngoài bộ phân phối, chỉ cho người vận hành được phép đọc theo ACL Windows. `.gitignore` bao phủ cấu hình cục bộ, archive và journal route. Đối chiếu thêm Git index và nội dung JAR trước khi chuẩn bị phát hành.

Các file mẫu dùng định dạng Java Properties. Nhập giá trị mật khẩu sau `DB_PASSWORD=` mà không thêm dấu nháy. Viết dấu gạch chéo ngược trong giá trị thành `\\` theo cú pháp Properties.

`MySqlConnectionFactory.open()` chuyển xác thực bằng `Properties` và `allowPublicKeyRetrieval=false`. SQL script yêu cầu TLS tại account. `REQUIRED` phù hợp với fixture loopback. Triển khai xác minh danh tính dùng `VERIFY_IDENTITY`, CA tin cậy trong truststore và SAN khớp `DB_HOST`. Bằng chứng TLS 1.3 của account cũ không dùng thay bằng chứng mới. VERIFY_IDENTITY cần kiểm bằng certificate phù hợp.

| Điểm vào mã nguồn | Tham số, kết quả và quan hệ gọi |
|---|---|
| `Main.main(String[])` | Chọn launcher. Nhánh kiểm READY trả kết quả console, nhánh GameFrame tải preset sau `verifyReady()` và dựng UI trên EDT. |
| `MySqlConfig.loadRuntime()` / `loadRecovery()` | Đọc file theo thuộc tính JVM, trả cấu hình role, hai catalog cố định và timeout. File hoặc thuộc tính sai làm khởi động dừng ở bước cấu hình. |
| `MySqlConnectionFactory.recovery(config, schema)` | Kiểm profile và catalog được phép, trả factory dùng tên catalog cụ thể. `open()` trả kết nối đặt timezone và transaction isolation theo các thiết lập JDBC hiện hành. |
| `MySqlMigration.verifyReady()` | Mở JDBC, giữ khóa migration trong lúc đọc metadata và journal, ném lỗi khi bất kỳ checkpoint hoặc định nghĩa nào sai. `initialize()` chỉ nhận profile operator. |
| `MySqlRecoveryRoute(config, recoveryProfile, directory, initial, alternate)` | Xác nhận hai profile dùng chung endpoint, khóa và kiểm route, trả điều phối cho mọi DAO trong launcher recovery. `candidateWriter()` trả factory có account nạp và catalog inactive. |
| `MySqlRecoveryService.restore(session, snapshot, reason)` | Xác minh ADMIN, archive và lý do, giữ maintenance, gọi `candidateWriter()` và nạp có đối chiếu. Ghi audit trên catalog cũ, công bố route mới và trả route cùng archive bảo vệ. |

## Kiểm thử và điểm tiếp tục

`MySqlDeploymentAccountsIT.rejectsOperationsOutsideDeploymentGrants` kiểm DDL, truy cập ngoài phạm vi và sửa/xóa audit. `verifiesRuntimePrivilegesAndRecoversViaDedicatedWriter` nhận `-Dminefield.deployment.fixture=<ảnh SQLite fixture>` và `-Dminefield.deployment.it=true`. Chạy qua `mvn -Pmysql-it -Dtest=MySqlDeploymentAccountsIT test` với hai thuộc tính đó. Ca dùng fixture 351 dòng, đọc schema 11A.5a để tạo archive, nạp và ghi vào cặp mới bằng hai account thật. Hai trigger xếp hạng từ chối UPDATE với mã trạng thái 45000. Ca thử kiểm dấu loại bằng cách đặt giá trị trong transaction rồi rollback. Ca thử tiếp tục qua đăng ký, Daily, quyền Admin, khóa người dùng, backup, nạp và đối chiếu candidate, bảo toàn catalog cũ và thu hồi phiên. Cặp fixture cần ở baseline hoặc đúng dữ liệu archive khi nạp. Các lượt đã ghi dữ liệu được giữ làm bằng chứng.

Hồ sơ 11A.5a/11A.5b được dùng lại cho migration và phục hồi tại các biên lỗi. 11A.5c đã xác minh trực tiếp trên 3306 hai profile hạn quyền, maintenance liên JVM, GameFrame và route sau mở lại JVM. Quyền đã nghiệm thu áp dụng cho hai fixture local. Triển khai chính thức và thử `VERIFY_IDENTITY` với CA/SAN phù hợp thuộc 11A.6. [Biên bản](test-results.md#11a5c--deployment-accounts).
