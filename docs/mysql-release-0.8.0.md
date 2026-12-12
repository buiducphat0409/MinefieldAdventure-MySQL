# Triển khai Minefield Adventure MySQL 0.8.0

MySQL 0.8.0 đã nghiệm thu ngày 01/12/2026. Hai catalog đạt V001 READY. Bootstrap Admin, procedure đăng ký PLAYER và grant mới đã xác nhận trên cổng 3306. Người vận hành đã xác nhận ACL và mở JAR cùng EXE trong gói `target/release-0.8.0-bootstrap`. [Biên bản](test-results.md#chốt-phát-hành-mysql-080) · [Bàn giao](handoff-11a6-to-10b1.md).

## Catalog và tài khoản

| Đối tượng | Mục đích |
|---|---|
| `minefield_adventure` | Catalog phát hành ban đầu. Kiểm chỉ đọc trên 3306 có 26 checkpoint V001 `DONE`, 0 người dùng, 0 ván và 0 audit. |
| `minefield_adventure_restore_release_candidate` | Catalog riêng để nạp archive phát hành và sau đó phục vụ khi đổi route. Chuẩn bị V001 từ seed. |
| `minefield_adventure_deploy` | View và hàm readiness cho cặp phát hành. Các view kiểm thử 11A.5c giữ phạm vi riêng. |
| `minefield_release_app@127.0.0.1` | Quyền nghiệp vụ theo từng bảng ở hai catalog phát hành, đọc metadata, tạo backup và ghi audit. |
| `minefield_release_recover@127.0.0.1` | Nạp candidate theo danh mục quyền 11A.5c. Phạm vi DML và khóa nằm trong candidate. |
| `minefield_dev@127.0.0.1` | Runner quản trị riêng và DEFINER đã áp dụng cho V001. |
| `minefield_adventure_test`, hai schema staging, hai schema recovery 11A.5b, hai schema least privilege 11A.5c | Các bằng chứng và fixture nghiệm thu tách khỏi dữ liệu phát hành. |

Runtime có 54 dòng `SHOW GRANTS` sau khi cài procedure, recovery có 29. Trên hai bảng `users`, runtime giữ SELECT và UPDATE theo cột `locked`, `password_hash`. Runtime EXECUTE một procedure chỉ tạo PLAYER. Recovery giữ quyền ghi candidate cần cho archive. `release_v001_objects_json` và `release_v001_triggers_json` là hai hàm không tham số, chỉ đọc hai catalog cố định. Hai view tương ứng trả dữ liệu cho Java. Chỉ operator trực tiếp gọi hai hàm. V001 và checksum đã áp dụng giữ nguyên. [Ma trận 11A.5c](mysql-deployment-accounts.md) · [Quyền theo cột MySQL](https://dev.mysql.com/doc/refman/8.0/en/grant.html).

## Trình tự Workbench và JDBC

1. Trên máy chạy game, chuẩn bị Java 17 khi dùng JAR, MySQL 8.0.46 đã khởi động, và Workbench cho người vận hành. Trên máy mới, dùng hướng dẫn nền để chuẩn bị `minefield_dev`, catalog chính và V001. [Hướng dẫn MySQL](mysql-setup-guide.md) · [Runner V001](mysql-foundation.md).
2. Sau khi xác minh tên và tình trạng catalog chính, chạy [script provision account và candidate](../scripts/provision-11a6-release-accounts.sql) trong Workbench quản trị. Hai account mới dùng TLS và mật khẩu ngẫu nhiên. Lưu trực tiếp kết quả trong hai tệp local dưới đây. Với account đã có, script giữ mật khẩu hiện hành.
3. Từ gốc dự án, dùng JAR runner đã nghiệm thu tại `target/11a5c` hoặc JAR build sau đó, cùng `lib/*`, để chạy `com.minefield.database.MySqlFoundation stage-migrate minefield_adventure_restore_release_candidate`. Runner dùng cấu hình migration cục bộ riêng. Khi MySQL trả 1419, xác nhận candidate đã có 24 bảng, 1 view và bước 26 `STARTED`.
4. Mở [script trigger, metadata và grant](../scripts/install-11a6-release-grants.sql) trên kết nối Workbench quản trị `127.0.0.1:3306` và thực thi toàn bộ file, gồm các lệnh sau khối `DELIMITER`. Kiểm trước `game_sessions`, `admin_logs` và toàn bộ 25 đối tượng nhận grant ở từng catalog. Script chỉ tạo trigger trên candidate, cấp quyền theo bảng và tạo hai view cùng hai hàm trong schema điều hành. Các truy vấn cuối dự kiến báo 4 trigger và 29 đối tượng ở mỗi catalog. Trước bước 5, runtime có 53 dòng `SHOW GRANTS` và recovery có 29.
5. Sau Workbench, chạy lại runner đến 26 `DONE` và đối chiếu trigger cùng metadata. Đóng bản game cũ và chạy toàn bộ [script bootstrap và đăng ký PLAYER](../scripts/install-11a6-admin-bootstrap.sql) bằng Workbench quản trị. Lượt nâng cấp từ checkpoint E2 chỉ cần script này. Kiểm procedure `register_release_player` có DEFINER `minefield_dev@127.0.0.1`, SQL SECURITY DEFINER, MODIFIES SQL DATA. Kiểm 54 dòng grant runtime và 29 recovery rồi mở launcher bằng profile phát hành. [REVOKE IF EXISTS trong MySQL 8.0](https://dev.mysql.com/doc/refman/8.0/en/revoke.html).
6. Fixture và ảnh SQLite chỉ phục vụ kiểm thử. Nếu cần nhập dữ liệu nguồn vào catalog phát hành, lập phương án có kiểm xung đột, backup và xác nhận của người vận hành.

## Khởi tạo quản trị viên đầu tiên

Chỉ thực hiện khi triển khai catalog ban đầu chưa có Admin. Lệnh dùng MySQL `minefield_dev@127.0.0.1` hiện có, TLS REQUIRED qua loopback. Mật khẩu MySQL và mật khẩu tài khoản game là hai thông tin riêng. Lệnh yêu cầu console tương tác và nhập mật khẩu ẩn ký tự. Dùng Java 17 với package JAR và thư mục `lib` cùng cấp.

```powershell
Set-Location target/release-0.8.0-bootstrap
& .\MinefieldAdventure\runtime\bin\java.exe -cp 'minefield-adventure.jar;lib/*' com.minefield.database.AdminBootstrap
```

Cổng mặc định là 3306. Khi MySQL phục vụ ở cổng loopback khác, có thể truyền số cổng duy nhất sau tên lớp. Nhập mật khẩu SQL khi được hỏi, rồi chọn username và nhập hai lần mật khẩu game. Chỉ khi commit xác nhận mới hiện `ADMIN_BOOTSTRAP_OK minefield_adventure`. Nếu đã có Admin, kể cả tài khoản đang khóa, lệnh từ chối. Nếu COMMIT chưa xác định, kiểm tài khoản bằng đăng nhập trước khi thao tác lại. Lệnh chỉ chọn catalog ban đầu. Candidate nhận Admin hợp lệ qua restore có xác nhận.

Hai JVM dùng cùng khóa `GET_LOCK` theo schema, kiểm Admin hiện có bên trong giao dịch rồi ghi tài khoản, hồ sơ và tùy chọn. Màn công khai chỉ có đăng nhập, đăng ký PLAYER và chơi khách. Admin đăng nhập cùng màn hình, rồi chọn **Quản trị** trong hồ sơ. Bảo vệ account SQL bằng ACL. Các quyền cập nhật mật khẩu và khóa tài khoản phục vụ Service, nên file chứa credential runtime vẫn thuộc ranh giới tin cậy của người vận hành.

## Tệp cấu hình và launcher

> Bản 0.8.0 lưu trữ giữ nguyên hành vi theo tài liệu này. Mã nguồn 10B.2.2 bổ sung kiểm quyền runtime và kiểm recovery khi candidate còn dùng được. Tool kiểm chỉ đọc metadata giúp đối chiếu hai danh tính mà không tạo route. Mẫu ACL thư mục archive và hành vi đăng nhập lại sau đổi mật khẩu nằm ở [hướng dẫn Admin](admin-guide.md).

Tạo thư mục `%LOCALAPPDATA%\MinefieldAdventure\mysql`. Sao chép [mẫu runtime](../config/release-runtime.example.properties) thành `runtime.local.properties` và [mẫu recovery](../config/release-recovery.example.properties) thành `recovery.local.properties` vào đó. Đặt ACL Windows chỉ cho người dùng desktop đã được cấp quyền. Nhập mật khẩu khi lưu tệp, dùng cú pháp Java Properties. Dấu gạch chéo ngược trong giá trị cần được escape bằng một dấu gạch chéo ngược nữa.

Lượt nghiệm thu từ tài khoản Windows vận hành xác nhận cả hai file có ACL được bảo vệ và đúng ba mục Full Control tường minh cho tài khoản vận hành, SYSTEM và Administrators. Kiểm ACL trên máy mới qua **Properties → Security → Advanced** hoặc `Get-Acl -LiteralPath <đường-dẫn-file>`. Nếu có quyền kế thừa rộng, dùng **Disable inheritance → Convert inherited permissions into explicit permissions**, rồi gỡ đúng mục dư trên từng file. Giữ quyền của tài khoản vận hành, SYSTEM và Administrators.

Hai file khai báo host, port, catalog ban đầu, `DB_RECOVERY_NAME`, account, chế độ TLS và timeout. Hai profile phải trỏ cùng endpoint loopback, `127.0.0.1` hoặc `localhost`. Các grant mẫu phục vụ MySQL chạy cùng máy Windows. `REQUIRED` mã hóa kết nối local. Để xác minh danh tính, chọn `VERIFY_IDENTITY`, khai báo `DB_TRUSTSTORE_URL` bằng URI `file:///...` của truststore PKCS#12 chứa CA, đặt `DB_TRUSTSTORE_PASSWORD` và chọn tên hoặc IP khớp SAN. Kiểm chứng `VERIFY_IDENTITY` thành công cần môi trường có chứng chỉ phù hợp.

Khi chạy JAR hoặc EXE, launcher mặc định đọc hai file local và route từ thư mục trên, không phụ thuộc working directory. JVM có thể chỉ định một thư mục tuyệt đối khác qua `-Dminefield.mysql.release.home=<đường-dẫn-tuyệt-đối>`. Tất cả JVM của cùng deployment phải dùng chung thư mục `route/`. Mỗi route chứa trạng thái catalog đang phục vụ, thế hệ phiên và audit journal. Backup/Restore phát hành chỉ nhận archive của cặp catalog đã provision.

| Điểm vào | Hành vi |
|---|---|
| `java -jar minefield-adventure.jar` hoặc `MinefieldAdventure.exe` | Mở GameFrame MySQL theo route đã xác minh. Player và Admin đăng nhập chung. |
| `java -jar minefield-adventure.jar --mysql-release-check` | Chạy cùng kiểm readiness ở chế độ console, hữu ích trước khi mở GameFrame và xác minh qua Eclipse. |
| `--mysql-runtime-check`, `--mysql-runtime-test`, `--mysql-runtime-recovery <directory>` | Điểm vào chỉ định tường minh cho fixture 11A.5c, dùng hồ sơ cục bộ kiểm thử. |
| `--check` và `MySqlFoundation` | Chẩn đoán SQLite tường minh, đọc ảnh nguồn, migration và công cụ tương thích. JDBC SQLite và tài nguyên V001–V010 tiếp tục phục vụ các lệnh đó và hồi quy. |

Trong Eclipse, import Existing Maven Projects, chọn JavaSE-17 và Main class `com.minefield.Main`. Để trống Program Arguments cho launcher thường. Kiểm READY qua `--mysql-release-check` và truyền đường dẫn workspace khác qua VM argument nếu cần. Khi cấu hình, xác thực, mạng, TLS hoặc schema có lỗi, launcher dừng và hiển thị nhóm lỗi đã lược bỏ thông tin nhạy cảm.

## Backup/Restore và giới hạn của route

Admin tạo backup trên catalog đang phục vụ bằng runtime. Restore kiểm archive, giữ maintenance, dùng account recovery nạp candidate, đối chiếu dữ liệu và audit, sau đó công bố route thế hệ mới. Archive mới ghi phiên bản 0.8.0. Ứng dụng vẫn đọc archive MySQL 0.7.0 cùng định dạng và kiểm V001, SHA-256, định nghĩa cùng phạm vi nguồn. Catalog ban đầu được giữ để kiểm chứng. Một cặp catalog phát hành có một lần chuyển sang candidate. Sau lần đó, backup vẫn chạy trên catalog đang phục vụ. Một lần restore tiếp theo cần phê duyệt và bổ sung một đích mới vào cấu hình ứng dụng, metadata và ma trận quyền. Không có thao tác đổi tên schema trong `local.properties` để tái sử dụng catalog cũ. Nhà vận hành giữ route, journal và archive bảo vệ trong vùng ACL cục bộ. [Hành vi khi lỗi](mysql-backup-restore.md).

## Build và phát hành

Sau khi đạt cổng nghiệp vụ, cập nhật version Maven và xác minh artifact khớp mã được kiểm thử. Chạy `mvn clean test` rồi `mvn clean package` lần lượt với `-Dminefield.build.directory=target/build-0.8.0` để giữ các artifact cũ. `scripts/build.ps1` chọn thư mục build theo version POM. `scripts/package-windows.ps1` kiểm version trong JAR rồi tạo `target/release-0.8.0`. EXE nằm trong `MinefieldAdventure/` cùng runtime và thư viện của app-image. Sao chép nguyên thư mục app-image khi chuyển máy. Gói JAR cần thư mục `lib/` cạnh JAR và Java 17 đã cài.

Artifact phát hành nằm trong `target/release-0.8.0-bootstrap`. Người vận hành đã kiểm READY và mở GameFrame từ working directory khác bằng cả JAR và EXE trên MySQL 3306. Hướng dẫn dùng đường dẫn tương đối. Chưa có bằng chứng cài đặt trên máy Windows thứ hai. [Biên bản](test-results.md#chốt-phát-hành-mysql-080).

| Tệp trong gói phát hành | SHA-256 |
|---|---|
| `minefield-adventure.jar` | `7db9b1faacae41911545d9a452a12d1e14fa7852d4d19d5c7d4a8ccc72a0376b` |
| `MinefieldAdventure/MinefieldAdventure.exe` | `0501d7078548c107c6ca64447c8fc0a88fb1b311bd971c8b9775b13d9eabad5d` |

### Smoke bằng tài khoản Windows vận hành

Bản có bootstrap riêng được build vào `target/build-0.8.0-bootstrap` và đóng gói riêng tại `target/release-0.8.0-bootstrap` để bảo toàn ứng viên trước. Trong PowerShell của tài khoản có quyền đọc hai profile, mở thư mục gốc dự án và chạy khối dưới. Dùng nguyên thư mục app-image, kể cả Java runtime.

```powershell
$artifact = (Resolve-Path 'target/release-0.8.0-bootstrap').Path
$java = Join-Path $artifact 'MinefieldAdventure/runtime/bin/java.exe'
$jar = Join-Path $artifact 'minefield-adventure.jar'
$exe = Join-Path $artifact 'MinefieldAdventure/MinefieldAdventure.exe'
Push-Location $env:TEMP
try {
    & $java -jar $jar --mysql-release-check
    if ($LASTEXITCODE -ne 0) { throw 'JAR MySQL readiness failed' }
    & $java -jar $jar
    if ($LASTEXITCODE -ne 0) { throw 'JAR launcher failed' }
    $run = Start-Process -FilePath $exe -Wait -PassThru -WindowStyle Normal
    if ($run.ExitCode -ne 0) { throw 'Windows launcher failed' }
} finally {
    Pop-Location
}
```

Mỗi lần chạy thường cần thấy màn hình đăng nhập Minefield Adventure và đóng cửa sổ bình thường. Kết quả readiness phải có `MySQL release V001 READY minefield_adventure` nếu chưa đổi đích. Phép smoke có thể dùng màn hình đăng nhập và ba chế độ khách, giữ seed và người dùng hiện có. Chỉ ghi kết quả, lỗi và SHA-256 của artifact khi báo nghiệm thu. Hồ sơ JDBC và mật khẩu nằm ngoài báo cáo.
