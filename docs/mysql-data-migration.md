# Chuyển dữ liệu SQLite V010 sang MySQL V001

## Phạm vi phát hành 11A.6

Các report, ảnh và fixture 11A.5a được giữ làm bằng chứng. Import catalog chính cần kế hoạch riêng với kiểm xung đột, backup và xác nhận vận hành. [Kiến trúc phát hành](mysql-release-0.8.0.md).

## Quyền tại 11A.5c

Import SQLite và migration tiếp tục thuộc profile operator. Fixture 351 dòng đã nghiệm thu là nguồn chỉ đọc cho thử quyền với cặp catalog triển khai mới. [Phạm vi](mysql-deployment-accounts.md).

## Nguồn và phạm vi

Ảnh khảo sát là `D:\MinefieldAdventure-SQLite-0.7.0-11A1\minefield-20261126-174139-803-b3e86f1f.db`. Đây là bản sao `VACUUM INTO` của dữ liệu demo SQLite, xác định qua biên bản 11A.1, cặp manifest và `SHA256SUMS.txt`. Kích thước 303104 byte. SHA-256 ảnh là `5584da0939f77e9a14e803318e193fc84e205533a936f486de38cd3ea175bc8d`. SHA-256 manifest là `dba55386eb9e401fabb54da9730f0ee3cdb0b04d3711605eab7c135a4b1cad96`. Manifest ghi ứng dụng 0.7.0 và schema 10. Kiểm tra độc lập và JDBC đều cho `integrity_check=ok`, `foreign_key_check` rỗng và không có sidecar. Journal của ảnh là DELETE. Cấu hình và dữ liệu demo đang hoạt động thuộc tuyến riêng của bản SQLite. Schema test MySQL có demo và fixture 11A.4 của chính nó.

`data-inspect` xuất số dòng, loại cột, NULL quan sát, khóa chính, khóa ngoại, giá trị mặc định, min/max khóa số và SHA-256. Báo cáo toàn bộ metadata do lệnh tạo có ở `.cache/11a5a-inspect.txt` trên máy kiểm chứng. CLI không xuất username, hồ sơ, snapshot, hash mật khẩu hay salt.

| Bảng | Nguồn 11A.1 | Loại dữ liệu |
|---|---:|---|
| users | 2 | Hai vai trò demo |
| user_profiles | 2 | Hồ sơ và số dư |
| user_settings | 0 | Cài đặt |
| game_modes | 7 | Seed |
| difficulty_levels | 4 | Seed |
| adventure_worlds | 0 | Campaign khởi tạo khi dùng Service SQLite |
| admin_logs | 0 | Audit |
| adventure_levels | 0 | Campaign khởi tạo khi dùng Service SQLite |
| daily_challenges | 0 | Lịch Daily |
| game_sessions | 0 | Lịch sử ván |
| game_moves | 0 | Journal |
| saved_games | 0 | Snapshot |
| user_level_progress | 0 | Campaign theo người chơi |
| items | 8 | Seed |
| shop_items | 8 | Seed |
| user_inventory | 0 | Kho |
| transactions | 0 | Ledger mua |
| item_usage_logs | 0 | Nhật ký vật phẩm |
| achievements | 55 | Seed |
| user_achievements | 2 | Tiến trình phát sinh |
| missions | 13 | Seed |
| user_missions | 12 | Nhiệm vụ đã gán |
| reward_claims | 0 | Biên nhận |
| **Tổng** | **113** | 95 dòng danh mục, 18 dòng tài khoản hoặc tiến trình |

Fixture nghiệm thu lưu riêng dưới workspace. `MigrationBusinessFixture` tạo hồ sơ tiếng Việt có ký tự bốn byte, ba ván thắng, ván thua, bỏ cuộc, slot đang chơi, Daily, Adventure, biên nhận, giao dịch mua, lượt dùng vật phẩm, sửa catalog và publish màn mới qua API thật. Các ca âm tính tạo dữ liệu trực tiếp trong DB tạm và dùng riêng để kiểm ràng buộc.

## Vận hành bằng Java 17

Chạy ở gốc dự án để đọc `config/migration.local.properties`. Dùng thư mục `lib` cạnh JAR. Thay `<ảnh>`, `<sha>` và `<plan>` bằng đường dẫn và hai giá trị của đúng lượt Dry Run.

```powershell
$cp = 'target/minefield-adventure.jar;target/lib/*'
java -cp $cp com.minefield.database.MySqlFoundation data-inspect '<ảnh>'
java -cp $cp com.minefield.database.MySqlFoundation stage-probe stage
java -cp $cp com.minefield.database.MySqlFoundation stage-migrate stage
java -cp $cp com.minefield.database.MySqlFoundation data-dry-run stage '<ảnh>'
java -cp $cp com.minefield.database.MySqlFoundation data-import stage '<ảnh>' '<sha>' '<plan>'
java -cp $cp com.minefield.database.MySqlFoundation data-validate stage '<ảnh>'
java -cp $cp com.minefield.database.MySqlFoundation data-status stage '<ảnh>'
```

Với V001–V009, dùng `data-prepare <ảnh-cũ> <đường-dẫn-mới>` để xác minh cấu trúc/manifest trước khi chạy migration SQLite trên bản sao riêng. Sau đó inspect và dùng SHA-256 của V010 mới. Với DB đang hoạt động, tạo ảnh nhất quán bằng Backup của SQLite trước. Không lấy riêng file DB trong chế độ WAL. Cùng các lệnh staging trên, selector `fixture` trỏ tới schema dành riêng cho fixture. `data-dry-run`, `data-status` và `data-validate` có thêm selector `main` và `test` để đối chiếu chỉ đọc. Trong Eclipse chạy lớp `com.minefield.database.MySqlFoundation` với Program Arguments tương ứng, JavaSE-17, thư mục chạy là gốc dự án.

Người vận hành tạo schema qua [script provision](../scripts/provision-11a5a-staging.sql). `SELECT` đọc hàng và metadata, `INSERT/UPDATE` nạp dữ liệu và ghi checkpoint V001, `CREATE/REFERENCES` tạo bảng FK, `CREATE VIEW/SHOW VIEW` tạo và xác minh view, `TRIGGER` dùng cho provisioning và đọc metadata trigger. Lệnh `stage-migrate` dùng DDL V001 hiện có. Nếu binary log chặn CREATE TRIGGER với 1419, người vận hành chạy [script stage](../scripts/install-v001-triggers-stage.sql) hoặc [script fixture](../scripts/install-v001-triggers-stage-fixture.sql) tương ứng rồi chạy lại `stage-migrate`. Quyền giới hạn theo schema. Thông tin xác thực tiếp tục lấy từ cấu hình cục bộ.

## Mapping và thứ tự

`MySqlMigration.verifyReadyLocked` kiểm định nghĩa V001, toàn bộ 26 checkpoint, checksum, view và bốn trigger. `MySqlDataMapping.read` đọc cột, loại, độ dài, PK, unique và FK từ metadata thật. Sắp topo từ quan hệ cha sang con. Điểm phụ thuộc quan trọng là `users → admin_logs → adventure_levels / game_sessions`, `adventure_worlds → adventure_levels`, `daily_challenges → game_sessions`, `game_sessions → game_moves / saved_games / item_usage_logs`, `items → shop_items / inventory / lịch sử` và cuối cùng các quan hệ tiến trình, nhiệm vụ và claim tới owner. Xem thứ tự thực của cả 23 bảng trong báo cáo CLI. [Bản đồ cột và khóa](mysql-schema-mapping.md).

- Cột cùng tên được chép trực tiếp. Bốn `sequence` của game_sessions, transactions, item_usage_logs và reward_claims lấy từ SQLite `rowid`. ID người dùng, audit, chương, màn, khóa composite, revision và move sequence được truyền tường minh. MySQL tự sinh giá trị cho lần ghi mới sau mốc hiện có. Kiểm `AUTO_INCREMENT > max` bằng metadata.
- `official_day`, `active_key`, `active_position` và `draft_key` được tính để kiểm uniqueness trước import và so lại với giá trị MySQL tự sinh. Chúng không xuất hiện trong danh sách cột INSERT. Username dùng ASCII không phân biệt hoa thường theo V001. Các khóa văn bản khác và UUID giữ nguyên hoa thường theo collation nhị phân.
- Số nguyên chuyển sang `Long` đúng giá trị. Epoch, seed và ms được giữ nguyên. `DATE` giữ ngày nghiệp vụ. `DATETIME(6)` dùng UTC, chấp nhận dạng SQLite UTC và ISO có offset khi chuyển chính xác đến microsecond. Giá trị ngoài khoảng hoặc cần làm tròn bị chặn. V010/V001 của dự án không có cột BLOB. Dữ liệu byte nằm trong biểu diễn văn bản của archive và chuỗi mật khẩu PBKDF2.
- TEXT/LONGTEXT giữ raw JSON, NULL, Unicode, base64 và toàn bộ hash PBKDF2 chứa salt/tham số. Kiểm giới hạn ký tự và byte, JSON bằng parser MySQL, cấu trúc/CHECK SQLite bằng `integrity_check`. Đích giữ CHECK, strict mode, FK, unique và trigger trong suốt quá trình ghi. Chỉ xuất tên bảng, cột và số thứ tự hàng trong chẩn đoán dữ liệu.

## Seed, giao dịch và đối soát

Đích hợp lệ thuộc một trong hai trạng thái. Đích hoàn toàn khớp ảnh trả `MATCHED` và chạy lại không ghi. Đích chỉ có đúng seed nguyên thủy V001 cho phép lập kế hoạch nhập. Mọi dữ liệu ngoài hai trạng thái bị chặn với va chạm khóa, unique hoặc danh mục. Nếu ảnh chứa giá, nội dung hay version được chỉnh qua Admin, Dry Run nêu số seed cần cập nhật. Chỉ thay seed khi **toàn bộ đích** khớp seed V001 và người vận hành đưa lại SHA-256 cùng plan token. Hàng mục Adventure cùng ID phải giữ cặp `level_key/version`. Tạm bỏ cờ active/draft của hàng seed thay đổi trong cùng transaction rồi gán cờ từ ảnh để thỏa unique của version mới.

Ảnh 11A.1 chưa materialize hai bảng Campaign. Trong trường hợp cả hai bảng nguồn rỗng, 5 chương và 30 version V001 có sẵn được ghi riêng dưới cột `target-only-baseline`. Chúng là seed tương đương với lần khởi tạo Campaign đầu tiên, không tính vào 113 hàng nguồn. Khi nguồn có Campaign, so hai bảng theo từng hàng và giữ đúng version/quan hệ của nguồn.

Import chỉ mở ghi ở một trong hai catalog staging local và nhận plan token gắn với SHA-256 nguồn, endpoint, catalog và digest đích. MySQL dùng chung named lock với công cụ V001. Kết nối import mở transaction REPEATABLE READ, đọc khóa toàn bộ 23 bảng qua `FOR UPDATE` theo cùng thứ tự topo, kiểm lại token rồi ghi từng hàng bằng PreparedStatement. DML, sinh khóa phụ và đối chiếu đều nằm trong một transaction. Batch ở mức một hàng ghi để phân định lỗi và giới hạn packet, checkpoint bền vững duy nhất là COMMIT cho toàn bộ dataset. Không đưa metadata SQLite hoặc trạng thái import vào schema_history.

Mỗi lần đọc báo SHA-256 nguồn và digest đích trước khi thao tác. Digest băm bảng và giá trị theo biểu diễn chiều dài, phân biệt NULL, chuẩn hóa ngày/giờ, sắp dấu vân tay từng dòng để ổn định giữa hai hệ. Validate so bằng tập hàng khóa chính và toàn bộ cột, gồm khóa ngoại, giá trị sinh, số dư, archive và audit. Read-back chạy trước COMMIT và lệnh `data-validate` có thể chạy lại từ kết nối độc lập. Bit dữ liệu nguồn được kiểm lại trước COMMIT.

Khi lỗi trước COMMIT, transaction rollback. Nếu JVM chết sau COMMIT hoặc mất phản hồi, chạy lại `data-status` với cùng ảnh. `MATCHED` chứng minh đã có đủ dữ liệu. `READY_TO_IMPORT` chứng minh dữ liệu đích vẫn là seed ban đầu và cho phép chạy lại từ đầu bằng token hợp lệ. `BLOCKED` cần điều tra trường khác biệt trước khi ghi thêm. Mã thoát 2 báo chặn, thiếu quyền, validation chưa khớp hoặc lỗi. Có thể có khoảng trống AUTO_INCREMENT sau một rollback vì bộ đếm do InnoDB quản lý. Khoảng trống không làm phát sinh hàng hoặc biên nhận.

## Hướng dẫn đọc mã

| Lớp, script | Điểm vào, trách nhiệm và kiểm thử |
|---|---|
| MySqlFoundation | `main(String[])` chọn lệnh nền tảng hoặc `dataCommand`. Lệnh dữ liệu nhận path/selector/hash/token, báo trạng thái và lọc ngoại lệ JDBC. `staging` ánh xạ selector sang hai tên cố định. |
| MySqlConnectionFactory và MySqlMigration | `staging(config,schema)` xác minh host loopback và loại catalog main/test ngay trước khi mở kết nối. `acquire` lấy GET_LOCK, `verifyReadyLocked(Connection)` đọc journal và định nghĩa qua kết nối đang giữ khóa. V001 và tài nguyên checksum giữ nguyên. MySqlFoundationIT kiểm nền tảng, MySqlDataMigrationIT kiểm từ chối hai schema phục vụ. |
| DatabaseArchive và SqliteMigrationSource | Dùng lại header, SHA-256, manifest, version, kiểm cấu trúc, integrity/FK và bản tạm nâng schema. `open(Path)` trả nguồn AutoCloseable. `inspect(PrintStream)` báo tổng hợp, `verifyUnchanged()` so lại hash và sidecar, `prepare(Path,Path)` xuất bản sao mới. SqliteMigrationSourceTest kiểm ảnh hợp lệ, WAL, FK, format, phiên bản, hash và nâng V007. |
| MySqlDataMapping | `Column`, `Table`, `Row` và `Reference` là mapping nội bộ. `read(Connection)` trả danh sách theo FK; `rows` dựng tập khóa → giá trị; `validate` kiểm graph/unique/packet; `validateJson` dùng SELECT với tham số; `seeds` tái tạo catalog đối chiếu từ SQL V001 trong SQLite RAM; `digest` băm biểu diễn chuẩn. |
| MySqlDataMigration | Constructor nhận factory và checkpoint tùy chọn cho ca thử. `run` nhận mode, ảnh và giá trị xác nhận, trả `Result` đã lọc. `plan` phân loại seed/xung đột, `apply` bind các trường rồi nạp topo, `verifySequences` đọc auto-increment. Nhánh lỗi trước commit rollback, nhánh commit không rõ chuyển sang kiểm trạng thái. |
| MigrationBusinessFixture và MySqlDataMigrationIT | Fixture gọi Engine, Account/Gameplay/Adventure/Shop/Progression/Admin. Phép thử MySQL dùng test chỉ đọc cho xung đột và dùng staging fixture riêng cho import, checkpoint, crash JVM và đối chiếu điều kiện nghiệp vụ. |
| provision-11a5a-staging.sql và install-v001-triggers-stage*.sql | Script dành cho tài khoản vận hành. Provision tạo hai schema/cấp quyền cục bộ. Hai script cài bốn trigger đúng V001 sau checkpoint STARTED. |

## Giới hạn nghiệp vụ

Công cụ tải giá trị ánh xạ vào RAM để đối soát trong một transaction. Cần diễn tập dung lượng và thời gian lock bằng dữ liệu đại diện trước khi dùng với tập lớn. Dữ liệu đã được ứng dụng ghi thêm sau import sẽ làm lệch fingerprint. Import dừng an toàn khi thấy lệch. Mốc này chưa bao gồm luồng chuyển schema phục vụ, khôi phục logical backup qua Admin hay quản trị account triển khai. [Biên bản chạy thử](test-results.md).

## Số dòng đối chiếu trên MySQL thật

Số đếm sau COMMIT trên hai schema staging tại cổng 3306. Cả 23 dòng đối chiếu từng bảng và digest đích khớp lần thử trên instance cô lập trước đó. Phép thử ghi thêm lượt Daily luyện tập thực hiện trên instance cô lập.

| Bảng | Ảnh SQLite 11A.1 | Staging ảnh 11A.1 | Staging fixture |
|---|---:|---:|---:|
| users | 2 | 2 | 2 |
| user_profiles | 2 | 2 | 2 |
| user_settings | 0 | 0 | 1 |
| game_modes | 7 | 7 | 7 |
| difficulty_levels | 4 | 4 | 4 |
| adventure_worlds | 0 | 5 | 5 |
| admin_logs | 0 | 0 | 5 |
| adventure_levels | 0 | 30 | 31 |
| daily_challenges | 0 | 0 | 1 |
| game_sessions | 0 | 0 | 10 |
| game_moves | 0 | 0 | 126 |
| saved_games | 0 | 0 | 2 |
| user_level_progress | 0 | 0 | 2 |
| items | 8 | 8 | 8 |
| shop_items | 8 | 8 | 8 |
| user_inventory | 0 | 0 | 1 |
| transactions | 0 | 0 | 1 |
| item_usage_logs | 0 | 0 | 1 |
| achievements | 55 | 55 | 55 |
| user_achievements | 2 | 2 | 46 |
| missions | 13 | 13 | 13 |
| user_missions | 12 | 12 | 6 |
| reward_claims | 0 | 0 | 14 |
| **Tổng** | **113** | **148** | **351** |

Ảnh 11A.1 có 18 dòng được chèn gồm 2 users, 2 user_profiles, 2 user_achievements và 12 user_missions. 95 dòng seed nguồn khớp sẵn. V001 có thêm 35 dòng baseline Campaign như đã nêu. Fixture thêm 221 dòng, cập nhật 24 seed nguyên thủy đã đối chiếu và validate từng cột. Cả hai lệnh validate trả MATCHED. Dấu vân tay đích ảnh 11A.1 là `3d950c161936936d6662bdf0992e88f78790da71bb9816c0cf8dd05cb216b392`. Dấu vân tay fixture trước khi chơi Daily mới là `c02258513547362e531eb6df07db2a20b635660a6f55144a1d9d2a733e532bdc`.

## Trạng thái endpoint của dự án

`127.0.0.1:3306` dùng cấu hình cục bộ hiện hữu. Sau khi người vận hành chạy provision và cài trigger cho `stage`, `stage-migrate stage` hoàn tất V001. Dry Run, import, validate, import lại và kiểm hai vai trò demo đều đạt. Digest đích khớp lượt độc lập đã ghi ở trên.

`stage-migrate fixture` từng dừng ở lỗi 1419 sau 25 checkpoint DONE. Sau khi người vận hành chạy [script trigger fixture](../scripts/install-v001-triggers-stage-fixture.sql) trong Workbench, đối chiếu `INFORMATION_SCHEMA.TRIGGERS` xác nhận cả bốn thân trigger, timing, sự kiện, bảng và DEFINER `minefield_dev@127.0.0.1`. Runner tiếp tục bước 26 và trả READY. Trên cả bốn schema, V001 có 26 DONE, 24 bảng, 4 trigger và 1 view.

Dry Run fixture trên seed nguyên thủy trả READY_TO_IMPORT. Ca tích hợp lịch sử chạy lỗi khi ghi game_moves, dừng JVM trước và sau COMMIT, rồi đối chiếu 351 hàng trên 23 bảng. [Biên bản cổng 3306](test-results.md#xác-nhận-11a5a-trên-cổng-3306--30112026).

Từ 10B.2.3, `importsPristineSeedAcrossRollbackCrashAndUnknownCommit` yêu cầu READY_TO_IMPORT trên instance mới cổng 33318. Ca này kiểm lỗi sau khi ghi dữ liệu, dừng JVM trước COMMIT và trả 08007 ở điểm mô phỏng mất ACK sau COMMIT thật. `matchedImportIsRepeatableWithoutReachingAnyWriteCheckpoint` dùng fixture 11A.5a đã MATCHED trên 3306. Hai lần nhập lại song song phải đi qua đối chiếu và không tới mốc ghi. Cả hai ca so digest, UUID/revision của slot và tái tạo qua Service. [Cách chạy và kết quả](test-results.md).
