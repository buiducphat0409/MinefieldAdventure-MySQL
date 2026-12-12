# Adventure, Economy và Progression trên MySQL

## 10B.2.6 · Màn độc lập và hiệu ứng có phiên bản

`adventure_levels.position` giữ 1–6 cho Campaign trong mỗi chương và cấp từ 7 cho màn độc lập. Admin tạo hoặc sao chép thành một ID mới, kiểm Validator, phát hành rồi bật/tắt phiên bản đã phát hành mới nhất. Ghi dữ liệu và audit nằm trong cùng transaction. Runtime lấy khóa chia sẻ khi mở ván độc lập, đối chiếu phiên bản đang bật rồi ghi slot. Các ván độc lập giữ ảnh layout và journal riêng, có Save/Load và Replay. Kết quả của chúng nằm ngoài tiến trình, sao, thưởng và kỷ lục Campaign. [Cách thao tác](admin-guide.md).

`AdventureEngine.Item.code()` dùng chung cho tra mục trong catalog, số lượng, tiêu hao và icon. `items.effect_json` lưu tham số và revision. Actor Admin giữ khóa ghi hàng cửa hàng khi sửa. Giao dịch dùng đồ giữ khóa chia sẻ tương ứng, đọc cấu hình và chốt cùng journal, biên nhận và số lượng. Gửi lại UUID đọc biên nhận đã ghi. Codec v1–v3 dùng thông số gốc. Thao tác theo phiên bản cấu hình mới sinh archive v4, ghi tham số trong `ItemUse` và số lần chặn còn lại trong snapshot. Nạp lại và Replay dùng dữ liệu đã chốt. [Biên bản](test-results.md).

## Kết quả kiểm toán 11A.4

Danh sách Campaign dùng đúng phiên bản đã đọc. Màn 30, hai ván tăng XP, hai phiên tranh bình cuối và sửa template trong khi claim đã được kiểm với giao dịch thật giao nhau. [Ma trận và bằng chứng](mysql-consistency-audit.md).

11A.3b dùng MySQL V001 qua AccountService(MySqlConnectionFactory). Các nghiệp vụ bên dưới dùng cùng Connection và cùng chủ phiên. Launcher phát hành 0.7.0 khởi tạo AccountService(Database) cho SQLite. Harness MySQL chọn backend tường minh. Statistics, Leaderboard, các màn quản trị và CSV thuộc 11A.3c.

## Trách nhiệm theo file

| File Java trong com.minefield | API và trách nhiệm |
|---|---|
| dao/GameDao.java | writeSlot nhận UUID, revision và snapshot. SQLite dùng ON CONFLICT, MySQL dùng alias incoming và ON DUPLICATE KEY UPDATE. Board và Adventure dùng chung format JSON và bảng saved_games. isMySql xác định dialect từ JDBC metadata. |
| dao/AdventureDao.java | write nhận owner, UUID, archive v1–v4, expected revision và số lượt đã commit. Ghi CAS trên game_sessions, thêm game_moves theo seq rồi upsert hoặc xóa slot. MySQL giới hạn UPDATE ở trạng thái chưa terminal. read xác minh owner, định dạng, revision, seq và snapshot. |
| dao/CampaignDao.java | prepare dùng catalog V001, route đọc active và draft để dựng đúng 30 slot. begin đối chiếu level_key/version, tăng attempts, gắn level_id. finish ghi receipt, wins, best_stars và mở khóa. list dùng sequence cho slot gần nhất, GROUP BY level_id cho hai kỷ lục. receipt đọc đúng UUID và owner để phục hồi lần gửi lại. |
| dao/EconomyDao.java | balance/items đọc profile, catalog và Inventory. lockCatalogItem khóa chia sẻ hàng giá lúc mua. debit và consumeOne kiểm Gold hoặc quantity trước khi trừ bằng UPDATE có điều kiện. recordPurchase upsert kho rồi ghi UUID giao dịch. recordUsage ghi UUID, request và Turn. grant ghi khóa sự kiện rồi tăng Gold và XP với kiểm giới hạn long. history hợp nhất hai nhánh sổ Gold với thứ tự ổn định. |
| dao/ProgressionDao.java | recordResult chụp epoch progression_at cho kết quả hợp lệ. achievements đọc rule đã chụp, saveAchievement cập nhật tiến trình và chốt unlocked_at. assign chụp mẫu nhiệm vụ, advance và claim chuyển state có điều kiện. Metrics dùng COUNT(CASE), cửa sổ phiên, JSON_SEARCH trong MySQL, DATE/epoch UTC và sequence V001. rewards trả lịch sử theo created_at và sequence. |
| service/AccountService.java | Constructor MySQL tiếp tục dùng factory đã nghiệm thu. progression() và shop() cung cấp Service trên cùng backend. Transaction ghi lấy khóa hàng users trước khi xác thực quyền và truyền owner; lỗi JDBC dùng SQLState, mã vendor và thông báo an toàn. Constructor nhận Clock nội bộ dùng cho kiểm chuyển kỳ. |
| service/ShopService.java | buy nhận Purchase, xử lý biên nhận cũ, khóa giá rồi đọc catalog, kiểm quote và stock, ghi debit/inventory/ledger và đánh giá thành tích trong transaction do AccountService mở. equip chỉ cho item trang trí sở hữu, trả Overview sau commit. |
| service/GameService.java | Writer và AdventureWriter cập nhật revision/tiền tố sau commit; gửi lại archive terminal khớp trả bản ghi cũ hoặc no-op. Adventure, mua/dùng đồ, nhận thưởng và Daily đều dùng cùng backend. GameService gọi ShopService và ProgressionService với chính Connection đang ghi ván. |
| service/ProgressionService.java | Dùng nguyên logic phân phối XP, quy tắc thành tích và nhiệm vụ. overview/claim mở transaction AccountService. boardResult, adventureResult và economyChanged nhận Connection do caller sở hữu để commit cùng ván hoặc mua. |
| view/AccountPanel.java | readProfile lấy trạng thái trang bị từ ShopService và tiến trình từ ProgressionService trên cùng backend của phiên. JDBC và PBKDF2 chạy ngoài EDT qua SwingWorker. Các nút Analytics và Admin phụ thuộc đường launcher tích hợp. |
| Kiểm thử MySqlAdventureEconomyIT | Fixture kiểm catalog JDBC, user và cổng 3306 trước ghi. Dọn theo owner và UUID, có CHECK chỉ cho UUID fixture nhằm tạo lỗi snapshot. Hai JVM con xác minh mở lại và ngắt trước/sau commit. |
| Kiểm thử MySqlPersistenceIT và MySqlAccountSwingIT | Giữ các ca 11A.3a. Thay phép kiểm chặn terminal bằng phép kiểm hoàn thành thật và gửi lại không cấp thêm. Bổ sung dọn nhiệm vụ và thành tích sinh từ luồng mới, giữ các trigger V001. |

## Campaign, layout và archive

Năm chương và 30 slot lấy từ route chính thức; MySQL đọc V001 và phiên bản active đã lưu. Catalog mở khóa màn đầu cho đúng owner, trò chơi gắn tuần tự phiên mới với level_id theo version. Khi thắng, CampaignDao.finish ghi kết quả, cộng lượt thắng, giữ best_stars bằng giá trị lớn nhất và mở màn kế tiếp nếu đây là thắng đầu trên mã logic. Hai kỷ lục thời gian và lượt lấy từ kết quả cùng level_id. Phiên bản mới có thể cải thiện sao, còn lần thắng đầu thuộc mã logic chung. Các phiên trial không tính vào tiến trình chính thức.

Snapshot và Turn đọc được codec cũ. v1 không dùng vật phẩm, v2 lưu hồ sơ hồi máu, v3 hỗ trợ các vật phẩm mở rộng và v4 chốt thông số sửa từ catalog. Save/Load và Replay dùng layout trong archive nên vẫn đọc được phiên bản cũ sau khi đổi active. Replay giữ transaction read-only. MySQL thực hiện CAS trên owner, UUID và revision. Archive terminal đã commit được xác minh trước khi trả receipt cũ. Một archive khác gửi vào cùng ván terminal trả 40001.

## Gold, Inventory và vật phẩm

Khi mua, khóa hàng users đi trước khóa chia sẻ shop_items. Giao dịch đọc giá và cờ active sau khi khóa, kiểm báo giá và số dư rồi trừ Gold có điều kiện. Upsert Inventory và insert transactions chung một transaction; UUID MySQL 1062 được xử lý riêng. Giá và số lượng là số nguyên. Cùng UUID và nội dung mua trả overview hiện hành; UUID khác owner hoặc khác nội dung bị từ chối, mọi ghi trước điểm lỗi đều rollback.

Dùng vật phẩm phục hồi Engine trên bản sao của archive đã lưu. Service xác minh vòng đời ván, revision, tiền tố và hiệu ứng từ Engine trước khi trừ kho. Theo thứ tự, ghi kho, item_usage_logs, game_sessions, game_moves và saved_games. Nếu hiệu ứng kết thúc màn, ghi tiến trình và thưởng trong cùng transaction. Chỉ sau commit mới cập nhật revision/tiền tố và trả Engine cho Swing. Hiệu ứng thành công của giao diện dựa trên kết quả Service đã commit. Yêu cầu cũ cùng UUID và cùng nội dung trả archive đã lưu, giữ stock. Phiên thử có UUID trùng ở ván khác rollback cả lần trừ. Khi mất kết nối lúc commit, luồng gọi kiểm biên nhận thay vì tự động chạy lại.

Sáu vật phẩm tiếp tục dùng cơ chế Engine hiện có. Hai vật phẩm trang trí dùng equipped_slot của Inventory, chỉ gắn cho owner có quantity dương. Trang bị và tháo không dùng debit. Hồ sơ nạp sprite kiểm lâm và màu hoàng hôn khi slot đã trang bị.

## XP, thành tích, nhiệm vụ và giao dịch liên phân hệ

Ngưỡng XP là 50 × L × (L − 1) với 50 cấp. Các mức XP đến từ progression/xp.properties. Classic và No Guess thắng với lý do `HELP` nhận 50% Gold/XP, làm tròn xuống. `daily:<ngày>` dành cho lượt chính thức đủ điều kiện. Lượt đầu Daily có trợ giúp và lượt luyện lại cùng dùng `daily-practice:<ngày>`, nên chỉ một ván thắng thuộc nhóm luyện có thưởng mỗi ngày. Mức này là 10% nếu đã mở Tự giải và 50% với trợ giúp miễn phí hoặc bàn luyện. Với Custom và Training, Service kiểm journal có HINT và không có Undo/Redo, giới hạn một lần nhận 30 Gold/30 XP theo `practice:<chế độ>:<ngày>` cho bàn mới. Nhánh XP chỉ ghi khi đã ghi được Gold trong cùng giao dịch. Thưởng giảm tách khỏi chuỗi và thành tích chính thức.

`GameService.Writer.enableDailyAutoSolve` kiểm ván Daily đang chơi dưới khóa chủ tài khoản. `EconomyDao.chargeDailyAuto` trừ 100 Gold và ghi dấu `daily-auto-fee:100:<UUID>` cùng giao dịch. Dấu có Gold/XP bằng 0 trong bảng biên nhận hiện có và được đọc thành khoản chi trong lịch sử Gold. Tạm dừng và tiếp tục Tự giải dùng cùng biên nhận. Lúc lưu thắng, writer đọc dấu trong cùng giao dịch chốt thưởng. Mọi lượt thắng Daily hợp lệ cho nhiệm vụ `day-challenge` dùng ngày của bàn. Chuỗi chính thức giữ truy vấn riêng.

GameService ghi session, move và snapshot trước, sau đó gọi các Service con với cùng Connection để ghi Gold, progression_at, XP, thành tích và nhiệm vụ. Adventure bổ sung Campaign và mở khóa vào transaction đó. Cùng owner được tuần tự hóa bởi hàng users. Trong từng thao tác, profile, Inventory, session, tiến trình, claim và assignment chỉ được sửa qua Connection đang giữ khóa owner. Khác owner tranh UUID được phân xử bởi khóa duy nhất. CHECK, khóa ngoại, chống âm và giới hạn kiểu dữ liệu của V001 vẫn có hiệu lực. Deadlock và lock wait timeout báo riêng qua mã 1213 và 1205. Phiên này giữ chính sách caller đối soát trước khi thử lại.

rule_json của 55 thành tích và 13 mẫu nhiệm vụ lấy từ DB. Achievement lưu earned_rule_json lúc mở khóa. Nhiệm vụ giữ assigned_rule_json và assigned_name, chu kỳ theo Asia/Ho_Chi_Minh với Clock cấp từ Service, tuần bắt đầu thứ Hai. Đã hoàn thành có thể nhận sau khi đổi kỳ. Khóa chính của claim là user_id và event_key. Việc đổi trạng thái nhận và cộng Gold/XP cùng rollback nếu một bước lỗi.

## Phạm vi ca tương đương và hướng dẫn

| Ca SQLite trước đây | Phép kiểm MySQL tương ứng |
|---|---|
| CampaignTest khóa/mở, kết quả, đủ 90 sao và version | allThirtyLevelsCompleteWithNinetyStarsAndReadOnlyReplay, twoVictoriesShareOnlyOneFirstWinAndKeepVersionBest, newActiveLayoutKeepsOldSavesAndSplitsRecordsWithoutPayingFirstWinAgain, progressionFailureUndoesTerminalAdventureGoldAndUnlock |
| GameServiceTest archive và quyền Adventure | adventureArchiveOpensInFreshJvmAndRejectsOtherOwnerAndOldRevision cùng kiểm lỗi snapshot và Replay |
| AdventureItemTest sáu hiệu ứng, thiếu điều kiện, UUID, lỗi snapshot, bình cuối và crash | eachConsumableCommitsEffectJournalAndStockExactlyOnce, snapshotFailureRollsBackUsageAndTwoWritersContestLastPotion, duplicateUsageIdAcrossSessionsRestoresInventoryOnRollback, abruptJvmStopBeforeCommitRollsBackAndAfterCommitSurvives |
| AdventureItemTest hoặc ShopServiceTest trang bị, mua, tranh số dư và ledger | cosmeticsRequireOwnershipAndSurviveAnotherAccountService và purchaseRacePriceCheckAndDuplicateLedgerIdAreAtomic |
| ProgressionServiceTest XP, đủ ngưỡng, thắng/thua và Daily | boardRewardsModesAndDailyReplayUseRealProgression, boardRewardOverflowLeavesSaveSlotAndRevisionIntact và ca persistence thắng/thua đã sửa |
| ProgressionServiceTest nhiệm vụ và claim đồng thời, rollback | oldMissionRuleAndCompletedClaimSurviveDayAndWeekBoundary và onlyOneAchievementClaimSurvivesAndOverflowRollsItBack |
| Các migration dữ liệu SQLite V001–V010 và runtime trang quản trị | Tiếp tục kiểm bằng suite gốc. Import dữ liệu thật theo 11A.5, Analytics và quản trị theo 11A.3c. |

### Cách đếm ca nền đã đối chiếu

Phép đối chiếu tính theo ca SQLite có kiểm chứng nghiệp vụ MySQL trong mốc này, kể cả khi một ca cần nhiều phép kiểm mới. Các suite nền vẫn chạy nguyên vẹn.

| Suite SQLite | Ca đã đối chiếu ở 11A.3b |
|---|---|
| GameServiceTest | 2 ca Adventure về mở lại archive, Replay, quyền, revision và rollback |
| CampaignTest | 2 ca atomicVictoryRetriesAndRecordsAcrossLogin và officialRouteAwardsExactlyNinetyAcrossSaveLoadAndReplay |
| AdventureItemTest | 5 biến thể eachAdditionalItem, cùng failureWritingSnapshot, twoSessionsCompeting, abruptJvmStop và cosmeticsPersist, tổng 9 ca |
| ShopServiceTest | 4 ca buysOnlyOnce, inventoryAndBalanceRollBack, concurrentWriters và adventureRewardCommits |
| ProgressionServiceTest | 5 ca xpIsGrantedOnce, campaignAwardsMilestones, betterAdventureStars, twoSessionsCanClaimMission và rewardClaimRollsBack |

22 ca được đối chiếu ở 11A.3b. Cộng 12 ca đã lập bảng ở 11A.3a có 34/118 ca phụ thuộc SQLite đã được đối chiếu ở mức nghiệp vụ. 84 ca nằm ngoài hai bảng, gồm ca nền tảng, ca migration lịch sử và các phân hệ sau. Số lượng kiểm thực chạy riêng theo suite có trong biên bản.

Dùng mvn -Pmysql-it test với MySQL 8.0.46 tại 127.0.0.1:3306. Kịch bản 30 màn tương tác bằng Engine, Service và DAO thật. Economy thu Gold từ kết quả thắng của fixture, riêng ca ép rollback dùng giá trị giới hạn XP trên tài khoản thử để tạo lỗi tràn. UI Swing Account kiểm bằng JFrame thật, kiểm tra mới về Adventure và tiền tệ chạy ở mức Service. [Biên bản và số ca](test-results.md).
