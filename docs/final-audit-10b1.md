# Kiểm toán độc lập 10B.1a · 01/12/2026

## A1 · Baseline có thể đối chiếu

Đối tượng là nguồn hiện có tại D:\MinefieldAdventure-MySQL và gói target/release-0.8.0-bootstrap. Git ở master chưa có commit. Dùng snapshot build để nối bằng chứng với phiên bản. Đọc quy ước, bàn giao, đặc tả, trạng thái, README, changelog, danh mục, kiến trúc, thiết kế DB, bản đồ mã, kế hoạch và kết quả test theo thứ tự yêu cầu.

| Đối tượng | Phép kiểm và kết quả |
|---|---|
| Nguồn | So SHA-256 từng đường dẫn src và pom.xml với .cache/11a6-bootstrap-eclipse/project. Cả 180 file khớp. POM dòng 6/9 ghi 0.8.0, release 17. |
| Gói | Get-FileHash cho JAR `7db9b1faacae41911545d9a452a12d1e14fa7852d4d19d5c7d4a8ccc72a0376b`, EXE `0501d7078548c107c6ca64447c8fc0a88fb1b311bd971c8b9775b13d9eabad5d`. Khớp biên bản vận hành. Băm toàn cây bằng SHA-256 trên chuỗi UTF-8 các dòng “đường dẫn tương đối POSIX + một dấu cách + hex SHA-256 chữ thường + LF”, duyệt sorted(Path) trên Windows. 434 file, digest `c70a7d11138e4a6b382feb0695ddee4916d991f0209ddaa28b75da7e41fe84db`. |
| Công cụ và cây | Get-ChildItem -Force, rg --files --hidden, git status --short --branch -uall. Git 2.54.0.windows.1, rg 15.2.0, Java mặc định 15.0.1, mysqld.exe --version 8.0.46 Community, không mở session SQL. 286 đường dẫn ở cả hai danh mục trước kiểm toán. Windows chặn gọi .ps1 trực tiếp, chạy lại qua powershell -NoProfile -ExecutionPolicy Bypass -File scripts/check-file-index.ps1 trong tiến trình con. |
| Số ca | Dòng tổng kết 147/33/33 của .cache/11a6-bootstrap-{clean-test,focused-retry,mysql-it}.log lần lượt ghi 213, 12, 1 đạt và 0 skip. 1 là bootstrap 33531. Tập trung là lượt chọn lại. 94 MySQL trên 3306 là số tích lũy từ các checkpoint, xem A4 để tách từng suite. |
| Launcher và DB | Main.java:39–49, 83–101 và readyPresets. Mặc định kiểm cấu hình cặp release, READY và grant rồi truyền AccountService(route) vào GameFrame. SQLite cần cờ riêng. Log .cache/11a6-bootstrap-final-3306.log ghi 26 DONE/cả hai, checksum khớp, thân procedure và ba tham số đúng. |
| Bằng chứng lịch sử | .cache/11a6-bootstrap-operator.log ghi hai ACL protected, ba mục tường minh mỗi file, cả hai GameFrame từ cwd khác, READY và kiểm không tạo SQLite. Eclipse 0 lỗi/14 cảnh báo theo hồ sơ 11A.6. Kiểm toán đọc bằng chứng lưu trữ, không mở credential, đánh giá lại ACL sống, build hoặc chạy launcher. |

Mỗi checkpoint sau nối vào biên bản này hoặc tài liệu chuyên đề và PROJECT_STATUS.md. Phạm vi phiên dừng ở kiến trúc, truy vết, độ bao phủ và lập bản đồ kiểm toán tiếp theo.

## A2 · Kiến trúc và đường gọi

Quét constant pool (tên lớp, descriptor và chữ ký) của bytecode Maven ở target/build-0.8.0-bootstrap/classes/com/minefield. Gộp lớp lồng vào loại nguồn bên ngoài, nối cạnh nội bộ, xét hai đỉnh đi tới nhau để tìm thành phần liên thông mạnh. Đối chiếu lại cạnh điển hình bằng import và chỗ gọi. Đây là quan hệ kiểu tĩnh, kể cả kiểu trong chữ ký, không chứng minh hai hàm gọi đệ quy.

| Package (số file Java) | Phụ thuộc trực tiếp trong dự án và trách nhiệm |
|---|---|
| gốc (1) | Main ghép dao/database/engine/service/view, nạp bundle và lập lịch tạo frame trên EDT. |
| engine (5), engine.solver (3), engine.modes (1) | Board tạo Observation tại Board.observe:85. Solver và ModelCounter nhận số nhìn thấy và tổng mìn. modes gọi engine và solver. Bộ lõi không tham chiếu Swing/JDBC. |
| adventure (5), controller (1) | Engine/Map/Level/Campaign/Validator biểu diễn bản đồ, journal và luật. Adventure chỉ phụ thuộc engine trong dự án. GameController ánh xạ thao tác vào GameRun, phát callback. |
| service (15), security (1) | Điều phối quyền, giao dịch, phần thưởng, báo cáo và phục hồi. Phụ thuộc dao/database/engine/modes/adventure/security/audio (kiểu cấu hình âm thanh). Passwords xử lý digest. |
| dao (13), database (13) | DAO ánh xạ JDBC với model và kiểu Service. Database quản lý cấu hình, factory, migration/archives/route. CLI AdminBootstrap dùng AccountService và Main.messages. |
| view (25), audio (2) | CardLayout, panel, input, worker, cache ảnh, animation và Java Sound. View còn biết DAO, database và ngoại lệ JDBC. Audio tự quản clip. Model nằm trong record/lớp của engine, adventure, dao, service. Tiện ích như GameStyle, GameArt đặt cạnh nơi dùng. |

Cụm package có vòng là gốc/dao/database/service/view. Cụm kiểu gồm 17 loại quanh Main/GameFrame, 16 quanh AccountService cùng một số DAO, các cặp Database–DatabaseGate, MySqlDataMapping–SqliteMigrationSource, Solver–ModelCounter. Ví dụ vòng qua DTO được ghi ở A-01. Ba cặp cuối có chức năng phối hợp nội bộ cụ thể, không đủ căn cứ đề nghị tách. Đối chiếu [thiết kế](architecture.md) với đường chạy cho thấy tách lõi đúng, còn mũi tên UI → Service → DAO đơn giản hóa phụ thuộc tĩnh.

GameFrame có 1.329 dòng, AdventurePanel 621, AccountService 510. Riêng constructor GameFrame:169–271 vừa dựng UI, nối service, chọn âm thanh vừa điều phối lưu phiên, dừng worker khi đóng. GameFrame.start:540–589 tự dựng cấu hình Training, No Guess và mở ô đầu Time Attack. GameService.daily:313–358 vừa giữ giao dịch nghiệp vụ vừa chứa SQL theo backend. Mã hóa vật phẩm lặp ở hai tầng. Xem A-02/A-03. Phân biệt kích thước file với lỗi hành vi.

Rà các lớp không có tham chiếu vào từ lớp sản xuất khác tìm thấy AdminBootstrap và MySqlFoundation. Cả hai có public static main và quy trình CLI trong hồ sơ triển khai. AccountService.needsAdmin:211 còn có caller ở test bootstrap. Không có căn cứ xóa các thành phần này. Phép quét không chứng minh từng overload private, tài nguyên reflection hay công cụ ngoài JAR đều được dùng.

Tuyến SQLite tường minh gồm Main.main:83–88 (`--check` có khởi tạo file), scripts/CreateDemoAccounts.java:23–25, SqliteMigrationSource.java:76, DatabaseArchive, migrations V001–V010, fixture hồi quy. Tuyến phát hành truyền factory route vào AccountService:95–104, open:137. AdminPanel chỉ tạo thẻ sao lưu khi backend hỗ trợ, AdminBackupPanel:28,47–55 chọn recovery theo route, AccountService.database:117 và requireSqliteFeature:133 chặn backend khác. Rà lời gọi new Database/defaultFile, trường hợp lỗi Main:92–102, script run và log operator. Không thấy đường từ launcher mặc định về SQLite.

## A3 · Đối chiếu đặc tả

[Ma trận](final-audit-requirements-matrix.md) có 38 hợp đồng, phân loại E = 27, B = 4, P = 5, N = 1, X = 1. Sáu chênh lệch chức năng A-04–A-09 được truy ngược từ UI qua đối tượng điều phối hoặc truy vấn. Kiểm toán phân biệt sở thích theo tài khoản với khởi chạy toàn ứng dụng ở một locale, cùng Replay bàn với Replay Adventure.

## A4 · Bao phủ kiểm thử

[Báo cáo theo suite và môi trường](final-audit-test-coverage.md) đối chiếu số invocation, assertion trong thân/helper, tính tương đương 118 ca nguồn, quyền SQL và khác biệt Swing thật/offscreen. A-10–A-12 ghi khoảng trống nghiệm thu và hai điều kiện làm kết quả test phụ thuộc fixture/thứ tự.

## A5 · Kết luận và bản đồ rủi ro

Trong 12 phát hiện mở cho 10B.2 có 0 Critical, 0 High, 6 Medium (A-02, A-04, A-05, A-06, A-08, A-10), 6 Low (A-01, A-03, A-07, A-09, A-11, A-12) và 0 Informational. Sáu chênh lệch chức năng A-04–A-09 có thể xác định từ mã đang phát hành. A-01/A-03 là quan sát kiến trúc, A-02 là rủi ro bảo trì, A-10 là hạn chế bằng chứng, A-11/A-12 là điều kiện cô lập/bao phủ test xác nhận từ mã. Số lỗi được **tái hiện động mới trong phiên là 0**. Không nâng mức độ của một rủi ro chỉ vì đường gọi đó quan trọng. Kết luận chỉ dành cho 10B.1a, chưa phải quyết định nghiệm thu 1.0.0. [Chi tiết và kiểm sau sửa](final-audit-findings.md)

Hai đường gọi đại diện giúp đọc tiếp từ điểm người dùng thao tác. Khi mua, ShopPanel:205 chuyển lệnh sang ShopService.buy:43, AccountService.confirmedWrite kiểm actor, EconomyDao khóa catalog/ghi debit và receipt trước khi UI nhận kết quả. Khi dùng vật phẩm, AdventurePanel:342–351 đóng gói ảnh ván và chuyển việc sang worker; GameService.AdventureWriter.useItem:120 kiểm request/revision, hiệu ứng, kho và journal trước khi trả trạng thái về EDT. Đường đọc replay dựng lại từ archive, không gọi writer mua/dùng vật phẩm.

| Phiên | File, lớp/phương thức cần đọc đầu tiên | Câu hỏi phải phân xử, bằng chứng hiện có và điều còn thiếu |
|---|---|---|
| **10B.1b, bắt đầu** | database/AdminBootstrap.java:12, service/AccountService.java:216–259, database/MySqlConnectionFactory.java:59, dao/AccountDao.java:61 | Tách đăng ký công khai và bootstrap vận hành. So danh tính SQL, catalog, khóa theo schema, user/profile/settings chung commit; Admin khóa vẫn chặn lượt sau. Có AdminBootstrapIT hai JVM/33531 và log E3 trên 3306. Đối chiếu toàn bộ điểm vào công khai và CLI với cùng hợp đồng. |
| 1b · DEFINER/least privilege | scripts/install-11a6-admin-bootstrap.sql:4–23, install-11a6-release-grants.sql:103–153, Main.readyPresets, MySqlConnectionFactory.verifyReleaseAccountGrants:66 | Đọc thân, ba tham số, role cố định và hai đích của register_release_player; xác định quyền thực thi/view so với quyền bảng/cột. Quyền gọi trực tiếp routine metadata khác quyền SELECT view. Phân biệt grant migration, fixture 11A.5c và release (54 runtime, 29 recovery trong hồ sơ). |
| 1b · Danh tính game | AccountService.login/requireActive/adminTransaction, AccountDao.activeProfile:87, AdminService.setLocked:132, GameMode.guestAllowed | Actor/issuer/lock event/generation phải được kiểm lại khi ghi, đọc hồ sơ người khác, sau khóa/mở khóa và sau cutover. Đối chiếu thu hồi phiên giữa Service/JVM, cả guest không có writer. |
| 1b · Transaction và thứ tự khóa | AccountService.transaction:168–202, ShopService.buy:43, GameService.Writer.save:248 và AdventureWriter.useItem:120, ProgressionService.claimMission:115, AdventureAdminService.publish:143 | Đối chiếu 29 nhóm trong mysql-consistency-audit với cùng một Connection. Các cặp đáng ưu tiên: admin khóa actor/target theo ID, giá bán/mua, cạnh tranh lượt thi, debit/stock/reward, bản đồ đang sửa. Kiểm rollback phía nghiệp vụ lẫn khả năng dùng lại writer. |
| 1b · Unknown commit | AccountService.inTransaction:433–472, GameService.Writer.save:248, ShopService.buy:43, AdminCsvService, MySqlCommitProbe trong suite | Tại mất ACK, đối chiếu chủ, ID, nội dung và kết quả qua kết nối mới; nếu chưa rõ, kiểm phản hồi về UI và việc thử lại có làm tăng tiền/XP hoặc để lại CSV sai. Có ca fault injection và log 11A.4; không suy rộng sang mọi action. |
| 1b · Recovery target/maintenance | MySqlRecoveryService.restore:53, MySqlBackupArchive.restore:273, MySqlRecoveryRoute.candidateWriter/open/activate:115,135,170, DatabaseGate.exclusive:100 | Theo protection → PREPARED → nạp candidate → kiểm admin/audit → đổi generation; so trạng thái sau khi ngắt ở từng biên. Phân biệt quyền writer, một lần cutover/cặp và lease liên JVM. Phân biệt archive bảo vệ của catalog đang phục vụ và catalog đích. |
| 1b · MySQL, hồ sơ Windows, TLS | MySqlMigration.verifyReady:57, MySqlConfig.releaseHome/loadReleaseRuntime/loadReleaseRecovery:74–102, docs/mysql-release-0.8.0.md | Đối chiếu journal/metadata và ranh giới tin cậy đối với profile/route/backup. Log operator xác nhận ACL protected + 3 mục ở thời điểm nghiệm thu. Còn thiếu kết nối VERIFY_IDENTITY thành công với CA/SAN phù hợp. |
| 1c · Trạng thái game, Solver, Adventure | Board.observe:85, GameRun.execute/restore:91,192, Solver.analyze:105, Challenges.verify/generate, LevelValidator.search:72, AdventureEngine.replay/restore:396–415 | Kiểm khớp observation/cờ/proof, giới hạn CSP, eligibility, version và snapshot/journal khi save, undo, replay. So đường hợp lệ theo chìa/cửa với đường suy luận được. Bắt đầu từ ca board oracle và campaign 90 sao. |
| 1c · Economy, progression, analytics, Admin | GameService.AdventureWriter, ProgressionService.evaluate:188, StatisticsDao/LeaderboardDao, ContentAdminService.editShop:41, AdminService.setLocked/restore | So catalog với hiệu ứng lúc dùng (A-08), gain/event/receipt, giữ luật đã giao, tie/rank sau loại hạng, số thật trong biểu đồ, audit trước/sau commit. Lập chứng cứ mở khóa theo mã. |
| 1c · Swing EDT và vòng đời | GameFrame.task:138–167, changed/persist:922–974, windowClosing/windowClosed:234–269, AccountPanel.changeLanguage:238, SolverPanel.analyze, AdventurePanel.tick:315 | Theo đường gọi đến DB trong worker và callback EDT khi đã logout/chuyển card; rà backlog autosave, timer, stale callback. So cùng locale trên mọi card, timeline Adventure, lọc lịch sử; xác minh A-04–A-06 và A-09 trong GUI thật. |
| 1d · Hiệu năng, gói, phân phối | scripts/package-windows.ps1, pom.xml, GameStyle.preload, GameFrame.showGame:1158, MySqlAnalyticsAdministrationIT.twentyThousandRowsAggregateThroughSqlAndExplainRelevantQueries, THIRD_PARTY_NOTICES.md | Đo startup/EDT và tài nguyên sau nhiều vòng mở/đóng, phân biệt SQL timing với trải nghiệm người dùng. Đối chiếu JAR/lib/app-image, NOTICE theo dependency thực, chạy máy Windows thứ hai và thử âm thanh thật. Tổng hợp với 1b/1c trước khi quyết định 10B.2. |

**Điểm bàn giao.** 10B.1b bắt đầu ở hai entry point công khai và vận hành, sau đó theo identity SQL và transaction tới catalog, cuối cùng xem recovery/ACL. Các câu hỏi trong bảng là phạm vi cho phiên sau; chưa thực hiện kiểm toán chuyên sâu đó. Eclipse dùng Maven project, JavaSE-17, main com.minefield.Main theo [hướng dẫn hiện hành](eclipse-guide.md). 10B.1a chỉ thêm hồ sơ tài liệu.

### Kiểm tra khi đóng phiên

- `powershell -NoProfile -ExecutionPolicy Bypass -File scripts/check-file-index.ps1` trả mã 0: docs/file-index.md OK (290 files), README.md OK (290 files). Tăng đúng bốn hồ sơ kiểm toán từ 286. README có đủ 12 tiêu đề hướng dẫn ở §22.
- Kiểm lại ID và tổng từ bảng Markdown: 12 ID phát hiện phân biệt; 38 ID yêu cầu; 36 suite có 254 method JUnit, 26 suite thuộc lượt mặc định; tổng invocation từng môi trường khớp A4. Các liên kết file tương đối ở bốn tài liệu đều trỏ tới file có thật.
- So digest toàn cây artifact khi đóng phiên với A1: cùng 434 file, cùng SHA-256 `c70a7d11138e4a6b382feb0695ddee4916d991f0209ddaa28b75da7e41fe84db`. Bản phát hành MySQL 0.8.0 giữ nguyên từng byte theo phép so này.
- Bốn file mới là biên bản này, final-audit-findings.md, final-audit-requirements-matrix.md và final-audit-test-coverage.md trong docs. File cập nhật gồm PROJECT_STATUS.md (checkpoint), README.md và docs/file-index.md (tra cứu), docs/test-results.md (kết quả kiểm) và CHANGELOG.md (nhật ký). Không tạo test, script hay artifact mới. Không thay đổi mã nghiệp vụ, DB, grant, ACL, version hoặc lịch sử Git. Dừng tại 10B.1a.

## 10B.1b · Kết luận ngày 02/12/2026

| Phạm vi | Critical | High | Medium | Low | Tổng mở |
|---|---:|---:|---:|---:|---:|
| A-01–A-12 | 0 | 0 | 6 | 6 | 12 |
| B-01–B-05 | 0 | 1 | 4 | 0 | 5 |
| Tích lũy | 0 | 1 | 10 | 6 | 17 |

**Ưu tiên vận hành.** B-05 đã tái hiện: còn journal sau cutover nhưng thiếu route khiến JDBC mở catalog ban đầu ở generation 0. B-01 về phiên sau đổi mật khẩu, B-02 về mức kiểm tra grant và B-04 về snapshot Home có bằng chứng qua mã. B-03 có phép đo ACL của thư mục cha; tác động tới file archive tương lai phụ thuộc kế thừa. B3 kiểm đủ 29 nhóm và phân biệt tám bản sửa 11A.4 với phát hiện mới. [Sổ phát hiện](final-audit-findings.md) · [Biên bản B1–B5](final-audit-security-mysql.md).

**Tính toàn vẹn.** So lại tập đường dẫn và SHA-256 với snapshot build cho 179 file src và pom.xml, cả 180 khớp. Cây release vẫn 434 file, SHA-256 tổng `c70a7d11138e4a6b382feb0695ddee4916d991f0209ddaa28b75da7e41fe84db`. JAR `7db9b1faacae41911545d9a452a12d1e14fa7852d4d19d5c7d4a8ccc72a0376b`, EXE `0501d7078548c107c6ca64447c8fc0a88fb1b311bd971c8b9775b13d9eabad5d`. Cách băm như A1. Phép đo MySQL mới chỉ trên hai catalog fixture có sẵn. Danh mục thêm hồ sơ chi tiết và công cụ kiểm toán; danh sách tệp tạm nằm ở B5. Eclipse tiếp tục dùng cấu hình JavaSE-17 theo [hướng dẫn dự án](eclipse-guide.md).

**Điểm bắt đầu 10B.1c.** Lần Board.observe → Solver.analyze → Challenges.verify và đối chiếu với GameRun.execute/restore tại ranh giới snapshot/journal, sau đó kiểm LevelValidator.search và AdventureEngine.replay/restore theo các dòng 1c trong bản đồ A5. B-04 là đầu mối khi kiểm tính nhất quán hiển thị Gold/XP. Đây là điểm bàn giao; phiên hiện tại dừng tại 10B.1b.

**Kiểm tra cuối.** scripts/check-file-index.ps1 trả mã 0 cho README.md và docs/file-index.md, mỗi danh mục có 292 file. Đối chiếu lại 17 ID phát hiện phân biệt, 38 ID yêu cầu, năm checkpoint và các liên kết file tương đối trong hồ sơ kiểm toán đều đạt.

## 10B.1c · Kết luận ngày 02/12/2026

| Phạm vi | Critical | High | Medium | Low | Tổng mở |
|---|---:|---:|---:|---:|---:|
| 10B.1a–b | 0 | 1 | 10 | 6 | 17 |
| C-01–C-05 | 0 | 0 | 3 | 2 | 5 |
| Tích lũy | 0 | 1 | 13 | 8 | 22 |

C-02 tái hiện cả hai mode Custom/Training với Engine/DAO trên MySQL 3306. C-01 tái hiện hết ngân sách ở Engine, tác động đến dấu xếp hạng được lần qua Service/DAO. C-05 tái hiện trên Swing với SQLite riêng. C-03 xác nhận qua hai truy vấn tính chuỗi Daily. C-04 ghi yêu cầu quản lý màn độc lập hiện vượt phạm vi của Admin version theo slot. C6 cũng xác nhận A-05/A-06 qua giao diện và đủ 30 mã mở qua hành trình progression trên SQLite. [Bằng chứng C1–C6](final-audit-gameplay.md) · [Sổ phát hiện](final-audit-findings.md) · [Ma trận 38 yêu cầu](final-audit-requirements-matrix.md).

Đối chiếu từng file trong src và pom.xml với snapshot build, 180/180 khớp. Cây release vẫn 434 file, SHA-256 tổng `c70a7d11138e4a6b382feb0695ddee4916d991f0209ddaa28b75da7e41fe84db`. JAR `7db9b1faacae41911545d9a452a12d1e14fa7852d4d19d5c7d4a8ccc72a0376b`, EXE `0501d7078548c107c6ca64447c8fc0a88fb1b311bd971c8b9775b13d9eabad5d`. Danh mục đạt 294 file ở cả hai bảng và README đủ 12 mục bắt buộc. Đã đối chiếu 22 ID phát hiện, 38 ID yêu cầu, các liên kết trong hồ sơ và danh sách 55/13 seed. Hai file thêm là hồ sơ C1–C6 và scripts/AuditGameplayFixture.java. [Cấu hình Eclipse JavaSE-17](eclipse-guide.md).

**Điểm bắt đầu 10B.1d.** Bắt đầu từ scripts/package-windows.ps1, pom.xml và gói app-image đi cùng JAR/libs. Đối chiếu nội dung gói với THIRD_PARTY_NOTICES.md, sau đó kiểm startup, EDT và tài nguyên qua nhiều vòng mở/đóng, nghe trên thiết bị thật và kiểm phân phối trên máy Windows thứ hai theo bản đồ A5. Giữ kết quả truy vấn 20.000 dòng làm đường cơ sở riêng cho MySQL. Phiên này kết thúc tại 10B.1c.

## 10B.1d · Đóng kiểm toán độc lập 10B.1 ngày 02/12/2026

| Phạm vi | Critical | High | Medium | Low | Tổng mở |
|---|---:|---:|---:|---:|---:|
| 10B.1a–c | 0 | 1 | 13 | 8 | 22 |
| 10B.1d | 0 | 0 | 4 | 0 | 4 |
| **10B.1 tích lũy** | **0** | **1** | **17** | **8** | **26** |

Gói MySQL 0.8.0 có bằng chứng chạy trên máy kiểm. D-01 ghi file license Protobuf còn thiếu, D-02 ghi runtime Temurin 17.0.5+8, D-03 tái hiện nút tiếp tục Adventure gây lỗi EDT và D-04 theo mã ghi nguy cơ backlog autosave. Tái sử dụng kết quả JAR/EXE trên cùng máy, đo năm lượt readiness fixture và chạy một trường hợp Swing mới. Chưa có bằng chứng trên Windows thứ hai, âm thanh thiết bị thật hay tải kéo dài. Dùng [biên bản D1–D4](final-audit-deployment.md) để phân biệt các loại bằng chứng, và [bảng độ bao phủ](final-audit-test-coverage.md) để tra điều kiện từng phép đo.

**Tính toàn vẹn và danh mục.** 179 file src và pom.xml khớp từng byte theo SHA-256 với .cache/11a6-bootstrap-eclipse/project. Gói 434 file có digest `c70a7d11138e4a6b382feb0695ddee4916d991f0209ddaa28b75da7e41fe84db`. JAR `7db9b1faacae41911545d9a452a12d1e14fa7852d4d19d5c7d4a8ccc72a0376b`, EXE `0501d7078548c107c6ca64447c8fc0a88fb1b311bd971c8b9775b13d9eabad5d`. scripts/check-file-index.ps1 đạt **296 file** ở README và docs/file-index.md. Kiểm đủ 12 phần README, 26 ID phát hiện duy nhất, 38 ID yêu cầu và tám checkpoint đề xuất mỗi ID một lần. Hai file thêm là hồ sơ kiểm toán triển khai và hồ sơ bàn giao. Công cụ audit hiện có thêm ca D-03. [Hướng dẫn Eclipse](eclipse-guide.md).

**Bàn giao.** 10B.2.1 bắt đầu ở MySqlRecoveryRoute constructor/activate với B-05, tiếp theo quyền và tệp nhạy cảm, Undo/MySQL, Solver và các phần còn lại. Các phát hiện vẫn mở và có tiêu chí kiểm riêng trong [hồ sơ 10B.2](handoff-10b1-to-10b2.md). Phiên này hoàn tất 10B.1.
