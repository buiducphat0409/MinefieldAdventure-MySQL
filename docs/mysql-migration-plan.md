# Lộ trình chuyển đổi và tiêu chí nghiệm thu

## 11A.6 · Runtime phát hành

MySQL 0.8.0 đã nghiệm thu ngày 01/12/2026 trên 3306. `minefield_adventure` là catalog ban đầu, với candidate riêng. JAR và EXE đã kiểm bằng profile AppData có ACL bảo vệ. Bootstrap Admin dùng operator riêng, còn runtime đăng ký qua procedure chỉ ghi PLAYER. Điểm dừng là 10B.1. [Triển khai](mysql-release-0.8.0.md) · [Hồ sơ bàn giao](handoff-11a6-to-10b1.md).

## 11A.5c · Tài khoản triển khai

Đã nghiệm thu tách profile runtime, migration và candidate restore trên hai fixture V001 cổng 3306. Bàn giao sang 11A.6 để triển khai launcher phát hành, cấu hình catalog chính và xác minh danh tính server. [Ma trận quyền và kết quả](mysql-deployment-accounts.md).

## Triển khai 11A.5b

Snapshot JDBC và archive dữ liệu kiểu V001 đã thay thao tác chạy dump SQL trong ứng dụng. Điều phối recovery dùng catalog độc lập và route local bền vững. [Thiết kế hiện tại](mysql-backup-restore.md).

## Triển khai 11A.5a

CLI dùng một transaction InnoDB cho 23 bảng, với checkpoint COMMIT và trạng thái đối soát từ ảnh nguồn. Seed và trường hợp Campaign khởi tạo muộn của ảnh 11A.1 có chính sách riêng. Các mục kế hoạch cũ bên dưới ghi hướng đánh giá trước triển khai. [Quy trình hiện hành](mysql-data-migration.md).

Ngày 30/11/2026, 11A.5a đã nghiệm thu cả hai schema staging trên cổng 3306, gồm import, validate, phục hồi sau gián đoạn và xác nhận tài khoản demo. Điểm bàn giao là 11A.5b – MySQL Backup/Restore, Recovery và Admin Integration. [Biên bản nghiệm thu](test-results.md#xác-nhận-11a5a-trên-cổng-3306--30112026).

## Bàn giao sau kiểm toán 11A.4

V001 cung cấp đủ receipt và index cho các luồng hiện tại. Trước khi chuyển dữ liệu hoặc restore ở 11A.5 cần giữ đúng UUID, decision ID, version, revision, thứ tự journal và event_key đã kiểm. [Ma trận và bằng chứng](mysql-consistency-audit.md).

## Bàn giao lộ trình sau 11A.3c

Analytics, Leaderboard, History và Admin có tuyến MySQL trên V001. GameFrame dùng `--mysql-test` để kiểm chứng. Kiểm toán độc lập transaction thuộc 11A.4. Backup/Restore và nhập dữ liệu thuộc 11A.5. [Rà 13 DAO và 12 Service](mysql-analytics-administration.md#rà-13-dao-và-12-service-của-11a1).

## Phạm vi 11A.3b

Adventure, Campaign, Shop và Progression chạy cùng luồng MySQL với Account và gameplay. Điểm tiếp theo là 11A.3c – Analytics và Administration. [Luồng giao dịch](mysql-adventure-economy-progression.md).

## Phạm vi 11A.3a

11A.3a đã đạt 26 ca MySQL và bộ hồi quy nền. Lưu ván và tài khoản chạy trong tuyến MySQL chọn tường minh. Điểm tiếp tục 11A.3b nối lại luồng kết quả, kho và tiến trình trong cùng giao dịch. [Các điểm đang chờ](mysql-account-gameplay.md).

## Nhật ký triển khai 11A.2

MySQL V001 chạy qua CLI riêng. Schema test đạt 11/11 ca tích hợp trên cổng 3306. Sau khi quản trị viên chạy script trigger cho schema chính, CLI xác minh cả hai schema READY với 26 checkpoint DONE. Điểm bàn giao là 11A.3a – Account và Gameplay Persistence. [Bằng chứng](test-results.md) · [Quy trình triển khai](mysql-foundation.md).

## Bảo toàn ngày 27/11/2026

D:/MinefieldAdventure là bản dự phòng SQLite 0.7.0. git ls-files ban đầu không có file đã track; toàn bộ 219 file được phép theo dõi đã được sao chép và so SHA-256 từng file. D:/MinefieldAdventure-MySQL dùng Git mới, chưa có commit/remote. Loại .git, target, data, cấu hình IDE cục bộ và hồ sơ mật khẩu khi sao chép. Ổ D còn khoảng 469 GiB lúc chuẩn bị. Workspace này chỉ phân tích. Tại thời điểm khảo sát không có minefield.db ở %LOCALAPPDATA%/MinefieldAdventure, tìm thấy một DB demo trong data/. Không thấy WAL/SHM tại đó; có file .lck.

Thư mục bảo toàn D:/MinefieldAdventure-SQLite-0.7.0-11A1 nằm ngoài Maven target. source.tar có đủ 219 file, đã đọc lại từng entry và đối chiếu với nguồn. release-0.7.0 có đủ 493 file so SHA-256 với bản gốc, gồm runtime, lib, license và bằng chứng kiểm thử. Các bản release-0.5.0 và release-0.6.0 vẫn ở target gốc. Hồ sơ DEMO_ACCOUNTS.local.md của SQLite tiếp tục ở workspace SQLite, thuộc Git ignore. Backup và hồ sơ xác thực cần được bảo quản riêng, ngoài Git và artifact.

Đã chạy DatabaseArchive.backup rồi stage bằng Java của bản phát hành trên demo, đối chiếu số hàng tất cả 23 bảng, integrity_check và foreign_key_check. File demo ban đầu giữ cùng SHA-256 sau backup. SHA-256 của ảnh VACUUM INTO là 5584da0939f77e9a14e803318e193fc84e205533a936f486de38cd3ea175bc8d. File SHA256SUMS.txt cạnh source.tar liệt kê toàn bộ release, archive nguồn và cặp DB/metadata. Khôi phục mã bằng tar -xf vào thư mục mới. Khởi chạy EXE trong thư mục app-image đầy đủ, kiểm hash trước khi dùng. Khôi phục dữ liệu qua màn Admin 0.7.0 theo docs/backup-restore.md bằng cặp .db/.db.json, thử trên thư mục dữ liệu cô lập trước. Khi cần đối chiếu chỉ đọc bản gốc. Các bản sao hiện trên cùng ổ D, bảo vệ trước clean/ghi đè chứ không bảo vệ hỏng ổ vật lý.

## Kiến trúc và migration

Giữ MVC, Swing, Engine/Solver và Adventure. Thay Database.open bằng ConnectionFactory dùng DriverManager, PreparedStatement, try-with-resources; một connection mỗi thao tác Service, chuyển xuống DAO. Desktop có ít worker, đo thời gian kết nối trước khi cân nhắc pool. Ngắt kết nối báo lỗi có ngữ cảnh và xử lý trạng thái commit chưa biết theo phân tích giao dịch. Không tự chuyển sang SQLite.

Chọn baseline MySQL theo V010 và lịch sử MySQL độc lập. Dịch tuần tự mười migration giúp mô phỏng upgrade SQLite nhưng buộc tái hiện mười bước DDL/backfill mà mọi DB MySQL mới đều chưa có dữ liệu cũ. Giữ SQL SQLite làm oracle, đặc biệt V003 dữ liệu Campaign, V006 tính hợp lệ hạng, V007 audit, V008 version, V009 snapshot rule và V010 kết quả audit. Nguồn cũ hơn V010 nâng trong staging SQLite trước import.

Thêm bảng schema_history (version, checksum SHA-256 script, step, trạng thái, thời gian, app version). Lấy GET_LOCK có tên theo server/schema trên connection chuyên dụng trước khi đọc history. Ưu thế so với khóa hàng là bảo vệ cả schema mới chưa có bảng metadata và không bị DDL implicit commit giải phóng. Kiểm kết quả 1, timeout/hết kết nối dừng startup. Chỉ migrator giữ DDL. Từng bước ghi started, chạy một DDL xác định, kiểm INFORMATION_SCHEMA gồm FK/index/trigger/CHECK, rồi ghi done. Nếu chết giữa DDL và done, so fingerprint mong đợi rồi đánh dấu hoặc báo drift; IF NOT EXISTS riêng lẻ chưa đủ. Dữ liệu seed theo khóa tự nhiên và checksum, DML trong transaction riêng. Chỉ ghi applied cuối sau khi đối chiếu mọi object và catalog, release lock trong finally. Runtime từ chối dirty/newer version. Trước upgrade có logical backup; rollback DDL bằng đổi lại schema đã xác minh.

## Di chuyển dữ liệu

Trên bản sao V010, thu digest, schema, số hàng, min/max, NULL, định dạng UUID, JSON, timestamp, độ dài khóa và kích thước snapshot lớn nhất. Dry run báo bảng/PK và nguyên nhân (ẩn digest mật khẩu/nội dung cá nhân). Tạo schema staging rỗng, tạo DDL trước, import catalog lấy từ nguồn thay vì seed đè lên catalog do Admin sửa. Viết batch theo PK. Lưu run-id, fingerprint nguồn và checkpoint sau commit. Lần chạy lại chỉ tiếp tục cùng fingerprint, đối chiếu hàng đã nhập, nếu khác thì dừng. Không gọi service gameplay trong import.

Thứ tự hợp lệ theo FK V010: users, game_modes, difficulty_levels, adventure_worlds, items, achievements, missions → user_profiles, user_settings, admin_logs, daily_challenges, shop_items → adventure_levels → game_sessions, user_level_progress → game_moves, saved_games, item_usage_logs. user_inventory, transactions, user_achievements, user_missions và reward_claims đưa vào sau các bảng cha tương ứng. Giữ FK hoạt động. Import id tường minh; đặt lại AUTO_INCREMENT trên max(id). Mang theo rowid nguồn cho các bảng cần thứ tự chèn ổn định. Giữ nguyên chuỗi PBKDF2 (gồm salt/tham số), vai trò, khóa tài khoản, giá giao dịch lịch sử, version layout, reward key, seq, tính hợp lệ. Không phục hồi timer Daily/Time Attack.

Đối chiếu count và digest có thứ tự PK từng bảng, anti-join orphan từng FK, tổng Gold/XP và inventory theo user, duplicate event và snapshot hash. Kiểm bằng đăng nhập Player/Admin, phát Replay, load, claim lặp, leaderboard cùng dữ liệu. Demo hiện có hai user, game_sessions, game_moves và adventure_levels đều rỗng. Trước nghiệm thu cần bản demo thử có giao dịch cuối ván, kho, audit, nhiều phiên bản và Save/Replay. Chỉ chuyển đích sau đối chiếu; giữ SQLite để quay lui. Khi đích đã có ghi mới, phải đóng ghi và đối soát delta trước bất kỳ lần quay lui.

## Backup và Restore

Ưu tiên mysqldump 8.0.46 --single-transaction --quick --no-tablespaces --set-gtid-purged=OFF --triggers --hex-blob --default-character-set=utf8mb4, chọn một schema InnoDB. Chặn DDL trong lúc dump, cho phép DML, kiểm exit code và stderr; manifest ghi phiên bản app/server/schema, hash dump, thời gian và charset. Backup account cần SELECT, TRIGGER, SHOW VIEW nếu có view; kiểm grants tối thiểu thật. Đánh giá Shell util.dumpSchemas/util.loadDump khi cần tách chunk, song song, resume; kiểm compatibility và quyền Shell riêng. Logical export tự viết đòi tái tạo toàn bộ trigger/DDL và ảnh nhất quán, chi phí kiểm chứng cao hơn.

Restore vào schema staging riêng từ dump một schema không có USE/CREATE DATABASE cố định; kiểm định danh, DEFINER, hash và version trước load. Kiểm FK, counts, trigger, số dư, replay và login. Duy trì Maintenance/generation bên ngoài schema: mọi JVM ngừng nhận ghi, đợi transaction đang mở, chụp bản bảo vệ, ghi PREPARED vào audit vận hành ngoài đích, chuyển cấu hình cùng thế hệ, đóng connection cũ, khởi động lại và thu hồi phiên. Với nhiều JVM cần cơ chế fence kiểm tra generation trước ghi. Chỉ mở truy cập sau hậu kiểm và COMMITTED. Import lỗi/hỏng/không tương thích giữ schema cũ phục vụ; lỗi sau cutover quay về bản bảo vệ trong cửa sổ đóng ghi và ghi FAILED. Thử restore ngắt giữa chừng, dump bị cắt, FK lỗi, JVM cũ còn sống.

## Chia phiên và kiểm thử

| Phiên | Độ phức tạp | Phạm vi chính | Phụ thuộc và điều kiện ra |
|---|---|---|---|
| 11A.2 | Cao | pom, Database/Gate, Main, config, baseline/history/seed, DatabaseTest | Có schema thử và JDBC account; hai JVM khởi tạo, restart DDL, đúng catalog và metadata |
| 11A.3a | Cao | AccountDao, GameDao, DifficultyDao, AccountService/GameService, lưu/Replay | Sau 11A.2; quyền, Daily duy nhất, revision, round-trip |
| 11A.3b | Rất cao | AdventureDao, CampaignDao, EconomyDao, ProgressionDao, Writer, Shop/ProgressionService | Sau 3a; bảo toàn 30 màn, sổ kho/Gold/XP và idempotency |
| 11A.3c | Cao | Statistics/Leaderboard, Admin/History, AdventureAdmin/ContentAdmin DAO, service và CSV | Sau 3a/b; kiểm bộ lọc, tie-breaker, quyền, snapshot rule, audit và bản màn |
| 11A.4 | Rất cao | Tất cả writer và integration test đa kết nối | Sau 3a–c; ép tranh chấp, rollback, deadlock và mất ACK commit. Transaction phải đúng ngay khi port từng DAO |
| 11A.5 | Rất cao | Công cụ import/dry run, DatabaseArchive, BackupRestoreService và AdminBackupPanel | Sau 4; restore staging, đối chiếu bản demo đủ dữ liệu, diễn tập quay lui |
| 11A.6 | Cao | Maven, Eclipse, tài liệu, scripts/package-windows, smoke Swing/JAR/EXE | Sau 5; máy demo cài mới, Player/Admin, 0.8.0 với driver/giấy phép/cấu hình mẫu bên ngoài |
| 10B.1 → 10B.4 | Theo kết quả rà soát | Rà soát độc lập, sửa/tối ưu, README/ERD, nghiệm thu | Sau 0.8.0; bản nộp cuối 1.0.0 dùng MySQL |

Đề xuất 12 ca tích hợp mới: (1) TLS sai CA, (2) sai quyền runtime DDL, (3) hai migrator, (4) mất kết nối sau DDL, (5) lệch checksum, (6) unique có điều kiện và NULL, (7) deadlock có receipt, (8) mất ACK sau commit, (9) collision collation lúc import, (10) round-trip snapshot lớn, (11) restore staging gián đoạn, (12) fence JVM cũ. Danh sách 84+118 ca nền ở audit. Profile Maven mysql-it phải fail rõ nếu server/quyền thiếu. Provisioner cấp schema duy nhất mf_it_<uuid> trên instance riêng, runner chỉ nhận grants ở schema đó. Dọn qua provisioner kiểm host, tên chính xác và nonce sở hữu trước DROP. Test phá hủy tuần tự trong từng schema, song song chỉ giữa các schema riêng; test race dùng hai connection/JVM cùng fixture. Bảo toàn artifact ngoài target trước clean.

Bàn giao V001 yêu cầu cả test và main đạt READY. Sau 11A.2, bắt đầu 11A.3a theo bảng trên. Launcher Swing của bản 0.7.0 tiếp tục dùng SQLite trong giai đoạn chuyển DAO.
