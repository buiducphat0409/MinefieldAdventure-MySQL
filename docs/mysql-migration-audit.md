# Kiểm kê chuyển đổi 11A.1

## Cập nhật kiểm kê sau 11A.3c

Cả 13 DAO và 11 Service nghiệp vụ có tuyến MySQL. BackupRestoreService dùng SQLite. Bảng phân nhóm và số dòng bên dưới là audit bản nguồn 11A.1. [Kết quả từng cấu phần](mysql-analytics-administration.md#rà-13-dao-và-12-service-của-11a1).

## Cập nhật phạm vi 11A.3a

AccountDao, DifficultyDao, GameDao, AccountService và GameService có đường MySQL. Adventure, Economy, Progression, Analytics và Admin vẫn cần các mốc sau. [Danh mục file và đối chiếu kiểm thử](mysql-account-gameplay.md).

Kiểm kê 219 file nền đã so hash. Phạm vi dự kiến 62 file mã, test, cấu hình, migration tham chiếu hoặc đóng gói cần xử lý/kiểm tương thích, gồm 13 DAO và 12 lớp *Service. Con số tính cả SQL nguồn dùng để lập baseline, không yêu cầu sửa SQL nguồn. Danh mục lớp kiểm thử tính theo báo cáo Surefire 0.7.0. 84 ca thuộc suite độc lập, 118 ca thuộc suite cần chuyển môi trường hoặc viết tương đương. Đây là phân bổ theo suite; ca thuần trong suite hỗn hợp vẫn có thể dùng lại thân test.

A giữ nguyên. B kết nối hoặc cấu hình. C SQL hoặc tương thích kết quả. D transaction/concurrency. E bảo trì và lưu trữ. F fixture/đóng gói. Mỗi dòng chứng cứ ghi vị trí trong bản 0.7.0, phương thức gần nhất (dùng số dòng cho text block, lambda và SQL).

| Nhóm | Thay đổi và tiêu chí |
|---|---|
| B | Adapter nguồn kết nối và timeout, kiểm FK theo metadata InnoDB |
| C | Đối chiếu cú pháp theo bảng bên dưới và so kết quả cùng fixture V010 |
| D | Kiểm tra thứ tự khóa, rollback và receipt trên hai kết nối |
| E | Thay khóa/ảnh file bằng maintenance nhiều JVM và dump logic |

## Các khác biệt cần xử lý

UPSERT theo đúng khóa nghiệp vụ. ON DUPLICATE KEY có thể khớp một unique khác, cần kiểm identity và payload, bắt 1062 riêng. Thay rowid bằng sequence ổn định, generated keys lấy từ PreparedStatement.RETURN_GENERATED_KEYS trên cùng connection. NOCASE dùng khóa ASCII cho username; thử A/a, dấu tiếng Việt và khoảng trắng. JSON_EACH sang JSON_TABLE, JSON_EXTRACT cần phân biệt JSON null/SQL NULL, trích chuỗi bằng JSON_UNQUOTE. julianday/unixepoch sang TIMESTAMPDIFF hoặc UTC đã chuẩn hóa. Với toán tử nối chuỗi SQL dùng CONCAT, MAX/MIN vô hướng dùng GREATEST/LEAST, thử NULL. Kiểm GROUP BY dưới ONLY_FULL_GROUP_BY, phân trang với tie-breaker, window functions và tên cột dành riêng.

AccountDao liên kết xác thực, hồ sơ và settings. GameDao và AdventureDao lưu revision/journal cho GameService. CampaignDao cùng EconomyDao và ProgressionDao tham gia giao dịch hoàn màn. Analytics và Admin dùng cùng lịch sử nhưng lọc hạng khác thống kê. BackupRestoreService và AdminBackupPanel là điểm đổi quy trình. Engine, Solver, Level Validator, cấu trúc Archive, Java Sound và pixel art giữ hợp đồng dữ liệu. Rủi ro cao ở D/E, trung bình ở C/F, thấp ở tài nguyên thuần.

## Kiểm thử nền

| Suite | Số ca | Kế hoạch |
|---|---|---|
| AdventureTest | 50 | Giữ suite độc lập |
| AudioManagerTest | 3 | Giữ suite độc lập |
| DatabaseArchiveTest | 3 | Đổi fixture hoặc viết tương đương cho MySQL |
| DatabaseTest | 5 | Đổi fixture hoặc viết tương đương cho MySQL |
| BoardTest | 7 | Giữ suite độc lập |
| ChallengesTest | 4 | Giữ suite độc lập |
| GameRunTest | 3 | Giữ suite độc lập |
| SolverTest | 7 | Giữ suite độc lập |
| AccountServiceTest | 7 | Đổi fixture hoặc viết tương đương cho MySQL |
| AdminCsvServiceTest | 2 | Đổi fixture hoặc viết tương đương cho MySQL |
| AdminServiceTest | 11 | Đổi fixture hoặc viết tương đương cho MySQL |
| AdventureAdminServiceTest | 2 | Đổi fixture hoặc viết tương đương cho MySQL |
| AdventureItemTest | 12 | Đổi fixture hoặc viết tương đương cho MySQL |
| AnalyticsServiceTest | 10 | Đổi fixture hoặc viết tương đương cho MySQL |
| BackupRestoreServiceTest | 2 | Đổi fixture hoặc viết tương đương cho MySQL |
| CampaignTest | 7 | Đổi fixture hoặc viết tương đương cho MySQL |
| ContentAdminServiceTest | 3 | Đổi fixture hoặc viết tương đương cho MySQL |
| GameServiceTest | 7 | Đổi fixture hoặc viết tương đương cho MySQL |
| ProgressionServiceTest | 17 | Đổi fixture hoặc viết tương đương cho MySQL |
| ShopServiceTest | 9 | Đổi fixture hoặc viết tương đương cho MySQL |
| DesktopTest | 21 | Đổi fixture hoặc viết tương đương cho MySQL |
| FeedbackTest | 2 | Giữ suite độc lập |
| GameArtTest | 4 | Giữ suite độc lập |
| MotionEffectsTest | 4 | Giữ suite độc lập |

## Phạm vi file

| File | Nhóm |
|---|---|
| pom.xml | BF |
| scripts/CreateDemoAccounts.java | BE |
| scripts/GenerateAudio.java | A |
| scripts/GeneratePixelArt.java | A |
| scripts/build.ps1 | F |
| scripts/check-file-index.ps1 | A |
| scripts/package-windows.ps1 | F |
| scripts/run.ps1 | B |
| src/main/java/com/minefield/Main.java | B |
| src/main/java/com/minefield/adventure/AdventureEngine.java | A |
| src/main/java/com/minefield/adventure/AdventureLevel.java | A |
| src/main/java/com/minefield/adventure/AdventureMap.java | A |
| src/main/java/com/minefield/adventure/Campaign.java | A |
| src/main/java/com/minefield/adventure/LevelValidator.java | A |
| src/main/java/com/minefield/audio/AudioManager.java | A |
| src/main/java/com/minefield/audio/AudioSettings.java | A |
| src/main/java/com/minefield/controller/GameController.java | A |
| src/main/java/com/minefield/dao/AccountDao.java | C |
| src/main/java/com/minefield/dao/AdminDao.java | BC |
| src/main/java/com/minefield/dao/AdminHistoryDao.java | BC |
| src/main/java/com/minefield/dao/AdventureAdminDao.java | C |
| src/main/java/com/minefield/dao/AdventureDao.java | C |
| src/main/java/com/minefield/dao/CampaignDao.java | C |
| src/main/java/com/minefield/dao/ContentAdminDao.java | C |
| src/main/java/com/minefield/dao/DifficultyDao.java | BC |
| src/main/java/com/minefield/dao/EconomyDao.java | C |
| src/main/java/com/minefield/dao/GameDao.java | C |
| src/main/java/com/minefield/dao/LeaderboardDao.java | BC |
| src/main/java/com/minefield/dao/ProgressionDao.java | C |
| src/main/java/com/minefield/dao/StatisticsDao.java | C |
| src/main/java/com/minefield/database/Database.java | BCDE |
| src/main/java/com/minefield/database/DatabaseArchive.java | BCDE |
| src/main/java/com/minefield/database/DatabaseGate.java | BE |
| src/main/java/com/minefield/engine/Board.java | A |
| src/main/java/com/minefield/engine/BoardConfig.java | A |
| src/main/java/com/minefield/engine/GameMode.java | A |
| src/main/java/com/minefield/engine/GameRun.java | A |
| src/main/java/com/minefield/engine/PlayerLevel.java | A |
| src/main/java/com/minefield/engine/modes/Challenges.java | A |
| src/main/java/com/minefield/engine/solver/ModelCounter.java | A |
| src/main/java/com/minefield/engine/solver/Observation.java | A |
| src/main/java/com/minefield/engine/solver/Solver.java | A |
| src/main/java/com/minefield/security/Passwords.java | A |
| src/main/java/com/minefield/service/AccountService.java | BD |
| src/main/java/com/minefield/service/Admin.java | A |
| src/main/java/com/minefield/service/AdminCsvService.java | BCD |
| src/main/java/com/minefield/service/AdminService.java | D |
| src/main/java/com/minefield/service/AdventureAdminService.java | CD |
| src/main/java/com/minefield/service/Analytics.java | A |
| src/main/java/com/minefield/service/BackupRestoreService.java | BDE |
| src/main/java/com/minefield/service/ContentAdminService.java | D |
| src/main/java/com/minefield/service/DataAdminService.java | BD |
| src/main/java/com/minefield/service/GameService.java | CD |
| src/main/java/com/minefield/service/LeaderboardService.java | BD |
| src/main/java/com/minefield/service/ProgressionService.java | D |
| src/main/java/com/minefield/service/ShopService.java | D |
| src/main/java/com/minefield/service/StatisticsService.java | BD |
| src/main/java/com/minefield/view/AccountPanel.java | A |
| src/main/java/com/minefield/view/AdminAdventurePanel.java | C |
| src/main/java/com/minefield/view/AdminAuditPanel.java | A |
| src/main/java/com/minefield/view/AdminBackupPanel.java | BE |
| src/main/java/com/minefield/view/AdminContentPanel.java | A |
| src/main/java/com/minefield/view/AdminDashboardPanel.java | A |
| src/main/java/com/minefield/view/AdminHistoryPanel.java | A |
| src/main/java/com/minefield/view/AdminPanel.java | A |
| src/main/java/com/minefield/view/AdminResultsPanel.java | A |
| src/main/java/com/minefield/view/AdminUsersPanel.java | A |
| src/main/java/com/minefield/view/AdventurePanel.java | A |
| src/main/java/com/minefield/view/AnalyticsPanel.java | A |
| src/main/java/com/minefield/view/BoardCanvas.java | A |
| src/main/java/com/minefield/view/CampaignPanel.java | A |
| src/main/java/com/minefield/view/GameArt.java | A |
| src/main/java/com/minefield/view/GameFrame.java | A |
| src/main/java/com/minefield/view/GameStyle.java | A |
| src/main/java/com/minefield/view/GameplayAudio.java | A |
| src/main/java/com/minefield/view/LibraryPanel.java | A |
| src/main/java/com/minefield/view/MotionEffects.java | A |
| src/main/java/com/minefield/view/ProgressionPanel.java | A |
| src/main/java/com/minefield/view/RewardBanner.java | A |
| src/main/java/com/minefield/view/ShopPanel.java | A |
| src/main/java/com/minefield/view/SolverPanel.java | A |
| src/main/java/com/minefield/view/StatisticsChart.java | A |
| src/main/resources/database/V001__schema.sql | C |
| src/main/resources/database/V002__campaign.sql | C |
| src/main/resources/database/V003__official_campaign.sql | C |
| src/main/resources/database/V004__shop.sql | C |
| src/main/resources/database/V005__progression.sql | C |
| src/main/resources/database/V006__analytics.sql | C |
| src/main/resources/database/V007__admin.sql | C |
| src/main/resources/database/V008__campaign_versions.sql | C |
| src/main/resources/database/V009__content_admin.sql | C |
| src/main/resources/database/V010__maintenance_audit.sql | C |
| src/main/resources/i18n/messages.properties | A |
| src/main/resources/i18n/messages_en.properties | C |
| src/main/resources/progression/xp.properties | A |
| src/test/java/com/minefield/adventure/AdventureTest.java | A |
| src/test/java/com/minefield/audio/AudioManagerTest.java | A |
| src/test/java/com/minefield/database/DatabaseArchiveTest.java | F |
| src/test/java/com/minefield/database/DatabaseTest.java | F |
| src/test/java/com/minefield/engine/BoardTest.java | A |
| src/test/java/com/minefield/engine/ChallengesTest.java | A |
| src/test/java/com/minefield/engine/GameRunTest.java | A |
| src/test/java/com/minefield/engine/solver/SolverTest.java | A |
| src/test/java/com/minefield/service/AccountServiceTest.java | F |
| src/test/java/com/minefield/service/AdminCsvServiceTest.java | F |
| src/test/java/com/minefield/service/AdminServiceTest.java | F |
| src/test/java/com/minefield/service/AdventureAdminServiceTest.java | F |
| src/test/java/com/minefield/service/AdventureItemTest.java | F |
| src/test/java/com/minefield/service/AnalyticsServiceTest.java | F |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java | F |
| src/test/java/com/minefield/service/CampaignTest.java | F |
| src/test/java/com/minefield/service/ContentAdminServiceTest.java | F |
| src/test/java/com/minefield/service/GameServiceTest.java | F |
| src/test/java/com/minefield/service/ProgressionServiceTest.java | F |
| src/test/java/com/minefield/service/ShopServiceTest.java | F |
| src/test/java/com/minefield/view/DesktopTest.java | F |
| src/test/java/com/minefield/view/FeedbackTest.java | A |
| src/test/java/com/minefield/view/GameArtTest.java | A |
| src/test/java/com/minefield/view/MotionEffectsTest.java | A |

## Vị trí phụ thuộc

| File và dòng | Phương thức gần nhất | API/cú pháp | Nhóm |
|---|---|---|---|
| pom.xml:15 | — | sqlite-jdbc | B |
| scripts/CreateDemoAccounts.java:1 | — | minefield.data | B |
| scripts/CreateDemoAccounts.java:21 | main | .db | E |
| scripts/CreateDemoAccounts.java:40 | main | .db | E |
| scripts/CreateDemoAccounts.java:48 | main | minefield.data | B |
| src/main/java/com/minefield/Main.java:4 | — | minefield.data | B |
| src/main/java/com/minefield/Main.java:29 | main | Database.defaultFile | B |
| src/main/java/com/minefield/dao/AccountDao.java:72 | option | json_extract( | C |
| src/main/java/com/minefield/dao/AccountDao.java:89 | option | json_object( | C |
| src/main/java/com/minefield/dao/AccountDao.java:90 | option | ON CONFLICT | C |
| src/main/java/com/minefield/dao/AccountDao.java:91 | option | json_set( | C |
| src/main/java/com/minefield/dao/AdminDao.java:17 | — | org.sqlite | B |
| src/main/java/com/minefield/dao/AdminDao.java:73 | users | COLLATE NOCASE | C |
| src/main/java/com/minefield/dao/AdminDao.java:157 | audit | RETURNING | C |
| src/main/java/com/minefield/dao/AdminDao.java:227 | dashboard | datetime( | C |
| src/main/java/com/minefield/dao/AdminHistoryDao.java:9 | — | org.sqlite | B |
| src/main/java/com/minefield/dao/AdminHistoryDao.java:21 | list | rowid | C |
| src/main/java/com/minefield/dao/AdminHistoryDao.java:27 | list | rowid | C |
| src/main/java/com/minefield/dao/AdminHistoryDao.java:32 | list | instr( | C |
| src/main/java/com/minefield/dao/AdminHistoryDao.java:33 | list | instr( | C |
| src/main/java/com/minefield/dao/AdminHistoryDao.java:38 | list | rowid | C |
| src/main/java/com/minefield/dao/AdventureDao.java:33 | write | json_extract( | C |
| src/main/java/com/minefield/dao/AdventureDao.java:56 | write | ON CONFLICT, excluded. | C |
| src/main/java/com/minefield/dao/CampaignDao.java:21 | prepareCatalog | ON CONFLICT | C |
| src/main/java/com/minefield/dao/CampaignDao.java:26 | prepareCatalog | ON CONFLICT | C |
| src/main/java/com/minefield/dao/CampaignDao.java:62 | unlock | ON CONFLICT | C |
| src/main/java/com/minefield/dao/CampaignDao.java:73 | list | rowid | C |
| src/main/java/com/minefield/dao/CampaignDao.java:77 | list | json_extract( | C |
| src/main/java/com/minefield/dao/CampaignDao.java:117 | finish | json_extract( | C |
| src/main/java/com/minefield/dao/DifficultyDao.java:3 | — | minefield.data | B |
| src/main/java/com/minefield/dao/EconomyDao.java:88 | recordPurchase | ON CONFLICT, excluded. | C |
| src/main/java/com/minefield/dao/EconomyDao.java:94 | recordPurchase | ON CONFLICT | C |
| src/main/java/com/minefield/dao/EconomyDao.java:125 | recordUsage | ON CONFLICT | C |
| src/main/java/com/minefield/dao/EconomyDao.java:140 | grant | ON CONFLICT | C |
| src/main/java/com/minefield/dao/GameDao.java:71 | write | json_extract( | C |
| src/main/java/com/minefield/dao/GameDao.java:94 | write | ON CONFLICT, excluded. | C |
| src/main/java/com/minefield/dao/GameDao.java:159 | list | instr( | C |
| src/main/java/com/minefield/dao/LeaderboardDao.java:10 | — | org.sqlite | B |
| src/main/java/com/minefield/dao/ProgressionDao.java:72 | achievements | rowid | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:85 | saveAchievement | ON CONFLICT, excluded. | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:86 | saveAchievement | excluded. | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:87 | saveAchievement | excluded. | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:157 | assign | ON CONFLICT | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:180 | rewards | rowid | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:197 | missionMetrics | json_extract( | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:199 | missionMetrics | json_extract( | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:208 | achievementMetrics | rowid, unixepoch( | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:213 | achievementMetrics | julianday( | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:236 | achievementMetrics | json_extract( | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:237 | achievementMetrics | json_extract( | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:238 | achievementMetrics | json_extract( | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:239 | achievementMetrics | json_extract( | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:240 | achievementMetrics | json_extract( | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:241 | achievementMetrics | json_each( | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:242 | achievementMetrics | instr( | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:243 | achievementMetrics | json_each( | C |
| src/main/java/com/minefield/dao/ProgressionDao.java:244 | achievementMetrics | json_extract( | C |
| src/main/java/com/minefield/dao/StatisticsDao.java:196 | account | julianday( | C |
| src/main/java/com/minefield/database/Database.java:1 | — | minefield.data | B |
| src/main/java/com/minefield/database/Database.java:12 | — | org.sqlite | B |
| src/main/java/com/minefield/database/Database.java:52 | defaultFile | minefield.data | B |
| src/main/java/com/minefield/database/Database.java:54 | defaultFile | .db | E |
| src/main/java/com/minefield/database/Database.java:58 | defaultFile | .db | E |
| src/main/java/com/minefield/database/Database.java:71 | open | busy_timeout | B |
| src/main/java/com/minefield/database/Database.java:71 | open | PRAGMA | C |
| src/main/java/com/minefield/database/Database.java:72 | open | foreign_keys | B |
| src/main/java/com/minefield/database/Database.java:72 | open | PRAGMA | C |
| src/main/java/com/minefield/database/Database.java:83 | open | jdbc:sqlite | B |
| src/main/java/com/minefield/database/Database.java:115 | migrate | BEGIN IMMEDIATE | D |
| src/main/java/com/minefield/database/Database.java:118 | migrate | PRAGMA | C |
| src/main/java/com/minefield/database/Database.java:127 | migrate | PRAGMA | C |
| src/main/java/com/minefield/database/DatabaseArchive.java:1 | — | minefield.data | B |
| src/main/java/com/minefield/database/DatabaseArchive.java:21 | — | org.sqlite | B |
| src/main/java/com/minefield/database/DatabaseArchive.java:22 | — | org.sqlite | B |
| src/main/java/com/minefield/database/DatabaseArchive.java:22 | — | .DB, org.sqlite.core | E |
| src/main/java/com/minefield/database/DatabaseArchive.java:23 | — | org.sqlite | B |
| src/main/java/com/minefield/database/DatabaseArchive.java:27 | — | DatabaseArchive | E |
| src/main/java/com/minefield/database/DatabaseArchive.java:28 | — | DatabaseArchive | E |
| src/main/java/com/minefield/database/DatabaseArchive.java:49 | DatabaseArchive | .db, DatabaseArchive | E |
| src/main/java/com/minefield/database/DatabaseArchive.java:58 | backup | .db | E |
| src/main/java/com/minefield/database/DatabaseArchive.java:64 | backup | VACUUM | E |
| src/main/java/com/minefield/database/DatabaseArchive.java:74 | backup | DatabaseArchive | E |
| src/main/java/com/minefield/database/DatabaseArchive.java:94 | stage | .db | E |
| src/main/java/com/minefield/database/DatabaseArchive.java:100 | stage | .db | E |
| src/main/java/com/minefield/database/DatabaseArchive.java:139 | restore | maintenance-backups | E |
| src/main/java/com/minefield/database/DatabaseArchive.java:143 | restore | PRAGMA | C |
| src/main/java/com/minefield/database/DatabaseArchive.java:144 | restore | BEGIN EXCLUSIVE | D |
| src/main/java/com/minefield/database/DatabaseArchive.java:146 | restore | org.sqlite | B |
| src/main/java/com/minefield/database/DatabaseArchive.java:179 | verify | jdbc:sqlite | B |
| src/main/java/com/minefield/database/DatabaseArchive.java:184 | verify | PRAGMA | C |
| src/main/java/com/minefield/database/DatabaseArchive.java:187 | verify | PRAGMA | C |
| src/main/java/com/minefield/database/DatabaseArchive.java:194 | version | PRAGMA | C |
| src/main/java/com/minefield/database/DatabaseArchive.java:199 | schema | sqlite_schema | C |
| src/main/java/com/minefield/database/DatabaseArchive.java:207 | open | SQLiteConfig, org.sqlite | B |
| src/main/java/com/minefield/database/DatabaseArchive.java:211 | open | jdbc:sqlite | B |
| src/main/java/com/minefield/database/DatabaseArchive.java:242 | sidecars | wal | E |
| src/main/java/com/minefield/database/DatabaseArchive.java:245 | cleanup | wal | E |
| src/main/java/com/minefield/database/DatabaseGate.java:1 | — | minefield.data | B |
| src/main/java/com/minefield/database/DatabaseGate.java:6 | — | FileLock | E |
| src/main/java/com/minefield/database/DatabaseGate.java:22 | — | FileLock | E |
| src/main/java/com/minefield/database/DatabaseGate.java:44 | forFile | tryLock( | E |
| src/main/java/com/minefield/database/DatabaseGate.java:63 | awaitInitialization | FileLock | E |
| src/main/java/com/minefield/database/DatabaseGate.java:65 | awaitInitialization | FileLock | E |
| src/main/java/com/minefield/database/DatabaseGate.java:66 | awaitInitialization | tryLock( | E |
| src/main/java/com/minefield/database/DatabaseGate.java:84 | awaitInitialization | tryLock( | E |
| src/main/java/com/minefield/database/DatabaseGate.java:105 | awaitInitialization | FileLock | E |
| src/main/java/com/minefield/database/DatabaseGate.java:116 | awaitInitialization | tryLock( | E |
| src/main/java/com/minefield/database/DatabaseGate.java:119 | awaitInitialization | tryLock( | E |
| src/main/java/com/minefield/database/DatabaseGate.java:128 | awaitInitialization | tryLock( | E |
| src/main/java/com/minefield/database/DatabaseGate.java:141 | ensureChannel | .lck | E |
| src/main/java/com/minefield/service/AccountService.java:7 | — | minefield.data | B |
| src/main/java/com/minefield/service/AccountService.java:78 | shop | adminTransaction( | D |
| src/main/java/com/minefield/service/AccountService.java:84 | shop | BEGIN IMMEDIATE | D |
| src/main/java/com/minefield/service/AccountService.java:224 | write | BEGIN IMMEDIATE | D |
| src/main/java/com/minefield/service/AdminCsvService.java:41 | export | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminCsvService.java:51 | export | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminCsvService.java:58 | export | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminCsvService.java:131 | catalog | rowId | C |
| src/main/java/com/minefield/service/AdminService.java:38 | actor | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminService.java:42 | dashboard | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminService.java:46 | users | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminService.java:55 | player | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminService.java:64 | records | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminService.java:75 | missions | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminService.java:83 | history | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminService.java:94 | results | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminService.java:105 | result | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminService.java:110 | replay | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminService.java:128 | replay | BEGIN IMMEDIATE | D |
| src/main/java/com/minefield/service/AdminService.java:130 | setLocked | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminService.java:147 | exclude | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminService.java:160 | restore | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminService.java:172 | actors | adminTransaction( | D |
| src/main/java/com/minefield/service/AdminService.java:176 | logs | adminTransaction( | D |
| src/main/java/com/minefield/service/AdventureAdminService.java:20 | Version | rowId | C |
| src/main/java/com/minefield/service/AdventureAdminService.java:46 | catalog | adminTransaction( | D |
| src/main/java/com/minefield/service/AdventureAdminService.java:55 | chapter | adminTransaction( | D |
| src/main/java/com/minefield/service/AdventureAdminService.java:70 | save | adminTransaction( | D |
| src/main/java/com/minefield/service/AdventureAdminService.java:86 | save | rowId | C |
| src/main/java/com/minefield/service/AdventureAdminService.java:97 | validate | adminTransaction( | D |
| src/main/java/com/minefield/service/AdventureAdminService.java:121 | validate | adminTransaction( | D |
| src/main/java/com/minefield/service/AdventureAdminService.java:124 | validate | rowId | C |
| src/main/java/com/minefield/service/AdventureAdminService.java:134 | publish | adminTransaction( | D |
| src/main/java/com/minefield/service/AdventureAdminService.java:144 | publish | rowId | C |
| src/main/java/com/minefield/service/AdventureAdminService.java:157 | find | rowId | C |
| src/main/java/com/minefield/service/BackupRestoreService.java:5 | — | minefield.data | B |
| src/main/java/com/minefield/service/BackupRestoreService.java:6 | — | minefield.data | B |
| src/main/java/com/minefield/service/BackupRestoreService.java:6 | — | DatabaseArchive | E |
| src/main/java/com/minefield/service/BackupRestoreService.java:7 | — | minefield.data | B |
| src/main/java/com/minefield/service/BackupRestoreService.java:7 | — | DatabaseArchive | E |
| src/main/java/com/minefield/service/BackupRestoreService.java:22 | — | DatabaseArchive | E |
| src/main/java/com/minefield/service/BackupRestoreService.java:27 | — | DatabaseArchive | E |
| src/main/java/com/minefield/service/BackupRestoreService.java:31 | backup | adminTransaction( | D |
| src/main/java/com/minefield/service/BackupRestoreService.java:35 | backup | adminTransaction( | D |
| src/main/java/com/minefield/service/BackupRestoreService.java:48 | inspect | adminTransaction( | D |
| src/main/java/com/minefield/service/BackupRestoreService.java:54 | restore | adminTransaction( | D |
| src/main/java/com/minefield/service/BackupRestoreService.java:61 | restore | adminTransaction( | D |
| src/main/java/com/minefield/service/BackupRestoreService.java:82 | recordFailure | DatabaseArchive | E |
| src/main/java/com/minefield/service/BackupRestoreService.java:96 | journal | DatabaseArchive | E |
| src/main/java/com/minefield/service/ContentAdminService.java:33 | shop | adminTransaction( | D |
| src/main/java/com/minefield/service/ContentAdminService.java:37 | templates | adminTransaction( | D |
| src/main/java/com/minefield/service/ContentAdminService.java:42 | editShop | adminTransaction( | D |
| src/main/java/com/minefield/service/ContentAdminService.java:57 | editTemplate | adminTransaction( | D |
| src/main/java/com/minefield/service/ContentAdminService.java:76 | createMission | adminTransaction( | D |
| src/main/java/com/minefield/service/DataAdminService.java:30 | history | adminTransaction( | D |
| src/main/java/com/minefield/service/GameService.java:53 | save | .transaction( | D |
| src/main/java/com/minefield/service/GameService.java:77 | itemQuantity | .transaction( | D |
| src/main/java/com/minefield/service/GameService.java:82 | itemQuantities | .transaction( | D |
| src/main/java/com/minefield/service/GameService.java:101 | useItem | .transaction( | D |
| src/main/java/com/minefield/service/GameService.java:155 | campaign | .transaction( | D |
| src/main/java/com/minefield/service/GameService.java:164 | startAdventure | .transaction( | D |
| src/main/java/com/minefield/service/GameService.java:174 | loadAdventure | .transaction( | D |
| src/main/java/com/minefield/service/GameService.java:186 | replayAdventure | .transaction( | D |
| src/main/java/com/minefield/service/GameService.java:195 | discardAdventure | .transaction( | D |
| src/main/java/com/minefield/service/GameService.java:219 | save | .transaction( | D |
| src/main/java/com/minefield/service/GameService.java:242 | recoverInterrupted | .transaction( | D |
| src/main/java/com/minefield/service/GameService.java:245 | recoverInterrupted | json_extract( | C |
| src/main/java/com/minefield/service/GameService.java:269 | daily | .transaction( | D |
| src/main/java/com/minefield/service/GameService.java:272 | daily | ON CONFLICT | C |
| src/main/java/com/minefield/service/GameService.java:314 | streak | .transaction( | D |
| src/main/java/com/minefield/service/GameService.java:342 | load | .transaction( | D |
| src/main/java/com/minefield/service/GameService.java:354 | replay | .transaction( | D |
| src/main/java/com/minefield/service/GameService.java:367 | list | .transaction( | D |
| src/main/java/com/minefield/service/GameService.java:376 | discard | .transaction( | D |
| src/main/java/com/minefield/service/LeaderboardService.java:19 | list | .transaction( | D |
| src/main/java/com/minefield/service/LeaderboardService.java:23 | list | adminTransaction( | D |
| src/main/java/com/minefield/service/LeaderboardService.java:26 | list | adminTransaction( | D |
| src/main/java/com/minefield/service/ProgressionService.java:51 | overview | .transaction( | D |
| src/main/java/com/minefield/service/ProgressionService.java:64 | missionHistory | .transaction( | D |
| src/main/java/com/minefield/service/ProgressionService.java:88 | rewardHistory | .transaction( | D |
| src/main/java/com/minefield/service/ProgressionService.java:103 | claimAchievement | .transaction( | D |
| src/main/java/com/minefield/service/ProgressionService.java:113 | claimMission | .transaction( | D |
| src/main/java/com/minefield/service/ShopService.java:31 | balance | .transaction( | D |
| src/main/java/com/minefield/service/ShopService.java:35 | overview | .transaction( | D |
| src/main/java/com/minefield/service/ShopService.java:44 | buy | .transaction( | D |
| src/main/java/com/minefield/service/ShopService.java:71 | equip | .transaction( | D |
| src/main/java/com/minefield/service/ShopService.java:84 | history | .transaction( | D |
| src/main/java/com/minefield/service/StatisticsService.java:32 | dashboard | .transaction( | D |
| src/main/java/com/minefield/service/StatisticsService.java:39 | records | .transaction( | D |
| src/main/java/com/minefield/service/StatisticsService.java:44 | stages | .transaction( | D |
| src/main/java/com/minefield/service/StatisticsService.java:48 | detail | .transaction( | D |
| src/main/java/com/minefield/service/StatisticsService.java:51 | detail | .transaction( | D |
| src/main/java/com/minefield/service/StatisticsService.java:70 | verifyNoGuess | .transaction(, adminTransaction( | D |
| src/main/java/com/minefield/service/StatisticsService.java:87 | verifyNoGuess | adminTransaction( | D |
| src/main/java/com/minefield/service/StatisticsService.java:88 | verifyNoGuess | .transaction( | D |
| src/main/java/com/minefield/view/AdminAdventurePanel.java:77 | fill | rowId | C |
| src/main/java/com/minefield/view/AdminBackupPanel.java:3 | — | minefield.data | B |
| src/main/java/com/minefield/view/AdminBackupPanel.java:3 | — | DatabaseArchive | E |
| src/main/java/com/minefield/view/AdminBackupPanel.java:4 | — | minefield.data | B |
| src/main/java/com/minefield/view/AdminBackupPanel.java:4 | — | DatabaseArchive | E |
| src/main/java/com/minefield/view/AdminBackupPanel.java:81 | choose | DatabaseArchive | E |
| src/main/resources/database/V001__schema.sql:3 | — | COLLATE NOCASE | C |
| src/main/resources/database/V001__schema.sql:8 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:18 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:24 | — | json_valid( | C |
| src/main/resources/database/V001__schema.sql:25 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:31 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:40 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:48 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:59 | — | json_valid( | C |
| src/main/resources/database/V001__schema.sql:62 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:69 | — | json_valid( | C |
| src/main/resources/database/V001__schema.sql:73 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:92 | — | json_valid( | C |
| src/main/resources/database/V001__schema.sql:96 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:105 | — | json_valid( | C |
| src/main/resources/database/V001__schema.sql:107 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:114 | — | json_valid( | C |
| src/main/resources/database/V001__schema.sql:116 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:129 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:137 | — | json_valid( | C |
| src/main/resources/database/V001__schema.sql:138 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:146 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:157 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:168 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:177 | — | json_valid( | C |
| src/main/resources/database/V001__schema.sql:179 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:188 | — | json_valid( | C |
| src/main/resources/database/V001__schema.sql:190 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:200 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:208 | — | json_valid( | C |
| src/main/resources/database/V001__schema.sql:210 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:221 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:232 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:243 | — | STRICT | C |
| src/main/resources/database/V001__schema.sql:247 | — | CREATE UNIQUE INDEX | C |
| src/main/resources/database/V001__schema.sql:251 | — | CREATE UNIQUE INDEX | C |
| src/main/resources/database/V001__schema.sql:255 | — | CREATE UNIQUE INDEX | C |
| src/main/resources/database/V001__schema.sql:267 | — | CREATE TRIGGER | C |
| src/main/resources/database/V001__schema.sql:270 | — | RAISE( | C |
| src/main/resources/database/V003__official_campaign.sql:6 | — | json_valid( | C |
| src/main/resources/database/V004__shop.sql:12 | — | ON CONFLICT | C |
| src/main/resources/database/V004__shop.sql:23 | — | ON CONFLICT | C |
| src/main/resources/database/V006__analytics.sql:9 | — | CREATE TRIGGER | C |
| src/main/resources/database/V006__analytics.sql:12 | — | RAISE( | C |
| src/main/resources/database/V006__analytics.sql:29 | — | rowid | C |
| src/main/resources/database/V006__analytics.sql:32 | — | json_extract( | C |
| src/main/resources/database/V006__analytics.sql:33 | — | json_extract( | C |
| src/main/resources/database/V006__analytics.sql:34 | — | json_extract( | C |
| src/main/resources/database/V006__analytics.sql:35 | — | json_extract( | C |
| src/main/resources/database/V006__analytics.sql:36 | — | json_extract( | C |
| src/main/resources/database/V006__analytics.sql:37 | — | json_extract( | C |
| src/main/resources/database/V006__analytics.sql:39 | — | json_extract( | C |
| src/main/resources/database/V006__analytics.sql:40 | — | json_extract( | C |
| src/main/resources/database/V006__analytics.sql:41 | — | json_extract( | C |
| src/main/resources/database/V006__analytics.sql:60 | — | json_extract( | C |
| src/main/resources/database/V006__analytics.sql:61 | — | json_extract( | C |
| src/main/resources/database/V006__analytics.sql:62 | — | json_extract( | C |
| src/main/resources/database/V006__analytics.sql:63 | — | json_extract( | C |
| src/main/resources/database/V006__analytics.sql:64 | — | json_extract( | C |
| src/main/resources/database/V007__admin.sql:5 | — | json_valid( | C |
| src/main/resources/database/V007__admin.sql:9 | — | json_valid( | C |
| src/main/resources/database/V007__admin.sql:25 | — | CREATE TRIGGER | C |
| src/main/resources/database/V007__admin.sql:27 | — | RAISE( | C |
| src/main/resources/database/V007__admin.sql:32 | — | CREATE TRIGGER | C |
| src/main/resources/database/V007__admin.sql:34 | — | RAISE( | C |
| src/main/resources/database/V007__admin.sql:49 | — | rowid | C |
| src/main/resources/database/V007__admin.sql:52 | — | json_extract( | C |
| src/main/resources/database/V007__admin.sql:53 | — | json_extract( | C |
| src/main/resources/database/V007__admin.sql:54 | — | json_extract( | C |
| src/main/resources/database/V007__admin.sql:55 | — | json_extract( | C |
| src/main/resources/database/V007__admin.sql:56 | — | json_extract( | C |
| src/main/resources/database/V007__admin.sql:57 | — | json_extract( | C |
| src/main/resources/database/V007__admin.sql:59 | — | json_extract( | C |
| src/main/resources/database/V007__admin.sql:60 | — | json_extract( | C |
| src/main/resources/database/V007__admin.sql:61 | — | json_extract( | C |
| src/main/resources/database/V007__admin.sql:79 | — | json_extract( | C |
| src/main/resources/database/V007__admin.sql:80 | — | json_extract( | C |
| src/main/resources/database/V007__admin.sql:81 | — | json_extract( | C |
| src/main/resources/database/V007__admin.sql:82 | — | json_extract( | C |
| src/main/resources/database/V007__admin.sql:83 | — | json_extract( | C |
| src/main/resources/database/V008__campaign_versions.sql:11 | — | json_valid( | C |
| src/main/resources/database/V008__campaign_versions.sql:17 | — | CREATE UNIQUE INDEX | C |
| src/main/resources/database/V009__content_admin.sql:9 | — | json_valid( | C |
| src/main/resources/database/V009__content_admin.sql:14 | — | json_valid( | C |
| src/main/resources/i18n/messages_en.properties:232 | — | returning | C |
| src/test/java/com/minefield/adventure/AdventureTest.java:66 | stageIndices | printf( | C |
| src/test/java/com/minefield/database/DatabaseArchiveTest.java:1 | — | minefield.data | B |
| src/test/java/com/minefield/database/DatabaseArchiveTest.java:13 | — | DatabaseArchive | E |
| src/test/java/com/minefield/database/DatabaseArchiveTest.java:17 | — | .db | E |
| src/test/java/com/minefield/database/DatabaseArchiveTest.java:18 | — | DatabaseArchive | E |
| src/test/java/com/minefield/database/DatabaseArchiveTest.java:22 | — | .db | E |
| src/test/java/com/minefield/database/DatabaseArchiveTest.java:29 | — | PRAGMA | C |
| src/test/java/com/minefield/database/DatabaseArchiveTest.java:30 | — | PRAGMA | C |
| src/test/java/com/minefield/database/DatabaseArchiveTest.java:34 | — | .db | E |
| src/test/java/com/minefield/database/DatabaseArchiveTest.java:35 | — | DatabaseArchive | E |
| src/test/java/com/minefield/database/DatabaseArchiveTest.java:64 | — | .db | E |
| src/test/java/com/minefield/database/DatabaseArchiveTest.java:88 | — | PRAGMA | C |
| src/test/java/com/minefield/database/DatabaseTest.java:1 | — | minefield.data | B |
| src/test/java/com/minefield/database/DatabaseTest.java:23 | number | .db | E |
| src/test/java/com/minefield/database/DatabaseTest.java:26 | number | sqlite_schema | C |
| src/test/java/com/minefield/database/DatabaseTest.java:33 | number | PRAGMA | C |
| src/test/java/com/minefield/database/DatabaseTest.java:34 | number | foreign_keys | B |
| src/test/java/com/minefield/database/DatabaseTest.java:34 | number | PRAGMA | C |
| src/test/java/com/minefield/database/DatabaseTest.java:45 | number | .db | E |
| src/test/java/com/minefield/database/DatabaseTest.java:50 | number | sqlite_schema | C |
| src/test/java/com/minefield/database/DatabaseTest.java:51 | number | PRAGMA | C |
| src/test/java/com/minefield/database/DatabaseTest.java:52 | number | PRAGMA | C |
| src/test/java/com/minefield/database/DatabaseTest.java:54 | number | PRAGMA | C |
| src/test/java/com/minefield/database/DatabaseTest.java:60 | number | .db | E |
| src/test/java/com/minefield/database/DatabaseTest.java:72 | number | .db | E |
| src/test/java/com/minefield/database/DatabaseTest.java:95 | number | .db | E |
| src/test/java/com/minefield/database/DatabaseTest.java:108 | number | PRAGMA | C |
| src/test/java/com/minefield/service/AccountServiceTest.java:4 | — | minefield.data | B |
| src/test/java/com/minefield/service/AccountServiceTest.java:39 | — | .db | E |
| src/test/java/com/minefield/service/AccountServiceTest.java:109 | — | json_extract( | C |
| src/test/java/com/minefield/service/AdminCsvServiceTest.java:4 | — | minefield.data | B |
| src/test/java/com/minefield/service/AdminCsvServiceTest.java:27 | — | .db | E |
| src/test/java/com/minefield/service/AdminCsvServiceTest.java:67 | — | CREATE TRIGGER | C |
| src/test/java/com/minefield/service/AdminCsvServiceTest.java:68 | — | RAISE( | C |
| src/test/java/com/minefield/service/AdminServiceTest.java:9 | — | minefield.data | B |
| src/test/java/com/minefield/service/AdminServiceTest.java:42 | — | .db | E |
| src/test/java/com/minefield/service/AdminServiceTest.java:285 | — | .db | E |
| src/test/java/com/minefield/service/AdminServiceTest.java:294 | — | PRAGMA | C |
| src/test/java/com/minefield/service/AdminServiceTest.java:307 | — | PRAGMA | C |
| src/test/java/com/minefield/service/AdminServiceTest.java:308 | — | sqlite_master | C |
| src/test/java/com/minefield/service/AdminServiceTest.java:356 | failAudit | CREATE TRIGGER | C |
| src/test/java/com/minefield/service/AdminServiceTest.java:357 | failAudit | RAISE( | C |
| src/test/java/com/minefield/service/AdventureAdminServiceTest.java:6 | — | minefield.data | B |
| src/test/java/com/minefield/service/AdventureAdminServiceTest.java:23 | — | .db | E |
| src/test/java/com/minefield/service/AdventureAdminServiceTest.java:92 | first | CREATE TRIGGER | C |
| src/test/java/com/minefield/service/AdventureAdminServiceTest.java:93 | first | RAISE( | C |
| src/test/java/com/minefield/service/AdventureItemTest.java:12 | — | minefield.data | B |
| src/test/java/com/minefield/service/AdventureItemTest.java:39 | — | .db | E |
| src/test/java/com/minefield/service/AdventureItemTest.java:159 | logCount | CREATE TRIGGER, RAISE( | C |
| src/test/java/com/minefield/service/AdventureItemTest.java:226 | tryPotion | CREATE TRIGGER, RAISE( | C |
| src/test/java/com/minefield/service/AdventureItemTest.java:261 | fundPurchase | .db | E |
| src/test/java/com/minefield/service/AdventureItemTest.java:293 | main | BEGIN IMMEDIATE | D |
| src/test/java/com/minefield/service/AnalyticsServiceTest.java:6 | — | minefield.data | B |
| src/test/java/com/minefield/service/AnalyticsServiceTest.java:33 | — | .db | E |
| src/test/java/com/minefield/service/AnalyticsServiceTest.java:257 | openAccounts | .db | E |
| src/test/java/com/minefield/service/AnalyticsServiceTest.java:265 | openAccounts | PRAGMA | C |
| src/test/java/com/minefield/service/AnalyticsServiceTest.java:271 | openAccounts | PRAGMA | C |
| src/test/java/com/minefield/service/AnalyticsServiceTest.java:272 | openAccounts | sqlite_master | C |
| src/test/java/com/minefield/service/AnalyticsServiceTest.java:296 | openAccounts | printf( | C |
| src/test/java/com/minefield/service/AnalyticsServiceTest.java:323 | makeDaily | INSERT OR IGNORE | C |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:8 | — | minefield.data | B |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:9 | — | minefield.data | B |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:9 | — | DatabaseArchive | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:23 | — | .db | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:45 | — | DatabaseArchive | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:47 | — | PRAGMA | C |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:47 | — | WAL, journal_mode, wal | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:48 | — | WAL | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:49 | — | .db, wal | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:56 | — | WAL | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:62 | — | WAL | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:76 | — | .db | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:80 | — | .db | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:81 | — | DatabaseArchive | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:83 | — | .db | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:84 | — | DatabaseArchive | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:85 | — | .db | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:88 | — | PRAGMA | C |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:90 | — | DatabaseArchive | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:91 | — | .db | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:92 | — | PRAGMA | C |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:93 | — | DatabaseArchive | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:96 | — | DatabaseArchive | E |
| src/test/java/com/minefield/service/BackupRestoreServiceTest.java:98 | — | maintenance-backups | E |
| src/test/java/com/minefield/service/CampaignTest.java:6 | — | minefield.data | B |
| src/test/java/com/minefield/service/CampaignTest.java:25 | — | .db | E |
| src/test/java/com/minefield/service/CampaignTest.java:52 | solve | CREATE TRIGGER, RAISE( | C |
| src/test/java/com/minefield/service/CampaignTest.java:68 | solve | .db | E |
| src/test/java/com/minefield/service/CampaignTest.java:167 | solve | .db | E |
| src/test/java/com/minefield/service/CampaignTest.java:175 | solve | PRAGMA | C |
| src/test/java/com/minefield/service/CampaignTest.java:199 | solve | CREATE TRIGGER, RAISE( | C |
| src/test/java/com/minefield/service/CampaignTest.java:201 | solve | PRAGMA | C |
| src/test/java/com/minefield/service/CampaignTest.java:229 | solve | .db | E |
| src/test/java/com/minefield/service/CampaignTest.java:232 | solve | PRAGMA | C |
| src/test/java/com/minefield/service/ContentAdminServiceTest.java:9 | — | minefield.data | B |
| src/test/java/com/minefield/service/ContentAdminServiceTest.java:30 | — | .db | E |
| src/test/java/com/minefield/service/ContentAdminServiceTest.java:61 | — | CREATE TRIGGER | C |
| src/test/java/com/minefield/service/ContentAdminServiceTest.java:62 | — | RAISE( | C |
| src/test/java/com/minefield/service/GameServiceTest.java:5 | — | minefield.data | B |
| src/test/java/com/minefield/service/GameServiceTest.java:24 | — | .db | E |
| src/test/java/com/minefield/service/GameServiceTest.java:51 | — | .db | E |
| src/test/java/com/minefield/service/GameServiceTest.java:86 | — | CREATE TRIGGER, RAISE( | C |
| src/test/java/com/minefield/service/GameServiceTest.java:190 | — | json_set( | C |
| src/test/java/com/minefield/service/GameServiceTest.java:205 | — | CREATE TRIGGER, RAISE( | C |
| src/test/java/com/minefield/service/ProgressionServiceTest.java:13 | — | minefield.data | B |
| src/test/java/com/minefield/service/ProgressionServiceTest.java:51 | — | .db | E |
| src/test/java/com/minefield/service/ProgressionServiceTest.java:102 | — | .db | E |
| src/test/java/com/minefield/service/ProgressionServiceTest.java:297 | — | json_set( | C |
| src/test/java/com/minefield/service/ProgressionServiceTest.java:339 | — | CREATE TRIGGER, RAISE( | C |
| src/test/java/com/minefield/service/ProgressionServiceTest.java:355 | — | CREATE TRIGGER | C |
| src/test/java/com/minefield/service/ProgressionServiceTest.java:356 | — | RAISE( | C |
| src/test/java/com/minefield/service/ProgressionServiceTest.java:392 | crashAroundClaim | .db | E |
| src/test/java/com/minefield/service/ProgressionServiceTest.java:412 | main | .transaction( | D |
| src/test/java/com/minefield/service/ProgressionServiceTest.java:428 | main | .db | E |
| src/test/java/com/minefield/service/ProgressionServiceTest.java:437 | main | PRAGMA | C |
| src/test/java/com/minefield/service/ShopServiceTest.java:9 | — | minefield.data | B |
| src/test/java/com/minefield/service/ShopServiceTest.java:38 | — | .db | E |
| src/test/java/com/minefield/service/ShopServiceTest.java:73 | reject | .db | E |
| src/test/java/com/minefield/service/ShopServiceTest.java:118 | reject | CREATE TRIGGER, RAISE( | C |
| src/test/java/com/minefield/service/ShopServiceTest.java:194 | reject | CREATE TRIGGER, RAISE( | C |
| src/test/java/com/minefield/service/ShopServiceTest.java:246 | reject | .db | E |
| src/test/java/com/minefield/service/ShopServiceTest.java:254 | reject | PRAGMA | C |
| src/test/java/com/minefield/view/DesktopTest.java:6 | — | minefield.data | B |
| src/test/java/com/minefield/view/DesktopTest.java:72 | fill | .db | E |
| src/test/java/com/minefield/view/DesktopTest.java:161 | signInProgression | .db | E |
| src/test/java/com/minefield/view/DesktopTest.java:246 | analyticsBoard | .db | E |
| src/test/java/com/minefield/view/DesktopTest.java:337 | loginForAdmin | .db | E |
| src/test/java/com/minefield/view/DesktopTest.java:402 | chooseMotion | .db | E |
| src/test/java/com/minefield/view/DesktopTest.java:493 | chooseMotion | .db | E |
| src/test/java/com/minefield/view/DesktopTest.java:696 | awaitTable | .db | E |
| src/test/java/com/minefield/view/DesktopTest.java:737 | awaitTable | .db | E |
| src/test/java/com/minefield/view/DesktopTest.java:812 | awaitTable | .db | E |
| src/test/java/com/minefield/view/DesktopTest.java:862 | awaitTable | CREATE TRIGGER | C |
| src/test/java/com/minefield/view/DesktopTest.java:864 | awaitTable | RAISE( | C |
| src/test/java/com/minefield/view/DesktopTest.java:912 | awaitTable | .db | E |
| src/test/java/com/minefield/view/DesktopTest.java:1012 | visits | .db | E |
| src/test/java/com/minefield/view/DesktopTest.java:1020 | visits | minefield.data | B |
| src/test/java/com/minefield/view/DesktopTest.java:1122 | main | .db | E |
| src/test/java/com/minefield/view/DesktopTest.java:1220 | capture | .db | E |
| src/test/java/com/minefield/view/DesktopTest.java:1261 | capture | .db | E |
| src/test/java/com/minefield/view/DesktopTest.java:1334 | capture | .db | E |
| src/test/java/com/minefield/view/DesktopTest.java:1380 | capture | .db | E |

## Ca hồi quy theo vị trí

| Vùng | Kết quả cần đối chiếu | Suite liên quan |
|---|---|---|
| AdminDao.audit (INSERT … RETURNING id) | Lấy generated key cùng connection trước khi gắn quyết định vào kết quả hoặc bản màn | AdminServiceTest, AdventureAdminServiceTest |
| ProgressionDao và StatisticsDao, julianday − row_number() | Dùng DATEDIFF theo DATE với mốc cố định để giữ nhóm ngày liên tiếp, UTC cho epoch và tie-breaker sequence | ProgressionServiceTest, AnalyticsServiceTest |
| AdminHistoryDao/ContentAdminDao, instr/substr | Kiểm vị trí bắt đầu 1, phân tách event_key, tìm kiếm theo collation và phân trang ổn định | AdminCsvServiceTest, ContentAdminServiceTest |
| CampaignDao, AdventureDao, GameDao | Cùng một kết nối khi thêm lượt, cập nhật snapshot, hoàn màn và reward | CampaignTest, AdventureItemTest, GameServiceTest |
| DatabaseGate và DatabaseArchive | Khóa migration riêng với maintenance và chặn JVM cũ sau restore | DatabaseTest, DatabaseArchiveTest, BackupRestoreServiceTest |
| Bộ tài nguyên i18n và thông báo startup | Đổi thông báo lỗi file/đường dẫn thành server, quyền, TLS hoặc schema; thử cả vi/en ở JAR và EXE | DesktopTest và smoke hai launcher |
