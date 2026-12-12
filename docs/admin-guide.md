# Hướng dẫn sử dụng Admin · Minefield Adventure MySQL

Với ứng viên 1.0.0, dùng JDK Temurin 17 ngoài app-image và `target/release-1.0.0` làm thư mục JAR/lib. Quy tắc quyền SQL, nhập ẩn và đăng nhập Admin áp dụng theo phần dưới. [Lệnh dựng fixture và bootstrap 1.0.0](release-1.0.0.md#chạy-và-dựng-lại-cơ-sở-dữ-liệu-thử)

Hướng dẫn này áp dụng cho launcher MySQL 0.8.0 và quy trình triển khai hiện tại. Quyền Admin thuộc tài khoản **trong game**. Tài khoản MySQL của người vận hành chỉ dùng khi provision hoặc chạy bootstrap. Người có tài khoản PLAYER đã đăng ký đăng nhập được vào game, còn nút **Quản trị** chỉ xuất hiện cho ADMIN.

Với ứng viên 10B.2.8, dùng JDK Temurin 17 đã cài để chạy JAR và bootstrap từ console. App-image có runtime rút gọn cho EXE. Thay `$release` bằng đường dẫn RC4, giữ cách nhập ẩn và đối số cổng như dưới đây. Có thể chuẩn bị thư mục `mysql-recovery-protection` **rỗng** trước khi mở route lần đầu. [Dựng và kiểm ứng viên với fixture](handoff-10b2-to-10b3.md).

## Chuẩn bị

1. Trên Windows, giữ nguyên app-image cùng Java đi kèm, hoặc dùng JAR với thư mục `lib` cùng cấp và Java 17. Eclipse dùng JavaSE-17 và import dự án Maven.
2. Người vận hành chuẩn bị MySQL trên cùng máy, catalog ban đầu `minefield_adventure`, candidate `minefield_adventure_restore_release_candidate`, V001 READY, trigger, metadata và thủ tục đăng ký PLAYER. Dùng procedure và grant theo đúng trình tự triển khai. [Quy trình MySQL 0.8.0](mysql-release-0.8.0.md).
3. Trong `%LOCALAPPDATA%\MinefieldAdventure\mysql` của người chạy game, đặt `runtime.local.properties` và `recovery.local.properties` theo hai mẫu release. Hai profile dùng cùng endpoint loopback. Bảo vệ tệp bằng ACL theo hướng dẫn triển khai và giữ chung thư mục route khi nhiều JVM dùng cùng hệ thống. Tệp mẫu có trường mật khẩu trống. [Runtime mẫu](../config/release-runtime.example.properties) · [Recovery mẫu](../config/release-recovery.example.properties).

## Khởi tạo Admin đầu tiên

Thực hiện một lần trên catalog ban đầu **đã READY** và chưa có tài khoản ADMIN. Mở **Windows Terminal hoặc PowerShell tương tác** tại gốc workspace `D:\MinefieldAdventure-MySQL`. Eclipse Console và lệnh chạy qua pipe có thể thiếu console để nhập ẩn.

```powershell
Set-Location -LiteralPath 'D:\MinefieldAdventure-MySQL'
$release = (Resolve-Path -LiteralPath 'target/release-0.8.0-bootstrap').Path
$java = Join-Path $release 'MinefieldAdventure/runtime/bin/java.exe'
$jar = Join-Path $release 'minefield-adventure.jar'
$lib = Join-Path $release 'lib/*'
& $java -cp "$jar;$lib" com.minefield.database.AdminBootstrap
```

- Cổng mặc định là 3306. Nếu MySQL loopback phục vụ ở cổng khác, thêm đúng một đối số cổng sau `com.minefield.database.AdminBootstrap`. Bootstrap dùng `minefield_dev@127.0.0.1` với TLS REQUIRED. Runtime và recovery không có quyền bootstrap.
- Nhập mật khẩu SQL của `minefield_dev` tại dòng nhắc đầu tiên. Sau khi V001 READY, nhập tên đăng nhập game và hai lần mật khẩu mới. Java Console ẩn các ký tự mật khẩu. Dùng tên 3–32 ký tự theo dạng chữ ASCII, số, dấu gạch dưới, gạch ngang hoặc chấm theo quy tắc đăng ký, và mật khẩu 10–128 ký tự. Giữ mật khẩu SQL và mật khẩu Admin game riêng. Không đặt mật khẩu trong tham số, lịch sử terminal, ảnh chụp hoặc tài liệu.
- Xác nhận thành công khi thấy `ADMIN_BOOTSTRAP_OK minefield_adventure`. Nếu đã có ADMIN, kể cả đang khóa, bootstrap từ chối tạo tiếp. Khi thông báo kết quả COMMIT chưa rõ, thử đăng nhập bằng tài khoản vừa nhập trước khi cân nhắc chạy lại. Bootstrap không tạo Admin trực tiếp ở candidate sau cutover.

## Mở và đăng nhập

| Cách chạy | Thao tác |
|---|---|
| JAR | Từ PowerShell ở gốc workspace, chạy lại bốn dòng gán biến ở trên rồi gọi `& $java -jar $jar`. Để chẩn đoán, gọi `& $java -jar $jar --mysql-release-check`, đọc catalog mà launcher báo READY. |
| EXE | Mở `target/release-0.8.0-bootstrap/MinefieldAdventure/MinefieldAdventure.exe`. Giữ nguyên cả thư mục `MinefieldAdventure` khi sao chép. |
| Eclipse | Import **Existing Maven Projects**, dùng JRE JavaSE-17, mở **Run Configurations → Java Application**, chọn Main class `com.minefield.Main`, để trống Program arguments. Hồ sơ MySQL lấy từ tài khoản Windows đang chạy Eclipse. [Thiết lập Eclipse](eclipse-guide.md). |

Ở màn hình chung chọn **Đăng nhập** và dùng tài khoản game đã tạo. Trong hồ sơ chọn **Quản trị**. Nếu chỉ thấy chức năng người chơi, kiểm đúng catalog và đúng tài khoản đang dùng. Đăng ký từ màn hình chung chỉ tạo PLAYER.

Để đổi mật khẩu của chính mình, vào **Đổi mật khẩu** ở hồ sơ, nhập mật khẩu hiện tại và hai lần mật khẩu mới. Đăng nhập lại bằng mật khẩu mới. Các phiên khác cũng bị từ chối ở thao tác kế tiếp. Nếu ứng dụng báo kết quả COMMIT chưa xác định, thử đăng nhập bằng mật khẩu mới để đối chiếu. Người chơi có mã dự phòng đã lưu có thể tự đặt lại ở màn **Quên mật khẩu**. Người chơi đã mất cả hai có thể liên hệ Admin để đặt lại. Đổi hoặc đặt lại mật khẩu vô hiệu hóa mã cũ. Nếu mất toàn bộ quyền truy cập Admin, liên hệ người vận hành và giữ nguyên hồ sơ, catalog, route và bản sao lưu để chọn phương án recovery được phê duyệt. [Cách tự khôi phục](user-guide.md#tự-khôi-phục-mật-khẩu-người-chơi)

## Chuẩn bị thư mục backup ở bản sửa 10B.2.1

Dùng tài khoản Windows thường sẽ chạy game. Dùng đúng tài khoản này cho script và cho launcher. Sau khi launcher đã tạo và xác minh route lần đầu, mở PowerShell ở gốc workspace. Ví dụ bên dưới chuẩn bị đích mặc định cho archive tự động khi restore. Với profile đặt ở vị trí khác, thay giá trị `$mysqlDirectory` bằng thư mục profile đang dùng.

```powershell
$mysqlDirectory = Join-Path $env:LOCALAPPDATA 'MinefieldAdventure\mysql'
$routeDirectory = Join-Path $mysqlDirectory 'route'
$protectedArchive = Join-Path $routeDirectory 'mysql-recovery-protection'
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\protect-mysql-archive-directory.ps1 -Directory $protectedArchive
$manualArchive = Join-Path $mysqlDirectory 'archives'
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\protect-mysql-archive-directory.ps1 -Directory $manualArchive
```

Mỗi lệnh thành công in `MYSQL_ARCHIVE_ACL_OK`. Khi tạo backup thủ công, chọn `$manualArchive` trong tab **Sao lưu/Khôi phục**. Script chỉ chấp nhận đường dẫn cục bộ mới hoặc rỗng và do đúng tài khoản vận hành sở hữu. Script đặt DACL có một quyền Allow kế thừa cho chính chủ sở hữu. Nếu đã có archive ở đích, giữ nguyên dữ liệu và yêu cầu người vận hành kiểm ACL các file hiện có trước khi chuyển sang vùng đã bảo vệ. Launcher bản sửa xác minh ACL thư mục và tệp tạm trước khi ghi dữ liệu Archive. EXE/JAR 0.8.0 gốc không có kiểm này.

## Kiểm quyền SQL của bản sửa 10B.2.2

Từ gốc workspace, dùng JAR kiểm chứng và tài khoản Windows đã được phép đọc hai profile. Công cụ chỉ đọc `CURRENT_USER()`, `CURRENT_ROLE()` và `SHOW GRANTS`. Có thể truyền thư mục profile tuyệt đối của fixture làm đối số cuối.

```powershell
$java = (Resolve-Path 'target/release-0.8.0-bootstrap/MinefieldAdventure/runtime/bin/java.exe').Path
$candidate = (Resolve-Path 'target/10b2.2-candidate').Path
& $java -cp "$candidate/minefield-adventure.jar;$candidate/lib/*" .\scripts\CheckReleaseGrants.java
```

Kết quả đạt là `MYSQL_RELEASE_GRANTS_OK runtime recovery`. Nếu báo SQLSTATE 42000/1142, người vận hành đối chiếu grant thực tế với manifest trong mã nguồn và các script 11A.6. Kiểm tra cả role mặc định, role bắt buộc và quyền ngoài dự kiến. Việc chẩn đoán không yêu cầu cấp quyền root cho launcher. [SQL triển khai](mysql-release-0.8.0.md) · [SHOW GRANTS](https://dev.mysql.com/doc/refman/8.0/en/show-grants.html).

### Xác nhận trong fixture tách khỏi phát hành

Từ gốc workspace, mở Windows PowerShell bằng tài khoản Windows dùng để chạy game. Cần MySQL 8.0, OpenSSL, JAR ứng viên và Java 17. Script dựng instance riêng tại **127.0.0.1:33531**, tạo mật khẩu ngẫu nhiên chỉ dùng trong fixture và đặt thư mục chứa profile về ACL chỉ chủ sở hữu. Script tạo root của chính instance mới, chạy migration V001 và dùng lại SQL 11A.6. CA thử ký chứng chỉ có SAN IP `127.0.0.1`. Profile `untrusted/` dùng một CA độc lập để kiểm launcher từ chối TLS. Tham số `-MySqlBin`, `-OpenSsl`, `-Candidate` và `-JavaHome` cho phép chỉ định công cụ ở vị trí khác.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\start-mysql-release-fixture.ps1
$fixtureProfiles = (Resolve-Path -LiteralPath (Read-Host 'Dán đường dẫn profile= từ kết quả trên')).Path
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\test-mysql-release-grants.ps1 -Fixture $fixtureProfiles
$env:JAVA_HOME = (Resolve-Path 'target/release-0.8.0-bootstrap/MinefieldAdventure/runtime').Path
mvn -o "-Dminefield.bootstrap.it=true" "-Dminefield.bootstrap.fixture=$fixtureProfiles" "-Dminefield.build.directory=target/10b2.2-operator-verification" "-Dtest=AdminBootstrapIT,ReleaseGrantPolicyTest,ProtectedArchiveDirectoryTest" test
```

Mỗi lần chạy ca hai JVM cần fixture mới chưa có Admin hoặc các username của test. Công cụ kiểm giao quyền tạm thời trên chính fixture 33531 và khôi phục grant sau mỗi ca. Recovery thuộc ranh giới tin cậy của người vận hành và cần `INSERT` vào `users` của candidate để khôi phục tài khoản từ archive. Ca quyền kiểm recovery bị từ chối khi cập nhật role, truy cập bảng `users` của catalog đầu hoặc gọi procedure đăng ký. Ca bootstrap kiểm runtime và recovery bị từ chối qua Service. Bootstrap console vẫn dùng TLS REQUIRED theo hợp đồng 11A.6.

Sau khi đối chiếu báo cáo, chạy lệnh dưới đây để dừng instance vừa tạo. Chỉ dùng thư mục fixture mà bước khởi tạo đã in. Giữ profile, khóa và log trong thư mục ACL đã cấp. Báo cáo chỉ cần trạng thái và số ca kiểm.

```powershell
$mysqlAdmin = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqladmin.exe'
& $mysqlAdmin "--defaults-file=$fixtureProfiles\root.cnf" --host=127.0.0.1 --port=33531 --protocol=TCP shutdown
```

## Các tab quản trị

| Tab | Thao tác thực tế |
|---|---|
| **Tổng quan hệ thống** | Chọn khoảng ngày hoặc mốc nhanh, chọn cách gom ngày/tuần/tháng và làm mới. Xem hoạt động tài khoản, kết quả ván, Campaign, sao và chỉ số Gold/XP. Chỉ số tài khoản/tài sản được ghi theo phạm vi bộ lọc hoặc thời điểm hiện tại như chú thích trên màn hình. Có xuất CSV theo lựa chọn bộ lọc khi tab cung cấp nút. |
| **Người chơi** | Danh sách và CSV chỉ gồm tài khoản PLAYER. Tìm tên đăng nhập hoặc tên hiển thị, lọc trạng thái, xem lịch sử, kỷ lục và tiến trình. **Khóa/Mở khóa** thu hồi phiên cũ. Bản mã nguồn cập nhật có thêm tạo tài khoản, sửa hồ sơ, đặt lại mật khẩu và điều chỉnh Gold/XP, túi đồ. Ngày giờ của bảng dùng giờ Việt Nam. |
| **Kết quả xếp hạng** | Lọc theo mode, độ khó, thời gian/ngày thi, người chơi và trạng thái. **Bảng công bố** hiển thị bảng hạng hiệu lực, Daily dùng ngày thi đã chọn. Chọn kết quả để xem chi tiết/replay. Với một chiến thắng có thể kiểm duyệt, nhập lý do khi loại kết quả. Khôi phục chỉ bỏ đúng quyết định còn hiệu lực, giữ các lý do gameplay, Gold/XP và tiến trình gốc. Từ 10B.2.4, ngày Daily bị loại cũng rời chuỗi trên màn Daily và dashboard. No Guess chờ proof ở lần đọc sau nếu lượt trước hết ngân sách. |
| **Adventure** | Chọn chương để chỉnh mô tả, hoặc chọn màn để xem trước và chỉnh bằng bản đồ trực quan. **Lưu bản nháp** chọn sẵn màn vừa lưu. Chạy **Kiểm chứng màn** rồi **Phát hành màn** khi chứng cứ đạt. **Thêm màn độc lập**, **Sao chép màn**, **Bật màn độc lập** và **Tắt màn độc lập** quản lý nội dung ngoài 30 slot Campaign. Replay Adventure có thanh tua, tiến/lùi và tốc độ. |
| **Nội dung** | Chọn nhóm vật phẩm/cửa hàng, thành tích hoặc nhiệm vụ. Bản sửa 10B.2.6 có trường thông số hiệu ứng cho sáu vật phẩm Adventure bên cạnh giá, mô tả và trạng thái bán. Với thành tích/nhiệm vụ, dùng metric, ngưỡng và phần thưởng trong form. Luật của thành tích đã mở hoặc nhiệm vụ đã gán vẫn được giữ. |
| **Lịch sử** | Chọn **Giao dịch Gold**, **Sử dụng vật phẩm** hoặc **Nhận thưởng**, lọc và xem trang/chi tiết. Mở replay từ thao tác liên kết phù hợp nếu ván có archive. CSV theo bộ lọc hoặc trang khi giao diện cung cấp lựa chọn. |
| **Nhật ký quản trị** | Lọc theo Admin, hành động, đối tượng, thời gian hoặc lý do. Xem thời điểm, actor, trạng thái và dữ liệu trước/sau khi có. Nhật ký giữ lịch sử quyết định và không hiển thị thông tin xác thực. |
| **Sao lưu/Khôi phục** | Dùng launcher release có đủ hai profile. Chọn thư mục backup đã bảo vệ, tạo archive MySQL, giữ nguyên tệp và SHA-256 hiển thị. Trước restore, đóng phiên game khác dùng chung route, chọn archive `.mfmysql`, kiểm catalog, checksum và thông tin trước khi nhập lý do xác nhận. Hệ thống tạo bản bảo vệ, nạp candidate và đổi route. Đăng nhập lại sau cutover. Mỗi cặp release hỗ trợ một lần đổi. Backup vẫn hoạt động sau đó. Giữ route và journal cùng backup, xem runbook nếu thiếu metadata. |

Các thao tác sửa, loại, khóa và publish dùng lý do một dòng theo form. Khi xuất CSV, chọn đích mới, đối chiếu phạm vi xuất và giữ file trong thư mục được phép. [Chi tiết nghiệp vụ Admin](admin-system.md) · [Backup/Restore MySQL](mysql-backup-restore.md) · [Sổ phát hiện](final-audit-findings.md).

### Tạo và chỉnh sửa người chơi trong bản chạy từ Eclipse

Hồ sơ ADMIN đặt nút **Quản trị** đầu tiên. ADMIN dùng hồ sơ, mật khẩu và thiết lập cá nhân. Để chơi, đăng xuất rồi đăng nhập bằng tài khoản PLAYER riêng. Nhật ký quản trị tiếp tục ghi danh tính Admin đã thực hiện thao tác.

1. Mở **Quản trị → Người chơi → Tạo người chơi**. Nhập tên đăng nhập, mật khẩu hai lần và lý do. Tài khoản mới có vai trò PLAYER. Màn chi tiết tự mở sau khi tạo.
2. Với tài khoản đã có, chọn hàng rồi bấm **Chi tiết**. Dùng **Sửa hồ sơ** để chỉnh tên hiển thị hoặc ảnh đại diện. Dùng **Đặt lại mật khẩu** khi người chơi quên mật khẩu. Phiên cũ bị từ chối ở thao tác có xác thực tiếp theo. Tên đăng nhập là định danh cố định. Quản lý ADMIN vẫn theo quy trình bootstrap và phân quyền hiện có.
3. Bấm **Điều chỉnh Gold/XP**, nhập `500` và `120` để cấp cho tài khoản demo, hoặc nhập số âm để trừ. Mỗi ô là mức thay đổi. Nhập `0` ở ô cần giữ số dư. Cấp độ được tính lại từ XP. **Điều chỉnh túi đồ** cho phép cộng hoặc trừ số lượng vật phẩm. Với đồ trang bị, tối đa một bản và tự tháo khi còn 0.
4. Nhập lý do cho mỗi thao tác và kiểm lại **Nhật ký quản trị**. Điều chỉnh xuất hiện ở hồ sơ, số dư và nhật ký Admin, còn lịch sử phần thưởng chỉ phản ánh phần thưởng gameplay. Các bảng kết quả và kỷ lục tiếp tục theo luật chơi.

Nếu Eclipse đã import `D:\MinefieldAdventure-MySQL`, chọn project và nhấn **F5**, đóng phiên chạy cũ rồi chạy lại `com.minefield.Main`. Với bản sao khác, tạo class [DisplayFormat.java](../src/main/java/com/minefield/view/DisplayFormat.java) trong package `com.minefield.view`, rồi chép nội dung các file sau từ project nguồn vào đúng package tương ứng.

- DAO và Service quản trị gồm [AccountDao.java](../src/main/java/com/minefield/dao/AccountDao.java), [AdminDao.java](../src/main/java/com/minefield/dao/AdminDao.java), [EconomyDao.java](../src/main/java/com/minefield/dao/EconomyDao.java), [AccountService.java](../src/main/java/com/minefield/service/AccountService.java), [Admin.java](../src/main/java/com/minefield/service/Admin.java) và [AdminService.java](../src/main/java/com/minefield/service/AdminService.java).
- Màn quản trị gồm [AdminPanel.java](../src/main/java/com/minefield/view/AdminPanel.java), [AdminUsersPanel.java](../src/main/java/com/minefield/view/AdminUsersPanel.java), [AdminAdventurePanel.java](../src/main/java/com/minefield/view/AdminAdventurePanel.java), [AdminAuditPanel.java](../src/main/java/com/minefield/view/AdminAuditPanel.java), [AdminBackupPanel.java](../src/main/java/com/minefield/view/AdminBackupPanel.java), [AdminContentPanel.java](../src/main/java/com/minefield/view/AdminContentPanel.java), [AdminDashboardPanel.java](../src/main/java/com/minefield/view/AdminDashboardPanel.java), [AdminHistoryPanel.java](../src/main/java/com/minefield/view/AdminHistoryPanel.java) và [AdminResultsPanel.java](../src/main/java/com/minefield/view/AdminResultsPanel.java).
- Màn người chơi gồm [AnalyticsPanel.java](../src/main/java/com/minefield/view/AnalyticsPanel.java), [AdventurePanel.java](../src/main/java/com/minefield/view/AdventurePanel.java), [CampaignPanel.java](../src/main/java/com/minefield/view/CampaignPanel.java), [GameFrame.java](../src/main/java/com/minefield/view/GameFrame.java), [LibraryPanel.java](../src/main/java/com/minefield/view/LibraryPanel.java), [ProgressionPanel.java](../src/main/java/com/minefield/view/ProgressionPanel.java) và [ShopPanel.java](../src/main/java/com/minefield/view/ShopPanel.java).
- Nhãn song ngữ trong `src/main/resources/i18n` gồm [messages.properties](../src/main/resources/i18n/messages.properties) và [messages_en.properties](../src/main/resources/i18n/messages_en.properties).

Các màn hình Swing hiển thị ngày `dd/MM/yyyy`, thời điểm theo giờ Việt Nam `UTC+7` và thời lượng theo giây. CSV tiếp tục dùng header, đơn vị và định dạng dữ liệu của báo cáo hiện tại.

### Quản lý màn độc lập và hiệu ứng từ 10B.2.6

1. Trong **Adventure**, chọn **Thêm màn độc lập**. Form điền sẵn ID gợi ý và bản đồ 5 × 6 có điểm bắt đầu, cửa thoát. Sửa tên tiếng Việt, tiếng Anh và ID ở đầu form. ID phải duy nhất và dùng 1–64 ký tự gồm chữ thường không dấu, chữ số hoặc dấu gạch ngang. Bạn cũng có thể chọn một phiên bản rồi bấm **Sao chép màn** và chỉnh ID/chương đích.
2. Ở tab **Bản đồ**, chỉnh số hàng/cột, chọn **Loại ô** rồi bấm vào ô cần đổi. Đặt điểm bắt đầu hoặc cửa thoát lên vị trí mới sẽ di chuyển ô đó. **Thiết lập màn** chứa chương, HP, giới hạn và tùy chọn **No Guess**. **Mục tiêu** chứa các điều kiện bắt buộc, tùy chọn và điều kiện sao. Người cần dán cấu hình có thể mở **JSON nâng cao** trong **Thiết lập màn**.
3. Nhập lý do và bấm **Lưu bản nháp**. Nếu ID trùng, thiếu điểm bắt đầu/cửa thoát, hoặc mục tiêu vượt số đối tượng trên bản đồ, lỗi hiện ngay trong form và giữ các thay đổi để sửa tiếp. Màn mới bắt đầu ở phiên bản 1. Với màn có sẵn, ID, chương, phiên bản và phần thưởng do hệ thống quản lý. Nếu màn đã có bản nháp thì **Chỉnh bản nháp** mở bản đó.
4. **Kiểm chứng màn** chạy kiểm tra đường đi và điều kiện ba sao. Với màn gắn nhãn No Guess, phép kiểm suy luận cũng phải đạt. **Phát hành màn** bật phiên bản đã kiểm.
5. **Tắt màn độc lập** ẩn phiên bản mới nhất khỏi danh sách mở ván. Để bật lại, chuyển bộ lọc sang **Mọi phiên bản**, chọn đúng phiên bản đã tắt và bấm **Bật màn độc lập**. Những ván đã lưu vẫn tiếp tục và xem lại theo layout cũ. Người chơi mở màn đã bật từ **Bản đồ thế giới → Màn độc lập**. Campaign giữ đủ 30 màn, 90 sao và kỷ lục theo phiên bản.
6. Trong **Nội dung**, chọn vật phẩm rồi **Sửa**. Trường hiệu ứng đặt lần chặn (1–10), HP (1–100), mìn hoặc ô an toàn kề (1–4), giây cộng thêm (1–3.600), hoặc lượt hoàn tác (1–10). Cấu hình mới áp dụng cho lần tiêu hao kế tiếp, kể cả đồ đã mua. Journal và biên nhận cũ giữ hiệu ứng đã áp dụng. Archive định dạng 4 cần ứng dụng chứa bản sửa 10B.2.6 trở lên.

Trình chỉnh sửa trực quan có trong bản chạy từ mã nguồn cập nhật ngày 08/12/2026. [Nghiệp vụ và bằng chứng](mysql-adventure-economy-progression.md).

## Lỗi thường gặp

| Hiện tượng | Cách xử lý |
|---|---|
| `Use an interactive console` | Mở PowerShell hoặc Windows Terminal tương tác, chạy lệnh trực tiếp. Dùng tối đa một đối số cổng. |
| `ADMIN_BOOTSTRAP_FAILED` | Kiểm MySQL đang chạy trên đúng cổng local, dùng đúng mật khẩu operator `minefield_dev`, kiểm V001 READY và các bước provision ở tài liệu release. Giữ nguyên grant hiện có trong khi chẩn đoán. |
| Admin đã tồn tại hoặc đăng nhập bị khóa | Dùng tài khoản Admin đang hoạt động. Nếu còn Admin khác thì kiểm trạng thái ở tab Người chơi. Khi mất quyền truy cập, báo người vận hành để xử lý recovery được phê duyệt. |
| Launcher báo lỗi cấu hình, kết nối hoặc schema | Kiểm hai profile của đúng tài khoản Windows, endpoint, ACL, TLS, 26 bước DONE và grant release. Dùng `--mysql-release-check` để phân biệt lỗi readiness với lỗi giao diện. |
| Restore báo bận, archive đổi hoặc hết candidate | Đóng các JVM liên quan theo quy trình, chọn và kiểm lại tệp được xác nhận, đối chiếu route. Nếu candidate đã dùng, bàn giao người vận hành theo quy trình release. |
| Thiếu route hoặc catalog hiển thị khác dự kiến | Dừng dùng gói 0.8.0 ở deployment bị ảnh hưởng. Giữ nhật ký, archive, cả hai catalog và các bản sao của route. Đối chiếu với người vận hành trước khi mở lại. Mã nguồn sửa B-05 sẽ chặn startup khi thấy dấu phục hồi. EXE/JAR 0.8.0 gốc vẫn mang hành vi đã kiểm toán. [Xử lý route](mysql-backup-restore.md#khi-route-thiếu-hoặc-mâu-thuẫn). |
