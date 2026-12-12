# Bàn giao Minefield Adventure từ 11A.4 sang 11A.5

Ngày bàn giao **30/11/2026**. 11A.4 đã nghiệm thu trên MySQL thật. Công việc tiếp theo là **11A.5 – SQLite Data Migration, MySQL Backup/Restore và Deployment Accounts**. Phần 11A.5 và 11A.6 bên dưới là phạm vi triển khai và tiêu chí nghiệm thu cho phiên sau. [Trạng thái dự án](../PROJECT_STATUS.md) · [Biên bản nghiệm thu 11A.4](test-results.md#nghiệm-thu-11a4--30112026)

## 1. Dự án và workspace

Minefield Adventure là ứng dụng game dò mìn desktop Windows chạy cục bộ. Stack gồm Java 17, Maven, Eclipse/m2e, Swing/Graphics2D, FlatLaf, Java Sound, ResourceBundle, Gson, JDBC và JUnit 5. Mô hình MVC + Service + DAO giữ Engine, Solver và mô phỏng Adventure độc lập với JDBC và Swing. Giao diện cập nhật trên EDT, thao tác DB chạy qua worker. PLAYER và ADMIN là vai trò nghiệp vụ trong bảng users. Quyền kiểm tại Service.

| Vị trí | Mục đích |
|---|---|
| `D:\MinefieldAdventure-MySQL` | Workspace duy nhất để sửa mã, chạy build, giữ tài liệu và fixture giai đoạn 11A. Xác nhận đường dẫn tuyệt đối khi mở phiên mới vì IDE có thể mở thư mục SQLite. |
| `D:\MinefieldAdventure` | Bản gốc SQLite 0.7.0. Chỉ tham chiếu, giữ nguyên mã, dữ liệu và artifact. |
| `D:\MinefieldAdventure-SQLite-0.7.0-11A1` | Bản bảo toàn ngoài Maven target. Hồ sơ 11A.1 ghi source.tar, release-0.7.0, ảnh DB/metadata và SHA256SUMS.txt. Tạo bản làm việc mới để thử khôi phục hoặc nâng schema. |
| `target/11a4` trong workspace MySQL | JAR nghiệm thu và lib đi kèm. Log ở target, output thử và probe ở .cache. Các thư mục này có thể bị clean. Tài liệu Git là căn cứ bàn giao lâu dài. |

Git đã được khởi tạo trong workspace MySQL. Lúc nghiệm thu, đa số file hiện dưới dạng untracked. Kiểm `git status --short` và danh mục gồm cả file chưa track trước khi sửa. Không suy ra mã chưa tồn tại từ diff rỗng. [Quy ước dự án](../AGENTS.md) · [Hồ sơ bản bảo toàn 11A.1](mysql-migration-plan.md#bảo-toàn-ngày-27112026)

## 2. Các giai đoạn đã hoàn thành

| Mốc | Kết quả |
|---|---|
| 1–9 và 10A | Nền SQLite, tài khoản, Classic/Custom, Solver, các mode nâng cao, Adventure, Campaign, Economy, Progression, Analytics, Admin, UI, motion và audio. Bản phát hành SQLite 0.7.0 được bảo toàn. |
| 11A.1 | Kiểm kê, sao lưu, ánh xạ SQLite V010 → MySQL và lập kế hoạch. |
| 11A.2 | JDBC, schema V001, seed, migration có checkpoint và trigger. Hai schema READY. |
| 11A.3a | Account, cài đặt, Gameplay Persistence, Save/Load, Replay, Daily và preset trên MySQL. |
| 11A.3b | Adventure/Campaign, Economy và Progression. Kiểm 5 chương, 30 màn, 90 sao và ghi thưởng/kho nguyên tử. |
| 11A.3c | Analytics, Leaderboard, Administration, kiểm duyệt, chỉnh nội dung, audit, CSV và tuyến kiểm chứng Swing. |
| 11A.4 | Kiểm 29 nhóm giao dịch, 13 DAO và 12 Service. Đã xử lý 4 High và 4 Medium. Nghiệm thu 86/86 MySQL và 202/202 hồi quy. |

## 3. Baseline MySQL, cấu hình và quyền

Trạng thái đã xác minh lúc nghiệm thu 11A.4 trên **MySQL 8.0.46**, InnoDB, Connector/J **9.7.0**, `127.0.0.1:3306`. `minefield_adventure` là schema chính và `minefield_adventure_test` là schema test. Cả hai **READY**, mỗi schema 24 bảng gồm schema_history, 168 cột bảng, 63 index, 1 view `analytics_sessions` và 26 checkpoint `DONE`. Tám nhóm seed đã khớp từng dòng, gồm tiếng Việt. Bốn trigger là `keep_disqualified`, `keep_rank_exclusion`, `keep_admin_log_update`, `keep_admin_log_delete`. Định nghĩa và DEFINER `minefield_dev@127.0.0.1` khớp. Schema chính được kiểm chỉ đọc. [Baseline, cách kiểm và xử lý 1419](mysql-foundation.md)

- Cấu hình dự án lấy từ `config/migration.local.properties`, được Git ignore. File mẫu là [migration.example.properties](../config/migration.example.properties). `MySqlConfig.load()` đọc UTF-8. Thuộc tính JVM `minefield.mysql.config` chọn file và biến `DB_*` ghi đè từng khóa. Các trường kết nối là `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_TEST_NAME`, `DB_USER`, `DB_PASSWORD`, `DB_SSL_MODE`, `DB_TRUSTSTORE_URL` và `DB_TRUSTSTORE_PASSWORD`.
- Kết nối local dùng `REQUIRED` và đã đo TLS 1.3. Xác minh CA và SAN với `VERIFY_IDENTITY` trên máy triển khai còn chờ. `MySqlConnectionFactory.open()` dùng UTC cho JDBC/session, UTF-8, connect timeout 5 giây, socket timeout 20 giây, `autoReconnect=false`. Tách lỗi kết nối, TLS, schema và quyền, giữ log sạch bí mật.
- Tài khoản hiện dùng để phát triển/migration là `minefield_dev@127.0.0.1`. Hướng dẫn cấp quyền theo hai schema liệt kê SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES, CREATE VIEW, SHOW VIEW, TRIGGER. DDL trigger có thể cần người vận hành vì 1419 với binary logging. Các script V001 hiện hữu phục vụ provision đúng schema. `minefield_app` và tài khoản backup/restore riêng là công việc 11A.5, cần xác minh quyền trên kết nối của từng vai trò. [Hướng dẫn quyền và cấu hình](mysql-setup-guide.md)
- Tài khoản **game** demo PLAYER và ADMIN đã đăng nhập thành công trên schema test bằng JAR 11A.4. Trạng thái smoke `MYSQL_SMOKE_ADMIN_AND_PLAYER_OK` nằm trong `target/11a4-demo.log`. `DEMO_ACCOUNTS.local.md` chỉ nằm trên máy và được Git ignore. Chạy `MySqlSmokeAccounts.java verify` khi cần kiểm lại bằng file local. Actor fixture có audit bất biến và demo là hai nhóm riêng. Không dùng account demo schema test cho triển khai chính. [Hướng dẫn demo](demo-guide.md)

## 4. DAO, Service và biên giao dịch

| Phạm vi | DAO có tuyến MySQL | Service có tuyến MySQL |
|---|---|---|
| Tài khoản và bàn chơi | AccountDao, DifficultyDao, GameDao | AccountService, GameService |
| Adventure, Economy và Progression | AdventureDao, CampaignDao, EconomyDao, ProgressionDao | GameService, ShopService, ProgressionService |
| Analytics và xếp hạng | StatisticsDao, LeaderboardDao | StatisticsService, LeaderboardService |
| Quản trị | AdminDao, AdminHistoryDao, AdventureAdminDao, ContentAdminDao | AdminService, DataAdminService, AdventureAdminService, ContentAdminService, AdminCsvService |

Tổng cộng **13 DAO**, **11 Service có tuyến MySQL** và **1 Service lưu trữ còn dùng SQLite** là BackupRestoreService. GameService xuất hiện ở hai nhóm vì phụ trách cả bàn thường và Adventure. [Hướng dẫn đọc mã](source-code-guide.md) · [Kiểm kê 13 DAO và 12 Service](mysql-analytics-administration.md#rà-13-dao-và-12-service-của-11a1)

- Mỗi thao tác ghi của AccountService mở một Connection vật lý, dùng READ COMMITTED, tắt auto-commit và truyền cùng Connection tới các DAO. Khóa X trên hàng users của người thực hiện rồi kiểm lại phiên và quyền trong transaction. ProfileSnapshot dùng transaction ghi vì luồng đọc có thể tạo tiến trình. Báo cáo thuần đọc dùng REPEATABLE READ, read-only để các SELECT chung một snapshot. Login, profile đơn lẻ và DifficultyDao có lượt đọc ngắn độc lập.
- Admin khóa actor/target theo ID tăng dần. Kiểm duyệt lấy hàng actor rồi khóa game_sessions và ghi quyết định/audit. Writer lấy hàng owner rồi ghi game_sessions, journal và slot trước các phần tiến trình/thưởng liên quan. Mua lấy owner rồi khóa S trên shop_items trước khi cập nhật profile, kho và receipt. Admin đổi giá lấy khóa X trên cùng shop_items. Chỉnh template hoặc chương khóa catalog liên quan. Phát hành màn khóa hàng đại diện version 1 rồi cập nhật bản active/draft và audit. FK và unique index có thể thêm chờ InnoDB ngoài thứ tự khóa ứng dụng.
- Bootstrap Admin và migration dùng named lock theo schema và giữ đến hết công việc. Migration dùng `STARTED` → DDL → kiểm cấu trúc → `DONE` vì DDL có implicit commit. CSV có lượt đọc snapshot rồi transaction ghi riêng kiểm lại ADMIN, gắn audit với thao tác tệp. [Ma trận đầy đủ 29 nhóm](mysql-consistency-audit.md#ranh-giới-giao-dịch)

## 5. Phát hiện 11A.4 và bằng chứng

| ID | Nguyên nhân trước sửa | Cách sửa và phép kiểm sau sửa |
|---|---|---|
| A4-01 · High | Lỗi callback và COMMIT dùng chung catch. Mất ACK có thể báo đơn đã commit thành thất bại. Tái hiện trong 11a4-red-order và 11a4-red. | Tách work, commit và close. Đối soát qua kết nối mới và giữ định danh. Test mất ACK ở mua/đăng ký/thưởng/ván/vật phẩm, reconnect và payload sai. |
| A4-02 · High | CSV xóa file sau SQLException kể cả khi audit đã commit. Tái hiện bằng lostCommitReplyKeepsAuditedCsv trước sửa. | Đối soát đúng generated audit ID và actor. Khóa actor trước khi kết luận audit vắng mặt. Test mất ACK, mất kết nối khi đối soát, rollback và audit cưỡng bức lỗi. |
| A4-03 · Medium | Campaign ghép map đã đọc với bản active ở SELECT sau, làm lẫn kỷ lục khi publish chen giữa. Log 11a4-locks ghi kỷ lục cũ 600 ms thành NULL. | Truy vấn lọc theo cặp level_key/version của route đã đọc. Test hai publisher, load/Replay và hoàn thành bản cũ trong cửa sổ publish. |
| A4-04 · High | Hai Admin dùng cùng bản chương, biểu mẫu lưu sau ghi đè thay đổi mới. Lượt đỏ 11a4-chapter-red nhận ok. | AdminAdventurePanel gửi bản đã thấy. AdventureAdminService.chapter so lại sau khóa. `staleChapterEditorCannotOverwriteNewerText` xác nhận conflict và giữ bản mới. |
| A4-05 · Medium | Cue thắng và kết quả terminal phát trước persist, phát hiện theo đường gọi. | Chờ writer xác nhận trước khi công bố kết quả. Test giữ khóa thật, EDT vẫn xử lý và kết quả còn ẩn đến khi commit. |
| A4-06 · Medium | Lỗi close sau COMMIT có thể che kết quả đã nhận. Phát hiện qua đường trả về của phương thức. | `usingConnection` giữ kết quả đã xác minh khi close lỗi. Test đóng kết nối thật rồi giả lập lỗi close, đối chiếu hồ sơ đã lưu. |
| A4-07 · Medium | AccountPanel đọc Gold, XP và cài đặt qua nhiều transaction nên có thể ghép qua hai thời điểm. Phát hiện qua mã. | Đọc `profileSnapshot` dưới cùng khóa owner. Test chờ writer ván kết thúc rồi so Gold/XP cùng thời điểm. |
| A4-08 · High | Hai writer chấp nhận snapshot và journal khác thời điểm, thay bản lưu hợp lệ bằng dữ liệu Load từ chối. Hai ca đỏ trong 11a4-archive-before. | Writer kiểm nhất quán bằng Engine trước khóa và trước khi thay slot. Hai test xác nhận đầu vào sai bị từ chối, slot cũ còn mở được và writer lưu lại bản đúng. |

Lượt kiểm liên phân hệ **74/74** là mốc trung gian. Lượt cuối đạt **86/86** MySQL gồm Foundation 11, Persistence 14, Adventure/Economy 27, Analytics/Administration 29, Account Swing 1 và Analytics Swing 4. Hồi quy mặc định **202/202** gồm 84 ca độc lập và 118 ca suite SQLite. Eclipse/m2e FULL_BUILD đạt 0 lỗi với 14 cảnh báo JDT đã biết. Maven package và smoke JAR đạt. JAR 11A.4 có SHA-256 `98965201e6685ffda1db6c012d48614b2b28e91b69d27f5d4cc575bb13c0880b`. [Chi tiết tám phát hiện](mysql-consistency-audit.md#phát-hiện-cách-tái-hiện-và-sửa) · [Lệnh chạy và log nghiệm thu](test-results.md#nghiệm-thu-11a4--30112026)

## 6. Idempotency, unknown commit và giới hạn còn lại

Đơn mua đối chiếu UUID, chủ sở hữu và đầy đủ payload. Lượt dùng đồ đối chiếu thêm session, command, revision và archive đã ghi. Ghi ván dùng UUID, owner, revision CAS và journal khớp snapshot. Claim dùng khóa `(user_id,event_key)` và số Gold/XP đã cấp. Đăng ký đối chiếu digest riêng của yêu cầu. Admin dùng ID audit bất biến. Giữ các định danh và bản ghi này trong cả import và restore. Replay chỉ đọc.

Nếu work lỗi trước COMMIT, Service rollback toàn bộ transaction. Mã MySQL 1213 và 1205 đều đã tái hiện bằng chờ khóa thật. Phân biệt qua vendor code vì Connector/J có thể trả SQLSTATE 40001 cho cả hai. COMMIT mất phản hồi dẫn tới đóng kết nối cũ, mở kết nối mới, kiểm quyền và đối chiếu bằng chứng. Nếu chưa định được kết quả, trả `CommitUnknown` với SQLSTATE 08007 và mã tham chiếu nếu có. Không retry mù. Mua lại từ UI giữ UUID và payload. Các setter thiếu receipt bất biến chỉ có thể đối chiếu trạng thái hiện hành.

- Mất ACK sau commit được giả lập ở biên JDBC trên lần commit InnoDB thật. Mất kết nối trước commit và timeout đọc socket đã có kiểm riêng. Phép thử mạng diện rộng và TLS xác minh danh tính máy triển khai còn chờ.
- MySQL và filesystem có ranh giới commit riêng. CSV có thể còn file staging hoặc file đích thiếu audit nếu JVM dừng ở cửa sổ giữa move và COMMIT. Đối chiếu theo ID audit, actor và đích trước khi phân phối hoặc xử lý tệp. Bài toán tương tự cần có nhật ký phục hồi riêng ở 11A.5.
- Báo cáo lần lượt theo offset có thể đổi khi có ghi giữa hai lần chuyển trang. Kiểm archive trước ghi có chi phí tăng theo độ dài journal. Ca kiểm hữu hạn chỉ chứng minh các lịch giao dịch đã thử.
- `AccountService.generation()` hiện trả 0 ở MySQL. `USER_LOCK` thu hồi phiên theo người dùng, còn hàng rào maintenance/cutover giữa các JVM là công việc 11A.5. Các backup cùng ổ D bảo vệ trước ghi đè và Maven clean, cần phương án tách thiết bị nếu muốn bảo vệ trước hỏng ổ. [Phân tích rủi ro và bằng chứng](mysql-consistency-audit.md)

## 7. Tuyến SQLite còn dùng

`Main.main()` mặc định khởi tạo `Database.defaultFile()` của SQLite. `--check` chạy lượt kiểm SQLite. `--mysql-test` kiểm `MySqlMigration.verifyReady()` rồi tạo AccountService/DifficultyDao với factory MySQL cho schema test. Smoke đã ép lỗi kết nối MySQL và xác nhận launcher dừng, đường dẫn SQLite thử vẫn vắng mặt. Nhánh MySQL của tab Backup/Restore hiện thông báo mốc 11A.5.

Giữ SQLite JDBC, migration V001–V010, Database, DatabaseGate, DatabaseArchive, BackupRestoreService và nhánh SQL legacy để vận hành 0.7.0, đọc nguồn import và chạy hồi quy. Backup/Restore của SQLite dùng file .db và metadata, khóa maintenance file, bản bảo vệ và generation. [Cơ chế SQLite hiện hành](backup-restore.md) · [Kiến trúc](architecture.md)


## 8. Danh sách ca còn chờ đối chiếu

Trong 118 ca thuộc suite SQLite, 65 có bằng chứng nghiệp vụ MySQL tương ứng. Danh sách dưới đây ghi đủ 53 ca còn lại, gồm các biến thể ngôn ngữ được tính riêng trong suite. Tất cả vẫn chạy trong hồi quy mặc định. [Bảng gốc 64 ca ngoài mốc 11A.3c](mysql-consistency-audit.md#phân-loại-64-ca-nền-ngoài-bảng-11a3c)

### 11 ca thuộc 11A.5

- `DatabaseArchiveTest.backsUpFreshDatabaseAndMigratesVerifiedV007Copy`. Archive nguồn và nâng bản trước import.
- `DatabaseArchiveTest.failureAfterInstallRestoresProtectedSnapshotWhileOperationsAreStopped`. Rollback restore và cutover staging.
- `DatabaseArchiveTest.waitsForActiveConnectionAndRejectsAnotherPinnedProcess`. Maintenance lock cho snapshot/restore nhiều process.
- `AdminServiceTest.upgradesV006AndPreservesOldAuditAndExclusions`. Import audit cũ và dấu loại lịch sử V006.
- `AnalyticsServiceTest.migrationPreservesV005RowsAndDoesNotDuplicateThem`. Đối chiếu các bản ghi từ SQLite V005.
- `BackupRestoreServiceTest.walSnapshotAndRestorePreserveEconomyArchivesAndRevokeAllSessions`. WAL, staging restore, dữ liệu cũ và session sau restore.
- `BackupRestoreServiceTest.rejectsNonSqliteDamagedChecksumForeignSchemaAndNewerFilesBeforeTouchingLive`. Kiểm file nguồn hỏng, version và checksum trước cutover.
- `CampaignTest.migratesTrialRecordsAndRestrictsOldSlotsWithoutLosingTheirJournal`. Đọc dữ liệu trial từ phiên bản trước Campaign.
- `CampaignTest.migratesActualV001SessionWithoutCampaignCredit`. Chuyển các dòng phiên nguồn SQLite V001.
- `ProgressionServiceTest.upgradesV004AndRecognizesHistoryWithoutReplayingRewards`. Import lịch sử V004, tránh hồi tố thưởng.
- `ShopServiceTest.upgradesV003WithoutChangingBalancesOwnedItemsOrRewardingHistory`. Import inventory và lịch sử V003.

### 20 ca desktop thuộc 11A.6

Các ca dưới đây cần chạy xuyên suốt trên launcher phát hành. Hai biến thể tab Admin có kiểm backup sau khi tích hợp 11A.5. Biến thể Analytics tiếng Anh còn cần filter, xếp hạng và Replay liền mạch.

- `DesktopTest.progressionShowsCommittedAdventureAndClaimsMissionInBothLanguages` (en, vi). 
- `DesktopTest.analyticsFiltersRanksAndReplaysInBothLanguages` (en). 
- `DesktopTest.administratorLocksModeratesAuditsAndReplaysFromSwing` (en, vi). 
- `DesktopTest.guestSwitchesMotionMidGameAndAccountRestoresItsOwnSetting`.
- `DesktopTest.appearancePersistsAcrossLoginsAndHomeResizesWithoutLosingControls`.
- `DesktopTest.adminContentPreviewHistoryCsvAndBackupUseTheSameFrame` (en, vi). 
- `DesktopTest.playerCanRegisterSignInEditProfileAndLogOutThroughForms`.
- `DesktopTest.shopBuysWithEarnedGoldAcrossInventoryLedgerAndProfile`.
- `DesktopTest.adventurePotionUpdatesHpAndStockThenReplaysWithoutAnotherDebit`.
- `DesktopTest.adventureToolbarUsesSixItemsAndInventoryEquipsBothCosmetics`.
- `DesktopTest.savedBoardSurvivesClosingAndOpeningTheDesktop`.
- `DesktopTest.adventureSurvivesClosingAndReplaysInFreshDesktop`.
- `DesktopTest.fiveAdventureWorldsPlayThroughSwingToVictory`.
- `DesktopTest.trainingAnalyzesOnWorkerAndAutoSolvesWithoutGuessing`.
- `DesktopTest.advancedModesAndReplayUseTheDesktopEntryPoints`.
- `DesktopTest.guestCanPlayPauseRestartAndReturnHomeWithoutPersisting`.
- `DesktopTest.customSeedAndVietnameseKeyboardControlsWork`.

### 19 ca có đối chiếu một phần

- `AdminServiceTest.authenticatesEveryAdministratorEntryPoint`. Đã kiểm role ở Service, thu hồi và CAS. Chưa gọi đủ mọi entry point quản trị với mọi dạng phiên sai.
- `AdminServiceTest.searchesVietnameseNamesAndPaginatesSortsAndFilters`. Có so Unicode và phân trang hạng. Bộ lọc và phân trang danh sách users có hợp đồng riêng.
- `AdminServiceTest.adventureModerationKeepsCampaignProgressAndReplay`. Kiểm độc lập Replay Adventure và moderation, chưa đối chiếu đủ từng trường Campaign sau từng thao tác moderation.
- `AdminServiceTest.filtersAndPaginatesAuditWithoutSavingFailedOperations`. Audit thất bại đã rollback. Chưa đối chiếu đầy đủ phân trang lịch sử audit.
- `AdventureAdminServiceTest.cancellationAndInvalidProofCannotPublishAndAuditFailureRollsBack`. checkedDraftPublishesOnceAndOldArchivesKeepVersion kiểm invalid proof và stale draft. Chưa đối chiếu đủ tổ hợp hủy Validator và lỗi audit của draft.
- `AdventureItemTest.validatesFullPausedTerminalModeAndOwner`. Có test đầy HP, quyền owner và phiên stale. Chưa lặp đủ tổ hợp mode/paused/terminal của ca gốc.
- `AdventureItemTest.staleWriterAndOrdinarySaveCannotApplyUnpaidEffects`. Service kiểm tiền tố và cấm lượt dùng đồ qua save thường. Đã thử revision và item receipt, chưa chạy toàn bộ tổ hợp giả lập journal của ca gốc.
- `AnalyticsServiceTest.boardExclusionsAndTimeAttackRulesProduceDefensibleRecords`. Có test nhiều chế độ, view và deadline. Chưa lặp đủ mọi tổ hợp loại hạng phụ của ca gốc.
- `CampaignTest.authorizationFailureAndAbandonLeaveNextLocked`. Đã thử từ chối mở màn khóa và rollback tiến trình, chưa lặp toàn bộ chuỗi bỏ cuộc/đổi quyền của ca gốc.
- `CampaignTest.twoStarsAndLossUseActualPerLevelRules`. Đã kiểm 1 và 3 sao, trừ chênh lệch sao. Ca 2 sao và thua theo điều kiện riêng chưa đối chiếu trọn vẹn.
- `CampaignTest.newLayoutKeepsTriggeredMineFlagClockAndFogAcrossReload`. Có kiểm archive/replay qua đổi version. Ca gốc đối chiếu thêm cờ/mìn/sương/clock trong cùng layout.
- `ContentAdminServiceTest.editingAndDisablingTemplateKeepsAssignedRuleAndRejectsMissingSlots`. Đã kiểm giữ assigned_rule khi disable/edit. Kiểm số slot tối thiểu có trong SQL/Service và suite nguồn.
- `ProgressionServiceTest.officialDailyAwardsXpOnceAndUnlocksSevenConsecutiveDates`. Đã kiểm official/practice, chuỗi ngày và biên VN. Chưa chạy chuỗi bảy lần thắng qua Engine MySQL trong một fixture.
- `ProgressionServiceTest.aLossBreaksEligibleWinStreakAndKnownWinDoesNotRepairIt`. Bộ đếm streak có bằng chứng analytics. Chưa đối chiếu tổ hợp thua + bàn đã biết khi mở thành tích.
- `ProgressionServiceTest.purchasesItemsAndCosmeticsCountOnceAndLevelRewardDoesNotChain`. Ledger, equip và idempotency đã kiểm. Ca gốc còn kiểm nhiều metric và quy tắc không tự nối chuỗi thưởng cấp.
- `ProgressionServiceTest.aSingleClaimCanAdvanceSeveralLevels`. Kiểm cấp và receipt. Chưa ép riêng một claim đi qua nhiều ngưỡng cấp trong MySQL.
- `ProgressionServiceTest.forcedExitOnEitherSideOfCommitPreservesExactlyOneReward`. Crash JVM thật trước/sau dùng đồ, mất ACK thật về mặt trạng thái DB khi claim. Chưa dừng JVM ở cả hai phía của chính thao tác claim mission.
- `ShopServiceTest.rejectsBadQuantityQuoteOverflowStockAndOverdraft`. Đã kiểm giá cũ, kho, số dư và mua trùng. Ca gốc bao gồm cả tràn giá nhân và mọi biên số lượng.
- `ShopServiceTest.ledgerPaginatesPurchasesInStableOrder`. Có stable sequence và history. Chưa tạo đủ nhiều trang trong chính sổ mua cá nhân.

### Ba ca đặc thù SQLite

- `DatabaseTest.refusesFutureVersionAndRollsBackPartialMigration`. Rollback DDL nguyên khối của file SQLite. MySQL dùng checkpoint và kiểm checksum trong rejectsNewerVersionAndTamperedJournal.
- `DatabaseTest.concurrentFirstLaunchSerializesMigration`. Khởi tạo cùng một file mới. MySQL dùng GET_LOCK theo schema, kiểm release trong refusesUnexpectedObjectAndReleasesAdvisoryLock.
- `DatabaseTest.independentInstancesRaceOnFreshFilesAndPreserveTheMigratedSchema`. Hai file SQLite mới và khóa migration file. Đích MySQL được provision riêng.

## 9. Tài liệu và mã cần đọc trước khi triển khai

1. Đọc [AGENTS.md](../AGENTS.md), [MASTER_PROMPT.md](../MASTER_PROMPT.md) và [PROJECT_STATUS.md](../PROJECT_STATUS.md) để xác nhận phạm vi, yêu cầu nghiệp vụ và trạng thái bàn giao.
2. Đọc [Lộ trình MySQL](mysql-migration-plan.md), [Kiểm kê 11A.1](mysql-migration-audit.md) và [Ánh xạ schema](mysql-schema-mapping.md) trước khi thiết kế bảng ánh xạ và chiến lược staging. Tên cột và quy tắc cuối cùng lấy từ SQL hiện hành. Tách lịch sử migration SQLite khỏi journal V001 của đích.
3. Đọc [Nền tảng MySQL](mysql-foundation.md), [Cài đặt và quyền](mysql-setup-guide.md), [Backup/Restore SQLite](backup-restore.md) và [Hướng dẫn demo](demo-guide.md) trước khi xác định tài khoản, định dạng archive và thao tác quản trị.
4. Đọc [Kiểm toán 11A.4](mysql-consistency-audit.md), [Kiến trúc](architecture.md), [Hướng dẫn mã nguồn](source-code-guide.md), [Kế hoạch kiểm thử](test-plan.md) và [Biên bản](test-results.md) trước khi thiết kế khóa, phục hồi lỗi và kiểm hồi quy.

Đường dẫn Java trong bảng tính từ `src/main/java/com/minefield/`.

| File hoặc nhóm | Điểm cần đọc |
|---|---|
| `database/Database.java`, `database/DatabaseGate.java` | `Database.initialize()`, `open()`, `schemaVersion()`, `generation()`, `maintenance()`, `pin()`. `DatabaseGate.initialize()`, `exclusive()`, `acquire()`, `release()`, `revoke()` cho file SQLite và bảo vệ process. |
| `database/DatabaseArchive.java` | `backup()`, `stage()`, `restore()`, `Snapshot`, `Staged.close()`. Tham khảo kiểm schema/hash, ảnh nhất quán, bản bảo vệ và rollback SQLite. |
| `service/BackupRestoreService.java`, `service/AdminService.java` | `backup()`, `inspect()`, `restore()`, `journal()`, `recordFailure()`, `AdminService.backups()`, `backupRestoreAvailable()`. Theo dấu kiểm ADMIN, phê duyệt và audit khi vận hành. |
| `service/AccountService.java` | `open()`, `generation()`, `verifySession()`, `adminTransaction()`, `confirmedWrite()`, `inTransaction()`. Điểm đặt kiểm trạng thái maintenance phải bảo vệ mọi tuyến ghi và phiên cũ, kể cả kết nối mở ở phiên JVM khác. |
| `database/MySqlConfig.java`, `database/MySqlConnectionFactory.java`, `database/MySqlMigration.java`, `database/MySqlFoundation.java` | `load()`, `open()`, `initialize()`, `verifyReady()`, `main()`. Kiểm catalog đích, bảo mật kết nối, quyền đọc metadata, quy trình checkpoint và phân biệt readiness với cấp quyền DDL. |
| `view/AdminBackupPanel.java`, `view/AdminPanel.java`, `Main.java` | Tab backup, callback worker, thông báo lỗi, restart/thu hồi phiên sau cutover và tách launcher phát hành khỏi tuyến test. |
| `dao/GameDao.java`, `dao/AdventureDao.java`, `service/GameService.java` | `read()`, `write()`, `GameService.Writer.save()`, `AdventureWriter.save()`, `load()`, `loadAdventure()`, `replay()`, `replayAdventure()`, `recoverInterrupted()`, `daily()`. Xác minh archive/snapshot đã nhập qua luồng thật và chính sách đồng hồ. |
| `dao/CampaignDao.java`, `dao/EconomyDao.java`, `dao/ProgressionDao.java`, `dao/AdminDao.java` | Kiểm các khóa nghiệp vụ của Campaign, Gold/XP, kho, quy tắc đã chụp, audit, ID quyết định và receipt. |
| `src/main/resources/database/` và thư mục con `mysql/` | SQLite V001–V010, `history.sql`, baseline/catalog/triggers/definitions V001. Giữ nguyên các resource đang được checksum. |
| `scripts/install-v001-triggers-*.sql`, `scripts/MySqlSmokeAccounts.java`, `scripts/check-file-index.ps1` | Provision trigger theo đúng schema khi 1419, kiểm tài khoản demo qua `verify`, kiểm đủ file trong hai bảng tra cứu. |
| `src/test/java/com/minefield/` | Dùng DatabaseArchiveTest và BackupRestoreServiceTest làm đặc tả hành vi SQLite. Tận dụng MySqlFoundationIT, MySqlPersistenceIT, MySqlAdventureEconomyIT, MySqlAnalyticsAdministrationIT, MySqlCommitProbe và hai suite Swing MySQL cho kiểm tích hợp. |
| `pom.xml`, `scripts/build.ps1`, `scripts/run.ps1`, `scripts/package-windows.ps1` | Profile `mysql-it`, Java 17, JAR/lib, jpackage và app-image. Dùng toolchain hiện có hoặc thiết lập theo hướng dẫn. Không phụ thuộc vào đường dẫn cache của phiên này để bàn giao. |

## 10. Phạm vi và tiêu chí nghiệm thu 11A.5

### Nhập dữ liệu SQLite

- Chọn bản sao SQLite được chỉ định và giữ nguồn ở chế độ chỉ đọc. Dùng snapshot nhất quán bằng quy trình SQLite phù hợp nếu nguồn có WAL. Ghi SHA-256, phiên bản, số dòng và dấu vân tay cấu trúc. Kiểm `integrity_check` và `foreign_key_check`. Nâng dữ liệu trước V010 trên bản sao staging. Kiểm nguồn rỗng, thiếu bảng, schema tương lai hoặc không thuộc ứng dụng và bản sao bị hỏng.
- Xây dựng dry run báo bằng khóa bảng/hàng và loại lỗi. Kiểm va chạm collation/username/khóa tự nhiên, NULL, biên kiểu số, timestamp và múi giờ, Unicode, JSON, UUID, kích thước archive, FK và sự hợp lệ của phiên chơi. Báo cáo theo bảng hoặc khóa kỹ thuật với dữ liệu nhạy cảm được lược bỏ.
- Nhập vào schema staging riêng có kiểm tên, host và quyền. Xác định chính sách cho đích đã có dữ liệu và catalog đã được chỉnh, tránh merge ngầm hoặc seed đè lên dữ liệu nguồn. Nạp theo đồ thị FK với các batch định danh ổn định và giữ FK bật. Xử lý quan hệ audit → phiên kiểm duyệt, catalog → version, game session → move/saved/usage và user → tiến trình/ledger/claim. Tách metadata import (run ID, nguồn, batch đã commit) khỏi journal migration nếu đặt thêm metadata có thể làm fail kiểm object V001. Resume chỉ khi fingerprint nguồn và đích khớp, kiểm batch đã ghi trước khi tiếp tục.
- Bảo toàn ID, UUID, thứ tự journal và `sequence` tương ứng thứ tự nguồn, timestamp, revision, snapshot/codec, hash mật khẩu gồm salt/tham số, quyền, trạng thái khóa, catalog tùy chỉnh, version, link audit, dấu loại hạng, Daily, số dư Gold/XP, kho, giá lịch sử, tiến trình và reward key. Bảo toàn NULL và tham chiếu. Đặt vị trí auto-increment sau các ID đã nhập theo ánh xạ. Nhập dữ liệu trực tiếp theo contract, không chạy Service có tác dụng trả thưởng hay phát lại nghiệp vụ.
- Đối soát count và digest theo thứ tự PK với biểu diễn chuẩn hóa được mô tả, anti-join orphan, tổng và số dư theo owner, lặp event, lịch sử và kích thước/hash archive. Kiểm login PLAYER/ADMIN bằng hash giữ nguyên, Save/Load, Replay, Daily/Time Attack theo chính sách đồng hồ, rank đã loại, claim lặp và lịch sử có nhiều version. Fixture cần dữ liệu thực đủ các loại quan hệ và trạng thái, gồm bản cũ và catalog chỉnh sửa. Tái nhập cùng nguồn hoặc tiếp tục sau gián đoạn không được ghi trùng hay cấp lại Gold/XP.

### Logical backup và restore MySQL

- Chốt công cụ và phiên bản client tương thích. Lộ trình đề xuất mysqldump cho một schema InnoDB với snapshot nhất quán, streaming, utf8mb4, không phụ thuộc tablespace/GTID. Xác minh tùy chọn thực tế, exit code, lỗi tiến trình, và quyền đọc view/trigger. Phối hợp ngăn DDL trong lúc dump. Lưu manifest chứa version ứng dụng, MySQL và schema, checksum, timestamp, charset, định danh schema và trạng thái của bản xuất. Bảo quản dump và manifest như dữ liệu nhạy cảm. Kiểm đường dẫn và tệp tạm, giới hạn thời gian, kết quả công cụ ngoài và dọn khi lỗi.
- Inspect và restore vào staging tách biệt. Kiểm kết quả integrity, version/checksum, tên đích, DEFINER, view, trigger, count, FK, số dư, Replay và login. Kiểm dump bị cắt, nội dung hoặc manifest sửa, schema/version sai và lỗi giữa load. Dữ liệu thử phải đi qua staging trước khi xem xét cutover thực tế. Xác nhận rõ đích và quyền vận hành trước khi áp dụng lên dữ liệu dùng thật.
- Thiết kế maintenance và generation ngoài schema sẽ thay. Chặn ghi ở mọi process và kết nối cũ, đợi transaction đang mở, tạo bản bảo vệ, ghi trạng thái PREPARED bền vững, chuyển đích khi đã kiểm, đóng kết nối cũ, khởi động lại và thu hồi session. Hậu kiểm trước khi mở ghi và ghi COMMITTED. Nếu gián đoạn, xác định thế hệ/đích phục vụ từ nhật ký, giữ hoặc quay về bản bảo vệ, ghi FAILED và kiểm lại. Nếu đích mới đã nhận ghi, đối soát dữ liệu phát sinh trước khi quay lại. Kiểm với ít nhất hai JVM và fault khi đang nạp hoặc sau chuyển đích.
- Tích hợp backup, inspect và restore vào tab Admin bằng worker, kiểm vai trò khi thực hiện, hiện trạng thái rõ ràng và bảo toàn audit. Tách quyền game ADMIN và quyền vận hành MySQL. Luồng hỏng checksum, từ chối quyền, bận, tiến trình ngoài lỗi và cutover thất bại cần có thông báo, bằng chứng và phương án khôi phục.

### Deployment accounts và điều kiện chốt

- Tách `minefield_app` cho runtime, tài khoản migration/provision và tài khoản backup/restore theo thao tác thật. Tính quyền chi tiết bằng SQL cần chạy, kiểm thực nghiệm tại schema cô lập. Runtime cần CRUD theo bảng và đọc metadata đủ cho readiness. Xác minh kết nối, đăng nhập, chạy một ván, trao thưởng và audit, đồng thời kiểm runtime bị từ chối DDL/cấp quyền/ghi ngoài schema. Khi định nghĩa view là INVOKER, kiểm quyền đọc cả bảng nền mà view cần. Xác minh quyền tối thiểu cho thao tác logical export và quyền import staging riêng. Giữ chỉ dẫn cấp quyền bằng script/tài liệu mẫu, bí mật nhập ngoài dòng lệnh, log và artifact. Ghi cách vận hành khi binary logging chặn tạo trigger.
- Chỉ chốt sau khi import đã diễn tập có restore staging, kiểm âm tính và hồi phục gián đoạn, đối soát đầy đủ dữ liệu, thu hồi phiên cũ và bảo toàn bốn trigger cùng metadata. Nghiệm thu bằng fixture đại diện trên MySQL thật, kiểm quyền bằng đúng các account triển khai được cấp, chạy hồi quy phù hợp, ghi phạm vi các ca đã đối chiếu. Bổ sung runbook cho người vận hành, cập nhật README, trạng thái, test report, danh mục, điểm bàn giao sang 11A.6. Nếu thiếu quyền cấp schema staging, công cụ client hoặc quyền thao tác dữ liệu thật, ghi đúng phần đã diễn tập và phần cần được người vận hành thực hiện.

## 11. Phạm vi và tiêu chí nghiệm thu 11A.6

- Sau nghiệm thu 11A.5, hoàn thiện launcher MySQL phát hành 0.8.0 dùng tài khoản runtime hạn quyền, kết nối cấu hình ngoài artifact, readiness và thông báo lỗi rõ. Kiểm thiếu/sai cấu hình, sai quyền, schema/version chưa READY, DB không phục vụ, chứng chỉ không hợp lệ và cấu hình đúng trên máy sạch. Launcher kiểm chứng và SQLite legacy cần điểm vào được ghi rõ. Fallback âm thầm sang SQLite bị cấm.
- Chạy profile MySQL và các ca desktop đã phân loại qua entry point phát hành. Kiểm cả vi/en, PLAYER/ADMIN và guest theo quyền, gameplay và lưu/Replay, Progression, Analytics, Admin, Import/Backup/Restore đã hoàn thành ở 11A.5. Đối chiếu với bản nguồn theo bảng ca đang chờ và ghi ca mới bao phủ thêm.
- Kiểm Eclipse/m2e, Maven build, JAR với lib và app-image Windows x64 qua jpackage. Dựng thử trên máy demo cài mới với file cấu hình mẫu bên ngoài, Java runtime và driver đúng bản. Kiểm giấy phép, tài nguyên và bộ cài không mang cấu hình local, dump, khóa/certificate riêng hoặc tài khoản demo. Ghi hash, lệnh build, bước cài, kết quả smoke và hạn chế. Bản nộp cuối 1.0.0 thuộc lộ trình 10B sau 0.8.0. [Lộ trình nghiệm thu](mysql-migration-plan.md#chia-phiên-và-kiểm-thử)

## 12. Ràng buộc và điểm tiếp tục

- Không chỉnh sửa bản SQLite gốc, thư mục bản bảo toàn 11A.1 hoặc dữ liệu demo gốc. Không ghi đè schema chính, dùng schema chính làm fixture, xóa dữ liệu/trigger, sửa checksum hay đánh dấu DONE bằng tay. Mọi diễn tập phá hủy dùng staging cô lập đã xác minh chính xác đích. Mọi tác động lên đích thật cần phạm vi và quyền được xác nhận.
- Không đọc `passwordmysql.md`, yêu cầu mật khẩu root, cấp SUPER, tắt trigger/FK để vượt lỗi, thay thiết lập bảo mật toàn server hoặc đưa bí mật vào hồ sơ, console, Git hay artifact. Giữ cơ chế kiểm quyền trong Service và quyền MySQL theo phạm vi cần thiết.
- Không bỏ journal, snapshot, history/audit, receipt, luật đã chụp, dấu loại hạng hay các điểm kiểm idempotency để làm import đơn giản hơn. Không chuyển đổi gameplay, seed hoặc số dư trong quá trình nhập. Không ghi danh tính quản trị giả hoặc cấp lại thưởng khi phát lại dữ liệu.
- Giữ launcher mặc định của 0.7.0, JDBC SQLite và các migration cũ trong 11A.5. Chuyển launcher phát hành và đóng gói Windows thực hiện trong 11A.6. Không tự commit/push, ghi đè thay đổi người khác hoặc chuyển giai đoạn khi chưa có chỉ định.

Khi bắt đầu 11A.5 trong cuộc trò chuyện mới, mở đúng workspace, kiểm trạng thái Git và đọc thứ tự tài liệu trên. Dùng mốc 86/86, 202/202 và bản V001 READY làm điểm so sánh. Điểm triển khai đầu tiên là khảo sát bản sao nguồn được chỉ định, đối chiếu từng bảng qua dry run và xác nhận schema staging cùng quyền theo vai trò trước khi ghi. Mỗi checkpoint cập nhật PROJECT_STATUS.md với bằng chứng, rủi ro đang mở và bước kế tiếp.
