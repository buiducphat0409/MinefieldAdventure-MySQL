# Kiểm toán triển khai 10B.1d · MySQL 0.8.0

## D1 · Gói Windows, cấu hình và phân phối

| Hạng mục | Kết quả và giới hạn |
|---|---|
| JAR và EXE | Manifest có Main-Class com.minefield.Main, bytecode Main major 61 và tám phụ thuộc. File MinefieldAdventure.cfg có cùng classpath, dựa trên $APPDIR. So byte cho 12 bản sao ngoài gói và trong app gồm JAR chính, tám JAR, hai tệp license và NOTICE. EXE PE x64 (0x8664), Get-AuthenticodeSignature trả NotSigned. Chưa đo hành vi Windows SmartScreen. |
| Tài nguyên | So tên với toàn src/main/resources và không thiếu path. JAR có 55 file dưới assets, audio, i18n, database, adventure, progression. GameArt và AudioManager mở qua classpath. Luồng fallback của ảnh/thiết bị audio đã có kiểm thử lịch sử. |
| Quy trình đóng gói | package-windows.ps1 đọc version POM, yêu cầu JAR có Implementation-Version đúng, từ chối đích có sẵn; stage copy JAR/lib/NOTICE/licenses rồi gọi jpackage app-image. Nếu JAVA_HOME thiếu jmods, script đưa cả runtime-image; nhánh có jmods chọn module. Gói thật có java, javac, jshell và jpackage, cùng 69 thư mục legal theo module. Chưa build lại để xác nhận nhánh runtime rút gọn. |
| Hồ sơ ngoài project | Main dùng %LOCALAPPDATA%/MinefieldAdventure/mysql hoặc đường dẫn tuyệt đối minefield.mysql.release.home. Profile yêu cầu đủ cả runtime và recovery, cùng endpoint loopback, TLS và cặp catalog đã provision. Checks thực hiện trước mở cửa sổ. Filesystem vận hành gồm route, journal và archive, theo B-03/B-05. Hai mẫu ngoài app-image có DB_PASSWORD rỗng, không gặp *.local.properties trong cây phát hành. Dùng lại phép rà 19 JAR, 6.212 ZIP entry từ 11A.6 gắn với cùng digest; chưa diễn giải kết quả như bảo đảm tuyệt đối về secret. |
| Máy khác | Sao chép nguyên thư mục app-image cho EXE x64; luồng JAR cần Java 17 và giữ lib cùng cấp. Người nhận cần cả hướng dẫn và SQL provision từ bộ nguồn, MySQL local READY, TLS, hồ sơ ngoài gói có ACL và console bootstrap Admin lần đầu. Gói chạy chỉ có app, thư viện, NOTICE và mẫu, quy trình provision nằm trong workspace. Hồ sơ cũ xác nhận JAR/EXE từ working directory khác cùng máy. Chưa có máy Windows thứ hai. |

**Đối chiếu giấy phép.** FlatLaf có META-INF/LICENSE; SQLite JDBC có LICENSE và LICENSE.zentus trong metadata Maven; Connector/J có LICENSE chứa GPL và Universal FOSS Exception; Gson/Error Prone có Apache-2.0 bên ngoài; SLF4J API/Simple có MIT bên ngoài. OpenJDK có runtime/legal; JUnit scope test và không có trong tám JAR. Protobuf Java 4.31.1 thiếu toàn văn BSD-3-Clause trong bố cục phân phối đã kiểm, xem D-01. Khi phát hành ngoài phạm vi hiện tại cần hoàn tất hồ sơ cung cấp nguồn/các notices theo kênh phân phối dùng thực tế. [Giấy phép Protobuf v31.1](https://raw.githubusercontent.com/protocolbuffers/protobuf/v31.1/LICENSE) · [Điều kiện Universal FOSS Exception của Oracle](https://www.mysql.com/about/legal/licensing/foss-exception/).

**Phiên bản Java.** Java đi kèm tự báo 17.0.5, khớp hồ sơ JustJ/Temurin 17.0.5+8. Adoptium đã có các đợt bảo trì 17 mới hơn. D-02 ghi khoảng trống cập nhật runtime bên trong EXE. [Temurin 17.0.5+8](https://github.com/adoptium/temurin17-binaries/releases/tag/jdk-17.0.5%2B8) · [Lịch hỗ trợ Adoptium](https://adoptium.net/support/).

[Hướng dẫn triển khai 0.8.0](mysql-release-0.8.0.md) · [Biên bản Windows 11A.6](test-results.md#chốt-phát-hành-mysql-080).

## D2 · Khởi động, EDT và vòng đời tài nguyên

Main kiểm schema, grant và preset trên luồng khởi động trước khi nhờ EDT dựng cửa sổ. GameStyle.preload giải mã các atlas trước EDT; GameArt giữ cache theo khóa classpath cả khi ảnh lỗi. Điều này tránh đọc lại ở mỗi paint. Chi phí theme, tạo component/layout và cập nhật cây Swing vẫn ở EDT. Lần khởi động release qua EXE và JAR được chứng minh trên máy kiểm ở 11A.6. Phép đo định lượng D2 dùng startup CLI riêng, xem kết quả bên dưới.

| Nhóm | Ranh giới, dữ liệu đã có và rủi ro còn lại |
|---|---|
| Storage và truy vấn SQL | GameFrame task đưa JDBC vào executor; callback qua invokeLater và kiểm session. Analytics/Admin có worker. Dashboard No Guess có bước kiểm proof ngoài khóa ghi, mỗi cấu hình tối đa 3 giây, lô 32 và duyệt tiếp theo cursor. Phép đo lịch sử 20.000 ván MySQL ghi Dashboard 7.980 ms và leaderboard 3.930 ms. Dữ liệu và EXPLAIN từ fixture; thời gian này không bao hàm startup, paint hay toàn bộ các kiểu filter. |
| Solver và Validator | Solver worker nhận Observation, giới hạn 22 biến/350.000 node/1.200 ms tương tác, có kiểm cancel và revision. No Guess UI 100 thử/3 giây; Adventure validator có budget trạng thái và thời gian. C-01 nêu mất phân biệt khi một bước hết ngân sách. |
| RAM và hàng đợi ghi | Memento bàn giới hạn 80 mục mỗi ngăn. Journal lưu đủ lệnh cho replay. Save tạo bản sao archive trên EDT rồi giữ trong queue, worker tái kiểm journal cho MySQL. Không có backpressure hoặc gộp snapshot; xem D-04. Tài nguyên atlas giới hạn theo tập khóa và được dùng lại. |
| Timer/thread, lỗi callback | windowClosed dừng timer, worker theo card, audio và executor lưu. LibraryPanel seek và SolverPanel phân biệt worker hiện tại; callback của GameFrame có guard session, còn guard card được đặt ở từng call site. Trường hợp Adventure resume có guard dùng sai nơi gọi, xem D-03. Chưa đo heap/thread qua nhiều giờ hoặc lặp đóng/mở toàn workload. |
| Audio | AudioManager dùng worker riêng, giới hạn 4 cue chạy và 24 cue chờ, giữ cache PCM. Đổi cảnh dừng cue và đóng clip nhạc cũ, close đóng clip và yêu cầu shutdown. Test lịch sử dùng line mô phỏng; chưa nghe/đo line của thiết bị thật. |

Benchmark SQL và kết quả 20.000 dòng tại [biên bản 11A.3c](test-results.md). Bảng không suy ra tốc độ ở máy khác từ một fixture.

### Phép kiểm tập trung

**CLI readiness.** Dùng Java của app-image và đường dẫn tuyệt đối tới JAR. Working directory là docs, profile trỏ tường minh tới fixture đã dùng ở B5. Lệnh Java chạy với VM argument `-Dminefield.mysql.runtime.config=<profile-fixture-tuyệt-đối>`, đối số `-jar <JAR-tuyệt-đối> --mysql-runtime-check`. PowerShell Stopwatch đo từ trước khi tạo tiến trình đến khi nhận kết quả. Năm JVM mới trả READY trên MySQL 3306, lần lượt 8.626, 8.483, 8.475, 8.540 và 8.498 ms; trung vị **8.498 ms**, khoảng **8.475–8.626 ms**. Đo bao gồm khởi tạo JVM, driver, TLS, xác minh schema và đầu ra console. Không xóa cache hệ điều hành giữa lượt, không thu trace từng bước, không đo thời điểm GUI hiện, không dùng profile release. `--list-modules` xác nhận java.desktop, java.sql, java.management, jdk.crypto.ec và jdk.unsupported trong runtime thật.

**D-03, nút tiếp tục Adventure.** Bổ sung trường hợp `ui-adventure-resume` cho công cụ C6. Với JAR 0.8.0 trên GameFrame thật, tạo một slot Adventure hợp lệ trong SQLite riêng, đăng nhập, đến Home và bấm nút tiếp tục với tooltip Adventure trước khi mở thư viện. Callback ném NullPointerException từ openAdventure trên luồng AWT. Oracle xác nhận vẫn thấy nút ở Home. Fixture mới là `.cache/10b1c-ui-3490092861938997813/ui.db`. Lệnh Java từ gốc workspace dùng classpath JAR và lib như C6. [Công cụ](../scripts/AuditGameplayFixture.java) · [Lệnh Java](final-audit-gameplay.md#c6--kết-quả-kiểm-chứng-tập-trung).

Bằng chứng D1 và D2 dùng artifact hiện có. Các phép chạy mới gồm đọc cấu trúc, năm CLI trên profile runtime của fixture MySQL và một tình huống Swing dùng SQLite riêng. Chưa có VM/máy thứ hai, quét SmartScreen, trace startup GUI/MySQL release, phiên dài với đo heap/EDT hoặc vòng âm thanh qua thiết bị thật.

## D3 · Đối chiếu toàn bộ 10B.1

| Phạm vi | Critical | High | Medium | Low | Tổng mở |
|---|---:|---:|---:|---:|---:|
| A · Kiến trúc và truy vết | 0 | 0 | 6 | 6 | 12 |
| B · Bảo mật và toàn vẹn MySQL | 0 | 1 | 4 | 0 | 5 |
| C · Gameplay và nghiệp vụ | 0 | 0 | 3 | 2 | 5 |
| D · Triển khai và độ ổn định | 0 | 0 | 4 | 0 | 4 |
| **Tích lũy** | **0** | **1** | **17** | **8** | **26** |

| Căn cứ chính | ID và điều cần giữ khi đọc |
|---|---|
| Đã tái hiện hành vi runtime | B-05, C-01, C-02, C-05, D-03. B-05 đo route với JDBC thật; C-01 đo bước proof, đọc nhánh persistence qua mã; C-02 Engine/DAO thật trong transaction rollback; C-05/D-03 đo GameFrame trên SQLite. |
| Sai lệch được xác nhận qua mã | B-04, C-03. Khung Home có thể ghép các thời điểm khi có writer cạnh tranh; chuỗi Daily có hai định nghĩa khi có kiểm duyệt. |
| Yêu cầu chưa đáp ứng ở phạm vi ghi nhận | A-04–A-09, C-04, D-01. A-05/A-06 có thêm bằng chứng GUI C6. D-01 có phép kiểm gói và giấy phép gốc. |
| Rủi ro thiết kế hoặc vận hành | A-01–A-03, B-01–B-03, D-02, D-04. B-03 có quan sát ACL cha. D-02 có quan sát version thực. D-04 chưa có số đo backlog. |
| Khiếm khuyết hoặc giới hạn kiểm thử | A-10–A-12. Thiếu luồng MySQL release tương đương, trạng thái hệ thống từ test bootstrap, phép test import đỏ còn phụ thuộc trạng thái fixture. |

Đối chiếu trùng lặp theo nguyên nhân và oracle. A-05/A-06 giữ nguyên hai ID sau phép thử Swing C6. B-04 kiểm snapshot Home khi có writer khác; D-03 xảy ra cả khi có đúng snapshot vì callback chọn guard của thư viện. A-02 là phân bố trách nhiệm trong GameFrame; D-04 chỉ giữ phát hiện riêng về queue và bộ nhớ có thể kiểm bằng tải. A-10 là hành trình dưới grant tương đương release, còn Windows thứ hai là hạn chế môi trường chung. B-02 thuộc hợp đồng grant, D-01/D-02 thuộc nội dung gói. Các sửa lỗi 11A.4 và 213/94/1 lượt kiểm lịch sử giữ nguyên nhãn, không cộng vào 26 mục hay lượt đo mới.

Kết luận kiểm toán: có bằng chứng vận hành cùng máy và artifact MySQL 0.8.0 có thể đối chiếu. B-05 vẫn là rủi ro High chưa xử lý cho phục hồi. Phân phối và nghiệm thu cuối còn phụ thuộc khép các phát hiện và xác minh môi trường ghi tại D4. [Sổ phát hiện](final-audit-findings.md) · [Ma trận](final-audit-requirements-matrix.md) · [Độ bao phủ](final-audit-test-coverage.md).

## D4 · Bàn giao để triển khai 10B.2

Kế hoạch gồm tám checkpoint với oracle, quan hệ phụ thuộc và ánh xạ đủ 26 ID. Điểm vào là constructor/activate của MySqlRecoveryRoute và phép đo B-05. Gói 0.8.0 đã đối chiếu SHA-256 của toàn 434 file, JAR và EXE. Tập 179 file src cùng pom.xml khớp snapshot build. Công cụ AuditGameplayFixture chỉ thêm tình huống UI cho D-03. Phiên kiểm toán kết thúc tại 10B.1. [Hồ sơ triển khai sửa lỗi](handoff-10b1-to-10b2.md).
