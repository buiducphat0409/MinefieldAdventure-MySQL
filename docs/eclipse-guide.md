# Cài đặt, import và debug trong Eclipse

## 1. Chuyển project sang máy thành viên

Giữ `pom.xml`, `src/` (gồm main, test và resources), `scripts/`, `config/` chỉ gồm mẫu, `docs/`, README, CHANGELOG, MASTER_PROMPT, trạng thái dự án, giấy phép và notices. Eclipse tạo lại `.project`, `.classpath`, `.settings/` nếu project chưa có metadata dùng chung. Bỏ `.metadata/`, `.cache/`, `target/`, kho Maven cục bộ, log, DB, archive, hồ sơ `*.local.properties`, mật khẩu và private key khỏi gói nguồn. Có thể chuyển RC4 riêng để dựng fixture mà không cần build. CSDL MySQL được dựng lại từ SQL/V001 hoặc nạp bằng quy trình Backup/Restore được duyệt. [Danh mục](file-index.md) · [Recovery](mysql-backup-restore.md)

## 2. JDK, m2e và Maven

1. Cài Eclipse IDE for Java Developers có m2e, và JDK Temurin 17 x64. Chọn JVM khởi động Eclipse theo yêu cầu của bản Eclipse đã tải. JVM của **project** vẫn là JavaSE-17. Nếu dùng CLI, cài Maven 3.9.x và kiểm `java -version`, `javac -version`, `mvn -version` trong PowerShell. Đặt `JAVA_HOME` trỏ JDK 17 và đặt `%JAVA_HOME%\bin` trước trên PATH của terminal khi chạy Maven. [Eclipse](https://www.eclipse.org/downloads/packages/) · [Maven](https://maven.apache.org/install.html) · [Temurin đã ghim](https://github.com/adoptium/temurin17-binaries/releases/tag/jdk-17.0.21.1%2B2)
2. **Window → Preferences → Java → Installed JREs → Add → Standard VM**, chọn thư mục JDK. Trong **Execution Environments** gán JavaSE-17. Trong **Maven → User Settings**, chọn settings của máy nếu dùng mirror hoặc kho riêng. Lần đầu cần mạng hoặc kho cache đã có.
3. **File → Import → Maven → Existing Maven Projects**, chọn gốc có `pom.xml`, chọn `com.minefield:minefield-adventure` rồi **Finish**. Chờ tải dependency. Nếu thiếu, bấm phải project → **Maven → Update Project…** (Alt+F5), rồi **Project → Clean**. Connector/J 9.7.0, FlatLaf, Gson, SQLite JDBC và JUnit do Maven giải quyết. Kiểm tài nguyên dưới `src/main/resources` có trong classpath, không cài JAR JDBC thủ công.

Trên máy hiện tại, **Root Directory** là `D:\MinefieldAdventure-MySQL`, project Maven hiển thị phiên bản **1.0.0**. Không chọn thư mục `target` hoặc thư mục Eclipse workspace cũ làm Root Directory. Khi chạy Maven Clean trực tiếp, chỉ định `-Dminefield.build.directory=target/eclipse-build` để giữ các artifact đang lưu trong `target`.

## 3. Chuẩn bị MySQL trên máy mới

Cài MySQL Community Server 8.0.46 Windows x64 và Workbench nếu cần thao tác quản trị. Với máy học hoặc demo, dùng ứng viên 1.0.0 cùng script `start-mysql-release-fixture.ps1`, truyền `-Candidate`, `-JavaHome`, `-MySqlBin`, `-OpenSsl`. Script tạo MySQL riêng trên `127.0.0.1:33531`, dựng hai catalog V001 từ seed, cấp quyền theo release và sinh CA/truststore. Workbench có thể kết nối đúng cổng fixture để đọc metadata. [Tải Server](https://dev.mysql.com/downloads/mysql/8.0.html) · [Workbench](https://dev.mysql.com/downloads/workbench/) · [Lệnh 1.0.0](release-1.0.0.md)

Nếu chỉ có mã nguồn, người phát triển có thể tạo JAR phục vụ riêng cho fixture bằng `mvn '-Dminefield.build.directory=target/eclipse-fixture-build' '-DskipTests' package`, rồi dùng thư mục đó làm `-Candidate`. Triển khai dài hạn dùng trình tự Workbench và runner theo tài liệu phát hành, trên đúng instance được phân công. Giữ riêng SQL operator, runtime và recovery, dùng TLS xác minh danh tính khi CA/SAN phù hợp. Lưu credential ngoài project ở thư mục có ACL và giữ cùng một route cho các JVM dùng cùng cặp catalog. [Triển khai thủ công](mysql-release-0.8.0.md#trình-tự-workbench-và-jdbc)

## 4. Run và Admin

Tạo **Run Configurations → Java Application**. Chọn project và Main class `com.minefield.Main`, JavaSE-17 ở tab **JRE**, thư mục làm việc là gốc project. Ở tab **Arguments**, thêm VM argument `-Dminefield.mysql.release.home="C:\đường-dẫn-tuyệt-đối-tới-fixture"` thay bằng đường dẫn `profile=` của script. Đặt Program arguments là `--mysql-release-check` để kiểm READY. Khi đã đạt, bỏ Program arguments và chạy lại để mở Swing. Hai profile local và route ở thư mục đã chỉ định. Với cài đặt tiêu chuẩn có thể dùng đường dẫn mặc định trong LocalAppData. [Cấu hình launcher](mysql-release-0.8.0.md#tệp-cấu-hình-và-launcher)

Khởi tạo Admin bằng Windows PowerShell tương tác từ gốc project, dùng JAR có `lib/` và tài khoản SQL operator của fixture. Console Eclipse có thể thiếu chức năng nhập ẩn. Ví dụ dưới đây dùng ứng viên 1.0.0 và fixture 33531. Nhập mật khẩu SQL ở prompt, sau đó tạo username và mật khẩu game. Khi có `ADMIN_BOOTSTRAP_OK`, đăng nhập ở màn chung rồi mở **Quản trị** trong hồ sơ. [Quy tắc bootstrap](admin-guide.md#khởi-tạo-admin-đầu-tiên)

```powershell
$candidate = (Resolve-Path 'target/release-1.0.0').Path
$java = Join-Path $env:JAVA_HOME 'bin/java.exe'
& $java -cp "$candidate/minefield-adventure.jar;$candidate/lib/*" com.minefield.database.AdminBootstrap 33531
```

## 5. JUnit và Debug

- Chọn lớp như `BoardTest` hoặc `AdventureTest` dưới `src/test/java` → **Run As → JUnit Test**. CLI có thể chạy tập trung bằng `mvn '-Dminefield.build.directory=target/eclipse-test' '-Dtest=BoardTest,AdventureTest' test`. `DesktopTest` cần desktop thật cho cửa sổ Swing. Các IT MySQL có fixture và tham số riêng, chạy theo biên bản rồi đối chiếu danh tính, cổng và schema thử trước khi chạy. [Kiểm thử](test-plan.md)
- Đặt breakpoint bằng cách bấm đúp lề trái editor; chạy cấu hình bằng **Debug**. Bắt đầu ở `Main.main`, `GameRun.execute` hoặc `MySqlRecoveryService.restore` tùy luồng. Dùng Variables và Call Stack, F5 đi vào/F6 qua bước/F8 tiếp tục. Breakpoint giữ EDT sẽ đóng băng UI, giữ transaction có thể giữ khóa. Dùng fixture và **Suspend Thread** khi cần xem worker khác vẫn hoạt động.
- Với “release version 17 not supported”, kiểm JDK của Maven và Compiler Compliance. Với lỗi m2e, kiểm User Settings, mirror, Offline, rồi Update Project. Với “No suitable driver”, kiểm Maven Dependencies hoặc `lib/` bên JAR. Với lỗi MySQL, kiểm listener, quyền/profile và thông báo READY; CA sai hoặc SAN không khớp phải được sửa ở chứng chỉ hoặc tên kết nối. Với thiếu hình, âm thanh hoặc bundle, kiểm đúng chữ hoa/thường và tài nguyên xuất hiện ở output. Với route thiếu/mâu thuẫn, để nguyên chứng cứ và theo hướng dẫn recovery. [Xử lý route](mysql-backup-restore.md#khi-route-thiếu-hoặc-mâu-thuẫn)
