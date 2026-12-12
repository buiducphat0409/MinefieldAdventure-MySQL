# MySQL Backup/Restore và Recovery · 11A.5b

## Hợp đồng khôi phục của RC4

Archive MySQL `.mfmysql` là ảnh logic của các bảng, kèm manifest để xác minh checksum và nguồn. Adventure Archive v4 là dữ liệu ván bên trong các hàng đã lưu. Khi Restore, Service kiểm quyền Admin, ảnh, ACL và trạng thái route, tạo backup bảo vệ rồi nạp candidate bằng danh tính recovery. Generation tăng tại lúc công bố route nguyên tử, phiên cũ mất hiệu lực. Route thiếu đi kèm dấu cutover hoặc dữ liệu candidate thay đổi sẽ dừng mở.

RC4 đọc Adventure v1–v4. Khi v4 đã tồn tại, giữ bản backup cũ cho phương án quay lại 0.8.0. Restore không tự chuyển bố cục v4 về v3. Ca 33531 đã kiểm dữ liệu sau restore ở v4, từ chối archive bị cắt và kiểm mã đọc 0.8.0 từ chối v4. [Bằng chứng](test-results.md) · [Hướng dẫn Admin](admin-guide.md)

Ứng viên 1.0.0 ghi `appVersion=1.0.0` ở manifest `.mfmysql`, vẫn đọc manifest 0.7.0 và 0.8.0 sau kiểm định dạng, schema, nguồn, checksum và metadata. Bộ đọc 0.8.0 từ chối manifest 1.0.0. Codec Adventure trong hàng dữ liệu giữ hỗ trợ v1–v4 của RC4. [Hồ sơ 1.0.0](release-1.0.0.md)

## Cặp release 11A.6

Launcher mặc định dùng route và hai account phát hành. Writer chỉ mở candidate. Sau cutover, runtime đọc và backup catalog mới, còn cặp hiện tại chặn lần restore tiếp theo để bảo toàn catalog ban đầu. [Phạm vi archive và route phát hành](mysql-release-0.8.0.md).

## Profile triển khai 11A.5c

Launcher kiểm chứng `--mysql-runtime-recovery` dùng `minefield_app` để chụp snapshot và ghi audit. `MySqlRecoveryRoute.candidateWriter()` cấp factory `minefield_recover` cho bước nạp candidate trong maintenance. Trên 3306, đã đối chiếu đủ 351 dòng, kiểm thu hồi phiên, khóa nhiều JVM, xác nhận trong GameFrame và mở lại route từ JVM mới bằng hai profile hạn quyền. [Ma trận và cách cài metadata](mysql-deployment-accounts.md).

## Phương pháp

Máy thử có `mysqldump` và `mysql` 8.0.46. Đã đối chiếu `--single-transaction`, `--quick`, `--no-tablespaces` và `--set-gtid-purged=OFF` với trợ giúp của client. Dump SQL phù hợp với quy trình vận hành do DBA kiểm soát, nhưng không phù hợp làm đầu vào cho chức năng Restore trong Swing. Phương án đã triển khai lấy snapshot JDBC và ghi dữ liệu có kiểu. Restore dùng bảng/cột lấy từ metadata V001 đã xác minh cùng PreparedStatement. [Tài liệu mysqldump 8.0](https://dev.mysql.com/doc/refman/8.0/en/mysqldump.html).

`MySqlBackupArchive.capture` giữ khóa migration của đúng catalog, mở transaction InnoDB read-only ở REPEATABLE READ, kiểm V001 và đọc 23 bảng cùng history trong cùng snapshot. DML bình thường tiếp tục trong khi snapshot đọc. Cần phối hợp để DDL ngoài runner không chạy trong cửa sổ backup. Quyền đọc gồm SELECT, SHOW VIEW và TRIGGER để đọc định nghĩa V001, kèm quyền metadata mà MySQL cấp theo catalog. Tool JDBC hiện hành dùng TLS và thông tin trong cấu hình cục bộ của dự án.

## Archive và xác minh

Archive `.mfmysql` có hai entry cố định. `tables.bin` chứa tên bảng/cột, số hàng và trường UTF-8 tiền tố độ dài. NULL có mã riêng. Chuỗi JSON và base64 của snapshot được giữ nguyên. `manifest.json` ghi UUID, ứng dụng và version, format, engine/server, catalog, UTC, actor ID, số hàng từng bảng, kích thước payload và SHA-256, digest toàn bộ bảng, 26 checkpoint history V001 và định danh view/trigger. Quy tắc schema nguồn dùng allowlist cùng cấu hình JDBC. Journal được lưu nguyên trong manifest. Schema đích giữ journal V001 đã chạy tại đích để audit thời điểm DDL.

Archive ghi vào file `.partial`, đồng bộ file, đọc lại đầy đủ rồi công bố bằng atomic move trong cùng thư mục. Public inspect chấp nhận file `.mfmysql` thường. Reader kiểm đúng hai entry, giới hạn payload giải nén 128 MiB, manifest 64 KiB, trường 64 MiB, kích thước, SHA-256, metadata, PK/FK/unique và generated column. JSON được xác minh bằng parser của MySQL. Dữ liệu V001 hiện biểu diễn binary qua trường văn bản/base64. Archive chứa password hash và dữ liệu nghiệp vụ. Đặt trong thư mục local có ACL dành cho người vận hành. `.cache` chỉ dùng cho bản chứng cứ đã được Git ignore. Hash phát hiện thay đổi so với manifest. Chính sách tin cậy vẫn yêu cầu chọn archive từ vị trí do người vận hành kiểm soát.

## Provision và lệnh vận hành

Dùng [script provision](../scripts/provision-11a5b-restore-test.sql) trên Workbench để cấp hai catalog recovery. SELECT đọc dữ liệu và metadata. INSERT/UPDATE nạp và đối soát, ghi audit. CREATE/REFERENCES/CREATE VIEW/SHOW VIEW/TRIGGER phục vụ baseline và xác minh trigger/view. Quyền giới hạn trong hai catalog thử. Chạy runner cho cả hai trước khi chạy [script cài trigger](../scripts/install-v001-triggers-restore-test.sql) nếu nhận 1419, rồi chạy lại runner. Quyền runtime đầy đủ sẽ được phân loại ở 11A.5c. Bulk restore không cần DROP, DELETE, TRUNCATE hay tắt FK/trigger.

Trên MySQL 8.0.46 cổng 3306, cả `minefield_adventure_restore_test` và `minefield_adventure_restore_candidate` đã READY. Mỗi catalog có 24 bảng, 1 view, 4 trigger và 26 checkpoint `DONE`. Sau lượt cài trong Workbench, đã đối chiếu cả tám định nghĩa trigger và `DEFINER=minefield_dev@127.0.0.1` trước khi runner tiếp tục bước 26. Khi provision một cặp catalog mới, thực hiện các lệnh theo thứ tự dưới đây và xác nhận READY trước khi nạp dữ liệu hoặc mở GameFrame. [Biên bản](test-results.md#11a5b--mysql-backuprestore).

```powershell
$cp = 'target/minefield-adventure.jar;target/lib/*'
java -cp $cp com.minefield.database.MySqlFoundation stage-migrate minefield_adventure_restore_test
java -cp $cp com.minefield.database.MySqlFoundation stage-migrate minefield_adventure_restore_candidate
java -cp $cp com.minefield.database.MySqlFoundation archive-create fixture '<thư-mục-backup-local>'
java -cp $cp com.minefield.database.MySqlFoundation archive-inspect fixture '<archive.mfmysql>'
java -cp $cp com.minefield.database.MySqlFoundation archive-load minefield_adventure_restore_test '<archive.mfmysql>'
java -cp $cp com.minefield.Main --mysql-recovery '<thư-mục-route-local>' minefield_adventure_restore_test minefield_adventure_restore_candidate
```

Trong Eclipse chọn Java 17, working directory gốc dự án và Program Arguments như trên. CLI là thao tác kỹ thuật của người vận hành JDBC. `archive-create` và `archive-inspect` hỗ trợ selector main, test, stage, fixture hoặc recovery. `archive-load` giới hạn ở catalog recovery, dùng để nạp catalog ban đầu hoặc kiểm restore staging. Launcher Swing mặc định giữ SQLite. Tab MySQL recovery hoạt động qua launcher riêng. ADMIN chọn thư mục/file, thấy metadata, checksum và trạng thái route, xác nhận restore và nhập lý do qua giao diện cũ. Các thao tác chạy qua worker.

## Maintenance, restore và audit

### ACL thư mục archive ở launcher phát hành

Từ bản sửa B-03, người vận hành chuẩn bị một thư mục ACL riêng cho backup thủ công và thư mục `mysql-recovery-protection` bên dưới route cho bản bảo vệ trước restore. Archive service kiểm đích trước khi thu snapshot, rồi kiểm lại ACL của tệp tạm còn rỗng trước khi ghi dữ liệu. Tệp được chuyển nguyên tử trong cùng thư mục và giữ ACL. Đích thiếu, filesystem không có ACL Windows hoặc có quyền Allow cho principal khác sẽ bị từ chối. Hệ thống không tự đổi DACL của file đang tồn tại. Script chỉ nhận đích mới hoặc rỗng. Chuẩn bị thư mục bảo vệ sau khi route lần đầu đã READY để không bị nhầm với dấu phục hồi ở B-05. [Lệnh PowerShell](admin-guide.md#chuẩn-bị-thư-mục-backup-ở-bản-sửa-10b21).

### Khi route thiếu hoặc mâu thuẫn

Bản sửa B-05 chỉ khởi tạo route generation 0 khi cả hai catalog READY, thư mục route chưa có dấu phục hồi, catalog ban đầu chưa có audit MySQL restore và candidate chưa có tài khoản game. Audit nằm trong catalog ban đầu và được ghi trước cutover. Hai phép đọc dùng grant runtime đã có. Vì vậy ứng dụng dừng ngay cả khi mất toàn bộ thư mục local mà bằng chứng MySQL vẫn còn.

Từ ứng viên 10B.2.8, người vận hành có thể cấp ACL cho thư mục `mysql-recovery-protection` rỗng trước lần khởi động đầu tiên. Archive đã có trong thư mục đó, journal hoặc catalog có dấu phục hồi vẫn chặn khởi tạo route mới.

Route hợp lệ là điểm commit. Nếu còn route generation mới và chỉ còn journal PREPARED, restart tiếp tục catalog mới. Route generation cũ đi kèm journal COMMITTED vượt generation, journal sai dữ liệu hoặc route sai cấu trúc sẽ bị từ chối. Với PREPARED còn route cũ hợp lệ, chưa có COMMITTED của lần chuyển, route cũ vẫn là đích phục vụ. Bản sửa không tự suy diễn catalog chỉ từ journal.

Khi launcher báo chưa xác định được catalog, giữ nguyên cả hai catalog, archive, route, journal và bản sao của chúng. Người vận hành đối chiếu audit, digest và bản route đã xác nhận trước khi mở lại. Việc tạo route mới chỉ dành cho cặp chưa qua phục hồi. Các JVM của cùng hệ thống cần chung một thư mục route. Mất đồng thời mọi chứng cứ local lẫn dữ liệu MySQL cần quy trình phục hồi ngoài launcher. [Hướng dẫn Admin](admin-guide.md).

Mọi DAO của launcher recovery mở kết nối qua `MySqlRecoveryRoute.open`. Một lease chia sẻ giữ khóa file đến khi connection đóng. `DatabaseGate` hợp nhất lease cùng JVM và dùng FileLock để phối hợp JVM khác. Toàn bộ JVM cùng cặp catalog phải dùng chung một đường dẫn local canonical. Mở route qua thư mục khác hoặc dùng JDBC trực tiếp bỏ qua biên phối hợp ứng dụng. Quy trình này dành cho desktop cùng máy.

Backup giữ lease chia sẻ và ghi audit ADMIN sau khi archive được công bố. Restore kiểm quyền lần đầu và xác minh archive. Trong maintenance độc quyền, service đợi connection trong JVM và từ chối khi JVM khác đang có lease. Sau đó kiểm lại ADMIN, tạo và xác minh archive bảo vệ, ghi PREPARED, nạp candidate theo đồ thị FK và xác minh lại từng hàng, sequence, structure V001 và ADMIN hiện hoạt. Chỉ candidate có dữ liệu khớp hoặc nguyên seed mới được chấp nhận. Source cũ cùng audit mới hơn vẫn tồn tại trong catalog inactive. Audit SQL ghi sự kiện chuẩn bị ở catalog cũ, giữ nguyên khả năng bất biến của bốn trigger.

File `mysql-recovery-route.json` là điểm commit cutover. Atomic move đổi catalog và tăng thế hệ, từ đó phiên và writer cũ bị từ chối khi truy cập Service. Route bind endpoint cùng hai catalog đã xác minh. Catalog cũ và archive bảo vệ được giữ lại. Nhật ký PREPARED/FAILED/COMMITTED nằm cạnh route. Nếu JVM dừng sau đổi route và trước ghi COMMITTED, event trong route là bằng chứng có thẩm quyền. Thao tác đổi route tiếp theo ghi bù bản sao COMMITTED trước khi thay event hiện tại.

| Cửa sổ lỗi | Cách đối chiếu |
|---|---|
| Trước commit candidate | Route giữ catalog cũ. InnoDB rollback dữ liệu chưa commit khi connection đóng. |
| Sau commit candidate, trước đổi route | Route giữ catalog cũ. Xác minh archive và retry, candidate trùng digest được chấp nhận. |
| Sau đổi route, trước mirror nhật ký | Mở lại cùng thư mục route. Đọc catalog và generation mới từ route, đối chiếu event PREPARED cùng ID và archive bảo vệ. |
| Candidate khác dữ liệu hoặc route lỗi | Giữ cả hai catalog và bản bảo vệ. Chọn catalog recovery nguyên seed đã provision để thử tiếp khi dữ liệu candidate khác. |
| Timeout khóa migration hoặc lỗi ghi archive | Backup dừng khi khóa migration hết thời gian chờ. Tệp `.partial` được dọn khi luồng ghi thất bại. Chỉ kiểm hoặc restore file `.mfmysql` đã công bố. |

DDL không tham gia atomic commit của route. JDBC và filesystem có các điểm commit riêng. Cặp catalog đã dùng cần được giữ lại hoặc người vận hành provision catalog mới cho lần phục hồi khác. Hệ điều hành và filesystem phải hỗ trợ atomic move cùng thư mục. Công cụ giữ ảnh canonical của dữ liệu trong bộ nhớ rồi mới ghi archive. Giới hạn dung lượng/heap và DDL ngoài runner cần được đánh giá trước khi triển khai.

## Bản đồ mã nguồn

| File | Vai trò, điểm vào và kiểm thử |
|---|---|
| `database/MySqlBackupArchive.java` | Constructor nhận factory. `backup(Path,long)`, `inspect(Path)`, `restore(Snapshot)` trả archive đã kiểm hoặc báo lỗi an toàn. Capture chạy SQL snapshot, read kiểm biểu diễn, restore dùng plan V001, giữ trigger/FK. MySqlBackupArchiveIT kiểm snapshot, hỏng archive và cutover. |
| `database/MySqlRecoveryRoute.java` | Constructor nhận config, canonical directory và hai catalog. `open()` trả JDBCConnection giữ lease, `shared/maintenance` bao biên thao tác, `State/Event` giữ thế hệ và liên kết hai archive. `activate` công bố route và journal. Ca MySQL recovery dùng JVM con giữ lease và halt ở các cửa sổ commit. |
| `service/MySqlRecoveryService.java` | Constructor nhận AccountService; `backup/inspect/status/restore` yêu cầu Session ADMIN. `Restored` trả state mới và archive bảo vệ. Ghi AdminDao.audit trong transaction nghiệp vụ ở catalog đang phục vụ, sau đó đổi route. |
| `database/MySqlConnectionFactory.java`, `MySqlFoundation.java`, `MySqlMigration.java` | Recovery factory kiểm tên/host, CLI cấp điểm vào có validate tham số, runner cung cấp cùng checksum và danh sách checkpoint V001 cho archive. |
| `database/MySqlDataMapping.java`, `MySqlDataMigration.java` | Chia sẻ normalize field, generated value, kiểu/khóa, nạp plan SQL theo FK và kiểm AUTO_INCREMENT. Thuật toán import 11A.5a giữ cùng tuyến. |
| `service/AccountService.java`, `AdminService.java`, `Main.java` | Nối route vào mọi JDBC operation của launcher recovery và phiên login. AdminService chọn đúng backend. |
| `view/AdminBackupPanel.java`, `AdminPanel.java`, `i18n/messages*.properties` | Chọn theo backend, báo archive hỏng theo hệ lưu trữ, hiển thị checksum và hộp xác nhận trên EDT, xử lý I/O ngoài EDT. |
| `view/GameFrame.java`, `src/test/java/com/minefield/view/DesktopTest.java` | `awaitStorageClosed` đợi executor đã được windowClosed yêu cầu đóng. Ca Swing kết thúc hành trình 30 màn đợi worker trước khi JUnit dọn SQLite thử. |
| `scripts/provision-11a5b-restore-test.sql`, `scripts/install-v001-triggers-restore-test.sql` | Cấp quyền giới hạn và cài bốn trigger cho mỗi catalog test sau khi V001 tới checkpoint trigger. |

[Trạng thái và bằng chứng kiểm thử](test-results.md#11a5b--mysql-backuprestore).
