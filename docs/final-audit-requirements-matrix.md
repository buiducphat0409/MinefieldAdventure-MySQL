# Ma trận truy vết yêu cầu 10B.1a

## Nghiệm thu 10B.2.7

| ID | Phân loại và bằng chứng bổ sung |
|---|---|
| R13 | P → E. History kết hợp khoảng ngày Việt Nam, mode, độ khó, trạng thái và phân trang theo owner. |
| R15 | P → E. Timeline Adventure có lùi, tua và bốn tốc độ, kiểm qua lượt dùng đồ trên Swing. |
| R28 | N → E. Splash trước kiểm READY, đóng trước hộp lỗi hoặc sau khi hiện GameFrame. Smoke phân phối còn ở 10B.2.8. |
| R31 | P → E. Locale theo tài khoản trên hồ sơ, Home và Shop, kiểm Việt ↔ Anh và đăng nhập lại. |
| R32 | Có bằng chứng bổ sung cho phím, di chuyển, ô và dấu hỏi theo tài khoản. Dấu hỏi giữ theo cấu hình ván; tùy chọn đặt mặc định cho Custom và Training tự do. |

[Biên bản kiểm thử](test-results.md).

Đơn vị đếm là một hợp đồng có thể kiểm trong MASTER_PROMPT.md. Các hàng cùng dẫn tới một test chỉ là các góc nhìn của cùng kết quả. Cột bằng chứng phân biệt kiểm lõi, fixture và launcher. E chỉ xác nhận hành vi mô tả trong hàng ở phạm vi bằng chứng đã nêu. Các tiểu mục còn thiếu có hàng riêng.

- **E** — Đã triển khai và có bằng chứng (27 hàng).
- **B** — Đã triển khai nhưng thiếu bằng chứng (4 hàng).
- **P** — Triển khai chưa đầy đủ (5 hàng).
- **N** — Chưa triển khai (1 hàng).
- **X** — Không còn áp dụng do quyết định thiết kế đã được phê duyệt (1 hàng).

| ID | Yêu cầu | Loại | Đường đi thực thi hoặc quyết định | Kết quả đã kiểm và giới hạn |
|---|---|---|---|---|
| R01 | §7 Đăng ký, đăng nhập, mật khẩu, hồ sơ/avatar | E | AccountPanel.enroll → AccountService.registerPlayer/login → AccountDao; profile cập nhật theo session. Passwords dùng digest và salt. | AccountServiceTest so salt, đăng nhập sau khởi động lại; MySqlPersistenceIT đối chiếu đăng nhập không phân biệt hoa thường, tên hiển thị Unicode, avatar và settings. |
| R02 | §7,26 PLAYER, ADMIN, Guest, khóa | E | GameMode.guestAllowed lọc ba mode; GameFrame.begin để writer rỗng cho khách. AccountService.transaction/adminTransaction kiểm lại actor và role. | DesktopTest kiểm Guest không lưu; MySqlAnalyticsAdministrationIT kiểm thu hồi và rollback audit; MySqlDeploymentAccountsIT từ chối dashboard/backup cho PLAYER. |
| R03 | §7 Bootstrap đầu tiên | E | AdminBootstrap.main → AccountService.bootstrapFirstAdmin → kiểm operator/schema, khóa, ghi user/profile/settings. Public create(...,true) bị chặn. | AdminBootstrapIT trên 33531 đếm một Admin sau hai JVM và kiểm đăng nhập. |
| R04 | §8,9.1 Classic | E | Board.reveal sinh bố trí lượt đầu, flood mở vùng, mark/chord, thắng theo số ô an toàn; DifficultyDao đọc bốn preset. | BoardTest dùng oracle qua nhiều seed, kiểm góc/mật độ/cờ sai; MySqlPersistenceIT so bốn cấu hình. |
| R05 | §9.2 Custom | E | GameFrame.start commit ba spinner và seed, BoardConfig kiểm giới hạn; BoardCanvas zoom và scroll, GameRun ghi lý do PRACTICE. | BoardTest.validateConfigAndPublicBounds; DesktopTest kiểm seed và phím trên bàn Custom. |
| R06 | §9.3 No Guess | E | GameFrame.generate dùng worker; Challenges.generate giới hạn lần/thời gian và chỉ trả ứng viên qua verify tới WON. | ChallengesTest chạy tám seed, yêu cầu từng nước chắc chắn đến thắng, bàn mơ hồ bị từ chối và hủy có hiệu lực. |
| R07 | §9.4 Time Attack | E | Challenges.timeLimit → GameRun.execute kiểm hạn trước thao tác; GameService.load/recoverInterrupted ngăn khôi phục thi. | ChallengesTest ép mở sau hạn, so thời gian và replay; MySqlPersistenceIT đọc lại phiên bỏ dở. |
| R08 | §9.5 Daily | E | Challenges.daily băm ngày VN/cấu hình/phiên bản, vị trí tâm; GameService.daily nhận lượt chính thức và đánh dấu luyện lại, streak đọc ngày liên tiếp. | GameServiceTest đua hai request; MySqlPersistenceIT kiểm biên nửa đêm và restart. Chuỗi bảy ngày còn khác phạm vi theo A4. |
| R09 | §9.6 Training | E | Challenges.lesson và GameFrame.refresh hướng dẫn số/cờ/chord; SolverPanel áp dụng hint/auto, xác suất, tốc độ, hủy và tùy chọn đoán. | ChallengesTest kiểm ô sau chord và undo; DesktopTest chạy auto trên worker. |
| R10 | §9.7,10 Adventure và Campaign | E | GameService.startAdventure mở theo tiến trình; AdventureEngine xử lý HP, cửa/chìa, vật phẩm, mục tiêu, snapshot; LevelValidator.search xét trạng thái mục tiêu. | AdventureTest theo 30 tham số chạy tuyến thắng thật; MySqlAdventureEconomyIT mở 5 chương, lưu/tải nửa đường, kiểm 90 sao và replay. |
| R11 | §11 Suy luận và xác suất | E | Board.observe chỉ truyền mặt ô/giá trị công khai, Solver.analyze và ModelCounter xử lý basic/subset/CSP, ngân sách và xác suất. SolverPanel phân biệt proof và risk. | SolverTest so với liệt kê độc lập bàn nhỏ, mâu thuẫn, cờ thủ công, hủy và giới hạn. |
| R12 | §12 Save/Load và chủ sở hữu | E | GameFrame.persist → GameService.Writer.save → GameDao.write, load kiểm mode và restore archive; AdventureWriter xử lý level/version. | MySqlPersistenceIT dựng lại ở JVM khác và thử stale writer; MySqlAdventureEconomyIT thử archive sai, kiểm slot đã commit. |
| R13 | §12,16 Lịch sử người chơi | P | LibraryPanel.fetch → GameService.list → GameDao.list có search, mode, state, owner, trang 20; thiếu khoảng ngày và filter difficulty riêng. | Có kiểm tìm lại và replay ván. A-06 xác định điều kiện còn thiếu ngay ở API truy vấn. |
| R14 | §12 Replay bàn | E | GameRun.Replay và LibraryPanel.playback dùng archive và đồng hồ ảo, seek bằng worker, có tiến/lùi và bốn tốc độ. | GameRunTest so từng bước với snapshot kể cả nhánh undo; MySqlPersistenceIT kiểm replay chỉ đọc qua JVM. |
| R15 | §12 Replay Adventure | P | AdventureEngine.replay khôi phục từng lượt, AdventurePanel.tick dựng lại và dừng ở snapshot cuối. Thiếu các điều khiển tua/lùi/tốc độ. | MySqlAdventureEconomyIT kiểm dữ liệu sau replay; xem A-05 về thao tác trình phát. |
| R16 | §12,26 Undo/Redo và bất biến phần thưởng | E | GameRun.execute giới hạn command theo mode, bỏ nhánh redo, giữ dấu mất hạng; AdventureEngine.useItem phục hồi hành động hợp lệ qua vật phẩm. | GameRunTest kiểm giới hạn/branch và lý do sticky; AdventureTest kiểm undo không hồi kho/nhân bản mục tiêu, MySqlAdventureEconomyIT kiểm receipt dùng đồ. |
| R17 | §13 Shop, Inventory, trang bị, sổ giao dịch | E | ShopPanel.filter/buy → ShopService.buy/equip/history → EconomyDao kiểm giá, số dư, ghi kho và ledger. Item usage có receipt, AdminHistoryPanel truy vấn lịch sử dùng. | MySqlAdventureEconomyIT tranh mua/stock/giá, duplicate ID, trang bị phải sở hữu; DesktopTest so tiền, kho, hồ sơ và ledger. |
| R18 | §13 Sáu vật phẩm, hai trang trí | E | AdventureWriter.useItem nối tiêu hao với hiệu ứng, lượt và revision. V001__catalog có tám loại/giá; trang phục và theme trang bị theo account. | MySqlAdventureEconomyIT kiểm sáu tham số kể cả UNDO, rollback dùng đồ và trang trí sau đăng nhập khác. |
| R19 | §13,17 Thay đổi thông số gameplay của vật phẩm | P | ContentAdminService.editShop đổi giá/bán, Engine thực thi HP và số giây cố định. | Test edit/giá cũ đối chiếu transaction, A-08 chỉ ra thông số không đi từ editor vào Engine. |
| R20 | §14,26 Gold/XP/cấp/danh hiệu | E | ShopService.boardVictory/adventureVictory và ProgressionService.boardResult dùng cùng giao dịch; PlayerLevel.from giữ XP và chặn cấp ở 50. | ProgressionServiceTest kiểm từng ngưỡng, giữ XP; MySqlAdventureEconomyIT so số dư hợp lệ, retry và hai ván đồng thời. |
| R21 | §15 Thành tích và nhiệm vụ | E | 55 hàng seed thành tích, 13 mẫu ngày/tuần trong V001__catalog. ProgressionService.evaluate/ensurePeriod/claimMission dùng metric, snapshot quy tắc và khóa sự kiện. | ProgressionServiceTest dùng sự kiện thật và hai session đòi thưởng; IT kiểm claim trùng/overflow/qua ranh giới kỳ. |
| R22 | §30 Khả năng mở từng thành tích | B | Có quy tắc, mục tiêu và cập nhật progress/receipt ở ProgressionDao, ProgressionService. | Các test kiểm nhiều nhóm; chưa có bảng kết quả gameplay chứng minh từng mã, đặc biệt khi yêu cầu chứng minh ít nhất 30 mã phân biệt. |
| R23 | §16 Thống kê, biểu đồ | E | StatisticsService.dashboard gọi StatisticsDao trên facts có điều kiện; AnalyticsPanel hiển thị bucket/ngày, các nhóm thắng thua, chuỗi, phần thưởng. | AnalyticsServiceTest kiểm mẫu rỗng/mẫu số và biên ngày; MySqlAnalyticsAdministrationIT so bảy mode với cùng facts, đo truy vấn 20.000 dòng. |
| R24 | §16,26 Leaderboard, kỷ lục | E | LeaderboardService.validate/list → LeaderboardDao chọn hạng hợp lệ theo mode; analytics_sessions tách exclusion, hồ sơ chỉ mở replay được phép. | MySqlAnalyticsAdministrationIT kiểm tie, phân trang, proof No Guess, moderation và còn replay sau loại hạng. |
| R25 | §17 Admin, audit, CSV | E | AdminService khóa actor; AdventureAdminService kiểm bản nháp trước publish; ContentAdminService sửa catalog; AdminCsvService xuất theo filter kèm audit. | IT kiểm sửa đồng thời, giữ bản lưu cũ, doanh số/giá, audit lỗi rollback và đối chiếu CSV; DesktopTest đi qua form thật. |
| R26 | §17 Backup/Restore | E | AdminBackupPanel xác nhận → MySqlRecoveryService.restore kiểm archive, tạo protection, maintenance, nạp candidate và đổi route/generation. | MySqlBackupArchiveIT kiểm archive hỏng, crash và session cũ. Harness GameFrame 11A.5b/5c thử hủy/xác nhận; một lần cutover mỗi cặp. |
| R27 | §19 Desktop, giao diện co giãn, hiệu ứng | E | GameFrame/CardLayout, GameStyle/FlatLaf, BoardCanvas/AdventurePanel dùng Graphics2D và key bindings; MotionEffects giữ trạng thái hiển thị riêng. | DesktopTest thao tác form, resize, đổi theme; MotionEffectsTest so pixel và trạng thái Engine, smoke operator mở cả hai artifact. |
| R28 | §19 Splash | N | Main.show mở trực tiếp GameFrame, card đầu là AccountPanel. | A-07. |
| R29 | §20 Java Sound và tài nguyên | E | AudioManager nạp PCM qua classpath, đổi scene, volume và đóng line; GameplayAudio ánh xạ sự kiện, GameArt cache tài nguyên/fallback. | AudioManagerTest kiểm định dạng, fake-device và mất thiết bị; GameArtTest so khung/ảnh và cache. |
| R30 | §20 Chất lượng nghe/nhìn trên phần cứng | B | Đường ra mixer/clip và scene gameplay có trong bản build. | Thiếu biên bản nghe nhạc/hiệu ứng, cân bằng âm lượng, chuyển scene với thiết bị Windows thực tại mốc cuối. |
| R31 | §21 Ngôn ngữ theo người chơi | P | AccountService lưu vi/en; AccountPanel đổi bundle của riêng panel, GameFrame giữ locale lúc mở. | MySqlAccountSwingIT kiểm nhãn profile; A-04 nêu đường tới Home còn sai. |
| R32 | §21 Thiết lập cá nhân | P | Lưu theme, motion và âm lượng. Zoom tính lại theo bàn, binding cố định, dấu nghi vấn là tùy chọn tạo bàn. | AccountServiceTest kiểm tùy chọn độc lập; A-09 nêu các lựa chọn không lưu. |
| R33 | §4,18,27,30 Runtime MySQL | E | Main.readyPresets → verifyReady/verifyReleaseAccountGrants; V001 có checkpoint/checksum, seed/constraints; runtime/recovery và migrator tách danh tính. | MySqlFoundationIT kiểm schema/seed/triggers; log operator READY trên 3306 và nhánh từ chối trong fixture. |
| R34 | §18,26 Bảo toàn dữ liệu khi chuyển backend | E | SqliteMigrationSource đọc ảnh, MySqlDataMigration đối soát trước commit trên staging, MySqlDataMapping giữ bản ghi liên quan. | MySqlDataMigrationIT kiểm digest, rollback, tiến trình bị ngắt và retry; xem giới hạn mức tương đương ở A4. |
| R35 | §18,27,30 SQLite runtime tự tạo, yêu cầu không cài MySQL | X | Quyết định 11A trong AGENTS.md và bàn giao 11A.6 áp dụng MySQL cho demo/final. Chế độ đọc nguồn và chẩn đoán SQLite vẫn có chủ đích. | Main.main và log no-fallback, SqliteMigrationSourceTest kiểm file nguồn. |
| R36 | §22,23,27–30 Build, tài liệu, Eclipse | E | POM Java 17, scripts build/run/package-windows, NOTICE, index và 12 mục README, docs/architecture, database-design, source-code-guide và test-plan. | Snapshot và hai hash ở A1; m2e import, Maven, jpackage và smoke trong log 11A.6; danh mục kiểm tại A5. |
| R37 | §3,20,27 Phân phối và nguồn tài nguyên | B | THIRD_PARTY_NOTICES kê bộ thư viện; scripts/GeneratePixelArt.java, GenerateAudio.java và assets-guide ghi cách tạo tài nguyên. | Có app-image và hồ sơ đóng gói; đối chiếu từng thư viện với bản quyền trong gói cùng kiểm máy Windows thứ hai dành cho 10B.1d. |
| R38 | §25,30 Độ ổn định toàn ứng dụng | B | GameFrame.task và SolverPanel.analyze chuyển việc nặng ra worker; listener đóng và timer có điểm dừng. | Có ca EDT bị khóa DB và truy vấn lớn. Chưa có phép đo dài hạn mọi màn hình hoặc bảo chứng toàn hệ thống không mất dữ liệu. |

Các lớp nguồn nằm dưới src/main/java/com/minefield; các suite tương ứng nằm dưới src/test/java/com/minefield. Mã A-xx có điều kiện kiểm, vị trí dòng và ca còn thiếu trong [sổ phát hiện](final-audit-findings.md). Điểm tựa nghiệp vụ gồm [luật Campaign](level-design.md), [tiến trình](progression-system.md), [quản trị](admin-system.md) và [thống kê](statistics-leaderboard.md). Baseline và giới hạn từng môi trường trong [bảng độ bao phủ](final-audit-test-coverage.md).

## Cập nhật 10B.1b · 02/12/2026

Ma trận A3 phía trên là ảnh chụp tại ngày đóng 10B.1a. **Phân loại hiện hành của R26 chuyển từ E sang P**. Backup, kiểm archive, nạp candidate và cutover có bằng chứng; khởi động lại với journal còn nguyên nhưng route bị thiếu đã chọn sai catalog. Tổng hiện hành trên cùng 38 yêu cầu là 26 E, 4 B, 6 P, 1 N và 1 X.

| Yêu cầu | Bằng chứng bổ sung và giới hạn |
|---|---|
| R01–R03 | B1 xác nhận đường role/bootstrap và kiểm phiên sau khóa. B-01 ghi nhận ranh giới thu hồi sau đổi mật khẩu; cần quyết định chính sách. Hai JVM bootstrap vẫn là bằng chứng lịch sử 33531. |
| R08, R10, R12, R14, R16–R18, R20–R21 | B3 nối Daily/Campaign, slot, journal, inventory, claim và receipt với cùng điểm commit. B-04 liên quan R20 ở phần trình bày số dư và cấp trên Home. Chưa thấy sai sổ cái. |
| R24–R25 | B2/B3 lần từ Service xuống trigger/quyết định hạng và audit. CSV có cửa sổ crash giữa move và commit SQL. |
| R26, R38 | B-03 nêu DACL thừa kế có thể ảnh hưởng bản bảo vệ. B-05 đo trực tiếp catalog mở sau partial restart. R38 tiếp tục thiếu bằng chứng toàn hệ thống. |
| R33–R34 | B-02 giới hạn ý nghĩa của READY đối với toàn bộ grant. B5 xác minh V001 trên hai catalog fixture. B4 đối chiếu mã bảo toàn ID/revision và read-back; các lần nhập thật vẫn theo hồ sơ 11A.5a. |

[Bằng chứng theo checkpoint](final-audit-security-mysql.md) · [Sổ phát hiện](final-audit-findings.md)

## Cập nhật 10B.1c · 02/12/2026

Phân loại hiện hành trên cùng 38 yêu cầu là **24 E, 3 B, 9 P, 1 N và 1 X**. Giữ bản chụp A và thay đổi R26 của B để đối chiếu lịch sử.

| ID | Phân loại hiện hành | Bằng chứng và giới hạn bổ sung |
|---|---|---|
| R04–R11 | Giữ E | C1–C3 lần đủ bảy mode, proof không nhận layout và Campaign 30 màn. R06 xác minh lúc sinh bàn; vấn đề hậu kiểm vào R24. |
| R12–R15 | Giữ E/P/E/P | R12 vẫn dùng owner/version/revision cho slot hợp lệ. Vấn đề lưu lại sau Undo terminal ghi ở R16. GameFrame thật xác nhận thiếu lọc ngày ở R13 và thiếu điều khiển Replay Adventure ở R15, theo A-06/A-05. |
| R16 | E → P | C-02 tái hiện Custom và Training. Undo sống nhưng nối journal bị SQLSTATE 40001 sau khi ghi ván WON. |
| R17–R21 | Giữ loại đã ghi | C3–C4 đối chiếu sáu hiệu ứng, hai trang trí, Gold/XP và 13 mẫu nhiệm vụ. A-08 vẫn áp dụng với cấu hình thông số và B-04 với snapshot Home. |
| R22 | B → E | Đã đáp ứng ngưỡng ít nhất 30 ID mở được qua hành trình SQLite và Service 0.8.0. MySQL có kiểm nhóm đại diện theo hồ sơ, chưa chạy cùng hành trình 30 mã trên MySQL. |
| R23 | Giữ E | Báo cáo và đồ thị dùng dữ liệu thật. C-03 nêu khác biệt định nghĩa chuỗi Daily giữa màn chơi và dashboard sau kiểm duyệt. |
| R24 | E → P | C-01 ảnh hưởng trạng thái proof của xếp hạng No Guess. C-05 tái hiện nhãn kết quả lệch với lịch sử khi thua. Bảng hạng vẫn lọc WON và eligibility. |
| R25 | E → P | C-04 xác định phạm vi Admin Adventure còn thiếu thao tác trên màn độc lập. Quy trình chỉnh, preview, validate và publish theo version đã có. |
| R27, R29–R32, R38 | Giữ loại đã ghi | Đã lần callback EDT, các điểm dừng worker/timer, theme/motion/audio. Hành trình Swing mới kiểm kết quả và thư viện trên SQLite. Chưa đo độ ổn định dài hạn hoặc chất lượng nghe qua thiết bị. |

[Đối chiếu C1–C6](final-audit-gameplay.md) · [Sổ phát hiện](final-audit-findings.md).

## Cập nhật 10B.1d · 02/12/2026

| ID | Phân loại hiện hành | Bằng chứng và phần còn thiếu |
|---|---|---|
| R12 | E → P | D-03 đã tái hiện Save/Load cho Adventure bị chặn riêng ở nút tiếp tục từ Home. Chứng cứ lưu slot và nạp trực tiếp của Service vẫn có giá trị. |
| R36 | Giữ E | JAR dùng major 61, hai classpath khớp công cụ build và app-image. Kiểm danh mục và 12 mục README ở D4. |
| R37 | B → P | D-01 thiếu toàn văn BSD trong cả hai bố cục. D-02 đối chiếu Java 17.0.5 đóng kèm. Chưa kiểm Windows thứ hai. |
| R38 | B → P | Đã xác nhận exception của callback Swing ở D-03, phát hiện nguy cơ queue D-04 qua mã. Có số đo CLI fixture, thiếu thông số dài hạn của app. |
| R30 | Giữ B | Kiểm PCM, clip mô phỏng và GUI lịch sử; chưa nghe trên thiết bị thật. |

Trên cùng 38 yêu cầu, phân loại hiện hành là **23 E, 1 B, 12 P, 1 N, 1 X**. Chi tiết các thay đổi trước ở phần B/C. [Kiểm toán triển khai](final-audit-deployment.md) · [Bàn giao khắc phục](handoff-10b1-to-10b2.md).

## Cập nhật C-02 sau 10B.2.3

| ID | Phân loại hiện hành | Hành vi đã kiểm và chênh lệch đặc tả |
|---|---|---|
| R16 | Giữ P | §12 quy định Undo/Redo miễn phí cho Custom và Training, không nêu giới hạn sau khi kết thúc. Bản sửa hỗ trợ Undo/Redo trước kết quả ở ván tài khoản và dừng khi WON, LOST hoặc ABANDONED để giữ kết quả, slot và thưởng đã chốt. Khách giữ Undo sau thắng/thua trong RAM. Replay/Load vẫn đọc journal v1 cũ có Undo cuối ván. Chưa triển khai nhánh luyện tiếp sau kết quả cho ván tài khoản. |

[Nghiệp vụ MySQL](mysql-account-gameplay.md) · [Kiểm thử Engine, MySQL và Swing](test-results.md#10b23--undo-home-và-import--02122026).

## Nghiệm thu 10B.2.2 và 10B.2.4

| ID | Bằng chứng bổ sung |
|---|---|
| R02, R03, R33 | Fixture 33531 kiểm hai danh tính SQL bằng grant hiệu dụng, quyền được phép/từ chối và TLS VERIFY_IDENTITY. Hai JVM chỉ tạo một Admin. |
| R06, R24 | No Guess chỉ chứng nhận sau proof. MySQL giữ `NULL` khi hết ngân sách hoặc hủy, thử lại trên cùng UUID rồi mới xếp hạng. |
| R08, R23 | Daily và dashboard cùng tra chuỗi thắng chính thức còn hợp lệ. MySQL kiểm ba ngày trước và sau kiểm duyệt. |
| R24 | Màn kết quả và Lịch sử dùng lý do từ view đang dùng cho bảng hạng. MySQL kiểm WON/LOST/HELP và Daily chính thức/luyện lại. Swing kiểm Việt/Anh và khách. |

[Biên bản kiểm thử](test-results.md).

## Nghiệm thu 10B.2.5

| ID | Phân loại và bằng chứng bổ sung |
|---|---|
| R12 | P → E trong phạm vi Save/Load đã mô tả. Resume Adventure hoạt động từ Home và Library, bỏ callback cũ khi đổi card hoặc phiên. Mở lại slot sau lượt lưu lỗi rồi thử lại trên MySQL. |
| R27 | Giữ E. Card, công việc nền và callback được kiểm qua vòng đời chuyển màn và đóng cửa sổ. `jdeps` xác nhận lớp bundle dùng chung, Swing giữ locale. |
| R38 | P → B. Đã kiểm hàng đợi, heartbeat EDT, revision và journal terminal, slot và thứ tự item receipt khi DB bị khóa. Bằng chứng tập trung trên fixture, còn thiếu đo dài hạn toàn ứng dụng. |

[Biên bản kiểm thử](test-results.md).

## Nghiệm thu 10B.2.6

| ID | Phân loại và bằng chứng bổ sung |
|---|---|
| R10 | Giữ E. 30 màn và 90 sao kiểm trên MySQL. Màn độc lập đã bật có Save/Load và Replay riêng, không ghi tiến trình hoặc thưởng Campaign. |
| R18 | Giữ E. Sáu mã cùng nguồn cho catalog, View và Service. Engine, Swing và MySQL kiểm hiệu ứng, atlas, sổ kho và gửi lại biên nhận. |
| R19 | P → E. Admin chỉnh sáu tham số Adventure, MySQL kiểm thay đổi HEAL và EXTRA_TIME. Archive v1–v3 dùng thông số gốc, v4 giữ revision và thông số theo lượt. |
| R25 | P → E với phạm vi quản lý màn. Admin thêm, sao chép và bật/tắt màn độc lập theo đúng version sau Validator. Audit commit cùng thay đổi và rollback khi giao dịch lỗi. |

[Biên bản kiểm thử](test-results.md).
## Nghiệm thu 10B.2.8

Đã đối chiếu 38 mã R01–R38 với sổ 26 phát hiện, bằng chứng hồi quy và biên bản ứng viên. Các quyết định của 10B.2.1–7 tiếp tục áp dụng cho những hàng ngoài nhóm dưới đây.

| Mã | Đối chứng và giới hạn |
|---|---|
| R12–R15, R18 | MySQL đọc lại slot, Replay và receipt v4 sau cutover. Kiểm Engine đọc v1–v3 và dùng artifact 0.8.0 xác nhận từ chối v4. |
| R16 | Giữ P. Ván tài khoản chỉ Undo/Redo trước kết quả terminal. Khách tiếp tục luyện trong RAM và vẫn đọc được nhật ký cũ theo mốc C-02. |
| R26 | Archive bị cắt bị từ chối trước phục hồi, generation và dữ liệu nguồn giữ nguyên. Archive hợp lệ chuyển route và thu hồi phiên cũ. ACL thư mục thử kiểm bằng owner Windows. |
| R27–R28, R31 | 27 ca Desktop đạt. GameFrame kiểm quyền phát hành và đổi locale ở cửa sổ thật, EXE tạo GameFrame bằng runtime đóng kèm. Windows sạch chờ biên bản. |
| R30 | Giữ B. Probe dùng JAR RC4 và tập module app-image xác nhận mixer phát lặp Menu/Adventure, đóng track cũ, áp dụng gain, mute và giải phóng line. Chất lượng nghe, chuyển scene và lưu âm lượng trên Windows sạch chưa nghiệm thu. |
| R32 | Giữ giới hạn dấu hỏi theo cấu hình bàn, mặc định áp dụng cho Custom và Training tự do mới. |
| R36 | Maven clean test/package, Eclipse m2e/JDT và jpackage đạt trên Java 17 mới. Giữ kiểm triển khai thủ công trên Windows sạch. |
| R37 | P → B. D-01 đóng, BSD đúng phiên bản và đầy đủ hai bố cục. Bộ nguồn tương ứng và giấy phép đã có checksum. Còn cổng xác nhận D-02 trước phân phối. |
| R38 | Giữ B. Hồi quy EDT, ghi/khôi phục và phiên trên MySQL có bằng chứng thực thi. Chưa đo vận hành dài hạn trên Windows sạch. |

Biên bản theo nhóm và lệnh lặp lại nằm trong [hồ sơ kiểm thử](test-results.md) và [bàn giao 10B.3](handoff-10b2-to-10b3.md).

## Nghiệm thu ứng viên 1.0.0

Giữ đủ R01–R38 và các quyết định R16/R32. So sánh artifact với RC4 cho thấy chỉ đổi metadata phiên bản và lớp backup MySQL. Giữ bằng chứng các yêu cầu còn lại từ RC4. Các cổng liên quan đến ứng viên mới có đối chứng dưới đây.

| Mã | Bằng chứng mốc 10B.4 |
|---|---|
| R26 | Manifest 1.0.0, đọc metadata 0.7.0/0.8.0 cùng format, chặn version lạ; fixture kiểm Restore v4, ACL, generation và thu hồi phiên. |
| R27–R28 | JAR và EXE bắt đầu từ CWD khác và tạo GameFrame trên máy kiểm. Fixture kiểm luồng Player/Admin/Guest bằng JAR đóng gói. |
| R30 | Giữ bằng chứng probe mixer của RC4, runtime/tài nguyên khớp. Biên bản nghe thực tế với 1.0.0 trên Windows sạch còn chờ. |
| R36–R38 | Maven và m2e đạt, app-image có đủ legal và source tương ứng đã đối chiếu. Thiếu biên bản Windows sạch, giữ D-02 mở. |

[Biên bản 10B.4](test-results.md#10b4--nghiệm-thu-ứng-viên-100) · [Hồ sơ ứng viên](release-1.0.0.md)
