# Kiểm toán độ bao phủ kiểm thử 10B.1a

## A4.1 · Đếm theo suite và kiểm tra assertion

Đối chiếu từng suite với dòng tổng kết Surefire và nguồn Java khớp snapshot. Đếm method được gắn @Test/@ParameterizedTest và vị trí gọi assert*/fail trong thân method sau khi bỏ comment, chuỗi và text block. Số ca là số invocation (gồm tham số), không phải số assert. Cột “điểm assert” chỉ giúp tìm thân test mỏng, không nhân theo vòng lặp và không tính bên trong helper. Độ bao phủ ở đây đo hợp đồng nghiệp vụ được kiểm; chưa đo line/branch coverage bằng instrumentation.

| Suite | Môi trường của suite | Method | Ca | Điểm assert | Điều kiện được quan sát |
|---|---|---:|---:|---:|---|
| AccountServiceTest | SQLite | 7 | 7 | 45 | Digest/salt, tùy chọn theo người, đăng nhập lại và từ chối phiên. |
| AdminCsvServiceTest | SQLite | 2 | 2 | 19 | Thoát ký tự/ô công thức và đối chiếu filter, trang, audit. |
| AdminServiceTest | SQLite | 11 | 11 | 145 | Thu hồi phiên, loại/phục hồi hạng giữ replay, rollback, phân trang. |
| AdventureAdminServiceTest | SQLite | 2 | 2 | 29 | Phiên bản map không đổi lịch sử, invalid/cancel proof, audit rollback. |
| AdventureItemTest | SQLite | 8 | 12 | 67 | Hiệu ứng + journal + kho chỉ một lần, hai writer, crash trước/sau commit. |
| AdventureTest | Độc lập | 13 | 50 | 139 | 30 màn chạy đường thắng, đủ HP, serialize/restore; biên map, cửa/chìa, tiêu hao và undo. |
| AnalyticsServiceTest | SQLite | 10 | 10 | 98 | Mẫu số, tuần/ngày, tie, eligibility, bảng hạng, dữ liệu 20k. |
| AudioManagerTest | Độc lập | 3 | 3 | 23 | Định dạng PCM, số line sống, mute/gain, đóng và fallback thiết bị. |
| BackupRestoreServiceTest | SQLite | 2 | 2 | 26 | SHA và FK/schema, archive lỗi, khôi phục trạng thái và thu hồi phiên. |
| BoardTest | Độc lập | 7 | 7 | 40 | Đếm mìn và clue bằng oracle độc lập, flood/cờ/chord/clock. |
| CampaignTest | SQLite | 7 | 7 | 68 | Sao tốt nhất, mở khóa, 90 sao, ván cũ sau đổi phiên bản. |
| ChallengesTest | Độc lập | 4 | 4 | 17 | Đến WON bằng kết luận chắc chắn, hủy, deadline và mốc ngày VN. |
| ContentAdminServiceTest | SQLite | 3 | 3 | 26 | Giá stale, giữ receipt cũ và mẫu đã giao sau chỉnh sửa. |
| DatabaseArchiveTest | SQLite | 3 | 3 | 23 | Đối chiếu bản sao/nâng V007, khôi phục khi lỗi, chờ lease nhiều process. |
| DatabaseTest | SQLite | 5 | 5 | 28 | FK/check/unique, dữ liệu còn sau initialize, rollback schema và cạnh tranh migration. |
| DesktopTest | SQLite | 17 | 22 | 79 | Form/điều hướng trên EDT, hành vi qua hai JVM, tiếng/resize, save/restore. |
| FeedbackTest | Độc lập | 2 | 2 | 13 | Cue theo sự kiện và chỉ thông báo delta đã commit. |
| GameArtTest | Độc lập | 4 | 4 | 7 | Kích thước, tái dùng cùng ảnh, fallback và khác biệt pixel. |
| GameRunTest | Độc lập | 3 | 3 | 14 | So trạng thái từng bước replay, nhánh redo, giới hạn undo, sticky rank. |
| GameServiceTest | SQLite | 7 | 7 | 52 | Owner, revision, rollback, replay, daily race và kết thúc ván thi bỏ dở. |
| MotionEffectsTest | Độc lập | 4 | 4 | 23 | Hiệu ứng hết hạn, giữ archive nguyên vẹn, pixel không tiết lộ mìn. |
| MySqlReleaseConfigurationTest | Độc lập | 2 | 2 | 12 | Đọc profile tổng hợp, allowlist, state sau cutover và từ chối generation sai, không mở JDBC. |
| ProgressionServiceTest | SQLite | 15 | 17 | 148 | XP/ngưỡng, event duy nhất, nhận lại, lỗi ở XP/mission/claim. |
| ShopServiceTest | SQLite | 9 | 9 | 59 | Không âm, chống chi hai lần, giá và ledger nhiều trang. |
| SolverTest | Độc lập | 7 | 7 | 26 | So trọng số với enumeration độc lập, mâu thuẫn, estimate, hủy. |
| SqliteMigrationSourceTest | SQLite | 8 | 8 | 20 | Kiểm bytes/digest 23 bảng, lỗi FK, WAL và chỉ nâng schema trên bản sao. |
| AdminBootstrapIT | 33531 | 1 | 1 | 20 | Hai JVM cùng khóa, một Admin kèm profile/settings, từ chối runtime sai quyền. |
| MySqlAccountSwingIT | 3306 | 1 | 1 | 8 | AccountPanel trên JFrame thật, đọc tùy chọn MySQL và logout. |
| MySqlAdventureEconomyIT | 3306 | 21 | 27 | 206 | 30 màn/90 sao trong một ca; cạnh tranh, rollback, receipt và snapshot. |
| MySqlAnalyticsAdministrationIT | 3306 | 29 | 29 | 226 | So SQLite cùng facts, timeout/ACK, đọc snapshot, audit/CSV và ranking. |
| MySqlAnalyticsSwingIT | 3306 | 4 | 4 | 23 | GameFrame, truy vấn thật, xác nhận EDT phản hồi khi commit chờ. |
| MySqlBackupArchiveIT | 3306 | 2 | 2 | 40 | Đối chiếu mọi bảng, reject tamper, phục hồi, thu hồi session. |
| MySqlDataMigrationIT | 3306 | 4 | 4 | 30 | Phong tỏa đích sai, digest dữ liệu, source/target, crash và tái nhập. |
| MySqlDeploymentAccountsIT | 3306 | 2 | 2 | 16 | Từ chối SQL trái grant và đi từ runtime qua writer chuyên biệt. |
| MySqlFoundationIT | 3306 | 11 | 11 | 73 | Metadata/seed, constraint, trigger, named lock, checksum và TLS. |
| MySqlPersistenceIT | 3306 | 14 | 14 | 121 | Profile, slot qua JVM mới, CAS, daily và tranh ghi. |

**Hồi quy cuối.** 26 suite, 213/213, 0 fail/error/skip. Phân loại theo suite gồm 86 ca độc lập với server và SQLite, 127 ca ở suite dùng SQLite (119 của các suite nền hiện hành và 8 của SqliteMigrationSourceTest). Một số method trong suite hỗn hợp kiểm hàm thuần. MySqlReleaseConfigurationTest dùng file tổng hợp, không tính vào 94. Baseline lịch sử 202 = 84 + 118. Đến 213 tăng 8 kiểm nguồn SQLite, 2 kiểm cấu hình release và 1 biến thể ngôn ngữ Desktop. .cache/11a6-bootstrap-clean-test.log:92–147 và target/11a4-regression-final.log.

**MySQL.** 86 = 11 + 27 + 29 + 14 + 1 + 4 theo target/11a4-acceptance-final.log:29–168. Thêm 4 method migration (3 đạt + 1 skip ở .cache/11a5a-mysql-db.log; riêng method staging đạt ở .cache/11a5a-3306-final-fixture-it.log), thêm 2 archive (.cache/11a5b-backup-it.log và 11a5b-final-3306-recovery-it.log), thêm 2 deployment (.cache/11a5c-final-denials-retry.log và 11a5c-final-runtime-recovery-it-retry.log). Tổng 94 invocation phân biệt trong suite nhắm 3306 qua nhiều checkpoint. Một số assertion kiểm từ chối trước khi mở kết nối ghi. Không có lượt 94 ca mới trên binary E3 trong phiên kiểm toán.

**Các lượt khác.** AdminBootstrapIT 1/1 trên 33531 là ca riêng. 12/12 gồm 7 AccountServiceTest và 5 invocation DesktopTest đã có trong 213. Chạy lại trên 33317, JAR/EXE smoke, seed 130 dòng/23 bảng, harness bảo trì và phép đo Eclipse không làm tăng số ca riêng. Hai thư mục report/build khác thời điểm không được hợp nhất như một lần chạy.

**Chất lượng oracle.** Ba method không chứa assert trực tiếp: DesktopTest:1025,1030 gọi visits:1035 (timeout, exit code, assertion trạng thái trong JVM con), MySqlDeploymentAccountsIT:33 gọi denied/rejectedSql:153–160 kiểm loại lỗi/mã vendor. Không phát hiện thân test rỗng chỉ khởi tạo. Có oracle hẹp: GameArtTest so pixel hash để phân biệt ảnh, không chấm chất lượng mỹ thuật; AdventureTest:54–55 lặp lại đúng điều kiện if, nhưng các assertion WON/HP và chạy chứng chỉ ngay sau đó vẫn có sức phân biệt. Hai phép vẽ sprite trong GameArtTest chồng lên nhau ở frame 0; một phép còn kiểm icon khác nhau, phép kia duyệt đủ frame. Không gộp chúng thành hai bằng chứng độc lập cho cùng một thuộc tính. Các tham số map, vật phẩm, ngôn ngữ kiểm dữ liệu/nhánh khác nhau.

Cách tái kiểm chỉ đọc: lấy các dòng `Tests run: ... -- in com.minefield...` ở các log nêu trên, mở method và các helper, kiểm biểu thức mong đợi, rồi đối chiếu tham số. Không dùng số nút UI hay số lần chạy Maven thay cho kết quả nghiệp vụ.

## A4.2 · Tương đương của 118 ca nguồn

Đơn vị là invocation của bộ 0.7.0 được phân loại theo suite. Giữ riêng biến thể vi/en mới của đăng ký trong bộ 213. Đọc các bảng cũ, đếm 64 dòng theo method/parameter tại 11A.4, kiểm lại hợp đồng và đường khẳng định trong test hai backend. Các nhãn sau không phải số bài JUnit chạy với cùng một fixture.

| Nhóm gốc loại trừ nhau | Ca nguồn | Kết luận sau đối chiếu |
|---|---:|---|
| 11A.3a | 12 | 7 ca Account và 5 GameService ở mức nghiệp vụ: đăng nhập/quyền/cấu hình, save/owner/rollback, Daily và Time Attack. Ví dụ lỗi append so rollback journal trên MySQL, assertion phụ của slot hỏng nằm ở suite nguồn. |
| 11A.3b | 22 | 2 archive GameService, 2 Campaign, 9 AdventureItem (5 tham số + 4 ca khác), 4 Shop, 5 Progression. Đối chiếu archive sau JVM mới/90 sao/stock cuối/receipt, cùng các nhánh retry và rollback. |
| 11A.3c | 20 | 8 Analytics, 6 Admin, 1 AdventureAdmin, 2 ContentAdmin, 2 CSV, 1 Desktop vi. Ví dụ suite MySQL kiểm 20k row và No Guess/tie; escaping CSV vẫn dùng mã chung và ca gốc. |
| Thêm đối chiếu ở 11A.4 | 11 | Constraint, heal, ngưỡng cấp, reward mode, lỗi XP/mission/claim, từ chối và receipt. 12+22+20+11 = 65 nguồn có ánh xạ hành vi; mỗi ánh xạ có thể chỉ bao phần cốt lõi. |
| Đích 11A.5 | 11 | 3 DatabaseArchive + 2 BackupRestore có bằng chứng bảo toàn, maintenance, checksum hoặc thu hồi phiên bằng cơ chế MySQL. Trong 6 ca migration còn lại, 5 có lát cắt nhưng thiếu import riêng từ V003/V004/V005/V006 hoặc trial trước Campaign; 1 ca ván V001 không có fixture tương đương. |
| Đích 11A.6 | 20 | Các biến thể Desktop nguồn chạy trên SQLite. MySQL kiểm guest, đăng nhập, admin/analytics và backup, một số vi/en trên cửa sổ thật; chưa lặp đầy đủ mọi bước qua cùng GameFrame, vai trò SQL, trạng thái và hậu điều kiện. |
| Đặc thù SQLite | 3 | Rollback DDL nguyên khối/file version và tranh khởi tạo file mới. MySQL dùng named lock + DDL checkpoint. Bảo toàn ca cũ, kiểm bất biến triển khai mới bằng MySqlFoundationIT. |
| Tương đương từng phần 11A.4 | 19 | Còn thiếu tổ hợp phân trang audit/user/ledger, mọi phiên sai ở Admin, paused/terminal/owner khi dùng đồ, sao 2 và thua, chuỗi Daily 7 thắng, nhiều cấp từ một claim, crash ngay tại claim. |

Kiểm tổng 65 + 11 + 20 + 3 + 19 = 118. Mười một ca 11A.5 được phân rã thành 5 + 5 + 1, không cộng 5 archive lần nữa vào 65 như các ca port nguyên bản. Chi tiết theo method và tham số nằm trong [11A.3a](mysql-account-gameplay.md#ánh-xạ-kiểm-thử), [11A.3b](mysql-adventure-economy-progression.md#cách-đếm-ca-nền-đã-đối-chiếu), [11A.3c](mysql-analytics-administration.md#đối-chiếu-suite-sqlite), [64 ca ngoài bảng cũ](mysql-consistency-audit.md#phân-loại-64-ca-nền-ngoài-bảng-11a3c) và [kết quả import/restore](test-results.md#đối-chiếu-11-ca-nguồn-chờ-từ-11a4).

**So trực tiếp một số oracle.** MySqlAdventureEconomyIT.allThirtyLevelsCompleteWithNinetyStarsAndReadOnlyReplay khôi phục đúng archive giữa mỗi màn, thử lại màn cuối và đọc kết quả. Điều này chứng minh đường tiến trình hơn hẳn chỉ đếm 30 hàng seed, nhưng không kiểm nút tua trong AdventurePanel (A-05). DesktopTest.shopBuysWithEarnedGoldAcrossInventoryLedgerAndProfile kiểm 140 → 40 Gold, inventory và ledger qua form; purchaseRacePriceCheckAndDuplicateLedgerIdAreAtomic kiểm khóa, chủ và receipt qua Service. Hai đường cùng cần thiết cho release. MySqlAccountSwingIT:43–69 đạt với JFrame chứa riêng AccountPanel; đổi bundle trong toàn bộ GameFrame là một hậu điều kiện khác (A-04).

## A4.3 · Fixture, thực thi và phép kiểm còn thiếu

| Môi trường | Bằng chứng và giới hạn |
|---|---|
| Lõi, offscreen, âm thanh | SolverTest so xác suất với enumeration độc lập. AdventureTest phân biệt đường vật lý, đường an toàn và chứng nhận suy luận. GameArtTest/MotionEffectsTest so BufferedImage/pixel. AudioManagerTest mô phỏng thiết bị, kiểm PCM/line; cần biên bản nghe trực tiếp trên loa/tai nghe. |
| Swing Windows | DesktopTest có setVisible, tương tác qua EDT, polling và JVM con; suite 22 invocation trong lượt cuối có 0 skip. MySqlAccountSwingIT dùng JFrame chứa panel; MySqlAnalyticsSwingIT và harness 11A.5/6 dùng GameFrame. Log người vận hành xác nhận hai launcher từ cwd khác. Ảnh chụp và render offscreen không chứng minh focus thật, nghe được hay toàn bộ biến thể MySQL. |
| SQLite | @TempDir và file mở chủ động (AccountServiceTest.setup); ảnh SQLite nguồn trong staging không phải production. Trên Windows file-lock/ACL TEMP có thể làm hỏng setup/cleanup, ví dụ AccessDeniedException ở .cache/11a6-080-clean-test.log, có lượt retry riêng. |
| MySQL migration/test 3306 | MySqlAnalyticsAdministrationIT.db và MySqlAccountSwingIT:27–34 so catalog/CURRENT_USER, ca Swing còn so port/URL. Phần lớn các IT nghiệp vụ sử dụng minefield_dev trên fixture, có thể chuẩn bị facts ngoài quyền runtime. Account theo UUID, clock cố định và @AfterEach giảm nhiễu. Admin audit dùng tên cố định, giữ FK; không giả định mọi ca có thể chạy song song trên một catalog. |
| MySQL quyền tối thiểu 3306 | MySqlDeploymentAccountsIT.verifyRuntimePrivilegesAndRecoversViaDedicatedWriter dùng operator cho setup, rồi runtime fixture 11A.5c thực hiện nghiệp vụ PLAYER/ADMIN và recovery chuyên biệt nạp đích. Hai SQL account fixture có grant khác cặp release 11A.6. Log operator E3 kiểm readiness và grant hiệu dụng trên release, không chứng minh cả 94 ca đã chạy qua grant release. |
| Bootstrap 33531 | AdminBootstrapIT.requireFixture kiểm port, CURRENT_USER và catalog trước các lượt. Hai JVM thật, một thắng. POM:23–26 chỉ include MySql*IT; AdminBootstrapIT cần chọn đích danh và bật minefield.bootstrap.it theo quy trình E3. Trước khi dùng lại fixture cần Admin ban đầu chưa tồn tại. |
| Đồng thời và thời gian | DesktopTest:35–40,798–809 dùng đồng hồ thật và polling; visits:1049 giới hạn JVM con 35 giây. SolverTest:109 và LevelValidator trong AdventureTest có budget thời gian. Treo EDT, máy bận và worker đóng file chậm có thể có cùng biểu hiện timeout. Lỗi access TEMP đã thấy trong log cũ; chưa suy ra bộ cuối flaky chỉ từ timeout. |
| Phạm vi xác minh tiếp | Fixture sạch cho lỗi giữa migration và ca 33531; import từ schema lịch sử cụ thể; chứng thực TLS VERIFY_IDENTITY với CA/SAN hợp lệ; hành trình UI + Service bằng grant release tương đương trên fixture, hai locale trong cùng phiên; chứng cứ theo từng achievement; quan sát UX/audio và phân phối trên máy Windows thứ hai. |

Ở m2e, .cache/11a6-bootstrap-m2e.log:114–128 có 14 MARKER 1 về Closeable và M2E_IMPORT_OK/Main.class; không có MARKER 2. Đây là marker dự án của lượt build đã lưu. Dòng FrameworkEvent ERROR của nền Eclipse ở phần log khác không tự động là lỗi biên dịch game. A4 chỉ làm các phép phân tích chỉ đọc, không chạy Maven, JUnit, server, GUI hoặc tạo fixture.

## B5 · Bằng chứng bổ sung ngày 02/12/2026

| Đối tượng | Loại bằng chứng | Oracle và giới hạn |
|---|---|---|
| Launcher CLI của JAR 0.8.0 | Chạy mới, MySQL thật | --mysql-runtime-check báo READY cho initial 11A.5c. |
| Danh tính, TLS, schema | Chạy mới, 2 profile × 2 catalog ở 3306 | CURRENT_USER, DATABASE, @@port, CURRENT_ROLE, TLSv1.3; 26 DONE và verifyReady trên mỗi tổ hợp. Grant rows 53/55. Đây là fixture triển khai 11A.5c, có khác quyền release. |
| B-05 | Diễn tập route mới, 1 tình huống lỗi và 2 trạng thái đối chứng | Đủ file chọn candidate/1; chỉ có PREPARED và COMMITTED chọn initial/0 như lần đầu. Oracle đọc DATABASE() trên connection thật. Cutover dùng event tổng hợp, không nạp archive hay ghi dữ liệu. |
| B-01, B-02, B-04 | Rà điều kiện và đường gọi | Chưa có lượt chạy mới tái hiện vòng đời hai phiên, ma trận grant lệch hoặc khung Home có writer xen giữa. |
| B-03 | Metadata Windows và mã tạo tệp | Đã đo DACL cha và file route hiện hữu; chưa có file backup bảo vệ để kiểm effective access của principal ngoài vận hành. |
| Crash/rollback, bootstrap, restore cũ | Lịch sử | MySqlBackupArchiveIT và log .cache/11a5b-final-3306-faults.log, .cache/11a5c-final-maintenance.log, .cache/11a6-bootstrap-mysql-it.log. Các lượt kiểm log, nguồn và artifact gắn cùng baseline A1. |

Giữ nguyên số JUnit đã báo ở A4. B5 thêm một chương trình quan sát độc lập, không cộng phép đọc metadata và ba lần chọn catalog vào 213 hồi quy hoặc 94 ca MySQL trước đó. [Lệnh, thư mục diễn tập và kết quả](final-audit-security-mysql.md).

## C6 · Bằng chứng bổ sung ngày 02/12/2026

| Khu vực | Phép chạy và oracle mới | Dữ liệu lịch sử hoặc phần chưa kiểm |
|---|---|---|
| No Guess | JAR, cùng seed/ô đầu, verify đạt → hết budget một bước → đạt lại. | Ảnh hưởng đến dấu proof trên bản ghi được lần qua mã. SolverTest cũ so 90 mẫu với liệt kê độc lập. |
| Undo/Save | Hai trường hợp MySQL thật ở 3306, GameRun.restore hợp lệ và DAO từ chối với 40001, rollback kiểm theo UUID. | Chưa chạy đường cùng lỗi qua GameFrame và quyền release. |
| Campaign và XP | 18 màn/54 sao, 30/55 ID có unlock timestamp và đủ target sau đăng nhập lại trên SQLite mới. | 30 màn/90 sao MySQL là ca lịch sử. Hành trình theo 30 mã trên MySQL chưa đo. |
| Swing | Hai lượt GameFrame Việt qua sự kiện UI trên SQLite: nhãn ván thua và controls History/Replay Adventure. | Bổ sung A-05/A-06. A-04/A-09 vẫn qua mã. Không dùng kết quả này để chứng nhận audio trên thiết bị hoặc vòng đời dài. |

Năm lượt gọi công cụ độc lập, gồm một lượt chạy hai mode. Không tính các lượt này vào tổng JUnit đã ghi. [Chi tiết C6](final-audit-gameplay.md#c6--kết-quả-kiểm-chứng-tập-trung).

## D2–D3 · Kiểm chứng triển khai và hiệu năng

| Kết quả | Môi trường và oracle |
|---|---|
| Bố cục gói | So byte 12 bản sao, hai classpath, 55 tài nguyên, metadata PE/Java và các tệp giấy phép/NOTICE. Phép rà package 19 JAR và 6.212 entry là lịch sử gắn với digest. |
| Readiness CLI | Năm tiến trình JVM 17.0.5 ở working directory docs. 5/5 READY trên fixture MySQL hạn quyền, 8.475–8.626 ms. Không lấy số đó làm thời gian hiện GameFrame. |
| Adventure Resume | Một lượt GameFrame từ JAR với SQLite riêng. Nhấn tiếp tục khi slot Adventure mới nhất, bắt exception ở EDT. |
| Startup EXE và SQL quy mô | Bằng chứng 11A.6 cho EXE/JAR trên cùng máy. 11A.3c đo 20.000 dòng MySQL. |
| Chưa có bằng chứng | Máy Windows thứ hai, thiết bị âm thanh, đo heap/EDT khi backlog hoặc qua nhiều vòng đời, TLS VERIFY_IDENTITY thành công và full GUI với grant release trên fixture. |

Số ca JUnit lịch sử giữ nguyên. [Điều kiện đo ở D1–D2](final-audit-deployment.md).
