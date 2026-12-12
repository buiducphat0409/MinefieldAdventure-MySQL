# Hướng dẫn đọc mã nguồn đang chạy

## Bản đồ đọc RC4 sau 10B.2

Đường dẫn Java trong bảng tính từ `src/main/java/com/minefield`. `src/main/resources` chứa SQL, bundle ngôn ngữ và tài nguyên classpath. `src/test/java` giữ cùng cấu trúc package để đối chứng hành vi. `scripts` chứa công cụ vận hành và fixture. `config` cung cấp mẫu cấu hình. Các mục mang phiên bản ở dưới ghi lịch sử triển khai. [Danh mục file](file-index.md)

| Bắt đầu từ | Đầu vào, xử lý và đầu ra | Đọc tiếp |
|---|---|---|
| `Main.main`, `MySqlConfig`, `MySqlRecoveryRoute` | Launcher đọc hai profile ngoài project, xác minh route và readiness, tải preset rồi dựng `GameFrame` trên EDT. Splash hiện trong khi chờ. `--mysql-release-check` trả kết quả kiểm qua console. | [Kiến trúc](architecture.md) |
| `GameFrame`, `GameController`, `engine/GameRun.execute`, `engine/Board` | Thao tác chuột/phím thành lệnh mở, đánh dấu, chord hoặc hoàn tác. Engine cập nhật ô, trạng thái và journal. Canvas chỉ vẽ trạng thái. `GameRun.restore` dựng lại ván từ archive và xác minh trạng thái. | [Luật và Replay](algorithms.md) |
| `Board.observe`, `engine/solver/Solver.analyze`, `engine/modes/Challenges.prove` | Quan sát hữu hạn gồm số đã mở, cờ và ô ẩn. Solver dùng ràng buộc cơ bản, tập con, liệt kê thành phần CSP và xác suất. Proof No Guess chỉ thi hành kết luận chắc chắn. Hết ngân sách trả `INCONCLUSIVE`, giữ chờ kiểm lại thay vì ghi âm sai. | [Solver](algorithms.md) |
| `AdventurePanel`, `AdventureEngine.act/useItem/restore`, `LevelValidator.validate` | Màn, hướng, thời gian và lệnh tạo trạng thái nhiệm vụ, HP, tài nguyên và kết quả. Validator tìm đường trên trạng thái có kho báu/chìa/cửa, kiểm ngân sách và điều kiện thắng. Layout theo version nên bản lưu và Replay cũ không bị thay bằng layout đang phát hành. | [Adventure](adventure-engine.md) |
| `GameService`, `GameDao`, `AdventureDao`, `LibraryPanel` | Writer nhận archive và revision, ghi journal và slot trong giao dịch. Tải và Replay kiểm owner. `history` kết hợp khoảng ngày Việt Nam, mode, preset, kết quả và phân trang 20 mục. Replay không chạy lại đường cấp thưởng. | [Người dùng](user-guide.md) |
| `ShopService`, `EconomyDao`, `ProgressionService`, `CampaignDao` | Mua, dùng đồ, hoàn thành và claim đi qua giao dịch có biên nhận. Adventure chốt thông số hiệu ứng theo revision trong archive v4. Campaign theo 30 slot, 5 chương và tối đa 90 sao. Màn độc lập đi theo vòng đời nội dung riêng. | [Nghiệp vụ MySQL](mysql-adventure-economy-progression.md) · [Tiến trình](progression-system.md) |
| `StatisticsService`, `StatisticsDao`, `LeaderboardService`, `AdminService` | SQL tổng hợp kết quả đã lưu theo bộ lọc và điều kiện xếp hạng. UI nhận hàng số liệu và vẽ biểu đồ. Nhánh Admin xác thực lại actor, thực thi thao tác và ghi audit. Chuỗi Daily dùng chung điều kiện ngày thắng đủ hạng, kể cả sau kiểm duyệt. | [Thống kê](statistics-leaderboard.md) · [Admin](admin-guide.md) |
| `AccountService.confirmedWrite/homeSnapshot`, `MySqlConnectionFactory` | Nhận session và thao tác. Service kiểm phiên trong giao dịch, xử lý tình trạng mất ACK COMMIT bằng đối chiếu biên nhận. Home đọc Gold, XP và slot trong cùng ảnh nhất quán. DAO nhận cùng connection để phép ghi nhiều bảng là nguyên tử. | [Giao dịch](mysql-transaction-analysis.md) |
| `AdminBootstrap`, `MySqlRecoveryService.restore`, `MySqlBackupArchive` | Bootstrap kiểm Admin hiện có dưới khóa rồi ghi tài khoản/hồ sơ/cài đặt. Restore kiểm ảnh logic và hash, giữ maintenance, nạp candidate bằng profile riêng, đổi route khi đã xác minh và thu hồi phiên cũ. | [Cơ sở dữ liệu](database-design.md) · [Recovery](mysql-backup-restore.md) |
| `GameStorage`, `ControlSettings`, `AudioManager`, `i18n` | EDT tiếp nhận hành động và kết quả worker. Autosave gộp yêu cầu chờ theo writer. Tùy chọn tài khoản điều khiển zoom, phím, theme, locale, chuyển động và âm lượng. Audio mở/đóng clip trên worker riêng. | [UI](ui-design-system.md) · [Kiểm thử](test-results.md) |

Khi lần một lỗi, bắt đầu ở điểm vào thực tế rồi ghi lại input, session, owner, UUID/revision, transaction và callback nhận kết quả. Kiểm Engine riêng khi sai luật, DAO/Service khi sai dữ liệu và Swing khi lỗi điều hướng hoặc cập nhật màn hình. [Hướng dẫn phát triển](development-guide.md)

## Launcher phát hành 11A.6

`AccountPanel.enroll` và `passwordForm` dùng `passwordNew` trong hai bundle vi/en. `AccountPanel` chỉ gọi `registerPlayer` khi đăng ký. `AdminBootstrap` nhập hai mật khẩu qua console, kiểm V001 và chuyển factory operator cho `AccountService.bootstrapFirstAdmin`. Service kiểm identity thật qua `CURRENT_USER()`, giữ named lock theo schema và tạo bản ghi Admin cùng profile/settings. Với runtime phát hành, `AccountDao.createReleasePlayer` gọi procedure trả ID, rồi ghi profile/settings trong transaction hiện hành. Cả hai nhánh dùng validation và PBKDF2 hiện có. [Triển khai](mysql-release-0.8.0.md#khởi-tạo-quản-trị-viên-đầu-tiên).

| Điểm vào | Tham số, kết quả và quan hệ gọi |
|---|---|
| `Main.main(String[] args)` | Với mảng rỗng hoặc `--mysql-release-check`, đọc hai profile và tạo `MySqlRecoveryRoute`. `readyPresets(route, true)` giữ lease đọc, kiểm catalog đang phục vụ và candidate khi còn rảnh, rồi trả preset. Chế độ thường đưa `AccountService(route)` và preset vào GameFrame trên EDT. Nhánh lỗi chỉ ghi khóa thông báo MySQL đã định nghĩa trong resource bundle. |
| `MySqlConfig.releaseHome()`, `loadReleaseRuntime(Path)`, `loadReleaseRecovery(Path)` | Trả thư mục tuyệt đối từ thuộc tính JVM hoặc `LOCALAPPDATA`. Hai hàm load trả đối tượng cấu hình từ đúng file local, kiểm cặp schema, account, TLS và timeout trước khi mở JDBC. |
| `MySqlConnectionFactory.recovery(config, schema)` và `allowsArchiveSource(source)` | Factory ràng buộc profile và catalog được phép trên loopback. Phạm vi nguồn archive phát hành chỉ có hai catalog đã định danh. `open()` chuyển mật khẩu và TLS qua thuộc tính DriverManager và đặt `READ_COMMITTED`. |
| `MySqlMigration.verifyReady()` | Kiểm `schema_history`, checksum V001, catalog seed và định nghĩa đối tượng dưới quyền của factory. `triggerMetadata()` và `objects(Connection)` dùng metadata riêng của cặp phát hành. Hai view trả đúng định dạng mà Java đã dùng để đối chiếu V001, gồm schema và body của trigger. |
| `MySqlRecoveryRoute.state()`, `restoreTargetAvailable()`, `candidateWriter()`, `activate(previous, event)` | Đọc JSON và kiểm ràng buộc endpoint, catalog, thế hệ. Release chỉ cho trạng thái ban đầu thế hệ 0 và candidate thế hệ 1. Writer chỉ tồn tại trước cutover. `activate` so trạng thái đã đọc, giữ maintenance độc quyền, ghi journal `PREPARED` và công bố tệp route nguyên tử trước khi ghi `COMMITTED`. `open()` cấp kết nối runtime có lease giải phóng khi đóng hoặc hủy. |
| `MySqlRecoveryService` và `AdminBackupPanel` | Service kiểm đích còn rảnh trong maintenance trước khi nạp archive. Panel dùng bộ lọc và tiêu đề MySQL riêng khi chọn archive, đưa thao tác nặng sang worker và nhận lỗi theo khóa bản địa hóa. |
| `MySqlReleaseConfigurationTest` và `DesktopTest` | Hai ca mới kiểm ranh giới profile, nguồn archive và trạng thái sau cutover. Test desktop dựng GameFrame SQLite tường minh trong JVM riêng để tiếp tục đối chiếu đường lưu và phát lại. |

Hai hàm SQL phát hành không tham số. Chúng chọn đúng hai catalog từ `information_schema`, chuyển các dòng thành JSON và trả về hai view dùng `JSON_TABLE`. Account hạn quyền chỉ có `SELECT` trên view. [Trình tự cấu hình và SQL](mysql-release-0.8.0.md) · [Lease, transaction và đối chiếu archive](mysql-backup-restore.md#bản-đồ-mã-nguồn).

## Đọc tuyến tài khoản triển khai MySQL

Đọc `Main` cho ba launcher kiểm chứng, `MySqlConfig` cho nguồn profile, `MySqlConnectionFactory` cho TLS và giới hạn đích, `MySqlMigration.verifyReady` cho kiểm schema, `MySqlRecoveryRoute.candidateWriter` cho account nạp và `MySqlDeploymentAccountsIT` cho ca đối chiếu sau khi runner đạt 26 `DONE` ở cả hai fixture. [Chi tiết quyền và quan hệ gọi](mysql-deployment-accounts.md).

## Đọc Backup/Restore MySQL

Theo `Main --mysql-recovery` → MySqlRecoveryRoute → AccountService; tab Admin gọi MySqlRecoveryService và MySqlBackupArchive. Tài liệu chuyên biệt giải thích các tham số, lớp, SQL, lease, receipt và ca thử. [Bản đồ mã](mysql-backup-restore.md#bản-đồ-mã-nguồn).

## Đọc công cụ import 11A.5a

Bắt đầu từ MySqlFoundation.dataCommand, theo SqliteMigrationSource.open và MySqlDataMigration.run. Tài liệu chuyên biệt ghi constructor, kiểu trả về, metadata SQL, khóa và suite tương ứng. [Danh sách điểm vào](mysql-data-migration.md#hướng-dẫn-đọc-mã).

## Theo dõi một lần ghi ở 11A.4

| File và điểm vào | Đầu vào, đầu ra và quan hệ gọi đã thay đổi |
|---|---|
| AccountService.java | transaction khóa actor và gọi DAO trên cùng Connection. confirmedWrite nhận định danh, callback nghiệp vụ và hàm so receipt. inTransaction tách lỗi trước commit, kết quả commit chưa rõ và reconnect. usingConnection giữ kết quả đã xác minh khi close lỗi. ProfileSnapshot trả cả profile, overview, trang bị và tùy chọn cho AccountPanel. |
| AccountPanel.java, AccountService.java, AccountDao.java, Passwords.java | Hai biểu mẫu mã khôi phục dùng SwingWorker. Service cấp mã bằng mật khẩu hiện tại, lưu dấu ngẫu nhiên tại `user_settings.options_json.recoveryCodeDigest`. Khi đặt lại, kiểm mã và role dưới khóa hàng users, đổi digest rồi xóa khóa JSON cùng giao dịch. Dấu phiên cũ hết hiệu lực khi digest mật khẩu đổi. |
| GameService.java | Writer.save và AdventureWriter.save nhận archive, kiểm khớp journal bằng Engine ngoài khóa rồi kiểm prefix/CAS trong SQL. Chỉ cập nhật revision/written trong RAM sau xác nhận. useItem so request, revision, turn và snapshot. startAdventure/daily đối chiếu ván vừa tạo. |
| ShopService.java | buy nhận Purchase, đối soát bằng EconomyDao.previous với cả owner, UUID và nội dung. Overview chỉ được đưa tới UI sau xác minh. |
| ProgressionService.java | overview(Connection,owner) dùng cùng transaction với trang hồ sơ. claimAchievement/claimMission nhận code/kỳ, kiểm số Gold/XP trong reward_claims khi mất ACK. |
| AdminDao.java, AdminCsvService.java | audit lấy generated keys, giữ ID trong session MySQL. export tạo stage, kiểm lại ADMIN, move, ghi audit và bù file theo kết quả xác định. |
| CampaignDao.java | list nhận route đã đọc, bind level_key/version cho từng màn khi lấy kỷ lục và slot. Tránh ghép hai version khác nhau khi đang publish. |
| AdventureAdminService.java, AdminAdventurePanel.java | Biểu mẫu truyền chương đã quan sát và giá trị mong muốn. chapter so lại bản nguồn sau khi khóa adventure_worlds rồi cập nhật cùng log. |
| GameFrame.java, AdventurePanel.java | Lệnh thường cập nhật bàn. Với terminal đang lưu, trì hoãn hiển thị kết quả và cue, commit hoặc receipt xác minh mở khóa phản hồi. Replay và thao tác vật phẩm đã xác nhận đi theo nhánh riêng. |
| AccountPanel.java, ShopPanel.java, AdminPanel.java, ProgressionPanel.java | Worker truyền lỗi rõ nghĩa bằng CommitUnknown.message. ShopPanel giữ Purchase để gửi đúng đơn. AccountPanel đọc ProfileSnapshot trên worker. |
| messages.properties, messages_en.properties | Chuỗi trạng thái commit chưa rõ và nút gửi lại cùng mã đơn theo ngôn ngữ đang hiển thị. |
| MySqlCommitProbe.java | Fixture JDBC bọc Connection thật đã kiểm đích. beforeCommit đặt chính xác điểm giao với thao tác thứ hai. Tùy ca sẽ commit rồi bỏ phản hồi hoặc đóng trước commit và chặn reconnect. withSocketTimeout chỉ áp timeout trên socket dùng cho kiểm Swing. |
| MySqlAnalyticsAdministrationIT.java | Xác minh rollback, deadlock, timeout, mất kết nối, file/audit, chapter stale, snapshot đọc và quyền. Đo cả dữ liệu sau khi kết thúc, dùng actor fixture riêng. |
| MySqlAdventureEconomyIT.java | So archive/receipt và lịch sử mua/dùng qua các writer/JVM, cả tranh thưởng cuối Campaign, cải thiện sao, XP của hai ván, vật phẩm cuối và lỗi SQL ở các bước progression. |
| MySqlAnalyticsSwingIT.java | Fixture đăng nhập qua UI. Kiểm EDT xử lý tiếp khi chờ khóa, kết quả terminal xuất hiện sau commit và lỗi socket hiện thông báo đúng. |

Chi tiết đầu vào, SQL, thứ tự khóa, mã lỗi, kiểm thử và các ca nguồn chưa có tương đương đầy đủ nằm ở [kiểm toán 11A.4](mysql-consistency-audit.md).

## Analytics và Administration trên MySQL

Đọc `StatisticsDao.summarize`, `LeaderboardDao.rank`, `AdminDao.audit` và `AccountService.adminUserTransaction`. `AdventureAdminService.validate/publish` và `ContentAdminService.editShop/editTemplate` giữ kiểm quyền và khóa nội dung. `AdminCsvService.export` dùng cùng bộ lọc và kiểm lại quyền khi xuất. [API và file sửa](mysql-analytics-administration.md).

`AccountPanel.showProfile` dựng lưới hai cột theo vai trò và `GameFrame.chooseMode` chỉ mở luồng chơi cho PLAYER hoặc khách. `AccountService.playerTransaction` và `confirmedPlayerWrite` kiểm vai trò từ tài khoản đã xác thực trong giao dịch, kể cả khi đọc lại biên nhận sau lỗi COMMIT. `AdminUsersPanel.filter` truyền `PLAYER` cho cả danh sách và CSV. [Hướng dẫn Admin](admin-guide.md).

## MySQL Adventure, Economy và Progression

Danh sách DAO, Service, View và test đã sửa cùng tham số và SQL nằm trong [hợp đồng 11A.3b](mysql-adventure-economy-progression.md).

## API MySQL cho Account và lưu ván

Danh sách file, constructor, tham số SQL, luồng giao dịch và ca kiểm nằm trong [hợp đồng 11A.3a](mysql-account-gameplay.md).

## API nền tảng MySQL

Factory, runner, CLI, resource và test có hợp đồng trong [tài liệu nền tảng](mysql-foundation.md).

## Âm thanh và thông báo 10A.2b

Mã Java nằm dưới `src/main/java/com/minefield`, trừ script và test được ghi rõ.

| File | API, quan hệ gọi, dữ liệu và kiểm thử |
|---|---|
| `audio/AudioSettings.java` | Record bất biến gồm hai công tắc và ba mức 0–100. Constructor chuẩn hóa biên. `effectGain()`, `musicGain()` trả gain tuyến tính 0–1. `encode()` và `decode(stored)` ghi/đọc chuỗi năm trường, dữ liệu cũ hoặc chuỗi lỗi về mặc định. |
| `audio/AudioManager.java` | Constructor mặc định dùng `JavaVoice`. Constructor package nhận `Device` cho test. `load(key)` giải PCM16 mono từ classpath. `samples` cache PCM, `missing` giữ tên tệp đã lỗi, `voices` cache một line cho mỗi cue, `music` là line track hiện tại. `settings(value)`, `scene(next)`, `play(effect)` gửi lệnh tới một worker. Semaphore giữ tối đa 24 cue chờ, tối đa bốn cue đang phát. `JavaVoice.volume` dùng gain dB hoặc PCM scale lại khi mixer thiếu gain. Thiết bị lỗi dọn line và ghi log một lần theo cửa sổ. `close()` đóng line và dừng worker. `AudioManagerTest` kiểm tệp và fake device. |
| `view/GameplayAudio.java` | `board(command,previous,state,face)` trả cue từ lệnh GameRun đã nhận, một cue mở cho mỗi chord/flood fill. `adventure(turn)` lọc trùng và ưu tiên tối đa ba cue từ `Turn.effects`. `FeedbackTest` kiểm ánh xạ cả hai đường. |
| `view/RewardBanner.java` | Label có Timer một lần và `MotionEffects`, chiếm dải riêng của cửa sổ. `describe(words,change,unlocked,completion,claimed)` trả nhóm thông báo từ biên nhận mới. Kỷ lục Adventure so `bestMs/bestMoves` với mốc trước cùng lượt. `showNotice` đặt text và tooltip, `mode` áp dụng Reduced Motion, `clear()` dừng Timer khi chuyển màn hay đóng. |
| `view/GameFrame.java` | View sở hữu `audio`, `banner`, âm lượng và cảnh hiện tại. CardLayout điều phối track và nút Âm thanh. `showAudioOptions` đọc ba mức của Swing rồi lưu qua worker. `changed()` đọc `GameRun.lastMove()`, `refresh()` phát cảnh báo đếm ngược đúng một lần. `announce` gọi dải sau giao dịch. `storageStopped()` dùng khi kiểm Swing để chờ dọn dữ liệu tạm. |
| `view/AccountPanel.java`, `service/AccountService.java` | `ProfileView` chở cài đặt audio từ `audio(Session)`. Overload ghi nhận `AudioSettings`, dùng DAO options hiện có với key `audio` qua transaction xác thực. Logout đặt cấu hình mặc định và chuyển track. `AccountServiceTest` kiểm bảo toàn các khóa khác và phiên bị thu hồi. |
| `view/AdventurePanel.java`, `view/LibraryPanel.java` | `animateTurn` đọc sự kiện dù hiệu ứng chuyển động đã Tắt. Vật phẩm lấy turn mới sau commit. Replay chỉ chạy mô hình lịch sử. `showProgression` theo dõi Change và Completion đã thấy để tránh lặp thông báo khi tiếp tục lưu. Thư viện chuyển cảnh Replay và mở cài đặt. |
| `view/ProgressionPanel.java`, `view/ShopPanel.java` | Callback claim thực chuyển biên nhận phần thưởng. Mua thành công phát cue và chuyển danh sách thành tích mới. Nhánh lỗi giao dịch dùng thông báo hiện có. |
| `engine/GameRun.java` | `lastMove()` trả phần tử cuối đã áp dụng hay null, dùng để trình bày. Nhật ký, đồng hồ và lệnh vẫn do Engine sở hữu. |
| `database/Database.java`, `database/DatabaseGate.java` | `initialize()` đưa open và migrate vào cổng startup theo đường dẫn và byte khóa riêng. [Sơ đồ SQLite](database-design.md#tuần-tự-hóa-khởi-tạo-10a2a). `DatabaseTest` giữ ca đồng thời cũ và thử thêm 24 file mới. |
| `scripts/GenerateAudio.java`, hai bundle i18n, `pom.xml` | Generator dùng Java Sound ghi WAV từ nốt nội bộ. Bundle giữ khóa của Âm thanh và thông báo ở hai ngôn ngữ. POM đặt phiên bản phát hành 0.7.0. |

Để thêm cue, cập nhật enum, generator, ánh xạ và test classpath cùng nhau. Để thêm thông báo, chuyển một delta đã commit tới `RewardBanner`. [Tài nguyên](assets-guide.md#audio-pcm-10a2b) · [Kiểm thử](test-plan.md#kiểm-tra-java-sound-070).

## Hiệu ứng chuyển động 10A.2a

Các đường dẫn dưới đây thuộc `src/main/java/com/minefield`, ngoại trừ test.

| File | Trách nhiệm, API và điểm chỉnh |
|---|---|
| `view/MotionEffects.java` | Constructor nhận component và có overload nhận clock nano. `tiles` giữ pulse theo Cue, dùng BitSet chứa ô. `result` giữ dấu hiệu kết thúc riêng, `step` giữ ô nguồn, đích và mốc nano. `step(from,to,columns)` nhận đoạn kề nhau, `pose(cell,columns,now)` trả tọa độ theo ô và chỉ số frame. `play(batch,outcome)` thay cue cũ của các ô mới xử lý và khởi động lịch. `tile(...)`/ `outcome(...)` vẽ viền. `tick()` chỉ hết hạn dữ liệu View. `mode(value)` và `clear()` dừng lịch, listener SHOWING_CHANGED dọn khi ẩn. Hiệu ứng mới thêm Cue, bảng ánh xạ Event và test hạn sử dụng. |
| `view/BoardCanvas.java` | `faces` và `observedState` giữ mặt ô công khai của lần xử lý trước. `syncEffects(animate)` được gọi sau lệnh và dùng mốc tĩnh khi Load/seek. `motion(preference)` đồng bộ chính sách và `stopEffects()` dọn lịch. Cue được vẽ trước clue, biểu tượng và gợi ý Solver. |
| `view/AdventurePanel.java` | `animateTurn(from)` đọc Turn đã áp dụng, phân nhóm theo sự kiện thực và màu viền. `action`, `tick` và `stepReplay` gọi sau khi Engine hoàn thành. `useItem` chỉ gọi trong callback nhận ảnh Service đã commit. Nếu rollback, nhánh lỗi giữ Engine và hiển thị thông báo hiện có. Surface lấy clip, vẽ các ô từ `observe`, vẽ pose, rồi lớp clue. `motion()`, `pauseReplay()` và `stop()` hủy hiệu ứng khi cần. |
| `view/GameArt.java` | Overload `player(g,ranger,direction,frame,x,y,size)` nhận hàng frame 0–2, đổi cột theo hướng và dùng lại cache/fallback atlas. Overload trước đó vẫn vẽ hàng đứng cho Editor và avatar. |
| `view/GameFrame.java` | `motion` giữ lựa chọn hiện hành. `motionButton()` tạo nút mở ba lựa chọn theo bundle. `showMotionOptions()` áp dụng cho khách hoặc gửi ghi qua hàng đợi I/O tài khoản. `applyMotion(preference)` báo cho view đang hoạt động. `changed()` đồng bộ BoardCanvas sau lệnh, `leaveGame()` dọn khi trở về trang chủ. |
| `view/LibraryPanel.java` | `replayCanvas` theo dõi mặt vẽ hiện tại. `playback(archive,exit)` phát cue khi đi tiếp một lượt, còn seek tái lập mốc. `stop()` dọn hiệu ứng cùng Timer Replay và worker seek. `motion(value)` cập nhật bảng đang xem. |
| `view/AccountPanel.java` | `Appearance` và `ProfileView` mang thêm Motion. `readProfile(session)` đọc qua Service trong worker. Constructor nhận callback mở cài đặt của Frame. Logout đưa về mặc định cho phiên khác. |
| `dao/AccountDao.java`, `service/AccountService.java` | `option(Connection,id,key[,value])` đọc hoặc ghi một khóa JSON bằng tham số SQL. `motion(Session[,Motion])` xác minh quyền trên cùng transaction và đọc FULL khi khóa chưa có hoặc có giá trị ngoài danh sách. Hai overload Light/Dark dùng lại cùng đường truy cập. |
| `MotionEffectsTest`, `GameArtTest`, `DesktopTest`, `AccountServiceTest` trong cây test | Thử state/ảnh bằng clock giả và render offscreen, kiểm 24 frame, hai tài khoản, chuyển tùy chọn trong ván, đóng card, rollback SQLite và nhận cue sau commit trong Swing. |

Để kiểm hiệu năng, tăng kích thước Custom tới 60×60, mở vùng lớn và quan sát EDT cùng nhịp Timer. Đo riêng trên máy đích nếu cần số FPS, CPU hay thời gian vẽ. [Chính sách hiển thị](ui-design-system.md#animation-gameplay-10a2a) · [Biên bản kiểm thử](test-results.md#kiểm-chứng-10a2a).

## Đồ họa và giao diện 10A.1

Đường dẫn Java dưới đây bắt đầu tại `src/main/java/com/minefield`, trừ mục ghi rõ test hoặc script. Swing đọc trạng thái trên EDT. Worker hiện hữu giữ tải dữ liệu, giao dịch và thông báo lỗi ở AccountService, GameService, ShopService, ProgressionService hay AdminService. Nhãn mới có ở cả hai bundle.

| File | Thành phần, API và dữ liệu kiểm thử |
|---|---|
| `Main.java` | `main(String[])` khởi tạo DB, preset và asset cache rồi dùng EDT với `GameStyle.install`. `--check` dùng cùng DB, in preset và trả về. Cửa sổ đóng thì giải phóng lease. Smoke JAR thử cả hai đường vào. |
| `view/GameStyle.java` | Lớp tĩnh có constructor riêng, các hằng khoảng cách SMALL/GAP/INSET. `install(light,dusk)` đặt Look and Feel và token, `preload()` nạp ảnh. `color(dark,light)` trả Color theo theme, `accent(dusk)`, `gold()`, `danger()`, `muted()` trả ngữ nghĩa dùng chung. `heading(label,size)`, `card(panel)`, `pageScroll(content)`, `primary(button)` cấu hình Swing. `DesktopTest` kiểm đổi và hồi phục palette. |
| `view/GameArt.java` | Lớp tĩnh có constructor riêng, cache kiểu Map của đường dẫn tới Optional BufferedImage, danh sách chương, symbol và mã vật phẩm. `image(path)` đọc classpath và log khi hình vắng/lỗi, `preload()` làm nóng cache. `logo(size)`, `expedition()`, `item(code,size)`, `avatar(code,size)`, `level(PlayerLevel,size)`, `icon(symbol,size)` trả Icon. `terrain`, `landscape`, `player` và `symbol` nhận Graphics2D, vùng đích và chỉ số nguồn. `draw` kiểm biên atlas, nearest-neighbor và fallback. Cập nhật cùng generator và GameArtTest. |
| `view/GameFrame.java` | Constructor nhận preset, bundle và AccountService. `home()` dựng hai cột, `refreshHome(recover)` nạp Shop, Tiến trình và bản lưu gần nhất qua hàng đợi I/O, bỏ kết quả khi phiên thay đổi. `resumeLastSave()` chọn load đúng mode rồi dùng luồng mở cũ. `applyAppearance(overview)` đọc trang bị, `applyTheme(light,dusk)` cài Look and Feel cho CardLayout đang chạy. `showGame()` thêm icon HUD. `DesktopTest` kiểm luồng cũ và kích thước trang chủ. |
| `view/AccountPanel.java` | Constructor nhận Service, bundle, điều hướng và callback Appearance. `begin(title)` trả JLabel tiêu đề của form cuộn. `avatar(size)` đọc avatar của hồ sơ. `ProfileView` chứa hồ sơ, tiến trình, Light và Dusk. `readProfile(session)` đọc ngoài EDT. `changeAppearance()` xác nhận Sáng/Tối rồi lưu và dựng lại hồ sơ; logout đưa palette về mặc định. Lỗi DB và phiên dùng cơ chế job cũ. |
| `dao/AccountDao.java` | Hai overload `lightMode(Connection,long[,boolean])` nhận connection của Service, ID chủ và lựa chọn khi ghi. Đọc thiếu hàng về false. SQL có tham số và giữ khóa JSON khác. |
| `service/AccountService.java` | Hai overload `lightMode(Session[,boolean])` đọc boolean hoặc ghi trong giao dịch xác thực chủ sở hữu. SQLException trả cho worker, phiên khóa/thu hồi/khác issuer bị Rejected. AccountServiceTest thử dữ liệu trước và sau thao tác. |
| `view/BoardCanvas.java` | Hai constructor hiện hữu nhận controller hoặc supplier Board (Replay) và bundle. Viền hover được lưu theo hàng/cột, `tile(g,row,col)` chọn nền và icon theo Board.Face. Đọc clue cho mặt mở, ghi xác suất và gợi ý với vòng viền. DesktopTest bảo toàn mở/đánh dấu/chord và Replay. |
| `adventure/AdventureEngine.java` | `facing()` trả Direction bất biến ở thời điểm đọc từ cùng field của Snapshot, phục vụ sprite và Replay. Nguồn chọn texture vẫn là `observe(cell)`. AdventureTest và DesktopTest kiểm các lệnh, fog, phiên và tuyến. |
| `view/AdventurePanel.java` | Constructor nhận Frame, bundle, phiên đang mở/Archive và callback điều hướng. `refresh()` đọc trạng thái cho nhóm HUD, `Surface.drawTile` nhận ô và hình học, lấy Cell quan sát rồi vẽ atlas, biểu tượng và số. Sidebar giữ các nút Item của Writer. `DesktopTest` kiểm sáu vật phẩm, phục hồi phiên và Campaign. |
| `view/CampaignPanel.java` | Constructor nhận danh sách Progress và ba callback. `refreshWorld()` và `refreshSelection()` ghi chỉ số tiến độ và quyền theo slot. `MapView.chapters/stages` nhận Graphics2D, trình bày năm chương và sáu điểm của chương đang chọn. JList và bản đồ dùng cùng selection. Kiểm quyền lần nữa khi Service bắt đầu ván. |
| `view/ShopPanel.java` | Constructor lắp danh mục JList và detail card. `filter()` đọc Overview, tìm theo tên/mô tả/loại tiếng Việt hoặc Anh. `refreshSelection()` lấy giá, tồn kho, điều kiện, cờ bán và trang bị để cập nhật nút. `html(String)` thoát text khi JLabel vẽ hai dòng. ShopService và DesktopTest vẫn kiểm giao dịch, tồn kho và nhấp xác nhận. |
| `view/ProgressionPanel.java` | `badge(Achievement)` trả mã icon theo metric của Rule. Row bổ sung mã hình và nhóm, Entries vẽ hình vào cột tên và hiện nhóm qua tooltip. ProgressRenderer tiếp tục đọc tiến trình và mục tiêu. Trạng thái nhãn khóa/nhận thưởng giữ theo Service. |
| `view/AnalyticsPanel.java` | `displayRanks(report,filter)` gửi hàng thực cho JTable. Renderer dùng Rank.self, place, avatar và level để vẽ chữ nhấn, biểu tượng và danh hiệu. `metric(key,value)` hiển thị một chỉ số trên surface. Tính toán và Replay giữ ở service cũ. |
| `view/StatisticsChart.java` | Constructor dùng nhãn rỗng và NumberFormat. `paintComponent(Graphics)` chọn chuỗi màu từ Sáng/Tối và Dusk, giữ trục, nhãn, thang đo và Series của Data. Tooltip vẫn đọc theo bucket. Kiểm bởi DesktopTest Analytics/Admin. |
| `view/AdminPanel.java` | Shell Tab và Grid giữ quyền phiên, worker, xác nhận và phân trang. Tab Adventure chuyển lỗi ghi vào biểu mẫu qua `writeResult`. `view/AdventureLevelEditor.java` dùng `TileMap` chung cho trình chỉnh sửa và xem trước. DesktopTest kiểm thao tác đặt ô và sửa tiếp sau lỗi. |
| `src/test/java/com/minefield/view/GameArtTest.java` | Đọc đúng ảnh từ classpath, kiểm kích thước, cache, tám icon vật phẩm, bốn hướng của hai sprite và fallback. Bổ sung kịch bản Sáng/Tối, Dusk và ảnh ở DesktopTest. Kiểm phiên và JSON ở AccountServiceTest. |
| `scripts/GeneratePixelArt.java`, `scripts/CreateDemoAccounts.java` | Điểm vào source-file Java 17. Generator vẽ raster, ghi PNG và ICO. Script demo gọi AccountService, sinh mật khẩu thử ngẫu nhiên và ghi file cục bộ sau khi xác thực hai vai trò; dừng nếu đã có hồ sơ cục bộ. |

[Kích thước và thứ tự atlas](assets-guide.md) · [Bảng tra từng file](file-index.md#tài-nguyên-và-design-system-10a1).

## Quản trị 9B.2

Mã quản trị chạy qua các package `com.minefield.view`, `com.minefield.service`, `com.minefield.dao` và `com.minefield.database`. Các DTO record giữ ảnh bất biến giữa worker, service và DAO. Những phương thức ghi nhận `AccountService.Session` làm tham số đầu, dùng `BEGIN IMMEDIATE` và GSON strict cho cấu hình. Nếu DAO hoặc audit ném lỗi, `AccountService.transaction` rollback cả thay đổi. UI nhận mã lỗi có bản dịch hoặc lỗi thao tác database.

| File | Vai trò, API, dòng dữ liệu và điểm sửa |
|---|---|
| `service/AdventureAdminService.java` | Khởi tạo bằng `AccountService`. `catalog(Session)` trả `Catalog(chapters,versions)`. `chapter` nhận `Campaign.Chapter` và lý do. `save(Session,Version,String,boolean,String)` nhận ảnh hàng đã đọc, JSON, cờ No Guess và lý do, trả phiên bản nháp đã lưu. `validate(Session,Version,BooleanSupplier,IntConsumer)` trả `Validation` gồm layout, ba báo cáo và bằng chứng Engine. `publish` đối chiếu ảnh và chuyển active trong transaction. `AdventureAdminServiceTest` kiểm quyền, validation hủy/lỗi, archive và rollback. |
| `dao/AdventureAdminDao.java` | `versions(Connection,String)` truy vấn danh sách hoặc một ID logic, trả `Version` với khóa hàng, slot, trạng thái và bằng chứng. `insertDraft`, `editDraft`, `validation`, `publish`, `editChapter` dùng tham số SQL. `publication_id` trỏ audit của chính lần xuất bản. |
| `adventure/Campaign.java`, `dao/CampaignDao.java`, `service/GameService.java` | Manifest bất biến lưu trong `Campaign.route()`. `prepareCatalog` gieo bản resource khi cần. `route(Connection)` ghép ID manifest với DB active. `list` lấy tiến trình, kỷ lục theo layout và bản lưu gần nhất theo ID logic bằng truy vấn có CTE. `startAdventure` tạo Writer từ chính phiên bản active. `finish` kiểm phiên bản bằng FK, cập nhật sao và mở màn kế theo slot. `CampaignTest` kiểm 30 màn và save/replay qua schema cũ. |
| `dao/StatisticsDao.java`, `view/CampaignPanel.java` | `stages` giữ kỷ lục sao và UUID trong lịch sử, chọn thời gian/lượt ở layout hiện hành. `Campaign.Progress.chapter` cấp tên, chủ đề và mô tả cho Swing, với ResourceBundle làm mặc định. |
| `service/ContentAdminService.java`, `dao/ContentAdminDao.java` | `shop` và `templates` trả danh mục với thống kê gộp. `ShopEdit` giữ bốn chuỗi bản địa hóa, giá và cờ bán. `TemplateEdit` giữ tên, DTO `Rule` và cờ active. `editShop`, `editTemplate`, `createMission` kiểm DTO, xác minh trạng thái hiện tại, ghi thay đổi và audit. Mục tiêu hữu hạn được kiểm theo loại dữ liệu, giữ đủ ba mẫu/kỳ. Convention code mẫu từ 3–48 ký tự thường. |
| `dao/EconomyDao.java`, `view/ShopPanel.java`, `view/AdminUsersPanel.java` | `Item` có cột Việt/Anh và hai phương thức `localizedName` / `localizedDescription`. Shop và hồ sơ Admin dùng tên hiện hành. Giao dịch vẫn trỏ mã cố định và mua qua kiểm giá của `ShopService.buy`. `ContentAdminServiceTest` đối chiếu giá cũ, kho và audit. |
| `dao/ProgressionDao.java`, `service/ProgressionService.java` | `saveAchievement` ghi ảnh rule khi `unlocked_at` được lập. `assign` sao chép tên và rule ngay trong câu INSERT SELECT. Truy vấn `mission`, `periodMissions`, `missionHistory` đọc ảnh gán. `ensurePeriod` giữ ba lựa chọn và chu kỳ `Asia/Ho_Chi_Minh`. `ProgressionServiceTest` kiểm chuyển ngày/tuần và nhận thưởng trùng. |
| `service/DataAdminService.java`, `dao/AdminHistoryDao.java` | `HistoryFilter` có loại sổ, tìm người, loại sự kiện, mã liên quan, phạm vi, chiều thời gian và trang. `history(Session,HistoryFilter)` trả `Page<Event>`. `list(Connection,HistoryFilter,int,long)` chọn tập cột đúng bảng và dùng prepared statement, thứ tự theo timestamp/rowid. `AdminHistoryPanel` gọi Replay qua quyền Admin theo UUID ván. |
| `service/AdminCsvService.java` | `Report` khai báo header và định hình cột xuất. `export(Session,Report,Object,int,boolean,Path)` trả số bản ghi đã ghi. Dùng lại `UserFilter`, `ResultFilter`, `AuditFilter`, `HistoryFilter` hoặc dãy ID danh mục đã lọc. `writeRows` đọc trang theo snapshot, `line` encode một hàng, `unsafe` xử lý văn bản có thể thành công thức. Audit file thành công ghi phạm vi và số dòng. `AdminCsvServiceTest` kiểm dữ liệu đặc biệt, quyền, bộ lọc và rollback. |
| `database/Database.java`, `database/DatabaseGate.java`, `Main.java`, `service/AccountService.java` | `Database(Path)` lấy gate theo file canonical. `LeasedConnection.close` trả lease sau khi đóng SQLite. `pin` giữ khóa chia sẻ theo cửa sổ của Main, `maintenance` đợi reader và giữ khóa bảo trì. `Session` giữ thế hệ database, khóa thu hồi tài khoản và issuer. `requireActive` từ chối phiên cũ sau thay thế. |
| `database/DatabaseArchive.java`, `service/BackupRestoreService.java` | `Snapshot` gồm đường dẫn, schema, kích thước, SHA-256, thời gian, cờ metadata. `backup` trả ảnh đã kiểm. `stage` trả `Staged` AutoCloseable, kiểm và nâng file cũ trên bản tạm. `restore` yêu cầu gate bảo trì, ghi bản bảo vệ, cài bằng API SQLite và chạy callback hậu kiểm/audit. `BackupRestoreService` chỉ công bố API thực hiện từ phiên Admin. `DatabaseArchiveTest` kiểm phục hồi lỗi/cạnh tranh và `BackupRestoreServiceTest` đối chiếu dữ liệu sống với bản sao WAL. [Giao thức chi tiết](backup-restore.md). |
| `service/Admin.java`, `service/AdminService.java`, `dao/AdminDao.java` | Các action nội dung/dữ liệu mở rộng enum cũ. `AdminService` cung cấp điểm vào cho mỗi nhóm. `AdminDao.audit` ghi before/after JSON bằng SQL có bind, và `logs` thống nhất trường outcome cũ/mới để hiển thị. |
| `view/AdminPanel.java`, `view/AdminAdventurePanel.java`, `view/AdminContentPanel.java`, `view/AdminHistoryPanel.java`, `view/AdminBackupPanel.java` | Mỗi tab nhận service, phiên, bundle và callback. `AdventureLevelEditor.payload` tạo JSON từ bản đồ và biểu mẫu rồi `AdminAdventurePanel` gửi worker gọi `AdventureAdminService`. Validator kiểm bản nháp đã lưu. `AdminContentPanel` dùng biểu mẫu có kiểu, `AdminHistoryPanel` dùng bộ lọc lịch sử, `AdminBackupPanel` điều phối chooser, xác nhận, worker và yêu cầu mở lại ứng dụng. |
| `view/AdminDashboardPanel.java`, `view/AdminUsersPanel.java`, `view/AdminResultsPanel.java`, `view/AdminAuditPanel.java` | Gọi `AdminPanel.Tab.csv` với đúng bộ lọc hiện tại. Audit hiển thị outcome bằng bundle. File `messages.properties` và `messages_en.properties` định nghĩa nhãn cả hai ngôn ngữ. `DesktopTest` chạy các luồng từ đăng nhập đến xuất CSV và sao lưu qua Swing thật. |
| `resources/database/V008__campaign_versions.sql`, `V009__content_admin.sql`, `V010__maintenance_audit.sql`, `pom.xml` | Ba migration nâng schema trong giao dịch, giữ bảng cũ và dữ liệu cũ. `pom.xml` đặt 0.6.0 và Implementation-Version trong manifest. Hai build Maven sạch kiểm toàn bộ test. [Từ điển dữ liệu](database-design.md) · [Lệnh và biên bản](test-results.md). |

Các đường dẫn đầy đủ và package nằm trong bảng README và file-index. Mỗi mục dưới đây mô tả cả ranh giới dữ liệu, lời gọi, lỗi và cách quan sát hành vi của class tương ứng.

## Điểm vào và SQLite

- **Main** lấy ResourceBundle, đọc profile phát hành, kiểm V001 và grant tài khoản, đọc DifficultyDao.presets(), rồi dựng GameFrame trên EDT. `--check` là nhánh chẩn đoán SQLite tường minh. Lỗi startup MySQL dùng khóa thông báo đã làm sạch, mã thoát 1. Chạy JAR ở thư mục khác để phát hiện phụ thuộc đường dẫn.
- **Database(Path)** giữ đường dẫn file tuyệt đối đã chuẩn hóa, không giữ Connection. defaultFile() xét minefield.data, LOCALAPPDATA rồi user.home. open() trả Connection đã bật foreign_keys và busy_timeout; người gọi đóng. initialize() tạo thư mục, BEGIN IMMEDIATE, đọc user_version sau khi giữ khóa, apply từng resource, tăng version và COMMIT. Khi lỗi rollback rồi ném lại. Khi thêm migration giữ nguyên thứ tự bản đã phát hành. DatabaseTest chạy cả lỗi SQL giữa chừng và hai luồng đồng thời.
- **DifficultyDao(Database)** trả Map<String,BoardConfig> có thứ tự từ nhỏ đến lớn qua presets(). SELECT dùng PreparedStatement; map rỗng hoặc config hỏng ngăn khởi động với dữ liệu vô nghĩa. Main dùng map để tạo bộ chọn Classic, GameFrame gán seed ở thời điểm bắt đầu. Test DB đối chiếu Expert và Master; không hardcode số mìn trong renderer.
- **AccountDao** có constructor mặc định, không giữ trạng thái. Credentials chứa id/digest/role/locked và chỉ dùng phía service. Profile chỉ chứa dữ liệu được hiển thị; level() dẫn xuất từ XP. hasAdmin/credentials/activeProfile đọc bằng Connection hiện hành; create ghi cả user và profile trong giao dịch do service sở hữu. updateProfile/changeDigest nhận tham số qua JDBC, truyền SQLException lên service. Không đưa Credentials vào view hoặc log. Test AccountServiceTest kiểm dữ liệu qua restart.
- **Passwords** là tiện ích có constructor private, chỉ giữ SecureRandom và số vòng. encode(char[]) trả chuỗi v1 đã đóng gói. matches(char[],String) phân tích đúng format, trả false cho digest hỏng; lỗi crypto không tiếp tục bằng cơ chế yếu hơn. Caller phải xóa char[] của form, derive xóa PBEKeySpec. Không gọi từ EDT. Test kiểm hai salt khác nhau và mật khẩu sai.
- **AccountService** tạo AccountDao và cấp Session có issuer riêng. `registerPlayer` kiểm username, độ dài, băm PBKDF2 và ghi trong một transaction. `bootstrapFirstAdmin` kiểm factory và danh tính SQL rồi lấy khóa theo schema. `login` đối chiếu digest và trạng thái khóa. `logout` hủy phiên. `update` và `changePassword` kiểm quyền và ghi cùng kết nối, với so digest cũ để tránh ghi đè đồng thời. Kiểm bằng `AccountServiceTest` và `AdminBootstrapIT`.

## Luật bàn và điều khiển

- **BoardConfig** là record bất biến rows/cols/mines/seed/safeArea/questionMarks. Constructor compact kiểm mỗi chiều 2–60 và chừa ít nhất một ô. withSeed(long) tạo bản mới giữ tùy chọn. DAO, GameFrame và BoardTest gọi constructor; config sai ném IllegalArgumentException trước cấp phát. Nếu nâng giới hạn, đồng bộ spinner, DB và ca thử.
- **Board(BoardConfig)** quản lý mảng boolean mines, byte clues và Face covers theo thứ tự hàng; constructor nội bộ nhận LongSupplier cho đồng hồ giả. State là vòng đời ván, Face là trạng thái công khai từng ô. reveal/mark/chord(int,int) nhận hàng/cột zero-based, ném lỗi cho tọa độ ngoài biên, bỏ qua lệnh không hợp lệ về trạng thái. generate chỉ chạy sau mở hợp lệ đầu tiên. openArea/uncover dùng deque, checkWin dùng bộ đếm. pause/resume/abandon đóng mở đồng hồ. restartSame() trả một Board độc lập rồi mở lại cùng ô đầu. Chỉ đọc clue nếu ô đã mở; face trả mìn công khai sau thua. Không truyền đối tượng Board cho Solver vì config có seed. Xem algorithms.md và BoardTest để thay luật.
- **GameController(BoardConfig,Runnable)** tạo Board, nhận Action.OPEN/MARK/CHORD, chuyển OPEN trên ô đã mở thành chord. togglePause chuyển trạng thái, restart(boolean) chọn cùng bố trí hoặc seed mới, đánh dấu ván cũ bỏ khi còn chơi. Sau lệnh gọi callback thay đổi, không biết Swing/SQLite. GameFrame giữ controller; BoardCanvas gửi chuột/phím tới act. Khi bổ sung log lệnh, chỉ ghi hành động thực sự thay trạng thái, phân biệt restart/redo với ván thi mới.

## Swing và tài nguyên

- **AccountPanel** quản lý đăng nhập chung, đăng ký PLAYER, hồ sơ và đổi mật khẩu. `showProfile` hiển thị nút quản trị theo role trong profile vừa đọc. `job` chạy PBKDF2/JDBC bằng SwingWorker, rồi cập nhật trên EDT. `Rejected` chuyển thành lỗi bản địa hóa. `enterGame` kiểm lại quyền và cho Guest chơi trong RAM.
- **GameFrame(Map,ResourceBundle,AccountService)** là JFrame duy nhất. CardLayout chuyển account, home và game. `chooseMode` hiển thị danh tính, `start` đọc preset hoặc kiểm spinner và seed, `showGame` tạo BoardCanvas và toolbar. Timer 250 ms phục vụ hiển thị. DesktopTest kiểm các card và nút theo trạng thái.
- **BoardCanvas(GameController,ResourceBundle)** giữ cursor và size nút logic. paintComponent dùng Graphics2D trên clip, tile chỉ vẽ các ô nhìn thấy; trạng thái PAUSED ẩn bàn. Chuột đổi tọa độ pixel sang row/col, Keyboard InputMap/ActionMap ánh xạ mũi tên, Space/F/Enter. moveCursor chặn biên và cuộn theo focus; zoom(int) cập nhật preferred size rồi revalidate. Hình cờ và mìn vẽ trực tiếp, không có truy cập DB/đọc ảnh trong paint. DesktopTest sử dụng cả sự kiện chuột và action bàn phím.

## Quy trình hiện có

| Người dùng làm gì | Chuỗi gọi thật và nơi lưu kết quả |
|---|---|
| Tạo Admin / đăng ký | AccountPanel.enroll → AccountService.create → Passwords.encode → write → AccountDao.hasAdmin/credentials/create → users + user_profiles. Kiểm điều kiện và INSERT chung commit. |
| Đăng nhập / hồ sơ / sửa avatar | AccountPanel.signIn → AccountService.login → AccountDao.credentials + Passwords.matches → Session. showProfile → update/profile → AccountDao.updateProfile/activeProfile. |
| Đổi mật khẩu / đăng xuất | AccountPanel.passwordForm → AccountService.changePassword → matches/encode → AccountDao.changeDigest. logout vô hiệu hóa Session trong RAM. |
| Chơi khách / có tài khoản | AccountPanel → GameFrame.chooseMode → start → GameController → Board. Chọn Classic lấy preset đã đọc tại Main; Custom tự xác minh BoardConfig. |
| Mở/cờ/chord/thắng/thua | BoardCanvas.act → GameController.act → Board.reveal/mark/chord → openArea/checkWin/stop → GameFrame.refresh → BoardCanvas.paintComponent. Kết quả hiện tại chỉ ở RAM. |
| Tạm dừng / chơi lại / rời ván | GameFrame → GameController.togglePause/restart hoặc GameFrame.leaveGame → Board.pause/resume/abandon/restartSame → refresh. |

## Lớp kiểm thử

JUnit Jupiter tự khởi tạo từng test class (constructor mặc định). BoardTest tạo board độc lập, hàm exposedMines dùng một bản chơi lại đã thua làm oracle, không đọc mảng private. DatabaseTest nhận @TempDir cho từng test, đọc số trả về từ truy vấn và kiểm ràng buộc/rollback. AccountServiceTest dựng DB mới trong @BeforeEach rồi thử đăng ký, cạnh tranh, phiên đã khóa và dữ liệu sau mở lại. DesktopTest lấy component đang hiển thị, bật frame trên EDT, nhấn nút và gửi sự kiện qua entry point thật, dispose trong finally; khi host headless báo skipped. Cả bốn lớp dùng assertion thất bại để Maven trả mã lỗi; không chạm thư mục người chơi.

## Giai đoạn 5 — lưu trữ và lịch sử

GameFrame.begin gắn mỗi ván với một UUID và một GameService.Writer cho tài khoản. GameController.command gọi GameRun.execute. Sau lệnh có hiệu lực, changed chụp Archive, đưa persist vào hàng đợi SQLite tuần tự ngoài EDT. Cùng luồng đó phục vụ nút Lưu, về trang chủ và lưu trước đóng cửa sổ. Writer giữ revision cùng số lệnh đã commit. GameDao.write chỉ nối phần log mới, cập nhật metadata, eligibility và bản lưu trong cùng BEGIN IMMEDIATE. Hai cửa sổ cùng mở một ván sẽ phát hiện revision cũ. Khách dùng RAM, replay không gọi writer. Chưa triển khai trao thưởng.

Board.Snapshot v1 chứa cấu hình, seed, ô đầu, bitset layout mã Base64, mặt từng ô, flags, ô nổ, trạng thái và elapsedMs. Board.restore tính lại clue/bộ đếm và kiểm tra bất biến. Lần OPEN sinh layout lưu cả ảnh thật của lần mở đầu trong Move. GameRun.restore kiểm từng lệnh trên đồng hồ ảo, dựng lại hai stack và đối chiếu ảnh cuối trước khi tạo board sống. Khi thay đổi codec cần hỗ trợ đọc v1 và giữ layout thực tế. Schema vẫn user_version=1; cơ sở dữ liệu tài khoản hiện hữu không phải chuyển đổi.

GameFrame.library → LibraryPanel.fetch → GameService.list → GameDao.list lọc theo chủ tài khoản, mode, trạng thái và chuỗi tìm kiếm; mỗi trang 20 dòng. Chi tiết hiển thị kích thước, số mìn, thời gian, kết quả, mã ván và điều kiện hạng. Xóa bản lưu là một giao dịch kết thúc bỏ cuộc, vẫn giữ log và lịch sử. GameService.replay đọc Archive; LibraryPanel.playback dùng GameRun.Replay.seek, JSlider và Timer theo khoảng cách thời gian tương đối. Mở lại cùng bàn tạo UUID mới với lý do KNOWN_BOARD.

- **GameMode** tập trung quyền khách, undo và save theo chế độ. GameRun kiểm quyền trước khi áp lệnh; GameService loại ván thi khỏi resume.
- **GameRun** giữ Header, Board, clock, log Move, hai ArrayDeque và lý do mất hạng. Constructor nhận mode/độ khó/board và sinh UUID. execute(Command,row,col) trả boolean để controller chỉ ghi khi lệnh được áp dụng. Memento bất biến và stack tối đa 80. Ví dụ OPEN → UNDO → MARK bỏ nhánh REDO nhưng giữ đủ ba lệnh để xem lại. Archive là dữ liệu chuyển sang worker, Replay chỉ tái dựng phần đọc.
- **GameDao** có các hàm tĩnh trên JDBC của transaction hiện hành. read trả Loaded sau khi kiểm version, sequence, kind, timestamp và slot. write trả revision mới, list trả Entry gọn để phân trang. Lỗi SQL/JSON được chuyển tới service/view. Writer không đánh dấu commit khi SQLite rollback.
- **GameService** nhận Database và AccountService. activeId kiểm issuer/lock trong cùng connection. load trả Opened gồm GameRun và Writer cho đúng owner, discard kết thúc và bỏ slot, replay không ghi SQLite. Writer.save được tuần tự hóa theo đối tượng và khóa lạc quan ở DB giữa các writer khác nhau.
- **LibraryPanel** được GameFrame tạo với session, service và callback resume. fetch gắn token cho truy vấn để bỏ kết quả cũ; trình phát dừng timer khi rời màn. GameRunTest so trạng thái từng bước, GameServiceTest thử concurrency/rollback, DesktopTest dùng JFrame thật.

## Bản đồ đọc và sửa các lớp giai đoạn 5–6

Đường dẫn sản xuất lấy gốc `src/main/java/com/minefield/`, đường dẫn test lấy gốc `src/test/java/com/minefield/`. Ví dụ `engine/solver/Observation.java` thuộc package `com.minefield.engine.solver`. Các lớp test có constructor mặc định do JUnit gọi; DB thử do @TempDir cấp. Các mục trước giải thích các lớp nền đã có từ giai đoạn 1–4.

| File / trách nhiệm | Dữ liệu, khởi tạo và API | Điểm gọi, hành vi lỗi, cách kiểm và mở rộng |
|---|---|---|
| engine/Board.java — quyền sở hữu layout | Snapshot là record bất biến v1. snapshot() xuất mảng bit thực, covers, first và elapsed. restore(snapshot, clock) tái tính clue/đếm ô, từ chối ảnh sai. observe() chỉ xuất ô quan sát được. restartSame() sao chép layout/clue và mở ô đầu. | GameRun dùng restore khi undo/load, SolverPanel dùng observe. BoardTest và GameRunTest kiểm biên/round-trip. Mở rộng loại ô cần phiên bản codec mới. |
| engine/GameMode.java — chính sách lệnh | Enum gồm sáu chế độ đã chạy. guestAllowed, undoAllowed, timedCompetition trả boolean. | GameFrame lọc lựa chọn, GameRun chặn lệnh, GameService chặn tiếp tục ván thi. Ví dụ guest được Training, Undo miễn phí chỉ Custom/Training. Kiểm bằng ChallengesTest và DesktopTest. Mode Adventure cần định nghĩa giao dịch vật phẩm riêng. |
| engine/GameRun.java — vòng đời của lượt | Constructor nhận mode, difficulty, Board, known, day, limitMs. Header giữ UUID/ảnh gốc. Move chứa lệnh, tọa độ, thời điểm, ảnh mở đầu nếu có. Archive sao chép danh sách. execute trả boolean; hai deque chứa tối đa 80 ảnh/nhánh. | Controller và Challenges gọi execute; DAO chỉ mã hóa Archive. restore tái dựng lệnh với clock ảo rồi tạo ván sống. Replay.seek trả Board tại cursor; chuỗi lỗi ném IllegalArgumentException. GameRunTest kiểm OPEN → UNDO → nhánh mới, rank và từng cursor. Giữ rankReason ngoài ảnh khi thêm lệnh. |
| controller/GameController.java — chuyển thao tác | Constructor nhận GameRun và callback changed; constructor BoardConfig dùng cho đường gọi bàn cổ điển. act ánh xạ thao tác UI, command(kind,r,c) trả kết quả engine. | BoardCanvas/GameFrame/SolverPanel gọi controller; chỉ callback nếu lệnh được áp dụng. Ví dụ nhấn F trên ô ẩn ghi một MARK. DesktopTest đi qua phím thật của component. |
| dao/GameDao.java — ánh xạ JDBC/JSON | Tiện ích constructor private. Stored chứa revision/header/last/PID; Entry là dòng danh sách; Loaded mang archive và revision. write(c,owner,archive,expected,written,keepSlot,official) trả revision. read(c,owner,id,slot) kiểm cả version/seq và phần lặp giữa slot và journal. | GameService cấp Connection. SQL tham số hóa, ghi batch, trách nhiệm commit ở service. Sai owner, format hay xung đột revision thành SQLException. GameServiceTest ép lỗi giữa batch để kiểm rollback. Khi thêm payload giữ parser cho dữ liệu cũ. |
| service/AccountService.java — xác thực owner | games() nối đúng Database/AccountService. activeId(connection,session) trả id sau khi đối chiếu issuer, trạng thái và kiểm user bằng kết nối hiện hành. | GameService.transaction gọi trong cùng transaction nên khóa tài khoản sau login vẫn chặn lưu/đọc. AccountServiceTest và GameServiceTest thử khóa và phiên sai. |
| service/GameService.java — giao dịch ván | Constructor nhận Database, AccountService. Writer giữ session/id/revision/written và cập nhật sau commit. load trả Opened(game,writer), replay trả Archive, list trả Entry, discard đóng ván. daily nhận Clock, preset; streak trả số ngày. recoverInterrupted trả số lượt thi đã khép. | GameFrame/LibraryPanel gọi ngoài EDT. transaction thực hiện xác thực, commit/rollback. Hai writer có cùng revision chỉ một writer cập nhật được. Hai lần Daily cùng ngày dành một lượt chính thức cho mỗi tài khoản. Dùng GameServiceTest khi sửa SQL hoặc chính sách slot. |
| view/GameFrame.java — điều phối cửa sổ | Constructor nhận preset, bundle, AccountService, needsAdmin. CardLayout, controller, writer, io, timer, generator, solver giữ vòng đời màn. start chọn nhánh; begin lắp ván; persist chụp archive; refresh cập nhật HUD/kết quả; leaveGame xử lý thoát. | Main tạo trên EDT. Nút No Guess → generate → Challenges.generate rồi kiểm worker còn hiệu lực. Lỗi nhập cấu hình/thời gian/SQL có phản hồi. DesktopTest đi từ đăng nhập đến ván, lưu, khởi động lại và replay. Khi thêm màn cập nhật stopWorkers và xử lý cửa sổ đóng. |
| view/AccountPanel.java — vòng đời xác thực | Constructor nhận service, cấu hình admin, bundle, callback. Session chỉ ở RAM, cancelPending hủy tác vụ UI khi đóng. Worker thực hiện đăng nhập và đổi hồ sơ. | GameFrame.windowClosed chốt các lần ghi xong trước logout. DesktopTest dùng Main trong hai JVM để kiểm người chơi phải đăng nhập lại. |
| view/BoardCanvas.java — hai cách vẽ | Khởi tạo bằng GameController cho bàn đang chơi hoặc Supplier<Board> cho replay. analysis nhận Result và ô cần nhấn mạnh. paintComponent vẽ clue/cờ, xác suất và chọn ô; zoom điều chỉnh kích thước. | Các thao tác chuột/phím đi qua controller khi chơi. Canvas Replay chỉ lấy trạng thái từ con trỏ. Kiểm Swing bằng ảnh và thao tác; khi thêm overlay luôn lấy dữ liệu quan sát. |
| view/LibraryPanel.java — thư viện của tài khoản | Constructor nhận frame, service, session, bundle, loại danh sách, callback về/tiếp tục và tên hiển thị. rows giữ Entry; request ngăn tải cũ ghi đè trang mới. fetch gọi list, playback dùng slider/timer và Replay. | Các nút Chi tiết/Tiếp tục/Xóa/Replay sử dụng dòng đang chọn. Ví dụ tua về bước 1 dựng lại ảnh sau OPEN. Seek quá 32 bước chạy worker. stop hủy việc còn chờ. DesktopTest thử thư viện thực. |
| engine/solver/Observation.java — biên dữ liệu công khai | Constructor(rows,cols,mines,cells) kiểm giới hạn và mã ô, clone mảng. cell(i), rows(), cols(), size(), mines() chỉ đọc số nguyên. | Board.observe tạo DTO, Solver/ModelCounter không thấy Board. SolverTest thay đổi mảng gốc sau constructor và kiểm kết quả giữ nguyên. Mọi đặc tính Adventure muốn đưa vào đây phải là dữ kiện quan sát được. |
| engine/solver/Solver.java — bằng chứng và rủi ro | Constructor private nhận Observation và Budget. analyze(obs,limits,full,cancel) trả Result với Map theo ô, contradiction/flagConflict/limited. Eq giữ BitSet và witness. Finding giữ proof, probability, reason, witness/other; Result.next chọn bước. | SolverPanel và Challenges.verify gọi. solve giảm ràng buộc, thử Basic/Subset rồi gọi ModelCounter. Conflict → kết quả vô nghiệm; Limit → phần chứng minh sẵn và mật độ ước lượng; hủy truyền CancellationException. SolverTest kiểm mỗi nhánh. |
| engine/solver/ModelCounter.java — đếm cấu hình | Constructor private. count(unknown,remaining,equations,budget) trả cặp BigInteger [số nghiệm có mìn, tổng] cho từng ô. Group chứa histogram và số nghiệm có mìn từng biến. DFS giữ need/left; multiply/weighted ghép cụm và ô ngoài. | Chỉ Solver/package test gọi. Không đủ nghiệm → Conflict; cụm lớn hoặc vượt thời gian/nút → Limit. Khi tối ưu thứ tự biến phải giữ kết quả so oracle ở SolverTest, nhất là ô ngoài biên. |
| engine/modes/Challenges.java — quy tắc nâng cao | Constructor private. daily(clock,preset) trả Daily(day,difficulty,config,start,version); lesson() trả bàn bài học mới; timeLimit(code) trả ms hoặc báo mã sai; generate trả config chứng nhận hoặc null; verify trả boolean; perform áp Finding vào GameRun. | GameFrame/Service/SolverPanel gọi. Không dùng JDBC hay Swing. Ví dụ bàn đối xứng không chứng nhận, luyện tập được bật đoán. ChallengesTest phát lại độc lập 8 seed, kiểm hạn, giao ngày và bài chord. Thay bộ sinh Daily cần version mới. |
| view/SolverPanel.java — tương tác với bộ giải | Constructor nhận controller, canvas, bundle, callback. Worker chứa Result, Timer một lần đặt nhịp và speed tính bằng ms. analyze(apply) chạy ngoài EDT, done kiểm revision rồi đưa bằng chứng lên UI; invalidateAnalysis dừng khi tay người chơi đổi bàn. | GameFrame tạo cho mode phù hợp. Training thêm nút thao tác, người dùng chủ động bật cho đoán. Lỗi thực thi hiện thông báo, hủy không áp bước tiếp. DesktopTest cho auto giải tới WON rồi Undo. |

### Kiểm thử và ví dụ thực thi

| File thử | Dữ liệu và API đi qua | Cách dùng khi sửa |
|---|---|---|
| engine/GameRunTest.java | Chụp/khôi phục bàn, so replay nhiều cursor, Undo/Redo và giới hạn deque, ảnh lỗi và điều kiện hạng. | Thay encoder hay engine cần so toàn Snapshot với thời gian đã cố định. |
| service/GameServiceTest.java | Mở DB tạm với hai tài khoản, writer cạnh tranh, lỗi khi nối journal và JSON sai. Chạy cả Daily bằng Clock cố định. | Kiểm số hàng sau rollback, dữ liệu chủ khác không lộ, lượt Daily đồng thời chỉ một official cho cùng chủ. |
| engine/solver/SolverTest.java | Constructor Observation nhỏ tạo phương trình bão hòa, subset, cụm rời, vô nghiệm. Oracle thử mọi bố trí nhỏ thỏa clue và đếm tử/mẫu độc lập. | So xác suất/giá trị proof ở từng ô. Dùng ngân sách thấp để ép nhánh ước lượng/hủy. |
| engine/ChallengesTest.java | Config thử có góc/tâm, 2×2 mơ hồ, ván hết hạn và thắng, thời điểm đổi ngày và tương tác bài học. | Tách kiểm sinh khỏi giải chứng nhận; test dùng Result.next(false) từng nước, không đọc layout. |
| view/DesktopTest.java | Tạo JFrame thật trên EDT, tìm component đang hiện và thực thi điều khiển Swing. Ca khởi động lại chạy Main ở hai process cùng DB tạm; ba ảnh có thể xuất qua minefield.screenDir. | Chạy trên desktop để cả sáu ca thực thi. Log tiến trình con và exit code giúp phân biệt sai giao diện với lỗi khởi động. |

Ví dụ lần nhấp đầu khi chơi Classic đã đăng nhập đi qua BoardCanvas → GameController → GameRun → Board. Lần nhấp sinh ảnh opening, đoạn journal và ảnh cuối được đưa cho Writer ngoài EDT. Khi bấm Replay, LibraryPanel đọc cùng UUID và cấp Board từ Replay.seek cho một canvas mới. Không có writer trên nhánh phát lại.

## API và file tích hợp 7A

| File và bên gọi | Hợp đồng dữ liệu, tác động, lỗi và phép kiểm |
|---|---|
| adventure/AdventureLevel.java — GameFrame và Engine | Record nhận kích thước, danh sách hàng, mục tiêu, HP/giờ/lượt và metadata. Constructor sao chép collections. catalog() đọc classpath, decode(JsonElement,Gson) kiểm kiểu rồi check(). step(cell,Direction) trả −1 ở biên. IllegalArgumentException nêu dữ liệu sai. AdventureTest kiểm cấu hình hỏng. |
| adventure/AdventureMap.java — Engine và Validator | Constructor nhận level hợp lệ, tính byte clue và gán bit cho vật thể. initial() trả Mission ở spawn. enter(Mission,Direction) trả Mission mới hoặc null. meets/complete nhận số bước/HP/giờ, trả boolean. Không chạm UI/DB. Test đồ thị khóa và bước cuối. |
| adventure/AdventureEngine.java — AdventurePanel, Service, Validator | Constructor nhận layout thật. act(action,direction,at) và advance(at) trả có phát sinh lệnh hay không. observe trả Cell đã lọc, result trả thông tin thắng/thua và mục tiêu. archive chụp log bất biến, restore kiểm sự kiện và snapshot rồi trả engine mới. Snapshot sai gây IllegalArgumentException chuyển thành SQLException ở Service. AdventureTest có cả khôi phục và journal sai. |
| adventure/LevelValidator.java — worker và test | Constructor private. validate(level,inference,states,millis,cancel) trả Report; Node và Budget chỉ tồn tại trong một lần chạy. Báo cả đường đi, mục tiêu, thời gian và số trạng thái. INVALID/INCONCLUSIVE không đi tiếp vào card chơi. AdventureTest đối chứng các trường hợp bí đường, hết ngân sách và chứng cứ chỉ bằng quan sát. |
| dao/AdventureDao.java — GameService | Constructor private. write(Connection,owner,id,archive,expected,written) ghi dưới khóa transaction của caller. read(Connection,owner,id,slot) trả Loaded gồm revision và archive để phát lại ngoài giao dịch. Lỗi SQL/hình dạng sai không tạo slot nửa chừng. GameServiceTest kiểm rollback và revision. |
| view/AdventurePanel.java — GameFrame | Constructor nhận GameFrame, bundle, AdventureOpened hoặc Archive cùng callback home/restart. Một timer cập nhật giờ hoặc playback. Surface chuyển chuột/phím thành Action và vẽ từ Cell. save(after) chuyển archive tới executor I/O, stop() dừng timer. DesktopTest đi qua cả cửa sổ sống và bản phát lại. |
| GameService, GameDao, GameMode, GameRun | start/load/replay/discardAdventure xác thực activeId cùng Connection. AdventureWriter chỉ cập nhật revision sau commit. GameDao.list đọc hai kiểu metadata để bảng lịch sử hiện đúng kích thước. GameMode thêm ADVENTURE cho tài khoản, GameRun.Header từ chối dùng codec Classic cho mode này. Kiểm bằng GameServiceTest và hồi quy GameRunTest. |
| GameFrame, LibraryPanel, hai bundle messages | GameFrame.selectAdventure tải catalog ngoài EDT, prepareAdventure hủy worker khi điều hướng. showAdventure lắp card chơi/xem. LibraryPanel phân luồng theo mode cho Tiếp tục/Xóa/Replay. Bundle chứa khóa điều khiển, chương, trạng thái, sự kiện, lý do và mục tiêu VI/EN. Kiểm vòng đời bằng DesktopTest. |
| levels.json, AdventureTest, GameServiceTest, DesktopTest, adventure.png | Catalog và test dùng tọa độ hàng trước cột. Ảnh từ Surface thật tại chương 4. Test đọc classpath hoặc @TempDir. Đổi ví dụ phải so đường chứng minh và cập nhật bảng kết quả. |
| pom.xml, scripts/package-windows.ps1, THIRD_PARTY_NOTICES.md | Maven và jpackage cùng phiên bản 0.3.0. Script nhận Destination, cần JAR cùng lib, dừng khi đích bundle đã tồn tại. Notices mô tả nguồn layout và thư viện. Kiểm file trong app và runtime/legal trước phân phối. |

Đối với README, PROJECT_STATUS, CHANGELOG và các trang nghiệp vụ/kiểm thử, vị trí cùng mục đích được liệt kê trong file-index. [Chuỗi 14 lời gọi, pseudocode và sequence diagram](adventure-engine.md).

## Campaign 7B.1

| File / API | Đầu vào, đầu ra và trách nhiệm |
|---|---|
| adventure/campaign.json, Campaign.route() | Mỗi mục có slot (1–30) và key tham chiếu levels.json. Đọc UTF-8 trên classpath, ghép key với AdventureLevel.catalog, kiểm thứ tự, chương, trùng/thiếu và slot đầu. Trả List<Stage> bất biến. Không sửa layout hay định danh snapshot. |
| Campaign.Progress, Campaign.stars(level,result) | Progress chứa Stage, quyền mở, số lần chơi/thắng, sao, bestMs/bestMoves nullable, thời điểm thắng đầu và UUID slot còn lưu. stars trả 0 khi chưa thắng, 1 khi thiếu mục tiêu phụ, 2 khi đủ mục tiêu phụ và thiếu tiêu chí sao, 3 khi đạt cả hai nhóm. Nhóm trống được coi là đã thỏa. |
| database/Database.java, V002__campaign.sql | initialize áp V002 sau V001 trong giao dịch migration. Bốn ALTER TABLE bảo toàn dòng hiện có. Lỗi SQL rollback. DatabaseTest kiểm schema mới và cơ chế rollback, CampaignTest mở DB V001 chứa ván thật trước khi gọi initialize. |
| dao/CampaignDao.java | prepare(c,owner,route) tạo bản chiếu của catalog, cấp quyền màn đầu. list trả Progress theo thứ tự manifest và bản lưu gần nhất từng màn. begin kiểm unlocked dưới khóa ghi, tăng attempts rồi liên kết session với phiên bản level. finish đánh dấu UUID chỉ một lần, cập nhật wins, MIN thời gian/lượt, MAX sao, first_win_at và unlock phần tử kế tuyến. Lỗi ghi truyền về GameService.transaction để rollback. |
| service/GameService.java, dao/AdventureDao.java | campaign(session) trả bản đồ sau activeId. startAdventure kiểm layout bằng cấu hình chính thức rồi tạo phiên và gọi begin trong một transaction. AdventureWriter.save xác minh journal chiến thắng qua AdventureEngine.restore, ghi snapshot/moves và kết quả trong cùng transaction. AdventureDao.Loaded mang cờ campaign lấy từ level_id để load đúng chính sách. Ván 7A có NULL tiếp tục theo archive cũ. Replay đọc riêng. |
| view/CampaignPanel.java | Constructor nhận danh sách Progress, ResourceBundle và callback bắt đầu/mở lại/quay về. MapView.paintComponent vẽ tuyến năm chương và biểu tượng địa hình theo Java 2D. Chọn điểm trên bản đồ hoặc combo đổi chương. refreshWorld hiện sáu vị trí, refreshSelection cập nhật kỷ lục và quyền bấm. Nút tiếp tục xét bản lưu trước, rồi màn mở chưa thắng. |
| view/GameFrame.java, view/AdventurePanel.java, messages*.properties | selectAdventure → GameService.campaign trên executor → lắp card trên EDT. prepareAdventure giữ validator hiện có rồi gọi startAdventure. Nút bản đồ chờ save hoàn tất rồi tải lại tiến trình. refresh hiện số sao của lượt thắng Campaign. Hai bundle cung cấp nhãn Việt/Anh. |
| CampaignTest, GameServiceTest, DatabaseTest, DesktopTest | Fixture SQLite tạm kiểm phiên legacy, quyền, rollback, record. Test desktop chọn các mục khóa/chưa có, chơi thắng qua năm chương, trở lại bản đồ và đối chiếu số màn xong. |
| pom.xml, scripts/package-windows.ps1 | Nhận diện mã nguồn 0.3.1-SNAPSHOT, version số cho lần chạy script đóng gói mới là 0.3.1. Hiện vật Windows 0.3.0 vẫn ở target/app-image. |

Sau đăng nhập, UI lấy lại trạng thái từ SQLite theo user_id. Khi chọn chương, UI chỉ thay lựa chọn và các dòng màn. Khi chọn bắt đầu, Service xác thực lại tài khoản, nội dung và quyền ngay cả khi caller bỏ qua nút. Với một ván đang lưu, loadAdventure kiểm chủ và snapshot. Khi thắng, Service commit kết quả trước khi bản đồ mới đọc tiến trình. Các tài liệu bị ảnh hưởng cùng danh sách file thực tế nằm trong [bàn giao](../PROJECT_STATUS.md).

## Campaign 0.4.0

| Thành phần | Hợp đồng và luồng gọi cần giữ khi sửa |
|---|---|
| com.minefield.adventure.Campaign | Lớp tiện ích có constructor private. route() đọc Link(slot,key), so từng world và khóa với AdventureLevel.catalog, trả List bất biến đúng 30 phần tử hoặc báo cấu hình lỗi. stars(level,result) trả 0–3. Progress chứa bản ghi riêng theo tài khoản. Completion có constructor record, UUID, slot, Result, sao đạt/tăng, cờ lần đầu/chương/cuối, kỷ lục trước/sau, nextKey. |
| com.minefield.adventure.LevelValidator | validate(level,stage,states,millis,cancel) và threeStars(level,states,millis,cancel) chuyển vào search, dùng chung AdventureMap.enter/meets. Report chứa verdict, reason, visited, millis, path. C4 gọi observedStep bằng rows/cols/cell/held, ảnh Cell[], BitSet đã đi và mục tiêu còn thiếu. Bước hụt chứng cứ trả I. |
| com.minefield.dao.CampaignDao | Lớp tĩnh dùng Connection có transaction từ GameService. prepare(c,owner,route) đồng bộ bảng chiếu và quyền đầu. list trả List Progress, begin tăng attempts và gắn edition vào session. requireUnlocked kiểm hàng quyền theo user_id, level_key. finish(c,owner,session,level,result) trả Completion, trả lại JSON cũ khi retry. SQL lỗi truyền tới transaction để rollback. |
| com.minefield.dao.AdventureDao | Loaded(archive,revision,campaign,linked) phân biệt ván 7A tự do, phiên thử liên kết level_id và phiên chính thức. read(c,owner,id,slot) xác minh snapshot, revision và thứ tự journal. write nhận archive, revision mong đợi và số lệnh đã ghi. Lỗi mã hóa hoặc tranh revision được báo về Service. |
| com.minefield.database.Database | initialize() chạy danh sách MIGRATIONS tăng dần dưới BEGIN IMMEDIATE. V003 không tạo bảng. Tiền tố trial dùng ký tự ngoài miền id JSON. DatabaseTest và CampaignTest kiểm rollback và mở lại file thật trong thư mục tạm. |
| com.minefield.service.GameService | startAdventure(session,level) xác nhận cấu hình, quyền và trả AdventureOpened(game,writer). loadAdventure xác thực chủ, quyền của phiên có level_id và phục hồi bằng layout nhúng. AdventureWriter.save(archive) đối chiếu tiền tố đã commit, tái lập ván thắng, trả Completion sau commit hoặc null cho phiên chưa có kết quả chính thức. replayAdventure chỉ đọc. |
| com.minefield.view.GameFrame | selectAdventure lấy Progress ngoài EDT. prepareAdventure dùng SwingWorker trước khi startAdventure. showAdventure truyền callback điều hướng, chơi lại, lưu rồi về map và mở nextKey đã được Service xác nhận. |
| com.minefield.view.CampaignPanel | Constructor nhận List Progress, ResourceBundle, callback start/load/back. refreshWorld liệt kê sáu màn và số hoàn thành, refreshSelection xuất tiêu chí và kỷ lục, chặn nút theo quyền. JTextArea ngắt dòng trong JScrollPane. GameFrame nạp lại panel sau khi commit. |
| com.minefield.view.AdventurePanel | Constructor nhận frame, bundle, ván sống hoặc replay và callback điều hướng. action nhận Action/Direction, tick cập nhật giờ. persist gửi Archive trên hàng đợi I/O, refresh dùng Result và Completion để hiện lời chúc, nút kế và kỷ lục. stop dừng timer khi tháo card. Khi phát lại không có writer. |
| Tài nguyên và công cụ | levels.json dùng định dạng AdventureLevel v1, campaign.json nối slot/key duy nhất. Hai bundle cung cấp briefing theo id. V003 SQL chỉ chạy một lần sau V002. Maven và script Windows đặt cùng version 0.4.0. [Dữ liệu và tác động từng màn](level-design.md). |
| Kiểm thử | AdventureTest phát lại đường validator bằng Engine. CampaignTest gọi Service trên SQLite cho retry, upgrade và 90 sao. DatabaseTest kiểm V003 và giao dịch lỗi. DesktopTest kích hoạt form thật và key binding, dùng DB tạm và hai JVM cho save/replay. |

Khi sửa luồng kết thúc, đưa lỗi SQL đến GameFrame.task để log và báo cho người chơi. Biên nhận, ảnh UI và việc cấp quyền kế tiếp phải phản ánh cùng transaction. [Danh sách file và mục đích](file-index.md) · [15 bước sửa dữ liệu](development-guide.md).

## Shop và Gold 8A.1

| File, package và lớp | Thuộc tính, API và nơi gọi |
|---|---|
| dao/EconomyDao.java · com.minefield.dao.EconomyDao | Constructor private, DAO tĩnh. Item(code,name,kind,effectJson,price,active,owned), Purchase(UUID,code,quantity,unitPrice), Entry(reward,id,itemName,code,quantity,goldDelta,createdAt) dùng record bất biến. balance/items/history nhận Connection và owner do Service xác thực, trả dữ liệu dùng chung ở Swing. previous nhận UUID để đọc mua đã commit. debit nhận tổng chi, recordPurchase cập nhật kho và ledger, grant nhận khoản Gold của sự kiện nội bộ. SQL lỗi truyền về Service. |
| service/ShopService.java · com.minefield.service.ShopService | Constructor package-private nhận AccountService qua shop(). balance(session) trả long, overview(session) trả Gold và List Item, buy(session,Purchase) trả Overview sau commit, history(session,page) trả Ledger có hasNext. Kiểm lại giá, trạng thái bán, giới hạn số lượng, quyền và UUID dưới khóa ghi. Hai hook boardVictory/adventureVictory do GameService gọi khi commit. Không có API cho View tự cộng Gold. |
| service/AccountService.java, service/GameService.java | AccountService(Database) giữ nguồn xác thực. transaction(session,write,AccountWork) xác thực, chạy callback có owner, commit hoặc rollback. GameService dùng chung giao thức này. Writer.save và AdventureWriter.save lấy kết quả từ Engine, nối journal rồi trao Gold nếu đủ điều kiện. daily xử lý cả trường hợp thắng ngay ở bước mở đầu. load/replay dùng codec và quyền hiện có. |
| dao/GameDao.java, dao/CampaignDao.java | GameDao.write đánh dấu phiên mới gold_eligible, CampaignDao.begin đánh dấu phiên Adventure chính thức mới. Hai DAO chỉ ghi điều kiện phiên và biên nhận, trao Gold qua hook trong tầng Service. |
| view/ShopPanel.java · com.minefield.view.ShopPanel | Constructor nhận GameFrame, bundle, ShopService, Session và callback quay lại. open(Section) chọn danh mục, kho hoặc ledger. filter() đọc locale, loại, text. confirm() tạo Purchase và xác nhận thật. request() gọi I/O của GameFrame, applyOverview() vẽ dữ liệu đã commit. ItemIcon là Icon vẽ theo Kind bằng Graphics2D. Lỗi nghiệp vụ dùng ResourceBundle. |
| view/GameFrame.java, view/AccountPanel.java | GameFrame giữ nút Shop/Inventory và homeGold, openShop nối card vào layout. task(operation,done,failed) chuyển callback sang EDT. chooseMode đọc số dư. AccountPanel.refreshProfile nạp lại hồ sơ qua SwingWorker khi điều hướng về từ trang chủ. |
| database/Database.java, V004__shop.sql | initialize thêm V004 vào chuỗi migration. SQL giữ dữ liệu V003, nạp item và giá có điều kiện, thêm cột game_sessions và chỉ mục lịch sử. Hai bundle khóa shop.* cung cấp tên, mô tả, nhãn, câu xác nhận và lỗi. |
| service/ShopServiceTest.java, view/DesktopTest.java, database/DatabaseTest.java | Kiểm SQLite tạm, nhiều writer, migration cũ, giữ số dư, gắn kết Gold với ván thật và UI từ đăng nhập tới mua. Khi sửa schema hãy chạy cả ba nhóm cùng hồi quy GameServiceTest và CampaignTest. |

```mermaid
sequenceDiagram
    actor Player as Người chơi
    participant Panel as ShopPanel
    participant Shop as ShopService
    participant Auth as AccountService
    participant Dao as EconomyDao
    Player->>Panel: Xác nhận số lượng và tổng giá
    Panel->>Shop: buy(session, Purchase)
    Shop->>Auth: transaction(write=true)
    Auth->>Auth: BEGIN IMMEDIATE và activeId
    Shop->>Dao: Kiểm UUID, giá, tồn kho và số dư
    Shop->>Dao: Debit, cập nhật kho, ghi ledger
    alt Mọi bước thành công
        Auth-->>Panel: COMMIT và Overview
        Panel-->>Player: Số dư và số lượng mới
    else Lỗi
        Auth-->>Panel: ROLLBACK và lỗi phù hợp
    end
```

Trong nhánh thưởng, GameService ghi trạng thái và nhật ký trước khi ShopService kiểm cờ và gọi grant. Điều kiện duy nhất của sự kiện bảo vệ credit qua retry và qua nhiều cửa sổ. Để tích hợp tiêu hao, đọc [hợp đồng giao dịch ở tài liệu CSDL](database-design.md#hợp-đồng-tiêu-hao-cho-8a2).

## Bình hồi phục 8A.2a

| Thành phần | API và trách nhiệm |
|---|---|
| com.minefield.adventure.AdventureEngine | Constructor nhận AdventureLevel. ItemRequest có UUID phiên/sự kiện, Item, cell, revision. ItemUse mang ba trường cần cho Replay. canHeal(long) và useItem(ItemUse,long) trả boolean, không truy cập JDBC. useItem thêm UUID vào tập usedItems, tăng HP, tạo Turn và ghi số hỗ trợ trong Snapshot/Result. restore(Archive) tạo lại Engine từ luật và kiểm ảnh cuối. |
| com.minefield.dao.AdventureDao | DAO tĩnh. write(Connection,owner,id,Archive,expected,written) lưu revision và nối Turn mới. read(...,slot) trả Loaded, nhận metadata v1/v2, kiểm vị trí log và snapshot. Hiệu ứng hồi phục do Engine kiểm khi Service gọi restore. |
| com.minefield.dao.EconomyDao | quantity(c,owner,code) trả long, mặc định 0. consumeOne(c,owner,code) trả có giảm được hay không. itemUsage(c,owner,session,eventId) đọc ItemUsage, recordUsage(...) dùng khóa id toàn cục. Cả hai thao tác ghi chạy cùng kết nối với AdventureDao. |
| com.minefield.service.GameService.AdventureWriter | itemRequest(Item,UUID,int) chụp revision đã lưu. itemQuantity(Item) đọc kho theo session đang hoạt động. useItem(ItemRequest,Archive,long) xác minh ván, dựng Engine mới, dùng bình và trả ItemUsed(game,owned,completion) sau commit. Từ chối journal vênh, UUID xung đột và thao tác sai luật. save(Archive) chỉ chấp nhận lệnh vật phẩm đã có trong tiền tố commit. |
| com.minefield.view.AdventurePanel | Constructor ván sống dựng dòng Bình hồi phục và nút dùng. addNotify nạp kho, heal chạy task trên hàng đợi I/O, finishItem đổi Engine trên EDT sau commit và refreshPotion hiển thị số lượng. Cờ itemPending chặn đi, lưu và gửi lặp cho đến callback. save chờ giao dịch nếu đóng cửa sổ. Replay chỉ hiện hiệu ứng. |
| com.minefield.view.ShopPanel và hai bundle | Dòng chi tiết bình nêu hiệu ứng thực, vật phẩm khác mô tả dự kiến. Khóa adv.item.* và adv.event.HEALED cung cấp nút, trạng thái và lỗi VI/EN. |
| AdventureItemTest, AdventureTest và DesktopTest | Kiểm quyền owner/lock, v1/v2, UUID, HP và trần, rollback kết nối, tranh bình cuối, Save/Load và nút dùng/Replay trong cửa sổ thật. |

```mermaid
sequenceDiagram
    participant V as AdventurePanel trên EDT
    participant S as AdventureWriter trên I/O
    participant E as Engine phục hồi từ SQLite
    participant D as SQLite
    V->>S: UUID, archive hiện tại và thời điểm
    S->>D: BEGIN IMMEDIATE, owner, revision, tra UUID
    S->>E: Tính hiệu ứng hồi 1 HP
    S->>D: Giảm kho, usage, journal, snapshot
    alt Thành công
        D-->>S: COMMIT
        S-->>V: Engine mới và số lượng
    else Lỗi
        D-->>S: ROLLBACK
        S-->>V: Giữ trạng thái RAM và hiện lỗi
    end
```

Khi thêm vật phẩm khác, giữ quyền truy cập kho ở tầng Service/DAO và ghi mọi dữ liệu cần để tái hiện hiệu ứng trong Turn trước khi đưa vào Snapshot.

## Vật phẩm và trang bị 0.5.0

| Lớp | Tham số, kết quả và nơi sử dụng |
|---|---|
| com.minefield.adventure.AdventureEngine | Constructor nhận AdventureLevel. canRequest(Item,long) trả điều kiện công khai, useItem(ItemUse,long) áp hiệu ứng và trả boolean. findTarget(Item) kiểm tối đa bốn ô kề, rememberGameplay và undoGameplay giữ một Gameplay của nước đi/cờ. timeLimitMillis(), shieldActive() và observe(cell) phục vụ AdventurePanel. Snapshot v3 và Result.itemsUsed do Engine dựng từ journal. |
| com.minefield.dao.AdventureDao | read/write nhận Connection, owner, id và revision. Archive v1–v3 đọc qua Stored và từng Turn. Snapshot/mode/sequence sai trả SQLException. |
| com.minefield.dao.EconomyDao | Item có trường equipped, items(c,owner) lấy từ slot trên kho. equipment(c,owner,item,equip) cập nhật slot duy nhất. quantity/consumeOne/itemUsage/recordUsage dùng chung transaction AdventureWriter. |
| com.minefield.service.GameService | AdventureWriter.itemQuantities() trả Map<Item,Long>. useItem(ItemRequest,Archive,long) trả ItemUsed sau commit. Dùng cùng đường ghi cho mọi vật phẩm. Nếu retry UUID hợp lệ thì đọc kết quả đã lưu, nếu request vênh thì rollback. |
| com.minefield.service.ShopService | equip(session,code,boolean) xác thực và kiểm ownership, loại trang trí, trả Overview mới. Không thay đổi số lượng hoặc Gold. |
| com.minefield.view.GameFrame và ShopPanel | applyAppearance(Overview) đọc hai slot sau đăng nhập/mua/trang bị. accent(JLabel) thêm màu hoàng hôn theo nền sáng/tối. ShopPanel.equipSelected() lấy lựa chọn và gửi qua I/O, refreshSelection hiển thị trang bị hoặc tháo. |
| com.minefield.view.AdventurePanel | useItem(Item) gửi thao tác với UUID và ảnh hiện có. refreshItems hiển thị từng tồn kho và lý do tắt nút. finishItem mở lại điều khiển và xử lý yêu cầu lưu sau commit. Surface.paintComponent hiển thị dấu mìn xác nhận và áo choàng kiểm lâm. |
| Kiểm thử, tài nguyên và đóng gói | AdventureTest, AdventureItemTest, DesktopTest kiểm luật và tích hợp. messages.properties và messages_en.properties chứa thông báo và điều kiện. pom.xml định phiên bản 0.5.0, package-windows.ps1 lấy phiên bản từ Maven và đặt app-image ở đích đã chọn. |

Khi thay đổi luật phát lại, tiếp tục thử mở Archive v1/v2 từ bản cũ. Khi thêm dữ liệu kinh tế, lấy số dư và kho từ DAO. Bảng hiệu ứng và thuật toán memento nằm ở [tài liệu Engine](adventure-engine.md#hiệu-ứng-và-archive-v3).

## Tiến trình 8B

Các đường dẫn Java dưới đây tương đối với `src/main/java/com/minefield/`. Định nghĩa và biên nhận là record bất biến, truyền từ DAO/Service tới View. API ghi trả kết quả sau khi `AccountService.transaction` đã commit. [Danh mục dữ liệu, số học, luồng và lỗi](progression-system.md).

| Đường dẫn | API, dữ liệu và ảnh hưởng |
|---|---|
| `engine/PlayerLevel.java` | Record có XP, cấp, XP trong cấp, lượng XP lên cấp và phần trăm. `from(long)` trả ảnh tiến trình và kiểm XP âm. `threshold(int)` trả ngưỡng hợp lệ. `titleKey()` trả khóa Bundle. `AccountDao.Profile.level()` và GUI dùng cùng công thức. Kiểm mọi mốc 2–50. |
| `dao/ProgressionDao.java` | Class tĩnh với constructor riêng. `Rule` kiểm metric, ngưỡng và số thưởng. `achievementMetrics(Connection,owner,level)` trả map theo enum từ lịch sử, Inventory và sổ thưởng. `missionMetrics(Connection,owner,start,end)` tổng hợp kết quả V005 theo khoảng. `recordResult/advance/claim/assign` dùng PreparedStatement và trả số dòng hoặc thành công; `achievements/missionHistory/rewards` dựng record đọc và phân trang. Giữ khóa owner và WHERE của trạng thái khi thêm câu SQL. |
| `service/ProgressionService.java` | Constructor nhận AccountService và Clock. `overview(Session)` trả cấp, sao, màn, ngày, danh sách thành tích và kỳ hiện tại. `boardResult/adventureResult` nhận Connection trước COMMIT, trả Change gồm Gold/XP thực cấp, cấp trước/sau và mục tiêu cập nhật. `claimAchievement(Session,code)` và `claimMission(Session,code,start)` từ chối trạng thái không khả dụng, trả biên nhận đã commit hoặc ném SQLException để rollback. |
| `dao/AccountDao.java` và `service/AccountService.java` | `Profile.level()` dùng PlayerLevel. Constructor AccountService tạo ProgressionService cùng Database, kiểm Session trước mọi truy vấn. Constructor Clock của package dùng cho JUnit; app dùng `Clock.systemUTC()` và đổi ngày sang múi giờ Việt Nam. |
| `dao/EconomyDao.java` | `grant(Connection,owner,event,gold,xp)` trả true khi chèn biên nhận và cộng an toàn. Trả false khi khóa đã tồn tại. SQL dùng giới hạn trước phép cộng Gold/XP. Ledger Shop vẫn chỉ liệt kê dòng Gold dương, card tiến trình đọc cả XP. |
| `service/GameService.java` | `Writer.save(Archive)` trả Change của lần ghi mới. `AdventureWriter.save(Archive)` giữ Completion của Campaign, bổ sung `progression()` cho Swing. `useItem(ItemRequest,Archive,time)` trả Engine sau commit, kho và thành tích vừa mở. Tất cả thay đổi revision/cache sau commit. Replay và Load giữ API đọc cũ. |
| `service/ShopService.java` | `buy/equip` đánh giá thành tích sau thay đổi thật và trả Overview có danh sách mới mở. `boardVictory/adventureVictory` trả Gold được ghi thực tế để kết quả hiển thị đúng số. |
| `database/Database.java` | `initialize()` thêm V005 vào danh sách Migration, rollback và giữ user_version khi thất bại. |
| `view/ProgressionPanel.java` | Constructor nhận GameFrame, ProgressionService, Session, ResourceBundle và hành động về nhà. `start/stop` quản lý timer chuyển kỳ và cờ callback. `refresh/loadHistory/claim` gửi task sang GameFrame, các bảng và thanh XP cập nhật trên EDT. |
| `view/GameFrame.java` | `refreshHome` nạp tiến trình và kinh tế, `openProgression` thêm card, `persist` cập nhật kết quả từ Change. Timer trang chủ dừng khi rời hoặc đóng cửa sổ. |
| `view/AccountPanel.java` | `readProfile(Session)` nạp profile và ảnh tiến trình bằng SwingWorker; showProfile hiển thị tổng XP, cấp, kết quả nhiệm vụ và thành tích. |
| `view/AdventurePanel.java` và `view/ShopPanel.java` | Kết quả Adventure đọc Change sau save/useItem. Cửa hàng và vật phẩm hiển thị tên thành tích vừa mở, phân loại Gold thủ công trong sổ. |
| `src/main/resources/database/V005__progression.sql` | Cột, chỉ mục và seed có JSON song ngữ. Sửa nội dung đã phát hành qua migration tiến tới, giữ định danh quyền thưởng cũ. |
| `src/main/resources/progression/xp.properties` | File classpath ánh xạ mode với năm mức khó và tỷ lệ các mốc Adventure. |
| `src/main/resources/i18n/messages*.properties` | Khóa nhãn, trạng thái, tiêu đề, thông báo, XP, thời hạn và tên nguồn thưởng. |
| `src/test/java/com/minefield/service/ProgressionServiceTest.java` | Fixture SQLite tạm, Clock đổi được, dữ liệu thật từ Engine, tranh ghi, rollback và mở lại DB. `ClaimProcess` kiểm hai phía COMMIT trong JVM con. |
| `src/test/java/com/minefield/database/DatabaseTest.java` | Ca schema kiểm V005 và giữ 23 bảng. |
| `src/test/java/com/minefield/service/ShopServiceTest.java` | Ca hồi quy thưởng Adventure kiểm thêm 175 XP và Gold, sổ, túi đồ tiếp tục theo luật cũ. |
| `src/test/java/com/minefield/view/DesktopTest.java` | Ca Swing song ngữ thao tác phím thật trên Adventure, đối chiếu thanh XP theo cấp và kiểm nhận thưởng qua bảng nhiệm vụ. |
| `pom.xml` | Bản 0.5.1-SNAPSHOT dùng JDK 17, plugin Maven và bộ phụ thuộc hiện có. |

## Thống kê và xếp hạng 9A

Đường dẫn Java bắt đầu tại `src/main/java/com/minefield/`. DAO nhận Connection và owner từ `AccountService.transaction`; record kết quả chỉ chứa giá trị hiển thị. Statement và ResultSet được đóng theo phạm vi gọi; `SQLException` chuyển tới worker Swing.

| Đường dẫn và package | Trách nhiệm, tham số, trả về và nối nghiệp vụ |
|---|---|
| `service/Analytics.java` | Lớp không khởi tạo. Filter lưu mode, preset, trạng thái, ngày, eligibility và bucket. Constructor kiểm khoảng; Totals tính phần trăm hoặc null. Dashboard, StageRecord, RankingPage và Rank cung cấp kết quả không đổi. |
| `dao/StatisticsDao.java` | DAO tĩnh. `dashboard(Connection,owner,Filter,today)` trả tổng hợp, mode, timeline, ledger và chương. `personal/stages` trả record có UUID. Phần xem ngoài hạng của `personal` gom thêm theo lý do loại để giữ nhóm chính thức riêng. `pending/saveProofs` làm việc theo lô, cập nhật chỉ khi No Guess còn chờ. |
| `dao/LeaderboardDao.java` | DAO tĩnh. `rank(Connection,owner,Ranking,size)` dùng ROW_NUMBER, RANK và CTE phân trang. Hàm tìm tên SQLite chuyển chữ thường qua Locale.ROOT, đăng ký trong phạm vi Connection và giải phóng sau truy vấn. |
| `service/StatisticsService.java` | Constructor nhận AccountService, Clock. `dashboard/records/stages/detail` nhận Session và bộ lọc hoặc UUID, trả ảnh cá nhân. `verifyNoGuess` đọc cấu hình theo lô, chạy Challenges.verify ngoài transaction ghi và lưu chứng nhận trong transaction ngắn. |
| `service/LeaderboardService.java` | Constructor nhận AccountService. `list(Session,Ranking)` kiểm nhóm mode/độ khó/ngày, chuẩn bị chứng nhận No Guess và gọi DAO theo chủ đã xác thực. |
| `service/AccountService.java` và `service/GameService.java` | AccountService cung cấp hai Service 9A dùng chung Database. `GameService.detail(Session,id)` dùng cùng quy tắc của báo cáo. Save/Replay vẫn dùng đường vào cũ. |
| `dao/GameDao.java` | `list/detail` đọc trạng thái và lý do của analytics_sessions và tạo Entry. Các truy vấn đọc archive và ghi snapshot dùng bảng cũ theo revision. |
| `database/Database.java` | Thêm V006 vào danh sách migration nguyên tử và tiếp tục đọc V005. |
| `view/AnalyticsPanel.java` | Constructor nhận service, session, từ điển, tên hiển thị và callback Replay/Quay lại. `start/tab, stop, refresh` quản lý bộ lọc, timer debounce và SwingWorker. render sau khi kiểm worker hiện hành; hiển thị lỗi truy vấn mà vẫn giữ điều hướng. |
| `view/StatisticsChart.java` | Constructor nhận nhãn rỗng và định dạng số. `display(Data)` nhận chuỗi số, nhãn, trục và kiểu cột/đường. `paintComponent` vẽ vùng nhìn, tooltip đọc giá trị từng bucket. |
| `view/GameFrame.java`, `view/AccountPanel.java`, `view/LibraryPanel.java` | GameFrame mở card từ trang chủ/hồ sơ sau hàng đợi lưu. AccountPanel truyền callback theo tab. LibraryPanel dùng chung mô tả đủ điều kiện và hỗ trợ nút Quay lại cho Replay mở từ kỷ lục. |
| `src/main/resources/database/V006__analytics.sql` | Mở rộng game_sessions, tạo view và hai index. Giữ các bảng thế hệ trước; rollback bằng Database.initialize. |
| `src/main/resources/i18n/messages*.properties` | Nhãn báo cáo, thứ hạng, Replay và lý do loại theo hai ngôn ngữ. |
| `src/test/java/com/minefield/service/AnalyticsServiceTest.java` | SQLite @TempDir và Clock cố định, kiểm phép tính, các nhóm, loại kết quả, migration và tải 20.000 phiên. |
| `src/test/java/com/minefield/database/DatabaseTest.java` và `src/test/java/com/minefield/view/DesktopTest.java` | Kiểm version 6 và Swing 9A với hai bundle, FlatLight/FlatDark, filter, refresh và Replay. Nghiệm thu 1920×1080 kết xuất trực tiếp card Swing từ JAR. |
| `pom.xml` | Đặt phiên bản 0.5.2-SNAPSHOT và dùng phụ thuộc Java 17 hiện có. |

[Mô hình dữ liệu và quy tắc](statistics-leaderboard.md).

## Quản trị 9B.1

Các đường dẫn Java bắt đầu ở `src/main/java/com/minefield/`. DTO quản trị chỉ có các trường thao tác và dữ liệu hiển thị. DAO chạy dưới cùng Connection và quyền của AdminService.

| Đường dẫn | API, đầu vào, đầu ra và cách xử lý |
|---|---|
| `service/Admin.java` | Lớp không khởi tạo. Range kiểm quan hệ ngày, các filter giữ mode/role/action/điều kiện và số trang. User tính cấp từ PlayerLevel. Result giữ lý do gameplay, cũ và quyết định hiện hành. Các record trả về không mang mật khẩu hoặc hash. |
| `service/AdminService.java` | Constructor nhận AccountService. `actor, dashboard, users, player, missions, history, records, results, published, result, replay, actors, logs` đọc với Session thực. `createPlayer` dùng lại đăng ký qua AccountService. `editPlayer, resetPlayerPassword, adjustPlayerBalance, adjustPlayerInventory` kiểm mục tiêu PLAYER, áp dụng thay đổi và ghi audit cùng giao dịch. `setLocked, exclude, restore` giữ quy tắc kiểm duyệt hiện có. |
| `view/DisplayFormat.java` | `date` và `storedDate` hiển thị ngày lịch theo ngày/tháng/năm. `timestamp` chuyển DATETIME UTC hoặc chuỗi có offset sang múi giờ Daily tại Việt Nam. `parseDate` đọc ngày người dùng nhập. `seconds` đổi thời lượng lưu bằng ms để hiển thị, bảo toàn phần lẻ đến ba chữ số. |
| `dao/AdminDao.java` | DAO tĩnh. `users/results/logs` nhận bộ lọc và cỡ trang, trả danh sách + dòng dư. `dashboard(Connection,Range)` tổng hợp ledger, chỉ số và sự kiện. `audit` bind ID actor, action, subject, lý do, JSON trước/sau rồi lấy ID INSERT RETURNING. `setLocked/moderation` trả số dòng đúng một qua điều kiện SQL. |
| `dao/AccountDao.java` và `service/AccountService.java` | Credentials và Session thêm lockEvent. `activeProfile(Connection,id,lockEvent)` kiểm tài khoản mở và lần khóa cuối. `adminTransaction` dùng chính đường transaction cũ và kiểm role từ profile đã xác thực. |
| `dao/GameDao.java`, `dao/LeaderboardDao.java`, `dao/StatisticsDao.java` | Dùng chung mapper Entry, đăng ký hàm tìm Unicode, công thức Totals, bucket và dữ liệu Campaign. V006 exclusion và V007 decision được lọc ở view/SQL, các hàm đọc journal hiện hữu giữ cùng định dạng. |
| `service/LeaderboardService.java`, `service/StatisticsService.java`, `service/ProgressionService.java` | Admin đọc bảng công bố với adminList. Kiểm No Guess theo owner/nhóm và quyền admin trong từng lô đọc/ghi dấu. `missionHistory(Connection,...)` dùng chung cách đổi OPEN thành EXPIRED khi qua kỳ. |
| `database/Database.java` và `src/main/resources/database/V007__admin.sql` | V007 chạy dưới khóa migration. Bổ sung dữ liệu audit, FK, view, chỉ mục và trigger, giữ migration đã phát hành. |
| `view/AdminPanel.java` | Constructor nhận AdminService, Session, Actor, hai bundle và callback điều hướng. Tab quản worker, báo lỗi, bộ lọc ngày, bảng, pager và hộp thoại lý do/xác nhận. Rời card dừng đọc và bỏ kết quả muộn. |
| `view/AdminDashboardPanel.java` | `refresh/display` gửi Range và nhận Dashboard, lấy số liệu để vẽ StatisticsChart. Các tab biểu đồ hiển thị phạm vi nguồn dữ liệu. |
| `view/AdminUsersPanel.java` | `refresh` gửi UserFilter. `loadPlayer` đọc kho, thành tích và Campaign. `refreshDetail` nạp lịch sử/nhiệm vụ/kỷ lục theo trang. `changeLock` nhận xác nhận lý do từ UI và gọi AdminService. |
| `view/AdminResultsPanel.java` | `refresh` đọc ResultFilter, `publish` xem LeaderboardService theo mode/preset/ngày. `moderate` gửi UUID và ID quyết định nếu khôi phục. Replay đọc archive đã kiểm từ AdminService. |
| `view/AdminAuditPanel.java` | `refresh` đọc Admin và lọc AuditFilter, hiển thị before/after, kết quả và UTC. Không có handler ghi. |
| `view/AccountPanel.java`, `view/GameFrame.java` | Hồ sơ hiển thị nút Admin theo role. GameFrame kiểm actor trước khi tạo card, dọn session hết hiệu lực, tái dùng trình phát 9A và xử lý quay lại tab. |
| `src/main/resources/i18n/messages*.properties` | Hai bộ nhãn dashboard, quản trị, trạng thái, audit và lỗi truy cập. |
| `src/test/java/com/minefield/service/AdminServiceTest.java` | Database tạm, Clock cố định, gameplay/fixture, lỗi trigger audit và tranh khóa ở hai connection. |
| `src/test/java/com/minefield/database/DatabaseTest.java`, `src/test/java/com/minefield/service/AnalyticsServiceTest.java`, `src/test/java/com/minefield/view/DesktopTest.java` | Kiểm schema V007 và hồi quy V005/V006, thêm ca Swing Việt/Anh điều khiển Admin và Player thực. |
| `pom.xml` | Đặt phiên bản thử 0.5.3-SNAPSHOT với JDK 17 và phụ thuộc đã có. |

[Quy trình chi tiết và ngữ nghĩa](admin-system.md).
