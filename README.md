# Minefield Adventure

## Ứng viên 1.0.0

Ứng viên trong `target/release-1.0.0` có JAR và Windows app-image. Import project tại `D:\MinefieldAdventure-MySQL`, chọn JavaSE-17 và chạy `com.minefield.Main` với profile MySQL đã READY. D-02 còn mở, đang chờ biên bản JAR/EXE và nghe âm thanh trên Windows sạch trước khi công bố. [Hồ sơ 1.0.0 và SHA-256](docs/release-1.0.0.md) · [Eclipse và chuyển máy](docs/eclipse-guide.md)

## Tài liệu cuối 10B.3

Đọc [Hướng dẫn Eclipse và MySQL](docs/eclipse-guide.md) để dựng môi trường, [bản đồ mã nguồn](docs/source-code-guide.md) để lần từ UI đến Engine/Service/DAO, và [kịch bản bảo vệ](docs/demo-guide.md) để chuẩn bị demo. [Hồ sơ bàn giao 10B.4](docs/handoff-10b3-to-10b4.md) nối 26 phát hiện, 38 yêu cầu và các bằng chứng. RC4 ở trạng thái ứng viên, D-02 chờ Windows sạch và âm thanh thực tế.

## Kỷ lục, phần thưởng và khôi phục mật khẩu

Bản chạy từ Eclipse hiển thị ván thắng ngoài xếp hạng kèm lý do. **Chuyên gia dò mìn (Bảng xếp hạng)** ưu tiên ván chính thức, rồi tới ván có trợ giúp, bàn đã biết và Daily luyện lại trong cùng catalog MySQL. Gợi ý và giải một bước Daily miễn phí. Tự giải tốn 100 Gold một lần mỗi ván, với thưởng ván thắng 10% nếu còn lượt thưởng luyện. Thắng Daily có trợ giúp tính nhiệm vụ hôm nay. Người chơi có thể chuẩn bị mã dùng một lần để tự đặt lại mật khẩu. [Cách dùng](docs/user-guide.md#tự-khôi-phục-mật-khẩu-người-chơi) · [Luật xếp hạng](docs/statistics-leaderboard.md#chính-sách-hợp-lệ)

## Hướng dẫn Admin MySQL

Trong **Quản trị → Adventure**, bản chạy từ Eclipse hỗ trợ thêm và chỉnh bản nháp bằng bản đồ bấm để đặt từng loại ô. Thông báo lỗi hiện ngay trong biểu mẫu. [Cách thêm, sửa và phát hành màn](docs/admin-guide.md#quản-lý-màn-độc-lập-và-hiệu-ứng-từ-10b26)

Hồ sơ bản chạy từ Eclipse xếp hai nút cùng kích thước mỗi hàng. Đăng nhập bằng ADMIN để mở **Quản trị** ngay ở đầu nhóm nút và dùng các thiết lập tài khoản. Đăng nhập bằng PLAYER để chơi. Tab **Người chơi** và CSV của tab chỉ gồm tài khoản PLAYER.

Bản chạy từ mã nguồn hỗ trợ tạo PLAYER, sửa hồ sơ, đặt lại mật khẩu và điều chỉnh Gold/XP, túi đồ có ghi nhật ký. Ngày giờ trên Swing dùng `dd/MM/yyyy` và giờ Việt Nam, thời lượng dùng giây. [Thao tác và file để chép vào Eclipse](docs/admin-guide.md#tạo-và-chỉnh-sửa-người-chơi-trong-bản-chạy-từ-eclipse)

Cách khởi tạo Admin đầu tiên từ PowerShell, đăng nhập bằng JAR/EXE/Eclipse, sử dụng từng tab và xử lý lỗi thường gặp. [Hướng dẫn Admin](docs/admin-guide.md)

B-05 đã sửa ở mã nguồn và kiểm trên MySQL fixture. Gói 0.8.0 gốc được giữ làm đối chứng. [Kiểm thử 10B.2.1](docs/test-results.md) · [Xử lý khi thiếu route](docs/mysql-backup-restore.md#khi-route-thiếu-hoặc-mâu-thuẫn)

Bản sửa 10B.2.1–10B.2.2 bổ sung ACL riêng cho thư mục archive, thu hồi phiên sau đổi mật khẩu và đối chiếu grant MySQL theo manifest. Fixture 33531 đã xác minh grant, bootstrap, TLS và ACL bằng tài khoản vận hành. [Hướng dẫn và lệnh kiểm](docs/admin-guide.md)

10B.2.3 đã xử lý Undo của ván Custom/Training có tài khoản, gộp snapshot Home và tách kiểm import nguyên seed khỏi kiểm nhập lại ở đích MATCHED. [Kết quả MySQL và Swing](docs/test-results.md)

10B.2.4 giữ trạng thái chờ khi No Guess hết ngân sách, đồng bộ chuỗi Daily qua kiểm duyệt và dùng chung lý do xếp hạng giữa màn kết quả và Lịch sử. [Kết quả 10B.2.4](docs/test-results.md)

10B.2.5 sửa tiếp tục ván Adventure từ Home, gộp autosave đang chờ và chờ xác nhận lưu khi chuyển ván hoặc đóng cửa sổ. [Kiến trúc và biên bản kiểm thử](docs/architecture.md)

10B.2.6 thêm quản lý màn Adventure độc lập và sửa thông số sáu vật phẩm. Campaign vẫn có 30 màn và 90 sao. [Hướng dẫn Admin](docs/admin-guide.md)

10B.2.7 đồng bộ ngôn ngữ theo tài khoản, thêm timeline Replay Adventure, lọc History và Splash khi khởi động. Mục **Ô và điều khiển** lưu kích thước ô, phím và mặc định dấu hỏi của bàn luyện tập. [Biên bản kiểm thử](docs/test-results.md)

Ứng viên 10B.2.8 ở `target/10b2.8-rc4` dùng Temurin 17.0.21.1+2. Ba ca MySQL legacy đã đạt và bộ nguồn tương ứng đã có checksum. 25/26 phát hiện đã đóng. D-02 chờ biên bản chạy JAR/EXE và nghe âm thanh trên Windows sạch. [Checklist Windows sạch](docs/handoff-10b2-to-10b3.md) · [Bộ nguồn RC4](docs/rc4-source-distribution.md)

| Đường dẫn | Mục đích |
|---|---|
| `src/main/java/com/minefield/model/ControlSettings.java` | Tùy chọn ô, phím, cách di chuyển và dấu hỏi theo tài khoản. |

| Đường dẫn | Mục đích |
|---|---|
| `src/main/java/com/minefield/view/GameStorage.java` | Tuần tự hóa lưu nền, gộp autosave theo writer và hoàn tất lưu khi đóng cửa sổ. |
| `src/main/java/com/minefield/model/AdminHistory.java` | Bộ lọc và bản ghi lịch sử dùng chung giữa DAO, Service và UI. |
| `src/main/java/com/minefield/model/PlayerProfile.java` | Dữ liệu hồ sơ hiển thị của người chơi. |
| `src/main/java/com/minefield/i18n/Messages.java` | Nạp bundle ngôn ngữ cho launcher, CLI và Swing. |
| `src/test/java/com/minefield/view/GameStorageTest.java` | Kiểm giới hạn autosave và lần lưu tiếp theo sau lỗi worker. |

| Đường dẫn | Mục đích |
|---|---|
| `docs/admin-guide.md` | Hướng dẫn vận hành Admin MySQL bằng tiếng Việt. |
| `scripts/protect-mysql-archive-directory.ps1` | Chuẩn bị thư mục archive mới/rỗng chỉ cho chủ sở hữu Windows. |
| `scripts/CheckReleaseGrants.java` | Đối chiếu grant release runtime/recovery bằng kết nối chỉ đọc metadata. |
| `src/main/java/com/minefield/database/ProtectedArchiveDirectory.java` | Kiểm ACL Windows trước khi ghi archive MySQL. |
| `src/main/java/com/minefield/database/ReleaseGrantPolicy.java` | Đối chiếu quyền của chính kết nối MySQL với manifest. |
| `src/main/resources/database/mysql/release-grants.txt` | Danh mục quyền release được duyệt, độc lập checksum V001. |
| `src/test/java/com/minefield/database/ProtectedArchiveDirectoryTest.java` | Kiểm ACL thư mục và tệp archive trên fixture Windows. |
| `src/test/java/com/minefield/database/ReleaseGrantPolicyTest.java` | Kiểm danh mục grant và cô lập cấu hình bootstrap. |
| `src/test/java/com/minefield/database/MySqlRecoveryRouteIT.java` | Kiểm chặn khởi tạo nhầm và hai cửa sổ crash của route trên MySQL cô lập. |
| `scripts/start-mysql-import-fixture.ps1` | Tạo MySQL fixture dùng một lần trên loopback cổng 33318 cho ca import từ seed. |
| `scripts/start-mysql-release-fixture.ps1` | Tạo fixture MySQL 33531 với quyền tương đương release và chứng chỉ thử. |
| `scripts/test-mysql-release-grants.ps1` | Kiểm launcher 33531 từ chối grant thiếu, grant thừa và CA không tin cậy. |
| `scripts/test-mysql-legacy-recovery.ps1` | Dựng fixture 33532 và chạy ba ca khôi phục, quyền hạn 11A.5b/c. |

## Kiểm toán độc lập 10B.1 · Hoàn tất 02/12/2026

MySQL 0.8.0 có bằng chứng vận hành trên máy kiểm. Kiểm toán ghi 26 mục mở gồm 1 High, 17 Medium và 8 Low. B-05 về chọn catalog khi thiếu route đứng đầu kế hoạch khắc phục. Kiểm phân phối trên máy Windows thứ hai và kiểm âm thanh thật còn chờ môi trường. [Kết luận kiểm toán](docs/final-audit-10b1.md) · [Kế hoạch 10B.2](docs/handoff-10b1-to-10b2.md)

| Đường dẫn | Mục đích |
|---|---|
| `docs/final-audit-deployment.md` | Kiểm gói, giấy phép, hiệu năng, vòng đời tài nguyên và đối chiếu phát hiện A–D. |
| `docs/handoff-10b1-to-10b2.md` | Thứ tự khắc phục, phụ thuộc và tiêu chí nghiệm thu từng checkpoint 10B.2. |
| `docs/handoff-10b2-to-10b3.md` | Bằng chứng ứng viên, cách build lại, fixture quyền phát hành và kiểm Windows sạch. |
| `docs/handoff-10b3-to-10b4.md` | Bàn giao tài liệu, kết quả 26 phát hiện và 38 yêu cầu, điều kiện nghiệm thu 10B.4. |
| `docs/release-1.0.0.md` | Hồ sơ ứng viên 1.0.0, checksum, tương thích archive, truy vết nghiệm thu và hướng dẫn dựng MySQL thử. |
| `docs/windows-clean-test-guide.md` | Bộ kiểm thử RC4 chuyển máy, lệnh dựng fixture và mẫu checklist JAR/EXE, gameplay và âm thanh. |
| `docs/rc4-source-distribution.md` | Mã nguồn tương ứng, checksum và giấy phép của Connector/J và Temurin dùng trong RC4. |

## Kiểm toán độc lập 10B.1c · 02/12/2026

Đã hoàn tất C1–C6, với 5 phát hiện mới gồm 3 Medium và 2 Low. MySQL fixture xác nhận lỗi lưu sau Undo cuối ván Custom/Training. GameFrame xác nhận nhãn xếp hạng lệch khi thua. Phép thử progression mở được 30 mã trên SQLite riêng. Tích lũy 22 phát hiện. Bàn giao 10B.1d tại hiệu năng và phân phối Windows. [Biên bản](docs/final-audit-gameplay.md) · [Kết luận chung](docs/final-audit-10b1.md)

| Đường dẫn | Mục đích |
|---|---|
| `docs/final-audit-gameplay.md` | Kiểm toán gameplay, nghiệp vụ và giao diện C1–C6, bằng chứng fixture và giới hạn. |
| `scripts/AuditGameplayFixture.java` | Phép kiểm bằng JAR phát hành cho No Guess, Undo MySQL, thành tích và lỗi điều hướng Swing. |

## Kiểm toán độc lập 10B.1b · 02/12/2026

Có 5 phát hiện mới gồm 1 High và 4 Medium. B-05 đã tái hiện trên MySQL thật khi khôi phục journal mà thiếu route sau cutover. Tích lũy 17 mục mở. Điểm bàn giao 10B.1c bắt đầu ở Board.observe và Solver.analyze. [Kết luận và bàn giao](docs/final-audit-10b1.md) · [Bằng chứng MySQL](docs/final-audit-security-mysql.md)

| Đường dẫn | Mục đích |
|---|---|
| `docs/final-audit-security-mysql.md` | Kiểm toán B1–B5, ranh giới quyền, giao dịch, phục hồi và bằng chứng. |
| `scripts/AuditMySqlFixture.java` | Kiểm metadata MySQL thật và diễn tập chọn catalog sau khi mở lại route của fixture 11A.5c. |

## Kiểm toán độc lập 10B.1a · 01/12/2026

Đã hoàn tất kiểm toán kiến trúc, truy vết yêu cầu và bằng chứng kiểm thử của MySQL 0.8.0. Có 12 phát hiện mở cho 10B.2. Chức năng cần đối chiếu khi demo gồm ngôn ngữ sau khi rời hồ sơ, điều khiển Replay Adventure và lọc khoảng ngày trong lịch sử. Điểm bàn giao là 10B.1b về xác thực, quyền, giao dịch và recovery. [Biên bản](docs/final-audit-10b1.md) · [Sổ phát hiện](docs/final-audit-findings.md) · [Ma trận](docs/final-audit-requirements-matrix.md) · [Kiểm thử](docs/final-audit-test-coverage.md)

| Đường dẫn | Mục đích |
|---|---|
| `docs/final-audit-10b1.md` | Baseline, kiểm toán kiến trúc và bản đồ rủi ro cho các phiên sau. |
| `docs/final-audit-findings.md` | Phát hiện mở, mức độ, điều kiện kiểm, bằng chứng và ca nghiệm thu sau sửa. |
| `docs/final-audit-requirements-matrix.md` | Đối chiếu 38 hợp đồng theo đặc tả với nguồn và bằng chứng hành vi. |
| `docs/final-audit-test-coverage.md` | Độ bao phủ theo suite, ánh xạ 118 ca SQLite, môi trường và quyền SQL. |

## MySQL 0.8.0 · Phát hành 01/12/2026

Launcher mặc định đọc hồ sơ MySQL phát hành ngoài JAR. Catalog ban đầu `minefield_adventure` và candidate cùng đạt V001 READY. Hai tài khoản phát hành dùng TLS 1.3 và đã kiểm đúng ma trận quyền trên 3306. Launcher và recovery seed đã kiểm trên cặp phát hành. [Hướng dẫn triển khai và trạng thái](docs/mysql-release-0.8.0.md).

Player và Admin đăng nhập chung. Người vận hành tạo Admin đầu tiên bằng lệnh console riêng. Nhãn “Mật khẩu mới” và “New password” giữ giới hạn 10–128 ở validation. Artifact đã nghiệm thu nằm trong `target/release-0.8.0-bootstrap`. Dùng JAR cùng `lib/` hoặc EXE trong nguyên thư mục app-image. Đã chạy cả hai trên MySQL 3306 với ACL AppData được bảo vệ. Hồi quy đạt 213/213. Hồ sơ này là baseline của cuộc kiểm toán 10B.1. [Hướng dẫn triển khai](docs/mysql-release-0.8.0.md) · [Kiểm thử và SHA-256](docs/test-results.md#chốt-phát-hành-mysql-080) · [Bàn giao kiểm toán](docs/handoff-11a6-to-10b1.md).

| Đường dẫn | Mục đích |
|---|---|
| `docs/handoff-11a6-to-10b1.md` | Hồ sơ bản phát hành MySQL 0.8.0 và phạm vi kiểm toán độc lập 10B.1. |
| `docs/mysql-release-0.8.0.md` | Catalog phát hành, ACL hồ sơ, launcher, recovery, Maven và smoke JAR/Windows app-image bằng tài khoản vận hành. |
| `scripts/provision-11a6-release-accounts.sql` | Tạo tài khoản TLS và schema candidate để runner chuẩn bị V001. |
| `scripts/install-11a6-release-grants.sql` | Cài trigger candidate, grants theo bảng và metadata chỉ đọc cho cặp phát hành. |
| `scripts/install-11a6-admin-bootstrap.sql` | Cài routine đăng ký chỉ tạo PLAYER và thu hẹp quyền ghi bảng users của runtime. |
| `src/main/java/com/minefield/database/AdminBootstrap.java` | Lệnh console xác thực MySQL operator và tạo Admin đầu tiên. |
| `src/test/java/com/minefield/database/AdminBootstrapIT.java` | Kiểm bootstrap, grant runtime, khôi phục một lần và thưởng Classic/Daily trên fixture MySQL. |
| `src/test/java/com/minefield/service/AccountFixtures.java` | Dựng Admin chỉ trong fixture SQLite để kiểm vai trò và UI. |
| `config/release-runtime.example.properties` | Mẫu hồ sơ runtime phát hành bên ngoài ứng dụng. |
| `config/release-recovery.example.properties` | Mẫu hồ sơ nạp candidate phát hành bên ngoài ứng dụng. |
| `src/test/java/com/minefield/database/MySqlReleaseConfigurationTest.java` | Kiểm tách profile, phạm vi archive và bảo toàn catalog cũ sau cutover. |

## 11A.5c · Tài khoản triển khai MySQL

11A.5 đã nghiệm thu tổng hợp trên MySQL 8.0.46 cổng 3306. Hai account hạn quyền dùng TLS 1.3, kiểm V001 chỉ đọc và thực hiện Backup/Restore, maintenance và đổi đích trên hai fixture. Đã đối chiếu 351 dòng trên 23 bảng, kiểm thu hồi phiên cũ và xác nhận restore trong GameFrame. Điểm bàn giao là 11A.6. [Hướng dẫn và ma trận quyền](docs/mysql-deployment-accounts.md) · [Bằng chứng](docs/test-results.md#11a5c--deployment-accounts).

| Đường dẫn | Mục đích |
|---|---|
| `docs/mysql-deployment-accounts.md` | Ma trận quyền, profile, metadata V001 và quy trình nghiệm thu tài khoản triển khai. |
| `scripts/provision-11a5c-deployment-accounts.sql` | Tạo hai account TLS và chuẩn bị fixture cho runner. |
| `scripts/install-11a5c-deployment-grants.sql` | Cài trigger V001 và grant theo bảng cho hai fixture. |
| `scripts/install-11a5c-readiness-metadata.sql` | Cài hai hàm chỉ đọc và cập nhật hai view metadata, giữ quyền SELECT của các profile triển khai. |
| `config/runtime.example.properties` | Mẫu cấu hình cục bộ cho minefield_app. |
| `config/recovery.example.properties` | Mẫu cấu hình cục bộ cho account nạp candidate. |
| `src/test/java/com/minefield/database/MySqlDeploymentAccountsIT.java` | Hai ca MySQL opt-in cho từ chối vượt quyền, kiểm trigger có rollback, backup và đổi đích bằng account recovery. |

## 11A.5b · MySQL Backup/Restore

11A.5b đã nghiệm thu trên MySQL 8.0.46 cổng 3306. Cả hai schema recovery đạt V001 READY. Backup JDBC, kiểm checksum, restore candidate 351 dòng trên 23 bảng, đổi đích, thu hồi phiên và khóa nhiều JVM đều đạt. Luồng tạo, kiểm tra và xác nhận restore đã chạy trong GameFrame qua `--mysql-recovery`. Điểm bàn giao là 11A.5c. [Biên bản](docs/test-results.md#11a5b--mysql-backuprestore) · [Quy trình và lớp Java](docs/mysql-backup-restore.md).

| Đường dẫn | Mục đích |
|---|---|
| `docs/mysql-backup-restore.md` | Đặc tả archive, restore candidate, route, recovery, test và quyền 11A.5b. |
| `scripts/provision-11a5b-restore-test.sql` | Cấp hai catalog recovery với quyền giới hạn theo schema. |
| `scripts/install-v001-triggers-restore-test.sql` | Cài trigger V001 cho hai catalog sau checkpoint STARTED. |
| `src/main/java/com/minefield/database/MySqlBackupArchive.java` | Chụp snapshot, ghi và xác minh archive có kiểu, nạp candidate. |
| `src/main/java/com/minefield/database/MySqlRecoveryRoute.java` | Lease liên JVM, journal, đổi catalog, thế hệ phiên và factory nạp candidate. |
| `src/main/java/com/minefield/service/MySqlRecoveryService.java` | Phân quyền ADMIN, snapshot qua runtime, nạp candidate qua profile recovery và đổi route. |
| `src/test/java/com/minefield/database/MySqlBackupArchiveIT.java` | Thử archive hỏng, snapshot InnoDB, JVM dừng, khóa và phục hồi. |

## 11A.5a · Chuyển dữ liệu SQLite

CLI Java vận hành kiểm ảnh SQLite, lập Dry Run, nhập staging và validate 23 bảng. 11A.5a dùng hai schema staging local cho ảnh 11A.1 và fixture Engine/Service. Đọc [hướng dẫn staging, lệnh Eclipse và đối soát](docs/mysql-data-migration.md).

11A.5a đã nghiệm thu trên MySQL 8.0.46 tại cổng 3306. Cả ảnh 11A.1 và fixture 351 hàng khớp trên 23 bảng mỗi schema. Ca tích hợp xác nhận rollback, phục hồi sau dừng JVM và nhập lại. Cả hai vai trò demo đăng nhập được trên stage và test. Điểm bàn giao tiếp theo là 11A.5b. [Biên bản](docs/test-results.md#xác-nhận-11a5a-trên-cổng-3306--30112026).

| Đường dẫn | Mục đích |
|---|---|
| `docs/mysql-data-migration.md` | Nguồn, đối soát 23 bảng, vận hành staging, thiết kế giao dịch và phục hồi import. |
| `scripts/provision-11a5a-staging.sql` | Provision hai schema staging cô lập và quyền DDL/DML cần dùng. |
| `scripts/install-v001-triggers-stage.sql` | Cài bốn trigger V001 cho staging ảnh 11A.1 khi MySQL trả 1419. |
| `scripts/install-v001-triggers-stage-fixture.sql` | Cài bốn trigger V001 cho staging fixture nghiệp vụ. |
| `scripts/VerifyMigratedDemoAccounts.java` | Kiểm đăng nhập hai vai trò từ hồ sơ cục bộ và chỉ xuất trạng thái. |
| `src/main/java/com/minefield/database/SqliteMigrationSource.java` | Đọc ảnh SQLite, kiểm checksum/WAL/schema, báo metadata và nâng bản sao. |
| `src/main/java/com/minefield/database/MySqlDataMapping.java` | Lập mapping theo metadata, so cột/khóa/FK và băm dữ liệu. |
| `src/main/java/com/minefield/database/MySqlDataMigration.java` | Lập kế hoạch, nạp staging nguyên tử, xác minh và đối soát khi chạy lại. |
| `src/test/java/com/minefield/database/SqliteMigrationSourceTest.java` | Kiểm tính toàn vẹn nguồn, ảnh WAL, tệp cũ và fixture nghiệp vụ. |
| `src/test/java/com/minefield/database/MySqlDataMigrationIT.java` | Kiểm Dry Run, xung đột, rollback, crash và nghiệp vụ trên MySQL. |
| `src/test/java/com/minefield/service/MigrationBusinessFixture.java` | Tạo và kiểm fixture qua các API nghiệp vụ của SQLite và MySQL. |

## 11A.4 · Tính nhất quán giao dịch

11A.4 đã nghiệm thu. Phiên Codex tiếp theo bắt đầu 11A.5 tại workspace `D:\MinefieldAdventure-MySQL`. [Hồ sơ bàn giao 11A.4 → 11A.5](docs/handoff-11a4-to-11a5.md).

Đơn mua, phần thưởng, lượt dùng đồ và phiên chơi dùng định danh bền vững để đối soát sau khi mất phản hồi COMMIT. Khi chưa thể xác minh, giao diện hiển thị trạng thái chưa xác định. MySQL tiếp tục dùng baseline V001. Nghiệm thu đạt 86/86 ca MySQL và 202/202 ca hồi quy. JAR kiểm chứng nằm tại `target/11a4/minefield-adventure.jar`, chạy cùng thư mục `lib` bằng `java -jar target/11a4/minefield-adventure.jar --mysql-test`. [Kiểm toán giao dịch và cách đối soát](docs/mysql-consistency-audit.md) · [Biên bản kiểm thử](docs/test-results.md).

| Đường dẫn | Nội dung |
|---|---|
| `docs/handoff-11a4-to-11a5.md` | Hồ sơ cho phiên Codex mới, gồm baseline 11A.4, phạm vi 11A.5–11A.6 và tiêu chí nghiệm thu. |
| `docs/mysql-consistency-audit.md` | Ma trận 29 nhóm, thứ tự khóa, phát hiện, bằng chứng và đối chiếu 64 ca còn lại. |
| `src/test/java/com/minefield/service/MySqlCommitProbe.java` | Kết nối thử có điểm hẹn ở commit và timeout JDBC cục bộ cho Swing. |

## 11A.3c · Analytics và Administration trên MySQL

MySQL V001 có Statistics, Leaderboard, lịch sử và Admin gồm Dashboard, tài khoản, kết quả, nội dung, audit và CSV. Chạy `java -jar target/11a3c/minefield-adventure.jar --mysql-test` để mở GameFrame trên schema test. Launcher mặc định vẫn dùng SQLite. Backup/Restore MySQL thuộc 11A.5. [Hướng dẫn](docs/demo-guide.md) · [Thiết kế](docs/mysql-analytics-administration.md) · [Kết quả](docs/test-results.md).

## 11A.3b · Adventure, Economy và Progression trên MySQL

11A.3b đã hoàn thành. Tuyến MySQL nối lại kết quả Classic và Adventure với Gold, XP, sao, mở khóa và Reward Claims trên cùng giao dịch MySQL V001. Kiểm thử thực tế đi đủ 30 màn và đạt 90 sao. Launcher Swing đầy đủ 0.7.0 tiếp tục dùng SQLite trong giai đoạn chuyển Analytics và quản trị. [Thiết kế 11A.3b](docs/mysql-adventure-economy-progression.md) · [Kết quả](docs/test-results.md).

## 11A.3a · Account và lưu ván MySQL

11A.3a đã hoàn thành phạm vi chuyển đổi đã định. Tuyến AccountService MySQL dùng V001 cho đăng ký, hồ sơ, cài đặt, lưu ván, Replay và Daily. Đã đạt 26 ca MySQL và 202 ca hồi quy nền. Điểm tiếp tục là 11A.3b. Kết quả thắng/thua chờ tích hợp transaction phần thưởng ở 11A.3b. [Luồng dữ liệu và ca kiểm](docs/mysql-account-gameplay.md) · [Chạy thử](docs/demo-guide.md).

## 11A.2 · Nền tảng MySQL

11A.2 đã hoàn thành. Hai schema V001 đều READY trên MySQL 8.0.46, mỗi schema có bốn trigger và 26 checkpoint DONE. Hồ sơ nghiệm thu sử dụng kết quả 11/11 ca tích hợp MySQL trên schema test. Điểm tiếp tục là 11A.3a – Account và Gameplay Persistence. [Cài trên máy thành viên](docs/mysql-setup-guide.md) · [Nền tảng MySQL](docs/mysql-foundation.md) · [Biên bản](docs/test-results.md).

Giảng viên yêu cầu bản demo và bản nộp cuối dùng MySQL. Workspace này bắt đầu từ SQLite 0.7.0 đã hoàn thành 10A. Thực hiện 11A trước 10B, bảo toàn toàn bộ gameplay và nghiệp vụ. Mã chạy hiện tại vẫn là nền SQLite; các mục SQLite bên dưới ghi lịch sử thiết kế. Yêu cầu lưu trữ, migration và trình tự mới ở 11A ưu tiên hơn các điều khoản SQLite cũ. [Hướng dẫn MySQL](docs/mysql-setup-guide.md) · [Lộ trình](docs/mysql-migration-plan.md).

## 10A.2b · Java Sound và bản 0.7.0

Chọn **Âm thanh** ở hồ sơ, trang chủ, trong ván hoặc Replay. Có công tắc âm thanh và nhạc nền, cùng ba mức tổng, hiệu ứng và nhạc nền. Tài khoản lưu cấu hình. Hai vòng nhạc gốc dùng trong menu và Adventure. Dò mìn phát một cue cho mỗi lệnh mở vùng. Adventure lấy sự kiện âm thanh từ lượt đã áp dụng và chỉ báo dùng vật phẩm thành công sau commit.

[Tài nguyên âm thanh](docs/assets-guide.md#audio-pcm-10a2b) · [Kiến trúc](docs/source-code-guide.md#âm-thanh-và-thông-báo-10a2b) · [Kiểm thử](docs/test-results.md).

Bản 0.7.0 nằm ở `target/release-0.7.0`. Trên Windows, mở `app-image/MinefieldAdventure/MinefieldAdventure.exe` và giữ nguyên cả app-image. Bản JAR chạy với Java 17 và thư mục `lib` bên cạnh. Đây là bản hoàn thành 10A. Mốc nghiệm thu cuối là 10B. [Chi tiết phát hành](docs/test-results.md#nghiệm-thu-070).

## 10A.2a · Animation và Giảm chuyển động

Dò mìn có hiệu ứng mở ô hoặc vùng, đặt và bỏ cờ, nổ mìn và viền kết quả. Adventure dùng lại các tư thế di chuyển của Explorer và kiểm lâm, cùng dấu hiệu HP, thu thập và vật phẩm. Chọn **Hiệu ứng chuyển động** ở trang chủ, hồ sơ, gameplay hoặc Replay. Hồ sơ lưu lựa chọn. Phiên khách dùng thiết lập trong bộ nhớ.

[Hướng dẫn sử dụng](docs/user-guide.md#hiệu-ứng-chuyển-động-10a2a) · [Vòng đời animation](docs/ui-design-system.md#animation-gameplay-10a2a) · [Kết quả kiểm thử](docs/test-results.md#kiểm-chứng-10a2a).

## 10A.1 · Bản trải nghiệm 0.6.1-SNAPSHOT

Bản trải nghiệm cập nhật giao diện Windows, bảng Dò mìn và Adventure. Có bản đồ 30 màn, năm tileset, hai bộ sprite bốn hướng, biểu tượng vật phẩm, avatar và biểu tượng tiến trình. Đổi Sáng/Tối trong hồ sơ. Trang bị hoàng hôn và kiểm lâm trong Túi đồ sau khi sở hữu. [Design System](docs/ui-design-system.md) · [Danh mục tài nguyên](docs/assets-guide.md) · [Ảnh Swing](docs/screens-10a1/README.md).

![Trang chủ Minefield Adventure ở chế độ sáng](docs/screens-10a1/home.png)

Chạy JAR trong `target/10a1` bằng Java 17 với thư mục `lib` bên cạnh. Thư mục dữ liệu demo và thông tin đăng nhập chỉ có trong `DEMO_ACCOUNTS.local.md` ở gốc dự án. [Khởi tạo và chạy demo](docs/demo-guide.md) · [Bàn giao 10A.1](PROJECT_STATUS.md#10a1--061-snapshot).

## 1. Tổng quan

**Minefield Adventure 0.6.0** bổ sung quản trị Adventure, Shop, thành tích, nhiệm vụ, lịch sử, xuất CSV và sao lưu/khôi phục. SQLite nâng từ V007 lên V010, giữ 23 bảng. Đăng nhập bằng Admin rồi mở **Quản trị** trong hồ sơ. [Luồng quản trị](docs/admin-system.md) · [Demo 10–15 phút](docs/demo-guide.md).

Trên Windows, chạy `target/release-0.6.0/app-image/MinefieldAdventure/MinefieldAdventure.exe` với cả thư mục app-image. JAR chạy bằng Java 17 cùng `lib`.

```powershell
java "-Dminefield.data=$env:TEMP/minefield-060-demo" -jar target/release-0.6.0/minefield-adventure.jar
```

[Sao lưu và khôi phục](docs/backup-restore.md) · [Biên bản nghiệm thu](docs/test-results.md).

**Bản thử 0.5.3-SNAPSHOT** bổ sung quản trị 9B.1. Từ hồ sơ Admin mở Tổng quan hệ thống, Người chơi, Kết quả xếp hạng hoặc Nhật ký. [Quyền, công thức và transaction](docs/admin-system.md).

Chạy bản thử bằng Java 17 với thư mục `lib` cạnh JAR. Tạo Admin đầu tiên nếu SQLite mới, hoặc đăng nhập bằng tài khoản Admin đã có rồi chọn **Quản trị** trong hồ sơ.

```powershell
java "-Dminefield.data=$env:TEMP/minefield-9b1-demo" -jar target/admin-9b1/minefield-adventure.jar
```

SQLite nâng lên V007 và giữ 23 bảng. [Hướng dẫn thao tác](docs/user-guide.md#quản-trị-9b1) · [Bàn giao và danh sách file](PROJECT_STATUS.md).

**Bản 0.5.2-SNAPSHOT** bổ sung thống kê cá nhân, bộ lọc, kỷ lục có Replay và bảng xếp hạng cục bộ cho Classic, No Guess, Time Attack, Daily Challenge và Adventure. [Công thức, bộ lọc và luật xếp hạng](docs/statistics-leaderboard.md).

Chạy bằng Java 17 với thư mục `lib` cạnh JAR. Đăng nhập và chọn **Thống kê** hoặc mở **Chuyên gia dò mìn (Bảng xếp hạng)**. Hồ sơ cũng có lối vào **Kỷ lục cá nhân**.

```powershell
java "-Dminefield.data=$env:TEMP/minefield-9a-demo" -jar target/analytics-9a/minefield-adventure.jar
```

SQLite tự nâng lên V006. [Hướng dẫn sử dụng](docs/user-guide.md#thống-kê-kỷ-lục-và-xếp-hạng-9a) · [Bàn giao, file mới/sửa và kiểm thử](PROJECT_STATUS.md).

**Bản 0.5.1-SNAPSHOT** bổ sung XP, 50 cấp, danh hiệu, 55 thành tích và 13 mẫu nhiệm vụ. Đăng nhập, vào trang chủ và chọn **Tiến trình** để xem nhiệm vụ ngày/tuần, nhận thưởng và tra lịch sử. [Luật và danh mục đầy đủ](docs/progression-system.md).

Chạy bản JAR thử bằng Java 17, với thư mục `lib` cạnh JAR và một thư mục dữ liệu thử riêng.

```powershell
java "-Dminefield.data=$env:TEMP/minefield-8b-demo" -jar target/progression-8b/minefield-adventure.jar
```

SQLite V005 nâng cấp qua `Database.initialize()`. [Bàn giao 8B](PROJECT_STATUS.md) · [Kết quả Maven, Eclipse và Swing](docs/test-results.md#nghiệm-thu-8b).

**Bản 0.5.0 hoàn thành 8A.2** với sáu vật phẩm Adventure, trang phục kiểm lâm và chủ đề hoàng hôn. Đăng nhập, mua và trang bị đồ trang trí trong Túi đồ. Dùng vật phẩm tiêu hao từ thanh bên của ván Adventure. SQLite vẫn là V004, bản này đọc archive v1–v3. [Cách chơi](docs/user-guide.md#sử-dụng-vật-phẩm-và-trang-bị-050) · [Hợp đồng Engine](docs/adventure-engine.md#hiệu-ứng-và-archive-v3).

Bản Windows 0.5.0 ở `target/release-0.5.0/app-image/MinefieldAdventure/MinefieldAdventure.exe`. JAR đi cùng `lib`, chạy bằng Java 17:

```powershell
java "-Dminefield.data=$env:TEMP/minefield-050-demo" -jar target/release-0.5.0/minefield-adventure.jar
```

**Bản thử 8A.1 (0.4.1-SNAPSHOT)** có Gold, cửa hàng tám vật phẩm, túi đồ và lịch sử giao dịch. Kiếm Gold bằng kết quả chơi hợp lệ, rồi chọn **Cửa hàng** hoặc **Túi đồ** ở trang chủ sau khi đăng nhập. JAR thử trong `target/shop-8a1` dùng Java 17 và `lib` đi kèm. V004 áp dụng khi JAR mới mở DB. Dùng thư mục riêng để thử song song với bản Windows 0.4.0.

```powershell
java "-Dminefield.data=$env:TEMP/minefield-shop-8a1-demo" -jar target/shop-8a1/minefield-adventure.jar
```

[Hướng dẫn cửa hàng](docs/user-guide.md#cửa-hàng-túi-đồ-và-lịch-sử-gold) · [Nguồn Gold và giá](docs/game-design.md#gold-và-cửa-hàng-8a1) · [API và giao dịch](docs/source-code-guide.md#shop-và-gold-8a1).

**Bản Windows 0.4.0 đã lưu có 30 màn Adventure, năm chương và tối đa 90 sao.** Chạy `target/app-image/MinefieldAdventure/MinefieldAdventure.exe` trên Windows. Đăng nhập, chọn Phiêu lưu, chọn màn 1. Thắng màn 6, 12, 18 và 24 sẽ mở chương kế. Màn 30 kết thúc Campaign.

JAR chạy với thư mục lib cạnh bên. Ví dụ từ thư mục gốc với Java 17 và một thư mục dữ liệu riêng:

```powershell
java "-Dminefield.data=$env:LOCALAPPDATA/MinefieldAdventure-040" -jar target/minefield-adventure.jar
```

Bản 0.4.0 dùng SQLite V003. Tiến trình thử 7B.1 được lưu riêng, lịch sử và bản lưu còn nguyên. Trong Eclipse import Existing Maven Projects, chọn JDK 17 và chạy com.minefield.Main. [Hướng dẫn chơi có ảnh](docs/user-guide.md#campaign-040) · [Thiết kế và chứng cứ 30 màn](docs/level-design.md) · [Hướng dẫn mã nguồn](docs/source-code-guide.md#campaign-040).

Đồ án hai thành viên xây dựng game logic desktop offline cho Windows. Dò mìn cho phép kiểm thử độc lập luật trên lưới, minh họa suy luận ràng buộc và kết nối kết quả chơi với cơ sở dữ liệu. Sản phẩm đích kết hợp Classic, Custom, No Guess, Time Attack, Daily Challenge, Training và Adventure theo lượt với 30 màn, tài khoản, vật phẩm, thống kê, xếp hạng và quản trị. Khách, người chơi có tài khoản và quản trị viên có quyền riêng.

Bản 0.4.0 chạy bảy chế độ Classic, Custom, No Guess, Time Attack, Daily Challenge, Training và Adventure (30 màn) bằng Swing/Java 2D, khởi tạo SQLite, đăng ký/đăng nhập, tạo Admin đầu tiên, sửa hồ sơ/avatar và đổi mật khẩu. Tài khoản có bản lưu và lịch sử, khách chơi trong RAM. [Trạng thái bàn giao](PROJECT_STATUS.md) ghi rõ phần còn lại và kết quả kiểm chứng.

## 2. Cài đặt, khởi động và đóng gói

Cần JDK 17 và Maven 3.9.x để build từ nguồn; Maven tải thư viện ở lần đầu. Đặt JAVA_HOME và PATH của JDK/Maven, kiểm tra java -version, javac -version và mvn -version. Eclipse IDE for Java Developers: chọn JDK 17, File → Import → Maven → Existing Maven Projects, chọn thư mục chứa pom.xml, Finish. Alt+F5 cập nhật Maven, F5 refresh thay đổi ngoài IDE. Mở Main.java → Run As hoặc Debug As → Java Application. [Cấu hình, clone và xử lý lỗi](docs/eclipse-guide.md).

Dùng thư mục build riêng để giữ các bản phát hành đã lưu trong `target`. Cài cấu hình MySQL phát hành trước khi mở launcher. [Cài đặt profile và kiểm READY](docs/mysql-release-0.8.0.md#tệp-cấu-hình-và-launcher).

```powershell
mvn "-Dminefield.build.directory=target/build-validation" clean test
mvn "-Dminefield.build.directory=target/build-validation" clean package
java -jar target/build-validation/minefield-adventure.jar --mysql-release-check
```

Chạy JAR với thư mục `lib/` đi kèm. `scripts/build.ps1` và `scripts/run.ps1` dùng `target/build-<version>` trên Windows. `--check` là lệnh chẩn đoán SQLite tường minh. Để chẩn đoán trên dữ liệu riêng, dùng lệnh sau.

```powershell
java "-Dminefield.data=$env:TEMP/minefield-demo" -jar target/build-validation/minefield-adventure.jar --check
```

Đóng gói ứng viên bằng `scripts/package-windows.ps1 -JdkArchive <ZIP-Temurin> -BuildDirectory <thư-mục-build> -Destination <đích-mới>`. Script kiểm bản ZIP Java 17 Windows x64 đã duyệt trước khi dựng JAR/lib rời và app-image. Phân phối **cả thư mục** `MinefieldAdventure` chứa EXE, runtime và app. Máy chạy app-image cần MySQL đã provision. Hồ sơ cục bộ và route đặt trong `%LOCALAPPDATA%/MinefieldAdventure/mysql`. [Lệnh PowerShell, SHA-256 và fixture](docs/handoff-10b2-to-10b3.md).

## 3. Cây thư mục

```text
MinefieldAdventure/
├─ .gitignore
├─ AGENTS.md
├─ CHANGELOG.md
├─ MASTER_PROMPT.md
├─ PROJECT_STATUS.md
├─ README.md
├─ THIRD_PARTY_NOTICES.md
├─ docs/
│  ├─ admin-system.md
│  ├─ backup-restore.md
│  ├─ demo-guide.md
│  ├─ caldera.png
│  ├─ campaign.png
│  ├─ level-design.md
│  ├─ progression-system.md
│  ├─ statistics-leaderboard.md
│  ├─ adventure-engine.md
│  ├─ adventure.png
│  ├─ algorithms.md
│  ├─ architecture.md
│  ├─ competitive-analysis.md
│  ├─ database-design.md
│  ├─ development-guide.md
│  ├─ eclipse-guide.md
│  ├─ file-index.md
│  ├─ mysql-data-migration.md
│  ├─ game-design.md
│  ├─ gameplay.png
│  ├─ references.md
│  ├─ requirements.md
│  ├─ research.md
│  ├─ session-history.png
│  ├─ session-replay.png
│  ├─ source-code-guide.md
│  ├─ test-plan.md
│  ├─ test-results.md
│  ├─ training-analysis.png
│  ├─ use-cases.md
│  └─ user-guide.md
├─ licenses/
│  ├─ Apache-2.0.txt
│  ├─ Protobuf-4.31.1-LICENSE.txt
│  └─ SLF4J-LICENSE.txt
├─ pom.xml
├─ scripts/
│  ├─ build.ps1
│  ├─ check-file-index.ps1
│  ├─ install-v001-triggers-stage.sql
│  ├─ install-v001-triggers-stage-fixture.sql
│  ├─ provision-11a5a-staging.sql
│  ├─ VerifyMigratedDemoAccounts.java
│  ├─ package-windows.ps1
│  └─ run.ps1
└─ src/
   ├─ main/
   │  ├─ java/
   │  │  └─ com/
   │  │     └─ minefield/
   │  │        ├─ Main.java
   │  │        ├─ adventure/
   │  │        │  ├─ Campaign.java
   │  │        │  ├─ AdventureLevel.java
   │  │        │  ├─ AdventureMap.java
   │  │        │  ├─ AdventureEngine.java
   │  │        │  └─ LevelValidator.java
   │  │        ├─ controller/
   │  │        │  └─ GameController.java
   │  │        ├─ dao/
   │  │        │  ├─ AdminDao.java
   │  │        │  ├─ AdminHistoryDao.java
   │  │        │  ├─ AdventureAdminDao.java
   │  │        │  ├─ ContentAdminDao.java
   │  │        │  ├─ AccountDao.java
   │  │        │  ├─ CampaignDao.java
   │  │        │  ├─ AdventureDao.java
   │  │        │  ├─ DifficultyDao.java
   │  │        │  ├─ EconomyDao.java
   │  │        │  ├─ GameDao.java
   │  │        │  ├─ LeaderboardDao.java
   │  │        │  ├─ StatisticsDao.java
   │  │        │  └─ ProgressionDao.java
   │  │        ├─ database/
   │  │        │  ├─ DatabaseArchive.java
   │  │        │  ├─ DatabaseGate.java
   │  │        │  ├─ Database.java
   │  │        │  ├─ MySqlConfig.java
   │  │        │  ├─ MySqlConnectionFactory.java
   │  │        │  ├─ MySqlDataMapping.java
   │  │        │  ├─ MySqlDataMigration.java
   │  │        │  ├─ MySqlFoundation.java
   │  │        │  ├─ MySqlMigration.java
   │  │        │  └─ SqliteMigrationSource.java
   │  │        ├─ engine/
   │  │        │  ├─ Board.java
   │  │        │  ├─ BoardConfig.java
   │  │        │  ├─ GameMode.java
   │  │        │  ├─ GameRun.java
   │  │        │  ├─ PlayerLevel.java
   │  │        │  ├─ modes/
   │  │        │  │  └─ Challenges.java
   │  │        │  └─ solver/
   │  │        │     ├─ ModelCounter.java
   │  │        │     ├─ Observation.java
   │  │        │     └─ Solver.java
   │  │        ├─ security/
   │  │        │  └─ Passwords.java
   │  │        ├─ service/
   │  │        │  ├─ AccountService.java
   │  │        │  ├─ Admin.java
   │  │        │  ├─ AdminService.java
   │  │        │  ├─ AdventureAdminService.java
   │  │        │  ├─ AdminCsvService.java
   │  │        │  ├─ BackupRestoreService.java
   │  │        │  ├─ ContentAdminService.java
   │  │        │  ├─ DataAdminService.java
   │  │        │  ├─ Analytics.java
   │  │        │  ├─ LeaderboardService.java
   │  │        │  ├─ StatisticsService.java
   │  │        │  ├─ GameService.java
   │  │        │  ├─ ProgressionService.java
   │  │        │  └─ ShopService.java
   │  │        └─ view/
   │  │           ├─ AccountPanel.java
   │  │           ├─ AdminAuditPanel.java
   │  │           ├─ AdminAdventurePanel.java
   │  │           ├─ AdventureLevelEditor.java
   │  │           ├─ AdminBackupPanel.java
   │  │           ├─ AdminContentPanel.java
   │  │           ├─ AdminHistoryPanel.java
   │  │           ├─ AdminDashboardPanel.java
   │  │           ├─ AdminPanel.java
   │  │           ├─ AdminResultsPanel.java
   │  │           ├─ AdminUsersPanel.java
   │  │           ├─ AnalyticsPanel.java
   │  │           ├─ AdventurePanel.java
   │  │           ├─ CampaignPanel.java
   │  │           ├─ BoardCanvas.java
   │  │           ├─ GameFrame.java
   │  │           ├─ LibraryPanel.java
   │  │           ├─ ProgressionPanel.java
   │  │           ├─ StatisticsChart.java
   │  │           ├─ ShopPanel.java
   │  │           └─ SolverPanel.java
   │  └─ resources/
   │     ├─ adventure/
   │     │  ├─ campaign.json
   │     │  └─ levels.json
   │     ├─ database/
   │     │  ├─ V001__schema.sql
   │     │  ├─ V002__campaign.sql
   │     │  ├─ V003__official_campaign.sql
   │     │  ├─ V004__shop.sql
   │     │  ├─ V005__progression.sql
   │     │  ├─ V006__analytics.sql
   │     │  ├─ V007__admin.sql
   │     │  ├─ V008__campaign_versions.sql
   │     │  ├─ V009__content_admin.sql
   │     │  └─ V010__maintenance_audit.sql
   │     ├─ i18n/
   │     │  ├─ messages.properties
   │     │  └─ messages_en.properties
   │     └─ progression/
   │        └─ xp.properties
   └─ test/
      └─ java/
         └─ com/
            └─ minefield/
               ├─ adventure/
               │  └─ AdventureTest.java
               ├─ database/
               │  ├─ DatabaseArchiveTest.java
               │  ├─ DatabaseTest.java
               │  ├─ MySqlDataMigrationIT.java
               │  └─ SqliteMigrationSourceTest.java
               ├─ engine/
               │  ├─ BoardTest.java
               │  ├─ ChallengesTest.java
               │  ├─ GameRunTest.java
               │  └─ solver/
               │     └─ SolverTest.java
               ├─ service/
               │  ├─ CampaignTest.java
               │  ├─ AccountServiceTest.java
               │  ├─ AdminServiceTest.java
               │  ├─ AdminCsvServiceTest.java
               │  ├─ AdventureAdminServiceTest.java
               │  ├─ BackupRestoreServiceTest.java
               │  ├─ ContentAdminServiceTest.java
               │  ├─ AdventureItemTest.java
               │  ├─ AnalyticsServiceTest.java
               │  ├─ GameServiceTest.java
               │  ├─ MigrationBusinessFixture.java
               │  ├─ ProgressionServiceTest.java
               │  └─ ShopServiceTest.java
               └─ view/
                  └─ DesktopTest.java
```

docs chứa phân tích, thiết kế, hướng dẫn và bằng chứng kiểm thử cho hai thành viên. scripts là điểm vào công cụ Windows. src/main/java/com/minefield ghép controller và view với luật trong engine; service dùng security và dao; database quản lý kết nối và nạp SQL từ resources/database. resources/i18n cung cấp văn bản UTF-8 cho màn hình. src/test/java mô phỏng từng tầng trên dữ liệu độc lập. target chứa class, report Surefire, JAR, lib, stage và app-image tự sinh. DB thật, cache Maven và metadata Eclipse cá nhân ở ngoài danh mục nguồn.

## 4. Bảng tra cứu từng file

Package Java tương ứng đường dẫn sau src/main/java hoặc src/test/java. [Hướng dẫn đọc class](docs/source-code-guide.md) bổ sung constructor, thuộc tính, phương thức, tham số, kiểu trả về, đường gọi, tác động đến UI/DB, xử lý lỗi và cách sửa.

| Đường dẫn | Mục đích |
|---|---|
| `src/test/java/com/minefield/service/AdventureItemTest.java` | Kiểm UUID, tranh kho, ảnh trước/sau commit, crash JVM, trang bị và cách ly tài khoản. |
| `src/main/java/com/minefield/dao/EconomyDao.java` | Ghi kho, biên nhận Gold/XP và thu phí mở Tự giải Daily theo UUID của ván. |
| `src/main/java/com/minefield/service/ShopService.java` | Mua, thưởng ván thắng có trợ giúp theo journal và giới hạn theo ngày, truy vấn kho và trang bị. |
| `src/main/java/com/minefield/view/ShopPanel.java` | Mua, xem kho, trang bị, hiển thị thành tích mới và phân loại nguồn thưởng trong sổ. |
| `src/main/resources/database/V004__shop.sql` | Nạp tám mã vật phẩm và giá, thêm cờ đủ điều kiện Gold theo phiên và chỉ mục lịch sử. |
| `docs/progression-system.md` | Mức XP, 55 thành tích, 13 mẫu nhiệm vụ, khóa sự kiện, chu kỳ và hướng dẫn điều chỉnh. |
| `src/main/resources/database/V006__analytics.sql` | Thêm chứng nhận No Guess và dấu loại kết quả, chỉ mục truy vấn, view phân loại dùng chung. |
| `src/main/java/com/minefield/service/Analytics.java` | Ảnh bất biến của bộ lọc, chỉ số, biểu đồ, kỷ lục và trang xếp hạng. |
| `src/main/java/com/minefield/dao/StatisticsDao.java` | Tổng hợp SQL theo chủ và dùng chung phép tính Dashboard, Campaign và chứng nhận. |
| `src/main/java/com/minefield/dao/LeaderboardDao.java` | Xếp hạng PLAYER chính thức và nhóm luyện theo thứ tự ưu tiên, tìm tên Unicode và phân trang. |
| `src/main/java/com/minefield/service/StatisticsService.java` | Đọc báo cáo và kiểm chứng No Guess theo phạm vi quyền của mỗi kết nối. |
| `src/main/java/com/minefield/service/LeaderboardService.java` | Đọc cùng bảng công bố cho người chơi hoặc Admin đã xác thực. |
| `src/main/java/com/minefield/view/StatisticsChart.java` | Vẽ biểu đồ Java2D với tooltip, trục, trạng thái rỗng, màu giao diện và cuộn ngang. |
| `src/main/java/com/minefield/view/AnalyticsPanel.java` | Kỷ lục và Replay, bảng hạng có nhãn, trình bày riêng ngày bàn và thời điểm hoàn thành Daily. |
| `src/test/java/com/minefield/service/AnalyticsServiceTest.java` | Kiểm công thức, quyền xếp hạng, kỷ lục, mẫu lớn và dữ liệu cũ qua V007. |
| `docs/statistics-leaderboard.md` | Báo cáo và xếp hạng 9A, tương tác với dấu quản trị V007. |
| `docs/admin-system.md` | Quyền, phiên, chỉ số Dashboard, khóa tài khoản, điều kiện khôi phục và hợp đồng audit. |
| `src/main/resources/database/V007__admin.sql` | Mở rộng audit bất biến và dùng ID quyết định riêng trong view 9A. |
| `src/main/java/com/minefield/service/Admin.java` | Các kiểu bất biến cho bộ lọc, thống kê, hồ sơ, kết quả, Replay và audit. |
| `src/main/java/com/minefield/service/AdminService.java` | Kiểm quyền ADMIN, tạo và sửa PLAYER, điều chỉnh tài sản, kiểm duyệt, Replay và audit giao dịch. |
| `src/main/java/com/minefield/dao/AdminDao.java` | Tổng hợp toàn hệ thống, phân trang người chơi và kết quả, cập nhật trạng thái và ghi nhật ký. |
| `src/main/java/com/minefield/view/AdminPanel.java` | Shell CardLayout và các thành phần worker, bộ lọc, phân trang, xác nhận dùng chung. |
| `src/main/java/com/minefield/view/AdminDashboardPanel.java` | Chỉ số Dashboard và bảy biểu đồ từ AdminService. |
| `src/main/java/com/minefield/view/AdminUsersPanel.java` | Danh sách và CSV chỉ gồm PLAYER. Biểu mẫu tạo, sửa hồ sơ, mật khẩu, Gold/XP, túi đồ và khóa người chơi. |
| `src/main/java/com/minefield/view/DisplayFormat.java` | Định dạng ngày và giây trên Swing, rút gọn giờ hoàn thành Daily nếu cùng ngày bàn. |
| `src/main/java/com/minefield/view/AdminResultsPanel.java` | Lọc phiên, xem công bố, Replay và thao tác vô hiệu hóa/khôi phục. |
| `src/main/java/com/minefield/view/AdminAuditPanel.java` | Lọc audit theo Admin, hành động, ngày và tìm kiếm, đọc trước/sau. |
| `src/test/java/com/minefield/service/AdminServiceTest.java` | Kiểm quyền gọi trực tiếp, giữ dữ liệu, nghiệp vụ đồng thời, rollback, V006 và audit. |
| `src/main/java/com/minefield/dao/ProgressionDao.java` | Đọc danh mục và lịch sử, ghi tiến trình và kiểm thắng bàn Daily theo ngày nhiệm vụ. |
| `src/main/java/com/minefield/engine/PlayerLevel.java` | Tính cấp 1–50, ngưỡng XP, phần trăm tiến trình và khóa danh hiệu từ XP tích lũy. |
| `src/main/java/com/minefield/service/ProgressionService.java` | Điều phối XP và nhiệm vụ, cập nhật Thử thách hôm nay từ ván Daily thắng, kể cả ván luyện. |
| `src/main/java/com/minefield/view/ProgressionPanel.java` | Card thành tích và nhiệm vụ, bộ lọc, thanh tiến trình, form nhận thưởng và lịch sử có phân trang. |
| `src/main/resources/database/V005__progression.sql` | Thêm mốc kết quả cho nhiệm vụ và nạp 55 thành tích, 7 nhiệm vụ ngày, 6 nhiệm vụ tuần. |
| `src/main/resources/progression/xp.properties` | Mức XP theo độ khó, thưởng luyện Custom/Training và các mốc Adventure. |
| `src/test/java/com/minefield/service/ProgressionServiceTest.java` | Kiểm cấp, XP, Campaign, Daily, chuyển kỳ, lịch sử, tranh nhận thưởng, crash và nâng cấp V004. |
| `src/test/java/com/minefield/service/ShopServiceTest.java` | Kiểm mua, tranh số dư, phân quyền, thưởng Gold/XP Adventure, Replay và nâng cấp V003. |
| `docs/level-design.md` | Tên VI/EN, sơ đồ cân bằng qua từng trường dữ liệu, lý do thiết kế và báo cáo Validator/Engine riêng cho từng màn. |
| `docs/campaign.png` | Ảnh cửa sổ Swing thực của tài khoản kiểm thử sau khi hoàn thành cả 30 màn. |
| `docs/caldera.png` | Ảnh Swing thực tại sân giữa của màn 30, trước khi di chuyển. |
| `src/main/resources/database/V003__official_campaign.sql` | Tách khóa kỷ lục trial; thêm edition và JSON biên nhận vào phiên, giữ nguyên 23 bảng. |
| `docs/adventure-engine.md` | Điều kiện và thuật toán hiệu ứng, Snapshot và Replay. |
| `docs/adventure.png` | Ảnh Swing thực tế của màn Đèo sương trắng, thể hiện vùng nhìn và manh mối. [Chi tiết](docs/adventure-engine.md) |
| `src/main/java/com/minefield/adventure/AdventureLevel.java` | Cấu hình bất biến, bộ đọc JSON, kiểm cấu trúc và tọa độ. [Chi tiết](docs/adventure-engine.md) |
| `src/main/java/com/minefield/adventure/AdventureMap.java` | Lớp bản đồ tĩnh, clue tám ô, mặt nạ chìa/cửa/báu và điều kiện thắng. [Chi tiết](docs/adventure-engine.md) |
| `src/main/java/com/minefield/adventure/AdventureEngine.java` | Mã ổn định và sáu hiệu ứng có phiên bản, memento gameplay và archive v1–v4. |
| `src/main/java/com/minefield/adventure/LevelValidator.java` | BFS vật lý/nhiệm vụ, threeStars cho cùng đường thắng, kiểm chứng bước quan sát có hủy và ngân sách. |
| `src/main/java/com/minefield/dao/AdventureDao.java` | Đọc và ghi archive v1–v3, snapshot, journal và revision theo chủ. |
| `src/main/java/com/minefield/view/AdventurePanel.java` | Bản đồ và sáu nút vật phẩm, số lượng kho, sao, XP và thông báo sau commit. |
| `src/main/resources/adventure/levels.json` | 30 layout ASCII v1 cùng spawn, mìn, cửa/chìa, mục tiêu, phần thưởng cấu hình, hạn và ngưỡng sao. |
| `src/test/java/com/minefield/adventure/AdventureTest.java` | Kiểm luật từng hiệu ứng, tầm nhìn, deadline, hoàn tác và Replay. |
| `src/main/java/com/minefield/adventure/Campaign.java` | Nạp manifest đủ 30, kiểm slot/chương/khóa, tính sao và định nghĩa Completion cho UUID phiên. |
| `src/main/java/com/minefield/dao/CampaignDao.java` | Đồng bộ catalog, ghi nhận chiến thắng một lần và đánh dấu phiên Adventure chính thức mới để xét Gold. |
| `src/main/java/com/minefield/view/CampaignPanel.java` | Chọn năm chương × sáu màn, đọc mục tiêu, cơ chế, trạng thái và tiến trình từ Progress. |
| `src/main/resources/adventure/campaign.json` | 30 cặp slot/key liên tiếp ánh xạ đúng một layout và thứ tự mở khóa. |
| `src/main/resources/database/V002__campaign.sql` | Thêm số lần thắng, mốc thắng đầu, lượt tốt nhất và dấu sao trên phiên chơi. [API và luồng](docs/source-code-guide.md#campaign-7b1) |
| `src/test/java/com/minefield/service/CampaignTest.java` | Kiểm 1–30, 90 sao, từng snapshot, V001/V002, rollback, cờ/mìn/sương/giờ và quyền hai tài khoản. |
| `.gitignore` | Loại sản phẩm build, metadata IDE cá nhân, DB người chơi, backup và log khỏi Git. |
| `AGENTS.md` | Quy tắc phải đọc trước mỗi phiên, hợp đồng kiến trúc, an toàn dữ liệu và kiểm thử. |
| `CHANGELOG.md` | Lịch sử phiên bản và bằng chứng các mốc đã bàn giao. |
| `MASTER_PROMPT.md` | Đặc tả gốc gồm 31 mục, tiêu chí nghiệm thu và thứ tự 10 giai đoạn. |
| `PROJECT_STATUS.md` | Bàn giao 9B.1, kết quả kiểm thử, JAR và điểm tiếp tục 9B.2. |
| `README.md` | Hướng dẫn chạy, điều hướng Admin và tra từng file. |
| `THIRD_PARTY_NOTICES.md` | Phạm vi giấy phép sáu JAR, runtime, 25 layout mới và ảnh chụp Swing của dự án. |
| `docs/algorithms.md` | Luật bàn, Solver, Adventure, XP, gom nhóm và truy vấn xếp hạng. |
| `docs/architecture.md` | Ranh giới MVC/Service/DAO, SwingWorker và quyền/audit quản trị. |
| `docs/competitive-analysis.md` | So sánh gameplay và UX của bốn sản phẩm theo nguồn chính thức. |
| `docs/database-design.md` | 23 bảng, V007, audit bất biến và view xếp hạng. |
| `docs/development-guide.md` | Mười lăm bước tạo, sửa, version và kiểm thử layout, xác minh codec cũ trong Eclipse/Maven. |
| `docs/eclipse-guide.md` | Cài JDK/Maven, import bằng m2e, Run/Debug, refresh và xử lý lỗi. |
| `docs/file-index.md` | Danh mục 122 file và chức năng. |
| `docs/game-design.md` | Luật chơi, vật phẩm, tiến trình, kỷ lục và nhóm xếp hạng. |
| `docs/gameplay.png` | Ảnh cửa sổ Swing thật, chụp trong test Custom ngôn ngữ Việt với seed 42. |
| `docs/references.md` | Nguồn chính thức, repo bổ sung, thư viện và tình trạng kiểm tra. |
| `docs/requirements.md` | Truy vết R01–R12 tới đặc tả, giai đoạn và kế hoạch nghiệm thu. |
| `docs/research.md` | Đối chiếu repo ở commit cố định, giấy phép, bằng chứng và giới hạn sử dụng. |
| `docs/session-history.png` | Ảnh Swing thật của lịch sử theo tài khoản. |
| `docs/session-replay.png` | Ảnh Replay khi đã thực hiện nước mở đầu. |
| `docs/source-code-guide.md` | API theo file, trả quyền AccountService và luồng AdminService/DAO. |
| `docs/test-plan.md` | Ma trận dữ liệu, quyền Admin, rollback, migration và Swing. |
| `docs/test-results.md` | Bằng chứng JUnit, Eclipse, JAR và SQLite qua các giai đoạn. |
| `docs/training-analysis.png` | Ảnh bài hướng dẫn với lớp xác suất và chứng cứ. |
| `docs/use-cases.md` | 15 use case với tác nhân, tiền/hậu điều kiện, ngoại lệ và sequence diagram. |
| `docs/user-guide.md` | Điều hướng chơi, hồ sơ, bảng hạng và quy trình quản trị. |
| `licenses/Apache-2.0.txt` | Nguyên văn giấy phép Apache 2.0 phân phối cùng thư viện Google. |
| `licenses/SLF4J-LICENSE.txt` | Nguyên văn thông báo bản quyền và giấy phép MIT từ SLF4J v_1.7.36 để kèm các JAR logging. |
| `licenses/Protobuf-4.31.1-LICENSE.txt` | Toàn văn BSD upstream v31.1, kèm ở cả hai bố cục phân phối. |
| `pom.xml` | Phiên bản 0.5.3-SNAPSHOT, JDK 17, JAR và lib. |
| `scripts/build.ps1` | Build Maven tuần tự trong thư mục target theo version POM. |
| `scripts/check-file-index.ps1` | So tập đường dẫn do Git quản lý hoặc chưa ignore với hai bảng tài liệu. |
| `scripts/package-windows.ps1` | Kiểm JDK, JAR, tám thư viện và giấy phép, tạo bố cục JAR rời và Windows app-image. |
| `scripts/run.ps1` | Chạy JAR đã build theo version POM, chuyển tham số và mã thoát. |
| `src/main/java/com/minefield/Main.java` | Mở MySQL phát hành mặc định, kiểm READY và giữ lệnh chẩn đoán SQLite tường minh. |
| `src/main/java/com/minefield/controller/GameController.java` | Chuyển thao tác Swing thành lệnh GameRun và thông báo thay đổi để tự lưu. |
| `src/main/java/com/minefield/dao/AccountDao.java` | Đọc danh tính và hồ sơ, kiểm phiên bằng mốc audit lần khóa gần nhất. |
| `src/main/java/com/minefield/dao/DifficultyDao.java` | DifficultyDao.presets đọc bốn cấu hình Classic theo diện tích, trả map BoardConfig cho Main. |
| `src/main/java/com/minefield/dao/GameDao.java` | Ghi archive và chia sẻ mapper Entry cho lịch sử cá nhân/quản trị. |
| `src/main/java/com/minefield/database/Database.java` | Mở SQLite và thực hiện migration V001–V007 nguyên tử. |
| `src/main/java/com/minefield/engine/Board.java` | Sinh và thực thi luật, tái lập Snapshot v1, xuất Observation công khai cho Solver. |
| `src/main/java/com/minefield/engine/BoardConfig.java` | BoardConfig xác minh giới hạn hàng/cột/mìn và giữ seed, vùng an toàn, tùy chọn nghi vấn bất biến. |
| `src/main/java/com/minefield/engine/GameMode.java` | Chính sách chế độ về khách, gợi ý, hoàn tác và ván thi. |
| `src/main/java/com/minefield/engine/GameRun.java` | Lệnh, ảnh trạng thái phiên, stack hoàn tác và con trỏ phát lại. |
| `src/main/java/com/minefield/engine/modes/Challenges.java` | Tạo thử thách theo ngày, ngân sách thời gian, màn thực hành và kiểm chứng No Guess. |
| `src/main/java/com/minefield/engine/solver/ModelCounter.java` | Tách thành phần liên thông, đếm nghiệm DFS và ghép trọng số tổ hợp. |
| `src/main/java/com/minefield/engine/solver/Observation.java` | DTO bất biến chỉ gồm clue/cờ/kích thước và tổng mìn. |
| `src/main/java/com/minefield/engine/solver/Solver.java` | Phân tích tập ràng buộc và trả xác suất cùng bằng chứng từ trạng thái công khai. |
| `src/main/java/com/minefield/security/Passwords.java` | PBKDF2-HMAC-SHA256 cho mật khẩu, sinh mã khôi phục ngẫu nhiên và dấu SHA-256. |
| `src/main/java/com/minefield/service/AccountService.java` | Cấp phiên có mốc khóa, kiểm quyền tài khoản, PLAYER và ADMIN trong giao dịch, cấp và tiêu thụ mã khôi phục. |
| `src/main/java/com/minefield/service/GameService.java` | Ghi journal và kết quả, điều phối phần thưởng và đọc chi tiết điều kiện xếp hạng. |
| `src/main/java/com/minefield/view/AccountPanel.java` | Hồ sơ hai cột nút theo vai trò, lối vào Admin, biểu mẫu mã khôi phục và Quên mật khẩu. |
| `src/main/java/com/minefield/view/BoardCanvas.java` | Vẽ bàn trực tiếp hoặc Replay, lớp xác suất và điểm nhấn suy luận. |
| `src/main/java/com/minefield/view/GameFrame.java` | Card quản trị, xử lý phiên thu hồi và phát Replay chỉ đọc. |
| `src/main/java/com/minefield/view/LibraryPanel.java` | Lịch sử phân trang, chi tiết lý do xếp hạng và Replay giữ đường quay lại. |
| `src/main/java/com/minefield/view/SolverPanel.java` | SwingWorker phân tích, xác nhận phí Tự giải Daily và chạy các bước chắc chắn bằng timer. |
| `src/main/resources/database/V001__schema.sql` | Migration đầu tiên, ràng buộc và index, trigger chống phục hồi xếp hạng, seed mode/preset. |
| `src/main/resources/i18n/messages.properties` | Nhãn Việt cho gameplay, tiến trình, báo cáo và Admin. |
| `src/main/resources/i18n/messages_en.properties` | Nhãn Anh cho gameplay, tiến trình, báo cáo và Admin. |
| `src/test/java/com/minefield/database/DatabaseTest.java` | Kiểm schema V010, 23 bảng và transaction migration. |
| `src/test/java/com/minefield/engine/BoardTest.java` | BoardTest kiểm seed/BFS/chord bằng oracle hộp đen cùng đồng hồ giả và cấu hình biên. |
| `src/test/java/com/minefield/engine/ChallengesTest.java` | Giải lại tám seed, kiểm hủy, bàn mơ hồ, hạn thi, ngày Việt Nam và thao tác bài học. |
| `src/test/java/com/minefield/engine/GameRunTest.java` | Đối chiếu snapshot, replay, lịch sử phân nhánh và giới hạn 80 bước. |
| `src/test/java/com/minefield/engine/solver/SolverTest.java` | Kiểm quy tắc, cụm CSP, mâu thuẫn, ngân sách và so xác suất với oracle 90 ảnh nhỏ. |
| `src/test/java/com/minefield/service/AccountServiceTest.java` | AccountServiceTest kiểm hash, quyền, tranh bootstrap, khóa, logout và hồ sơ sau restart. |
| `src/test/java/com/minefield/service/GameServiceTest.java` | Test lưu/tải, owner, tranh revision, rollback, dữ liệu lỗi và giữ nguyên lịch sử. |
| `src/test/java/com/minefield/view/DesktopTest.java` | Kiểm Swing Việt/Anh, quản trị, mốc UTC+7, ván ngoài bảng hạng và khôi phục mật khẩu. |

| `docs/backup-restore.md` | Giao thức khóa bảo trì, SHA-256, rollback SQLite và nhật ký độc lập. |
| `docs/demo-guide.md` | Chạy EXE/JAR/Eclipse và trình tự demo trên dữ liệu thử. |
| `src/main/java/com/minefield/dao/AdventureAdminDao.java` | Đọc phiên bản Adventure, ghi bản nháp, bằng chứng, chương và trạng thái phát hành. |
| `src/main/java/com/minefield/dao/ContentAdminDao.java` | Tổng hợp và cập nhật Shop, thành tích, mẫu nhiệm vụ trong transaction. |
| `src/main/java/com/minefield/dao/AdminHistoryDao.java` | Truy vấn ba sổ lịch sử, tìm người chơi, lọc loại và phân trang. |
| `src/main/java/com/minefield/database/DatabaseArchive.java` | VACUUM INTO, SHA-256, kiểm schema, chuẩn bị ảnh nguồn và khôi phục SQLite. |
| `src/main/java/com/minefield/database/DatabaseGate.java` | Khóa connection, lease giữa các tiến trình và thế hệ phiên khi bảo trì. |
| `src/main/java/com/minefield/service/AdventureAdminService.java` | Phiên bản Campaign, màn độc lập, Validator, chỉ bật phiên bản đã phát hành và audit. |
| `src/main/java/com/minefield/service/ContentAdminService.java` | Kiểm quyền, giá, phiên bản hiệu ứng, điều kiện, thưởng và audit. |
| `src/main/java/com/minefield/service/DataAdminService.java` | Bộ lọc và DTO chỉ đọc cho giao dịch, hiệu ứng vật phẩm và thưởng. |
| `src/main/java/com/minefield/service/AdminCsvService.java` | Xuất snapshot lọc, escape UTF-8, chống ô công thức và ghi audit. |
| `src/main/java/com/minefield/service/BackupRestoreService.java` | Xác thực Admin, điều phối sao lưu/khôi phục và nhật ký bảo trì ngoài SQLite. |
| `src/main/java/com/minefield/view/AdminAdventurePanel.java` | Xem chương/màn, mở trình chỉnh sửa, giữ biểu mẫu khi lỗi lưu, chọn bản nháp mới và gọi Validator/phát hành. |
| `src/main/java/com/minefield/view/AdventureLevelEditor.java` | Biểu mẫu màn Adventure, bản đồ vẽ theo từng ô, mục tiêu, JSON nâng cao và kiểm tra trước khi lưu. |
| `src/main/java/com/minefield/view/AdminContentPanel.java` | Danh mục và biểu mẫu Shop, thành tích, nhiệm vụ. |
| `src/main/java/com/minefield/view/AdminHistoryPanel.java` | Lịch sử có bộ lọc, chi tiết, Replay chỉ đọc và CSV. |
| `src/main/java/com/minefield/view/AdminBackupPanel.java` | Chọn archive SQLite/MySQL, báo lỗi theo hệ lưu trữ, hiển thị checksum và xác nhận restore trước khi chạy worker. |
| `src/main/resources/database/V008__campaign_versions.sql` | Metadata chương, bản nháp, chứng cứ Validator và liên kết audit xuất bản. |
| `src/main/resources/database/V009__content_admin.sql` | Metadata Shop, ảnh cấu hình thưởng và các chỉ mục quản trị nội dung. |
| `src/main/resources/database/V010__maintenance_audit.sql` | Kết quả audit nghiệp vụ và chỉ mục lịch sử toàn hệ thống. |
| `docs/assets-guide.md` | Quy tắc sinh, kích thước, atlas, tải classpath và fallback của Pixel Art 10A.1. |
| `docs/screens-10a1/README.md` | Nguồn và chú thích bộ 21 ảnh Swing của 10A.1. |
| `docs/screens-10a1/login.png` | Đăng nhập tiếng Việt, chế độ Tối và banner game. |
| `docs/screens-10a1/home.png` | Trang chủ tiếng Việt, chế độ Sáng, dữ liệu tiến trình từ DB thử. |
| `docs/screens-10a1/modes.png` | Popup Swing của bộ chọn bảy chế độ cho tài khoản. |
| `docs/screens-10a1/classic.png` | Bàn Classic dùng bảng màu Sáng. |
| `docs/screens-10a1/adventure-world-1.png` | Adventure chương I, Rừng khởi đầu. |
| `docs/screens-10a1/adventure-world-2.png` | Adventure chương II, Mỏ khoáng sản. |
| `docs/screens-10a1/adventure-world-3.png` | Adventure chương III, Sa mạc cổ đại. |
| `docs/screens-10a1/adventure-world-4.png` | Adventure chương IV, Vùng đất băng giá. |
| `docs/screens-10a1/adventure-world-5.png` | Adventure chương V, Thành trì dung nham. |
| `docs/screens-10a1/campaign.png` | Bản đồ Campaign sau khi một luồng Swing chơi qua 30 màn. |
| `docs/screens-10a1/shop.png` | Danh mục Shop và chi tiết vật phẩm với số dư từ lượt chơi thử. |
| `docs/screens-10a1/inventory.png` | Túi đồ và tồn kho sau khi mua qua ShopService. |
| `docs/screens-10a1/achievements.png` | Bảng 55 thành tích ở hồ sơ demo mới. |
| `docs/screens-10a1/missions.png` | Nhiệm vụ ngày của hồ sơ demo mới. |
| `docs/screens-10a1/analytics-vi.png` | Thống kê thật từ DB kiểm thử. |
| `docs/screens-10a1/leaderboard-vi.png` | Bảng xếp hạng và hàng người chơi hiện tại. |
| `docs/screens-10a1/admin-dashboard-vi.png` | Dashboard Admin, bundle tiếng Việt. |
| `docs/screens-10a1/level-editor.png` | Hộp thoại Preview Adventure với JSON và tileset. |
| `docs/screens-10a1/dusk-inventory.png` | Chủ đề hoàng hôn từ vật phẩm đang trang bị. |
| `docs/screens-10a1/dusk-ranger.png` | Sprite kiểm lâm trên bản đồ Adventure, chủ đề hoàng hôn. |
| `docs/screens-10a1/admin-maintenance-layout-en.png` | Kết xuất nội dung Admin ở viewport 1366×768, tiếng Anh và Sáng. |
| `docs/ui-design-system.md` | Đối chiếu hiện trạng, token, bố cục và luồng lưu Sáng/Tối, hoàng hôn. |
| `scripts/CreateDemoAccounts.java` | Khởi tạo SQLite demo riêng, xác minh hai vai trò và ghi hồ sơ nội bộ. |
| `scripts/GeneratePixelArt.java` | Sinh bộ PNG và ICO gốc bằng Java 2D trên JDK 17. |
| `src/main/java/com/minefield/view/GameArt.java` | Cache ảnh classpath, icon registry, vẽ atlas và hình thay thế. |
| `src/main/java/com/minefield/view/GameStyle.java` | Token FlatLaf, tiêu đề, thẻ, scroller và nút chia sẻ. |
| `scripts/GenerateAudio.java` | Tái tạo 19 file WAV gốc PCM trên Java 17. |
| `src/main/java/com/minefield/audio/AudioManager.java` | Worker Java Sound, PCM cache, track, giới hạn cue và cleanup. |
| `src/main/java/com/minefield/audio/AudioSettings.java` | Giá trị cấu hình, chuẩn hóa âm lượng và codec khóa audio. |
| `src/main/java/com/minefield/view/GameplayAudio.java` | Ánh xạ lượt gameplay công khai thành cue. |
| `src/main/java/com/minefield/view/RewardBanner.java` | Thông báo Swing từ delta nghiệp vụ và MotionEffects. |
| `src/test/java/com/minefield/audio/AudioManagerTest.java` | Kiểm WAV classpath, fake device, volume, mute và đóng line. |
| `src/test/java/com/minefield/view/FeedbackTest.java` | Kiểm sáu mã vật phẩm trong seed/atlas và thông báo biên nhận Việt/Anh. |
| `src/main/resources/audio/adventure.wav` | Vòng nhạc nền Adventure. |
| `src/main/resources/audio/menu.wav` | Vòng nhạc nền menu. |
| `src/main/resources/audio/ui.wav` | Cue điều hướng và mua thành công. |
| `src/main/resources/audio/open.wav` | Cue mở ô và flood fill. |
| `src/main/resources/audio/flag.wav` | Cue đặt cờ. |
| `src/main/resources/audio/unflag.wav` | Cue bỏ cờ. |
| `src/main/resources/audio/step.wav` | Cue bước chân. |
| `src/main/resources/audio/mine.wav` | Cue mìn kích hoạt. |
| `src/main/resources/audio/hurt.wav` | Cue sát thương. |
| `src/main/resources/audio/shield.wav` | Cue kích hoạt hoặc tiêu khiên. |
| `src/main/resources/audio/heal.wav` | Cue hồi HP đã commit. |
| `src/main/resources/audio/pickup.wav` | Cue nhặt chìa khóa và kho báu. |
| `src/main/resources/audio/door.wav` | Cue mở cửa. |
| `src/main/resources/audio/item.wav` | Cue máy dò, đèn, thời gian và hoàn tác. |
| `src/main/resources/audio/warning.wav` | Cue sắp chạm giới hạn. |
| `src/main/resources/audio/timeout.wav` | Cue hết thời gian. |
| `src/main/resources/audio/win.wav` | Cue thắng hoặc hoàn thành màn. |
| `src/main/resources/audio/loss.wav` | Cue thua. |
| `src/main/resources/audio/reward.wav` | Cue thông báo tiến trình và phần thưởng. |
| `src/main/java/com/minefield/view/MotionEffects.java` | Lịch hiệu ứng EDT, BitSet theo cue, pose sprite và Reduced Motion. |
| `src/test/java/com/minefield/view/MotionEffectsTest.java` | Kiểm clock giả, vòng đời, dữ liệu ván, batch 3.600 ô và pixel của ô ẩn. |
| `src/test/java/com/minefield/view/GameArtTest.java` | Kiểm đọc tài nguyên, atlas, cache, hướng sprite và fallback. |
| `src/main/resources/assets/branding/compass.png` | Logo pixel 24×24 cho menu và cửa sổ. |
| `src/main/resources/assets/branding/expedition.png` | Ảnh nhận diện 192×56 cho đăng nhập và trang chủ. |
| `src/main/resources/assets/branding/minefield.ico` | Icon nguồn nhiều cỡ cho launcher Windows. |
| `src/main/resources/assets/icons/symbols.png` | Atlas 27 biểu tượng gameplay, vật phẩm, avatar và tiến trình. |
| `src/main/resources/assets/sprites/explorer.png` | Atlas Explorer 24×24, bốn hướng và ba tư thế. |
| `src/main/resources/assets/sprites/ranger.png` | Atlas kiểm lâm 24×24, bốn hướng và ba tư thế. |
| `src/main/resources/assets/tilesets/forest.png` | Tileset tám ô cho chương rừng. |
| `src/main/resources/assets/worlds/forest.png` | Tranh pixel chương rừng trên bản đồ Campaign. |
| `src/main/resources/assets/tilesets/mine.png` | Tileset tám ô cho chương mỏ. |
| `src/main/resources/assets/worlds/mine.png` | Tranh pixel chương mỏ trên bản đồ Campaign. |
| `src/main/resources/assets/tilesets/desert.png` | Tileset tám ô cho chương sa mạc. |
| `src/main/resources/assets/worlds/desert.png` | Tranh pixel chương sa mạc trên bản đồ Campaign. |
| `src/main/resources/assets/tilesets/ice.png` | Tileset tám ô cho chương băng. |
| `src/main/resources/assets/worlds/ice.png` | Tranh pixel chương băng trên bản đồ Campaign. |
| `src/main/resources/assets/tilesets/lava.png` | Tileset tám ô cho chương dung nham. |
| `src/main/resources/assets/worlds/lava.png` | Tranh pixel chương dung nham trên bản đồ Campaign. |
| `src/test/java/com/minefield/database/DatabaseArchiveTest.java` | Kiểm V007, phục hồi sau lỗi, giao dịch đang hoạt động và lease tiến trình khác. |
| `src/test/java/com/minefield/service/AdventureAdminServiceTest.java` | Kiểm kiểm chứng, hủy, phiên bản, lịch sử, tiến trình và rollback audit. |
| `src/test/java/com/minefield/service/ContentAdminServiceTest.java` | Kiểm thay giá, ngừng bán, điều kiện và ảnh thưởng sau chỉnh sửa. |
| `src/test/java/com/minefield/service/AdminCsvServiceTest.java` | Kiểm escape, phạm vi xuất, quyền, lỗi ghi và rollback audit. |
| `src/test/java/com/minefield/service/BackupRestoreServiceTest.java` | Kiểm WAL, dữ liệu nghiệp vụ, checksum, schema hỏng và thu hồi phiên. |

## 5. Thuật toán

Sinh mìn rút mẫu không lặp từ pool ô hợp lệ theo seed và ô đầu. Mỗi mìn tăng tối đa tám clue. BFS dùng ArrayDeque mở zero cùng vành ô số. Chord chỉ mở khi số cờ kề khớp; thắng khi opened=rows×cols−mines. Đồng hồ dùng nanoTime và trừ thời gian pause. PBKDF2 có salt riêng cho từng mật khẩu. Solver kết hợp Basic, Subset, CSP và tổ hợp toàn bàn. No Guess giải chứng nhận trước khi giao bàn. Replay và Undo dùng journal và memento. Validator Adventure kiểm chứng đường đi an toàn với khóa tiêu hao và phân tích riêng đường suy luận. [Mô hình nhiệm vụ và giới hạn chứng minh](docs/adventure-engine.md). [Pseudocode, độ phức tạp, class thật và ví dụ](docs/algorithms.md).

## 6. Luồng chạy hiện tại

`Main.main` → profile MySQL → `MySqlRecoveryRoute` và readiness → preset → `GameFrame` → `AccountPanel`. Lệnh bàn đi từ `BoardCanvas` qua `GameController` và `GameRun` tới `Board`. Adventure dùng `AdventurePanel` và `AdventureEngine`. `GameStorage` lưu nền. `GameService` ghi kết quả, sổ thưởng và tiến trình trong giao dịch. Home đọc Gold/XP/slot cùng một snapshot. [Luồng lớp và phương thức](docs/source-code-guide.md#bản-đồ-đọc-rc4-sau-10b2)

## 7. Quy trình nghiệp vụ

Đăng ký MySQL gọi procedure chỉ tạo PLAYER, kèm hồ sơ và tùy chọn trong giao dịch. Bootstrap kiểm ADMIN dưới khóa schema. Session bị thu hồi sau đổi mật khẩu hoặc cutover. Classic, Custom, No Guess, Time Attack, Daily và Training dùng `GameRun`. Adventure dùng `AdventureEngine`. Guest chỉ chơi Classic, Custom, Training. [Hướng dẫn sử dụng](docs/user-guide.md) · [Quản trị](docs/admin-guide.md)

Tiến trình nhận XP theo kết quả hợp lệ. `PlayerLevel` dẫn xuất cấp từ ngưỡng `50L(L−1)`. Thành tích và nhiệm vụ ghi nhận điều kiện trước, sau đó cấp Gold/XP khi người chơi yêu cầu nhận. [Quy trình và chống cấp trùng](docs/progression-system.md#nghiệp-vụ-thứ-tự-cập-nhật-và-lỗi).

Khi mở thống kê, AnalyticsPanel đọc dữ liệu đã commit qua StatisticsService. LeaderboardService xếp theo nhóm luật, lấy kỷ lục mỗi tài khoản và giữ đồng hạng khi tìm kiếm. Xem kỷ lục mở lại Replay theo UUID đã lưu. [Luồng đọc và thuật toán](docs/statistics-leaderboard.md).

AdminPanel gửi yêu cầu qua AdminService. AccountService kiểm role và mốc thu hồi phiên trên cùng Connection. Khóa, mở khóa, vô hiệu hóa và khôi phục kết quả lưu trạng thái cùng nhật ký trong một transaction. [Luồng và điều kiện](docs/admin-system.md).

## 8. Cơ sở dữ liệu

Baseline MySQL V001 được quản lý bằng migration riêng và xác minh trên MySQL 8.0.46. Phần lịch sử ngay dưới đây mô tả SQLite của launcher 0.7.0. [Thiết kế, seed và triển khai MySQL](docs/mysql-foundation.md).

MySQL V001 dùng khóa chính/ngoại, CHECK/UNIQUE, chỉ mục lịch sử và bảng hạng, trigger bảo vệ tính hợp lệ và audit. MySQL theo dõi DDL bằng checkpoint và checksum để kiểm tra, tiếp tục khi lỗi. Hai catalog game dùng route ngoài DB để chọn generation sau recovery. SQLite giữ vai trò chẩn đoán, fixture và import. [Quan hệ bảng và SQL](docs/database-design.md) · [Recovery](docs/mysql-backup-restore.md)

## 9. Phát triển và chỉnh sửa

Thêm nghiệp vụ quản trị qua AdminService và AdminDao, dùng cùng cơ chế kiểm role và ghi audit nguyên tử. [Luồng và bài kiểm thử](docs/admin-system.md#nhật-ký-và-giao-dịch).

Thêm chỉ số tại Analytics và StatisticsDao, sau đó nối vào AnalyticsPanel. Đối chiếu dữ liệu thực của `analytics_sessions` và các điều kiện SQL của từng truy vấn. [Bộ lọc, biểu đồ và truy vấn](docs/statistics-leaderboard.md#bảo-trì)

Cấu hình XP tự động ở `src/main/resources/progression/xp.properties`. Thay đổi danh mục thành tích hoặc nhiệm vụ qua migration mới và bổ sung kiểm thử theo điều kiện thật. [Hướng dẫn điều chỉnh quy tắc](docs/progression-system.md#thay-đổi-và-kiểm-thử-quy-tắc).

Khởi đầu bằng AGENTS.md, PROJECT_STATUS.md và đặc tả chính thức. Sửa kích thước/preset ở migration và BoardConfig, quy tắc ở Board, hiển thị ở BoardCanvas/GameFrame, tài khoản ở AccountService/AccountDao; cập nhật test tương ứng. [Hướng dẫn phát triển](docs/development-guide.md) nêu hợp đồng phải giữ khi thêm mode, tile, item, schema hoặc ngôn ngữ.

## 10. Kiểm thử

JUnit 5 chạy qua Maven hoặc Run As → JUnit Test. MySQL IT dùng schema/instance riêng theo từng nhóm. `scripts/check-file-index.ps1` kiểm hai danh mục. Bằng chứng RC4 giữ mốc 230/230 Maven, 107 MySQL profile và các lượt bổ sung, với giới hạn Windows sạch ghi riêng. [Kế hoạch](docs/test-plan.md) · [Biên bản](docs/test-results.md)

## 11. Sử dụng

Tại form đầu chọn chơi khách hoặc tạo tài khoản. Chọn preset hoặc Custom, mở bằng chuột trái/Space, cờ bằng phải/F, chord bằng Enter hoặc bấm số đã mở, di chuyển focus bằng mũi tên. Khi chơi thử cùng bàn, ứng dụng giữ ô đầu để tái tạo bố trí. [Các màn hình hiện có và ảnh chụp](docs/user-guide.md).

## 12. Tham khảo và giấy phép

[Bằng chứng từ repository theo commit](docs/research.md), [khảo sát sản phẩm](docs/competitive-analysis.md), [tài liệu Java, SQLite và thuật toán](docs/references.md), [thông báo bên thứ ba](THIRD_PARTY_NOTICES.md).

## Giai đoạn 5 — lưu trữ và lịch sử

GameFrame.begin gắn mỗi ván với một UUID và một GameService.Writer cho tài khoản. GameController.command gọi GameRun.execute. Sau lệnh có hiệu lực, changed chụp Archive, đưa persist vào hàng đợi SQLite tuần tự ngoài EDT. Cùng luồng đó phục vụ nút Lưu, về trang chủ và lưu trước đóng cửa sổ. Writer giữ revision cùng số lệnh đã commit. GameDao.write chỉ nối phần log mới, cập nhật metadata, eligibility và bản lưu trong cùng BEGIN IMMEDIATE. Hai cửa sổ cùng mở một ván sẽ phát hiện revision cũ. Khách dùng RAM, replay không gọi writer. 8A.1 gắn thưởng Gold với lần lưu kết quả hợp lệ.

Board.Snapshot v1 chứa cấu hình, seed, ô đầu, bitset layout mã Base64, mặt từng ô, flags, ô nổ, trạng thái và elapsedMs. Board.restore tính lại clue/bộ đếm và kiểm tra bất biến. Lần OPEN sinh layout lưu cả ảnh thật của lần mở đầu trong Move. GameRun.restore kiểm từng lệnh trên đồng hồ ảo, dựng lại hai stack và đối chiếu ảnh cuối trước khi tạo board sống. Khi thay đổi codec cần hỗ trợ đọc v1 và giữ layout thực tế. Schema vẫn user_version=1; cơ sở dữ liệu tài khoản hiện hữu không phải chuyển đổi.

GameFrame.library → LibraryPanel.fetch → GameService.list → GameDao.list lọc theo chủ tài khoản, mode, trạng thái và chuỗi tìm kiếm; mỗi trang 20 dòng. Chi tiết hiển thị kích thước, số mìn, thời gian, kết quả, mã ván và điều kiện hạng. Xóa bản lưu là một giao dịch kết thúc bỏ cuộc, vẫn giữ log và lịch sử. GameService.replay đọc Archive; LibraryPanel.playback dùng GameRun.Replay.seek, JSlider và Timer theo khoảng cách thời gian tương đối. Mở lại cùng bàn tạo UUID mới với lý do KNOWN_BOARD.

## Giai đoạn 6 — cách thử bản 0.2.0

| Nhóm mã nguồn thay đổi trong bản này | File và chức năng |
|---|---|
| Tạo mới cho giai đoạn 5 | GameMode và GameRun quản lý chính sách, lệnh, snapshot, undo và replay. GameDao và GameService quản lý owner, journal và slot trong SQLite. LibraryPanel cho xem danh sách và phát lại. GameRunTest và GameServiceTest kiểm hai tầng này. |
| Tạo mới cho giai đoạn 6 | Observation, Solver và ModelCounter thực hiện suy luận và tính xác suất. Challenges sinh/kiểm bàn và luật thi. SolverPanel điều khiển gợi ý và tự giải. SolverTest và ChallengesTest kiểm chứng thuật toán và mode. |
| Sửa mã sẵn có | Board thêm snapshot và ảnh quan sát. GameController chuyển thao tác thành lệnh. AccountService kiểm quyền truy cập ván. AccountPanel quản lý vòng đời worker. BoardCanvas vẽ xác suất và replay. GameFrame tích hợp sáu mode, lưu và lịch sử. DesktopTest chạy các đường vào desktop, gồm khởi động lại trong hai JVM. |
| Tài nguyên, cấu hình và bản phân phối | Hai bundle messages bổ sung điều khiển và lời giải VI/EN. pom.xml thêm Gson, package-windows.ps1 đặt bản 0.2.0. Thông báo giấy phép, ba ảnh giao diện và tài liệu kỹ thuật được liệt kê trong bảng tra cứu ở mục 4. |

Đăng nhập để chơi No Guess, Đấu thời gian và Thử thách ngày. Chơi khách hoặc đăng nhập để vào Luyện tập. Chọn bài hướng dẫn, bấm Phân tích / gợi ý để xem xác suất, sau đó chạy từng bước hoặc tự động. Lịch sử và Ván đã lưu nằm trên trang chọn chế độ của người đã đăng nhập. Có thể mở Replay ngay từ một dòng lịch sử. [Hướng dẫn có ảnh](docs/user-guide.md) · [Danh sách file mới, file sửa và bàn giao](PROJECT_STATUS.md) · [Luồng gọi từng nghiệp vụ](docs/use-cases.md).

Solver chỉ nhận Observation. Lý do Basic/Subset ghi kèm ô chứng cứ; CSP đếm các cấu hình phù hợp với tổng mìn. Ước lượng khi hết ngân sách được ghi riêng. No Guess thử tối đa 100 ứng viên trong ba giây. Time Attack chặn thao tác sau hạn. Daily cố định bàn theo ngày Việt Nam và chiếm lượt chính thức ngay khi bắt đầu. Chi tiết thuật toán và phép thử có trong [tài liệu thuật toán](docs/algorithms.md).

## Chơi Adventure 0.4.0

Đăng nhập → Chơi → Phiêu lưu → Bắt đầu → chọn chương → Bắt đầu. Tìm kho báu, dùng chìa mở cửa và đến lối ra. Dùng WASD hoặc phím mũi tên, Shift + hướng để đặt cờ. Lưu/tiếp tục ở Bản lưu, phát lại ở Lịch sử. [Hướng dẫn có ảnh](docs/user-guide.md) · [Định dạng và validator](docs/adventure-engine.md) · [Kết quả từng màn](docs/test-results.md).

## Danh mục tài liệu 11A.1

| File | Mục đích |
|---|---|
| `docs/mysql-migration-audit.md` | Phụ thuộc theo file/dòng, DAO, Service và phân bổ suite kiểm thử. |
| `docs/mysql-schema-mapping.md` | Ánh xạ 153 cột, seed, FK, index, view và trigger V010. |
| `docs/mysql-transaction-analysis.md` | Thứ tự khóa, rollback, receipt và ca cạnh tranh theo nghiệp vụ. |
| `docs/mysql-migration-plan.md` | Biên bản bảo toàn, migration, chuyển dữ liệu, restore và lộ trình. |
| `docs/mysql-setup-guide.md` | Môi trường đã kiểm tra, Connector/J, vai trò, quyền và TLS. |

## Danh mục 11A.2

| File | Mục đích |
|---|---|
| `config/migration.example.properties` | Mẫu cấu hình ngoài artifact. |
| `docs/mysql-foundation.md` | Thiết kế, vận hành và kiểm thử nền tảng MySQL. |
| `src/main/java/com/minefield/database/MySqlConfig.java` | Đọc profile migration, runtime và recovery, kiểm TLS, endpoint và timeout. |
| `src/main/java/com/minefield/database/MySqlConnectionFactory.java` | Mở JDBC/TLS và giới hạn catalog, profile triển khai cùng đích nạp archive. |
| `src/main/java/com/minefield/database/MySqlFoundation.java` | CLI probe, migrate, trigger, import SQLite và archive MySQL. |
| `src/main/java/com/minefield/database/MySqlMigration.java` | Runner V001 theo checkpoint, kiểm READY chỉ đọc và xác minh định nghĩa schema theo profile. |
| `src/main/resources/database/mysql/history.sql` | Bảng kỹ thuật schema_history. |
| `src/main/resources/database/mysql/V001__baseline.sql` | 23 bảng InnoDB và view thống kê từ V010. |
| `src/main/resources/database/mysql/V001__catalog.sql` | Dữ liệu seed và Campaign từ bản phát hành. |
| `src/main/resources/database/mysql/V001__definitions.properties` | Dấu vân tay schema MySQL 8.0.46. |
| `scripts/install-v001-triggers-test.sql` | Cài bốn trigger V001 qua Workbench cho schema kiểm thử. |
| `scripts/install-v001-triggers-main.sql` | Cài bốn trigger V001 qua Workbench cho schema chính. |
| `src/main/resources/database/mysql/V001__triggers.sql` | Bảo toàn xếp hạng và audit bất biến. |
| `src/test/java/com/minefield/database/MySqlFoundationIT.java` | Kiểm thử tích hợp MySQL 8.0.46. |

## Danh mục 11A.3a

| File | Mục đích |
|---|---|
| `docs/mysql-account-gameplay.md` | Hợp đồng Account, settings, Save/Load, Replay và Daily trên MySQL. |
| `scripts/MySqlSmokeAccounts.java` | Chuẩn bị và kiểm tài khoản smoke qua AccountService MySQL. |
| `src/test/java/com/minefield/service/MySqlPersistenceIT.java` | Kiểm JDBC thật cho account, settings và lưu ván. |
| `src/test/java/com/minefield/view/MySqlAccountSwingIT.java` | Kiểm AccountPanel trên MySQL qua SwingWorker và EDT. |
| `src/test/java/com/minefield/view/MySqlReleaseSwingIT.java` | Kiểm GameFrame với grant phát hành và Archive v4 qua Backup/Restore trên fixture 33531. |

## Danh mục 11A.3b

| File | Mục đích |
|---|---|
| `docs/mysql-adventure-economy-progression.md` | Hợp đồng MySQL Adventure, Economy, Progression và ca kiểm. |
| `src/test/java/com/minefield/service/MySqlAdventureEconomyIT.java` | Kiểm MySQL thật cho Campaign, Shop, Inventory, XP và Reward Claims. |

## Danh mục 11A.3c

| File | Mục đích |
|---|---|
| `docs/mysql-analytics-administration.md` | SQL, phân quyền, transaction và bảng đối chiếu Analytics/Admin. |
| `src/test/java/com/minefield/service/MySqlAnalyticsAdministrationIT.java` | Kiểm DAO, Service, Engine và JDBC thật cho Analytics/Admin. |
| `src/test/java/com/minefield/view/MySqlAnalyticsSwingIT.java` | Kiểm luồng người chơi và Admin từ GameFrame trên MySQL thật. |
