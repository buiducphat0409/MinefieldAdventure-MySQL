# Danh mục file quản lý

Mỗi dòng ghi trách nhiệm của file. Đọc [bản đồ package/phương thức](source-code-guide.md) để lần quan hệ Java, [từ điển SQL](mysql-schema-mapping.md) để tra migration và truy vấn, [hướng dẫn sử dụng](user-guide.md) cho các file Swing và [kế hoạch kiểm thử](test-plan.md) cho các suite. Bảng dưới bao phủ các file Git quản lý hoặc chưa track nhưng thuộc phạm vi bàn giao. Cấu hình local, cache, DB và artifact build đã được loại khỏi phạm vi danh mục.

| Đường dẫn | Mục đích |
|---|---|
| `src/main/java/com/minefield/model/ControlSettings.java` | Tùy chọn ô, phím, cách di chuyển và dấu hỏi theo tài khoản. |

## Điều hướng và lưu ván 10B.2.5

| Đường dẫn | Mục đích |
|---|---|
| `src/main/java/com/minefield/view/GameStorage.java` | Tuần tự hóa lưu nền, gộp autosave theo writer và hoàn tất lưu khi đóng cửa sổ. |
| `src/main/java/com/minefield/model/AdminHistory.java` | Bộ lọc và bản ghi lịch sử dùng chung giữa DAO, Service và UI. |
| `src/main/java/com/minefield/model/PlayerProfile.java` | Dữ liệu hồ sơ hiển thị của người chơi. |
| `src/main/java/com/minefield/i18n/Messages.java` | Nạp bundle ngôn ngữ cho launcher, CLI và Swing. |
| `src/test/java/com/minefield/view/GameStorageTest.java` | Kiểm giới hạn autosave và lần lưu tiếp theo sau lỗi worker. |

## Hướng dẫn Admin MySQL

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

## Hồ sơ 10B.1d

| Đường dẫn | Mục đích |
|---|---|
| `docs/final-audit-deployment.md` | Kiểm gói, giấy phép, hiệu năng, vòng đời tài nguyên và đối chiếu phát hiện A–D. |
| `docs/handoff-10b1-to-10b2.md` | Thứ tự khắc phục, phụ thuộc và tiêu chí nghiệm thu từng checkpoint 10B.2. |
| `docs/handoff-10b2-to-10b3.md` | Bằng chứng ứng viên, cách build lại, fixture quyền phát hành và kiểm Windows sạch. |
| `docs/handoff-10b3-to-10b4.md` | Bàn giao tài liệu, kết quả 26 phát hiện và 38 yêu cầu, điều kiện nghiệm thu 10B.4. |
| `docs/release-1.0.0.md` | Hồ sơ ứng viên 1.0.0, checksum, tương thích archive, truy vết nghiệm thu và hướng dẫn dựng MySQL thử. |
| `docs/windows-clean-test-guide.md` | Bộ kiểm thử RC4 chuyển máy, lệnh dựng fixture và mẫu checklist JAR/EXE, gameplay và âm thanh. |
| `docs/rc4-source-distribution.md` | Mã nguồn tương ứng, checksum và giấy phép của Connector/J và Temurin dùng trong RC4. |

## Hồ sơ và công cụ 10B.1c

| Đường dẫn | Mục đích |
|---|---|
| `docs/final-audit-gameplay.md` | Kiểm toán gameplay, nghiệp vụ và giao diện C1–C6, bằng chứng fixture và giới hạn. |
| `scripts/AuditGameplayFixture.java` | Phép kiểm bằng JAR phát hành cho No Guess, Undo MySQL, thành tích và lỗi điều hướng Swing. |

## Hồ sơ và công cụ 10B.1b

| Đường dẫn | Mục đích |
|---|---|
| `docs/final-audit-security-mysql.md` | Kiểm toán B1–B5, ranh giới quyền, giao dịch, phục hồi và bằng chứng. |
| `scripts/AuditMySqlFixture.java` | Kiểm metadata MySQL thật và diễn tập chọn catalog sau khi mở lại route của fixture 11A.5c. |

## Hồ sơ kiểm toán cuối 10B.1a

| Đường dẫn | Mục đích |
|---|---|
| `docs/final-audit-10b1.md` | Baseline, kiểm toán kiến trúc và bản đồ rủi ro cho các phiên sau. |
| `docs/final-audit-findings.md` | Phát hiện mở, mức độ, điều kiện kiểm, bằng chứng và ca nghiệm thu sau sửa. |
| `docs/final-audit-requirements-matrix.md` | Đối chiếu 38 hợp đồng theo đặc tả với nguồn và bằng chứng hành vi. |
| `docs/final-audit-test-coverage.md` | Độ bao phủ theo suite, ánh xạ 118 ca SQLite, môi trường và quyền SQL. |

## Tệp MySQL Backup/Restore, tài khoản triển khai và phát hành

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
| `docs/mysql-deployment-accounts.md` | Ma trận quyền, profile, metadata V001 và quy trình nghiệm thu tài khoản triển khai. |
| `scripts/provision-11a5c-deployment-accounts.sql` | Tạo hai account TLS và chuẩn bị fixture cho runner. |
| `scripts/install-11a5c-deployment-grants.sql` | Cài trigger V001 và grant theo bảng cho hai fixture. |
| `scripts/install-11a5c-readiness-metadata.sql` | Cài hai hàm chỉ đọc và cập nhật hai view metadata, giữ quyền SELECT của các profile triển khai. |
| `config/runtime.example.properties` | Mẫu cấu hình cục bộ cho minefield_app. |
| `config/recovery.example.properties` | Mẫu cấu hình cục bộ cho account nạp candidate. |
| `src/test/java/com/minefield/database/MySqlDeploymentAccountsIT.java` | Hai ca MySQL opt-in cho từ chối vượt quyền, kiểm trigger có rollback, backup và đổi đích bằng account recovery. |
| `docs/mysql-backup-restore.md` | Đặc tả archive, restore candidate, route, recovery, test và quyền 11A.5b. |
| `scripts/provision-11a5b-restore-test.sql` | Cấp hai catalog recovery với quyền giới hạn theo schema. |
| `scripts/install-v001-triggers-restore-test.sql` | Cài trigger V001 cho hai catalog sau checkpoint STARTED. |
| `src/main/java/com/minefield/database/MySqlBackupArchive.java` | Chụp snapshot, ghi và xác minh archive có kiểu, nạp candidate. |
| `src/main/java/com/minefield/database/MySqlRecoveryRoute.java` | Lease liên JVM, journal, đổi catalog, thế hệ phiên và factory nạp candidate. |
| `src/main/java/com/minefield/service/MySqlRecoveryService.java` | Phân quyền ADMIN, snapshot qua runtime, nạp candidate qua profile recovery và đổi route. |
| `src/test/java/com/minefield/database/MySqlBackupArchiveIT.java` | Thử archive hỏng, snapshot InnoDB, JVM dừng, khóa và phục hồi. |

## Tệp mới 11A.5a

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

## Tệp mới 11A.4

| Đường dẫn | Nội dung |
|---|---|
| `docs/handoff-11a4-to-11a5.md` | Hồ sơ cho phiên Codex mới, gồm baseline 11A.4, phạm vi 11A.5–11A.6 và tiêu chí nghiệm thu. |
| `docs/mysql-consistency-audit.md` | Ma trận 29 nhóm, thứ tự khóa, phát hiện, bằng chứng và đối chiếu 64 ca còn lại. |
| `src/test/java/com/minefield/service/MySqlCommitProbe.java` | Kết nối thử có điểm hẹn ở commit và timeout JDBC cục bộ cho Swing. |

## Audio và thông báo 10A.2b

| Đường dẫn | Mục đích |
|---|---|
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

## Tài nguyên và Design System 10A.1

`scripts/check-file-index.ps1` dùng danh sách Git có áp dụng ignore. `DEMO_ACCOUNTS.local.md`, `data/` và `target/` là dữ liệu nội bộ và sản phẩm build.

| Đường dẫn | Mục đích |
|---|---|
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

## Các file đã có trước 10A.1

Kiểm tra từ gốc dự án bằng scripts/check-file-index.ps1. Bảng bao gồm cả tài liệu, ảnh kiểm thử, cấu hình và tài nguyên. Thư mục .git và sản phẩm trong target do công cụ quản lý.

| Đường dẫn | Mục đích |
|---|---|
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
| `docs/progression-system.md` | Mức XP, 55 thành tích, 13 mẫu nhiệm vụ, khóa sự kiện, chu kỳ và hướng dẫn điều chỉnh. |
| `src/main/java/com/minefield/dao/ProgressionDao.java` | Đọc danh mục và lịch sử, ghi tiến trình và kiểm thắng bàn Daily theo ngày nhiệm vụ. |
| `src/main/java/com/minefield/engine/PlayerLevel.java` | Tính cấp 1–50, ngưỡng XP, phần trăm tiến trình và khóa danh hiệu từ XP tích lũy. |
| `src/main/java/com/minefield/service/ProgressionService.java` | Điều phối XP và nhiệm vụ, cập nhật Thử thách hôm nay từ ván Daily thắng, kể cả ván luyện. |
| `src/main/java/com/minefield/view/ProgressionPanel.java` | Card thành tích và nhiệm vụ, bộ lọc, thanh tiến trình, form nhận thưởng và lịch sử có phân trang. |
| `src/main/resources/database/V005__progression.sql` | Thêm mốc kết quả cho nhiệm vụ và nạp 55 thành tích, 7 nhiệm vụ ngày, 6 nhiệm vụ tuần. |
| `src/main/resources/progression/xp.properties` | Mức XP theo độ khó, thưởng luyện Custom/Training và các mốc Adventure. |
| `src/test/java/com/minefield/service/ProgressionServiceTest.java` | Kiểm cấp, XP, Campaign, Daily, chuyển kỳ, lịch sử, tranh nhận thưởng, crash và nâng cấp V004. |
| `src/test/java/com/minefield/service/AdventureItemTest.java` | Kiểm UUID, tranh kho, ảnh trước/sau commit, crash JVM, trang bị và cách ly tài khoản. |
| `src/main/java/com/minefield/dao/EconomyDao.java` | Ghi kho, biên nhận Gold/XP và thu phí mở Tự giải Daily theo UUID của ván. |
| `src/main/java/com/minefield/service/ShopService.java` | Mua, thưởng ván thắng có trợ giúp theo journal và giới hạn theo ngày, truy vấn kho và trang bị. |
| `src/main/java/com/minefield/view/ShopPanel.java` | Mua, xem kho, trang bị, hiển thị thành tích mới và phân loại nguồn thưởng trong sổ. |
| `src/main/resources/database/V004__shop.sql` | Nạp tám mã vật phẩm và giá, thêm cờ đủ điều kiện Gold theo phiên và chỉ mục lịch sử. |
| `src/test/java/com/minefield/service/ShopServiceTest.java` | Kiểm mua, tranh số dư, phân quyền, thưởng Gold/XP Adventure, Replay và nâng cấp V003. |
| `docs/level-design.md` | Tên VI/EN, sơ đồ cân bằng qua từng trường dữ liệu, lý do thiết kế và báo cáo Validator/Engine riêng cho từng màn. |
| `docs/campaign.png` | Ảnh cửa sổ Swing thực của tài khoản kiểm thử sau khi hoàn thành cả 30 màn. |
| `docs/caldera.png` | Ảnh Swing thực tại sân giữa của màn 30, trước khi di chuyển. |
| `src/main/resources/database/V003__official_campaign.sql` | Tách khóa kỷ lục trial; thêm edition và JSON biên nhận vào phiên, giữ nguyên 23 bảng. |
| `docs/adventure-engine.md` | Điều kiện và thuật toán hiệu ứng, Snapshot và Replay. |
| `docs/adventure.png` | Ảnh Swing thực tế của màn Đèo sương trắng, thể hiện vùng nhìn và manh mối. [Chi tiết](adventure-engine.md) |
| `src/main/java/com/minefield/adventure/AdventureLevel.java` | Cấu hình bất biến, bộ đọc JSON, kiểm cấu trúc và tọa độ. [Chi tiết](adventure-engine.md) |
| `src/main/java/com/minefield/adventure/AdventureMap.java` | Lớp bản đồ tĩnh, clue tám ô, mặt nạ chìa/cửa/báu và điều kiện thắng. [Chi tiết](adventure-engine.md) |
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
| `src/main/resources/database/V002__campaign.sql` | Thêm số lần thắng, mốc thắng đầu, lượt tốt nhất và dấu sao trên phiên chơi. [API và luồng](source-code-guide.md#campaign-7b1) |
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
| `src/test/java/com/minefield/database/DatabaseArchiveTest.java` | Kiểm V007, phục hồi sau lỗi, giao dịch đang hoạt động và lease tiến trình khác. |
| `src/test/java/com/minefield/service/AdventureAdminServiceTest.java` | Kiểm kiểm chứng, hủy, phiên bản, lịch sử, tiến trình và rollback audit. |
| `src/test/java/com/minefield/service/ContentAdminServiceTest.java` | Kiểm thay giá, ngừng bán, điều kiện và ảnh thưởng sau chỉnh sửa. |
| `src/test/java/com/minefield/service/AdminCsvServiceTest.java` | Kiểm escape, phạm vi xuất, quyền, lỗi ghi và rollback audit. |
| `src/test/java/com/minefield/service/BackupRestoreServiceTest.java` | Kiểm WAL, dữ liệu nghiệp vụ, checksum, schema hỏng và thu hồi phiên. |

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
