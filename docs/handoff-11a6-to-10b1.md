# Bàn giao 11A.6 → 10B.1 · Minefield Adventure

**MySQL 0.8.0 đã nghiệm thu ngày 01/12/2026.** Hồ sơ này dành cho New Chat dùng Astra High ở **10B.1 – Independent Final Audit**. Đây là điểm dừng của 11A.6. Dùng đúng artifact và baseline bên dưới để bắt đầu kiểm toán độc lập.

## Đề tài và mốc hoàn thành

Workspace duy nhất là `D:\MinefieldAdventure-MySQL`. Minefield Adventure là game Dò mìn 2D desktop Windows. Công nghệ gồm Java 17, Swing/Graphics2D, FlatLaf, Java Sound, JDBC, MySQL Community 8.0.46, Connector/J 9.7.0, Maven, Eclipse/m2e và JUnit 5. MVC → Service → DAO. Engine, Solver và Adventure giữ logic gameplay độc lập với Swing và JDBC. UI cập nhật trên EDT, tác vụ dài dùng worker. Đọc [quy ước](../AGENTS.md), [đặc tả](../MASTER_PROMPT.md), [trạng thái](../PROJECT_STATUS.md), [kiến trúc](architecture.md) và [bản đồ mã](source-code-guide.md).

- Giai đoạn 1–9 và 10A đã hoàn thành. Nền phát hành trước chuyển đổi là SQLite 0.7.0. Các ảnh và artifact cũ cần bảo toàn.
- 11A.1 kiểm kê ứng dụng và dữ liệu. 11A.2 cung cấp profile JDBC, V001 và runner kiểm metadata. 11A.3a tích hợp Account và Gameplay, 11A.3b tích hợp Adventure, Economy và Progression, 11A.3c tích hợp Analytics, Administration, CSV và Swing.
- 11A.4 đã đối chiếu 29 nhóm transaction và sửa tám phát hiện. 11A.5a nghiệm thu import trên staging, 11A.5b nghiệm thu archive MySQL, restore, recovery và maintenance, 11A.5c nghiệm thu account triển khai quyền tối thiểu.
- 11A.6 chuyển mặc định sang MySQL, kiểm kiến trúc phát hành trên 3306, giữ hồ sơ ngoài artifact, đóng gói 0.8.0, đồng bộ nhãn mật khẩu và tách bootstrap Admin ra lệnh triển khai. Bản nộp 1.0.0 thuộc lộ trình sau 10B.

## Catalog, tài khoản và quyền

Bằng chứng chấp thuận phát hành dùng MySQL 8.0.46 tại `127.0.0.1:3306`. Cổng 33317 dùng bổ sung thử lỗi, cổng 33531 dùng kiểm bootstrap, grant và mở artifact với dữ liệu cô lập. Trước phép thử ghi, xác nhận đúng fixture, hostname, cổng, `CURRENT_USER()` và hợp đồng dữ liệu.

| Catalog | Mục đích |
|---|---|
| `minefield_adventure` | Catalog phục vụ ban đầu của 0.8.0. V001 READY, seed và hồ sơ do người vận hành tạo. |
| `minefield_adventure_restore_release_candidate` | Ứng viên V001 READY phục vụ restore phát hành. Ghi đích khi phục hồi bằng profile recovery. |
| `minefield_adventure_deploy` | Metadata readiness. Hai view 11A.5c, hai view 11A.6 và các routine JSON tương ứng. Có procedure `register_release_player`. Dữ liệu gameplay nằm ở các catalog nghiệp vụ. |
| `minefield_adventure_test` | Fixture tích hợp nền; demo và dữ liệu thử không được nhập vào cặp release. |
| `minefield_adventure_stage`, `minefield_adventure_stage_fixture` | Diễn tập chuyển SQLite, đối chiếu dữ liệu ứng dụng và fixture. |
| `minefield_adventure_restore_test`, `minefield_adventure_restore_candidate` | Các ca Backup/Restore, recovery và lỗi liên JVM của 11A.5b. |
| `minefield_adventure_restore_lp_test`, `minefield_adventure_restore_lp_candidate` | Kiểm quyền tối thiểu, Swing PLAYER/ADMIN và restore với dữ liệu trên fixture 11A.5c. |

| Danh tính SQL tại `127.0.0.1` | Hợp đồng |
|---|---|
| `minefield_release_app` | 54 dòng `SHOW GRANTS` sau hardening. Trên `users` chỉ SELECT và UPDATE `locked`, `password_hash`. Đăng ký qua EXECUTE procedure chỉ tạo PLAYER. DML còn lại theo bảng/cột, audit insert và metadata select. |
| `minefield_release_recover` | 29 dòng gồm `USAGE`. DML và quyền khóa cần dùng chỉ trên candidate, select view metadata. Không nạp vào catalog ban đầu, không sửa audit hoặc đổi kết quả theo cách trái quyền. |
| `minefield_dev` | Runner V001 và DEFINER được phép, giới hạn quyền quản trị theo schema. Các lệnh root chỉ do người vận hành chạy trong Workbench theo script chỉ định. |
| `minefield_app`, `minefield_recover` | Hai account kiểm chứng 11A.5c, dùng riêng cho hai fixture least privilege. |

Các phiên release dùng TLS 1.3 với chế độ `REQUIRED` qua loopback. Profile JDBC nằm ngoài gói trong `%LOCALAPPDATA%\MinefieldAdventure\mysql`. Hai file có ACL bảo vệ, gồm ba mục tường minh cho tài khoản Windows vận hành, SYSTEM và Administrators. `Main.main` không tham số gọi `MySqlConfig.releaseHome`, dựng `MySqlRecoveryRoute`, kiểm READY và quyền hiệu dụng qua `MySqlMigration.verifyReady` và `MySqlConnectionFactory.verifyReleaseAccountGrants` rồi mở GameFrame. Route dùng runtime cho DAO và writer recovery cho candidate. Launcher dừng nếu thiếu cấu hình, schema hoặc grant đúng, không fallback SQLite. [Ma trận grant và lệnh Workbench](mysql-deployment-accounts.md) · [Kiến trúc triển khai release](mysql-release-0.8.0.md).

## Bootstrap Admin và đăng ký PLAYER

- Màn hình công khai có đăng nhập chung, đăng ký PLAYER và Guest. `AdminBootstrap` là lớp console riêng trong cùng JAR. Nó nhập mật khẩu SQL và mật khẩu game không hiện ký tự, xác thực `minefield_dev@127.0.0.1`, kiểm V001 và chỉ chọn catalog ban đầu trong CLI.
- `AccountService.bootstrapFirstAdmin` kiểm factory, `CURRENT_USER()` và catalog, giữ `GET_LOCK` theo schema rồi kiểm có Admin bên trong giao dịch. Việc chèn user, profile và settings cùng commit. Admin đã tồn tại, kể cả bị khóa, chặn lượt bootstrap sau. API đăng ký công khai từ chối yêu cầu tạo Admin. Hai JVM thật đã xác nhận một người thắng và một người bị từ chối trên fixture.
- Procedure `minefield_adventure_deploy.register_release_player` dùng DEFINER `minefield_dev@127.0.0.1`, `SQL SECURITY DEFINER`, `MODIFIES SQL DATA`. Ba tham số IN nhận catalog, username và digest, không nhận role. Hai nhánh SQL cố định chỉ chèn `PLAYER`, catalog khác bị từ chối. `AccountDao.createReleasePlayer` nhận generated ID từ procedure rồi chèn profile/settings trong transaction của Service. Runtime mất INSERT trên bảng `users` và UPDATE cột `role`. Giữ ACL của credential SQL vì hai cột cập nhật hợp lệ vẫn thuộc ranh giới tin cậy của ứng dụng. [Script hardening](../scripts/install-11a6-admin-bootstrap.sql) · [Lệnh tạo Admin đầu tiên](mysql-release-0.8.0.md#khởi-tạo-quản-trị-viên-đầu-tiên).

## V001, dữ liệu và điểm đọc mã

- `MySqlFoundation` là CLI migration riêng. `MySqlMigration.initialize` giữ named lock theo schema, ghi `STARTED`, thực thi DDL và kiểm khớp định nghĩa trước khi ghi `DONE`. MySQL DDL có implicit commit. Hai catalog release có 26 `DONE`, 24 bảng, 1 view analytics `INVOKER`, bốn trigger có đúng thân, timing, event, bảng và DEFINER. Chỉ xác minh runtime, không tự migrate bằng runtime.
- Hai view `release_v001_objects` và `release_v001_triggers` trả 29 đối tượng và bốn trigger mỗi catalog. Hai hàm JSON không tham số, `READS SQL DATA`, `SQL SECURITY DEFINER` và chỉ đọc metadata của đúng cặp release. Runtime/recovery được SELECT view, gọi trực tiếp hàm bị từ chối. [V001 và checksum](mysql-foundation.md).
- 11A.5a dùng `SqliteMigrationSource`, `MySqlDataMapping` và `MySqlDataMigration.run` để đọc từ ảnh, dry run, nạp theo đồ thị FK và đối chiếu trong transaction trước khi xác nhận. Giữ ID, sequence, JSON, phiên bản luật, dấu loại xếp hạng, audit, balance và receipt. SQLite V001–V010, SQLite JDBC và `DatabaseArchive` được giữ cho đọc nguồn, migration, tương thích và hồi quy tường minh. [Import và bảo toàn](mysql-data-migration.md).

| Tầng | Điểm rà soát |
|---|---|
| DAO danh tính và cấu hình | `AccountDao`, `DifficultyDao` |
| DAO gameplay và Campaign | `GameDao`, `AdventureDao`, `CampaignDao`, `AdventureAdminDao` |
| DAO economy, tiến trình, thống kê | `EconomyDao`, `ProgressionDao`, `StatisticsDao`, `LeaderboardDao` |
| DAO quản trị | `AdminDao`, `AdminHistoryDao`, `ContentAdminDao` |
| Service nghiệp vụ | `AccountService`, `GameService`, `ShopService`, `ProgressionService`, `StatisticsService`, `LeaderboardService`, `AdminService`, `DataAdminService`, `AdventureAdminService`, `ContentAdminService`, `AdminCsvService` |
| Backup/runtime | `MySqlRecoveryService`, `MySqlBackupArchive`, `MySqlRecoveryRoute`, `DatabaseGate`, `MySqlConnectionFactory`, `MySqlConfig`. `BackupRestoreService` thuộc tuyến SQLite cũ. |
| UI và bootstrap | `Main`, `GameFrame`, `AccountPanel.enroll`, `AdminBackupPanel`, `AdminBootstrap`. Đăng nhập dùng chung. Nhãn `passwordNew` áp dụng vi/en cho đăng ký, đổi mật khẩu và console vận hành. `AccountService.bootstrapFirstAdmin` kiểm đúng SQL operator, khóa schema và từ chối khi đã có Admin. |

## Transaction, đồng thời và recovery

Luồng ghi `AccountService.confirmedWrite` dùng một Connection, READ COMMITTED, khóa actor rồi kiểm session/phiên bản route và quyền Service trước thao tác. DAO dùng cùng kết nối tới COMMIT. Truy vấn nhiều bảng dùng snapshot nhất quán khi cần. Khóa player/admin theo ID tăng dần khi đổi trạng thái tài khoản. Gameplay khóa actor → game session → journal/slot → tiến trình/phần thưởng. Mua lấy actor → khóa chia sẻ `shop_items` → số dư → kho → receipt. Admin sửa giá lấy khóa ghi trên cùng hàng catalog. Adventure publish khóa hàng đại diện rồi xác minh bản nháp và phiên bản trước sửa. [Ma trận 29 nhóm](mysql-consistency-audit.md#ranh-giới-giao-dịch).

Khi mất ACK, mở kết nối mới dưới lease và so receipt theo đúng chủ và payload. Khóa idempotency gồm UUID giao dịch mua và lượt dùng, UUID ván và revision CAS, `(user_id,event_key)` reward cùng số Gold/XP, audit ID cho CSV và phiên bản bản nháp. Kết quả chưa xác minh vẫn ở trạng thái chưa rõ, không phản hồi thành công hoặc cấp lại thưởng. Lỗi đóng Connection sau commit không phủ nhận kết quả đã kiểm. [Unknown commit và thứ tự khóa](mysql-consistency-audit.md).

11A.4 sửa tám vấn đề gồm ACK mất sau COMMIT, CSV xóa file dù audit đã commit, Campaign ghép sai map và bản active, ghi đè nội dung chương từ biểu mẫu cũ, cue thắng trước commit, lỗi close che kết quả, ảnh chụp Gold/XP không cùng thời điểm và snapshot/journal lệch. Chi tiết ca đỏ, sửa và ca xanh nằm trong [biên bản 11A.4](handoff-11a4-to-11a5.md) và [kiểm toán transaction](mysql-consistency-audit.md).

`MySqlBackupArchive` tạo snapshot InnoDB, archive `.mfmysql` gồm manifest và payload có SHA-256, kiểm V001 và allowlist nguồn. 0.8.0 đọc lại archive MySQL 0.7.0 cùng định dạng. `MySqlRecoveryService.restore` kiểm lại ADMIN và archive, giữ maintenance độc quyền, tạo backup bảo vệ, nạp candidate, đối soát dữ liệu và audit, sau đó mới đổi route nguyên tử. Lease JDBC tồn tại đến khi đóng Connection, gồm đối soát COMMIT. Phiên cũ hết hiệu lực theo generation. Journal PREPARED/COMMITTED/FAILED hỗ trợ phục hồi và truy vết. Catalog ban đầu vẫn giữ nguyên sau cutover. [Quy trình restore và ranh giới sự cố](mysql-backup-restore.md).

## Bằng chứng và mục cần kiểm tiếp

- Baseline **94 ca JUnit MySQL riêng biệt** trên 3306. 11A.5 và 11A.6 có thêm harness vận hành, không đếm trùng với 94 ca. Seed recovery release đối chiếu 130 dòng/23 bảng, chặn JVM thứ hai và thử mở candidate bằng JVM mới trên route tạm. Fixture có Player/Admin kiểm GameFrame và Restore trên dữ liệu đại diện.
- Hồi quy bản cuối 213/213. Tập trung 12/12 gồm vi/en, đăng nhập Admin và Guest. MySQL 33531 cô lập đạt 1/1 `AdminBootstrapIT`, hai JVM và grant đã thu hẹp. Artifact JAR/EXE dùng fixture 33531 mở được GameFrame từ cwd khác. Eclipse/m2e 0 lỗi, 14 cảnh báo. [Bảng kết quả cuối](test-results.md#11a6--runtime-phát-hành) · [118 ca nền](mysql-consistency-audit.md#phân-loại-64-ca-nền-ngoài-bảng-11a3c).
- Cổng 3306 xác nhận mỗi catalog có 26 checkpoint đúng checksum và procedure khớp toàn bộ thân/lược đồ tham số. Workbench quản trị ghi 54 grant runtime và 29 grant recovery. Launcher final dưới tài khoản Windows vận hành kiểm grant hiệu dụng, READY, ACL và mở cả JAR lẫn EXE từ working directory khác. SHA-256 của hai lần chạy khớp artifact bên dưới. Log `.cache/11a6-bootstrap-final-3306.log`, `.cache/11a6-bootstrap-operator.log` và `.cache/11a6-bootstrap-artifact-security.log`. Ca từ chối DML và tranh bootstrap dùng fixture cô lập để giữ dữ liệu phát hành.
- Chỉ dùng hai ảnh SQLite và manifest qua đường dẫn đã xác nhận. Digest bốn schema 11A.5a đã đối chiếu. Demo lưu theo quy ước Git ignore, dùng fixture. Hai catalog phát hành giữ seed trong phép kiểm. Không đưa nội dung tài khoản, profile hay backup vào gói.
- Hạn chế hiện hành gồm `VERIFY_IDENTITY` đã kiểm nhánh từ chối nhưng cần CA/SAN để kiểm thành công, một lần đổi đích cho mỗi cặp, hướng dẫn portable Windows chưa chạy trên máy thứ hai. Hồi quy không thay thế phần nghe âm thanh trực tiếp, kiểm UX thực tế hoặc đối chiếu đầy đủ từng biến thể Desktop từ suite SQLite bằng backend MySQL.

## Build, chạy và điểm dừng

Chạy `mvn clean test` theo Java 17, sau đó `mvn clean package` theo thứ tự trên cùng nguồn và chỉ định đúng thư mục build riêng. Eclipse chọn Maven project, JavaSE-17, main `com.minefield.Main`. Artifact 0.8.0 mới ở `target/release-0.8.0-bootstrap`. Gói JAR cần thư mục `lib` bên cạnh. EXE trong `MinefieldAdventure/` cần nguyên app-image. Dùng `java -jar minefield-adventure.jar --mysql-release-check` để xác nhận READY và grant mới. Làm theo [cấu hình, ACL và cách build](mysql-release-0.8.0.md).

| Artifact | SHA-256 |
|---|---|
| `target/release-0.8.0-bootstrap/minefield-adventure.jar` | `7db9b1faacae41911545d9a452a12d1e14fa7852d4d19d5c7d4a8ccc72a0376b` |
| `target/release-0.8.0-bootstrap/MinefieldAdventure/MinefieldAdventure.exe` | `0501d7078548c107c6ca64447c8fc0a88fb1b311bd971c8b9775b13d9eabad5d` |

10B.1 mở kiểm toán độc lập bằng New Chat. Đối chiếu yêu cầu và hợp đồng có thể tái hiện, ưu tiên bảo mật quyền và secret, migration và restore, transaction/lock/unknown commit, độ tin cậy giao diện, tính đầy đủ nghiệp vụ, khả năng triển khai, hiệu năng và giấy phép. Các phép thử ghi hoặc phá hủy chỉ dùng fixture đã được phép. Bảo toàn V001/checksum, artifact trước, audit/receipt, SQLite nguồn, cấu hình tài khoản và route phục vụ. Không dùng quyền cao hơn để làm test runtime đạt, không fallback SQLite và không restore vào catalog đang phục vụ.

Khi bàn giao sang 10B.2, cần biên bản phát hiện có độ nghiêm trọng, cách tái hiện, log hoặc tham chiếu mã, tác động và ca xác minh sau sửa. Chỉ rõ phát hiện đã chấp nhận, phần thiếu bằng chứng và ưu tiên sửa. Chốt baseline và điều kiện nghiệm thu lại trước khi đổi mã ở 10B.2.
