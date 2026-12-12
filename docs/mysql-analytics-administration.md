# Analytics và Administration trên MySQL · 11A.3c

## Khóa và audit sau 11A.4

Chương được sửa theo source đã quan sát sau khóa. Khi COMMIT mất ACK, đối soát đúng generated audit ID trên kết nối mới. CSV giữ tệp để kiểm nếu DB còn offline. [Ma trận và bằng chứng](mysql-consistency-audit.md).

Statistics, Leaderboard, History và các nghiệp vụ Admin dùng chung `AccountService` và `MySqlConnectionFactory`. Launcher kiểm chứng mở `GameFrame` trên schema test bằng `--mysql-test`. Launcher mặc định mở SQLite. Sao lưu, khôi phục và import dữ liệu đầy đủ thuộc 11A.5. [Cách chạy](demo-guide.md) · [Kết quả](test-results.md).

## View và công thức

Từ 10B.2.4, màn Daily và dashboard dùng cùng các ngày thắng chính thức còn hợp lệ, tính theo ngày Việt Nam. Chuỗi hiện tại tính đến hôm nay hoặc hôm qua. Loại kết quả ngắt chuỗi, khôi phục đúng quyết định có thể nối lại chuỗi. Gold/XP, thưởng đã ghi và quyền sở hữu lượt thi giữ nguyên.

MySQL V001 giữ nguyên `analytics_sessions`. `stamp` lấy `ended_at` với ván đã kết thúc và `started_at` với ván đang mở. `restriction` phản ánh luật và cấu hình gốc. `gameplay_rejection` bổ sung trạng thái cuối và chứng nhận. `rejection` ưu tiên dấu loại lịch sử hoặc quyết định quản trị. Thống kê mặc định đếm mọi UUID của chủ, gồm cả ván không hợp lệ. Save/Load giữ một UUID. Replay chỉ đọc journal theo chủ và codec. Màn thử Adventure có trong thống kê cá nhân, còn top Campaign dùng biên nhận chính thức hợp lệ. Custom và Training có thống kê và lịch sử.

Tỷ lệ thắng là `100 × WON / (WON + LOST)`, trả NULL nếu mẫu số bằng 0. Tổng thời gian tính cả ván đang mở và bỏ dở. Trung bình chung lấy mọi ván trong mẫu, trung bình thắng dùng `CASE WHEN status='WON'`. MySQL tính AVG trên Double để giữ độ chính xác cũ. Tổng không âm chặn ở giới hạn Long. Gold, XP, nhiệm vụ và thành tích đọc metadata và ledger. Tổng tài khoản, Campaign và chuỗi biểu thị tiến trình toàn thời gian.

Lọc khoảng nửa mở từ đầu ngày đến đầu ngày kế tiếp theo `Asia/Ho_Chi_Minh`, đổi mốc sang UTC trước khi so sánh. MySQL tách nhánh `ended_at IS NULL` để optimizer có thể dùng cột chỉ mục. Biểu đồ gom ngày ở UTC+07, tuần bắt đầu thứ Hai, tháng bắt đầu ngày 1. Chuỗi Daily dùng `DATEDIFF − ROW_NUMBER`. Chuỗi thắng dùng tổng tiền tố số ván thua theo `(stamp, sequence)`. Dashboard cá nhân và Admin dùng CTE materialized lấy metadata một lần cho tổng và các nhóm. LIMIT ở cực đại của MySQL buộc optimizer vật hóa CTE. Báo cáo đọc trên snapshot REPEATABLE READ, Swing lấy dữ liệu ngoài EDT. [Công thức 9A](statistics-leaderboard.md) · [Dashboard 9B](admin-system.md) · [EXPLAIN](test-results.md).

## Hạng và kỷ lục

Hậu kiểm No Guess chỉ ghi `1` khi proof hoàn thành bằng quan sát. Lượt hết ngân sách giữ `NULL` và có thể thử lại ở lần đọc sau. `0` biểu thị kết quả đã bị bác bỏ theo phép kiểm mới. Các giá trị `0` đã lưu từ bản cũ được giữ nguyên vì dữ liệu không ghi nguyên nhân. Màn kết quả ván có tài khoản trình bày eligibility tại lần lưu đã xác nhận, dùng `analytics_sessions.rejection` giống Lịch sử. Khi mở báo cáo hoặc bảng hạng, dữ liệu phản ánh proof và quyết định kiểm duyệt hiện hành.

Classic, No Guess và Time Attack chọn preset và kỷ lục theo `(elapsed_ms, ended_at, id)`. Daily dùng đúng ngày, seed, cấu hình, lượt chính thức và phiên bản luật. `RANK()` gán hạng trước tìm kiếm và phân trang, nên đồng hạng giữ 1, 1, 3. Sắp ổn định theo `(place, ended_at, user_id)` và lấy thêm một dòng để biết có trang sau. No Guess nạp lô tối đa 32 cấu hình, solver chạy ngoài transaction và ghi chứng nhận khi ván vẫn đủ điều kiện. Account đang khóa rời hạng công khai. Tìm tên dùng LOWER/LOCATE sau khi chuyển cả hai vế sang utf8mb4, so nhị phân `utf8mb4_0900_bin` để giữ dấu. Cột login ở V001 dùng đối chiếu ASCII cho đăng nhập. Lịch sử dùng `sequence` hoặc ID audit khi thời điểm bằng nhau.

Top Campaign tính sao cao nhất từng slot logic xuyên phiên bản rồi tổng số slot. Kỷ lục cá nhân giữ sao theo slot, thời gian và lượt theo layout đang hoạt động. Ba tiêu chí giữ ba UUID Replay độc lập. Phát hành giữ archive, sao, quyền mở khóa và dấu thưởng lần đầu. [Phiên bản Campaign](mysql-adventure-economy-progression.md).

## Quyền và thứ tự khóa

- Mỗi API Admin kiểm Session từ cùng AccountService, role ADMIN, trạng thái khóa và mốc `USER_LOCK`. Khóa hoặc mở khóa MySQL kiểm quyền trước, lấy hàng actor/target theo ID tăng dần rồi kiểm quyền lại trong giao dịch ghi. Trạng thái mới và mốc thu hồi commit cùng audit. Phiên cũ bị từ chối sau mở khóa ở cả hai JVM.
- Loại hoặc khôi phục khóa UUID của `game_sessions` và dùng `<=>` đối chiếu quyết định cũ. JDBC generated keys trả ID audit. Khôi phục chỉ gỡ đúng `admin_exclusion_id` đã chọn. Hai trigger giữ eligibility và dấu loại lịch sử.
- Màn Adventure lấy hàng phiên bản gốc theo `level_key` làm điểm khóa ổn định. Validator chạy ngoài giao dịch. Bước ghi chứng cứ/phát hành so toàn bộ draft, cấu hình No Guess và validation. Vật lý, đường ba sao và chạy lại bằng Engine đều phải đạt. Suy luận `INCONCLUSIVE` giữ nguyên trong báo cáo, khả năng suy luận là điều kiện phát hành bắt buộc với màn gắn No Guess. Cập nhật metadata chương khóa hàng `adventure_worlds`.
- Shop khóa hàng giá `FOR UPDATE` trước khi đọc bản hiện tại; mua lấy `FOR SHARE` trên cùng hàng. So lại bản đang hiển thị trước khi chỉnh. Kho đã sở hữu và đơn đã commit giữ số lượng và đơn giá. Thành tích khóa hàng code, template nhiệm vụ khóa các dòng của cùng kỳ theo code để giữ số mẫu tối thiểu. Nhận thưởng đọc `earned_rule_json` hoặc `assigned_rule_json` đã lưu. Giao nhiệm vụ ghi tên và rule từ cùng bản định nghĩa.
- Audit dùng chung giao dịch với nghiệp vụ. Lịch sử lọc các nguồn `transactions`, `item_usage_logs` và `reward_claims` theo người chơi, loại, mã vật phẩm/thưởng và ngày. Replay quản trị tra chủ của UUID sau khi kiểm quyền. DTO truy vấn không chứa dữ liệu xác thực.
- CSV đọc snapshot với bộ lọc và phạm vi trang/toàn bộ. Dùng UTF-8 BOM, escape phẩy, ngoặc kép và xuống dòng, giữ NULL và bảo vệ tế bào văn bản có công thức. Ghi file tạm cạnh đích, kiểm Admin lại trước khi chuyển tên và ghi audit. Lỗi audit dọn file mới. Kiểm toán khi mất kết nối quanh commit thuộc 11A.4.

## Điểm vào và file sửa

Các đường dẫn Java sản xuất nằm dưới `src/main/java/com/minefield/`. DAO nhận Connection đã kiểm quyền từ Service, bind tham số qua PreparedStatement và trả record hoặc danh sách bất biến. Tên SQL động chọn từ enum hoặc mã nội bộ. Lỗi MySQL qua bộ lọc của AccountService. Các Service nghiệp vụ nhận AccountService qua constructor.

| File hoặc lớp | API, dữ liệu và lời gọi |
|---|---|
| `dao/StatisticsDao.java` | `dashboard(c, owner, Filter, today)` trả Dashboard. `summarize(c, scope, args, bucket, byDifficulty, trend)` trả tổng/nhóm/chuỗi dùng chung với Admin. `stages` và `personal` lấy UUID kỷ lục. `pending/saveProofs` đọc view và cập nhật `game_sessions` theo lô. |
| `dao/LeaderboardDao.java` | `rank(c, owner, Ranking, size)` trả RankingPage và hạng riêng. `search` dùng cho Admin/History. SQLite giữ hàm Unicode trên connection. |
| `dao/AdminDao.java` | `users/results/logs` trả trang theo bộ lọc. `dashboard(c, range)` tổng hợp view, ledger và tiến trình. `lockResult/moderation` giữ UUID quyết định. `audit` trả ID và ghi before/after. |
| `dao/AdminHistoryDao.java` | `list(c, filter, size, offset)` chọn nguồn ledger, chuẩn hóa khóa sự kiện, dùng `sequence` thay `rowid` trên MySQL. |
| `dao/AdventureAdminDao.java` | `lockLevel/lockChapter` bảo vệ đọc lại và ghi phiên bản. `versions` đọc danh mục, `editDraft/validation/publish` sửa `adventure_levels`. |
| `dao/ContentAdminDao.java` | `lockShop/lockTemplates` khóa giá và mẫu. `templates` tổng hợp `OPEN/COMPLETE/CLAIMED` bằng `COUNT(DISTINCT CASE ...)` và `GREATEST` cho DATE. |
| `dao/GameDao.java`, `dao/ProgressionDao.java` | `bind` dùng khi lấy ID audit qua JDBC. `assign(c, owner, definition, start)` ghi snapshot rule/name. |
| `service/AccountService.java` | `statistics/admin/leaderboard` mở cùng backend. `adminUserTransaction` khóa đúng thứ tự. `database()` dành cho BackupRestore SQLite. |
| `service/AdminService.java`, `service/AdventureAdminService.java`, `service/ContentAdminService.java` | Kiểm quyền, đọc lại trạng thái, gọi DAO trong cùng Connection, trả conflict khi bản đối chiếu đã cũ và ghi audit. |
| `service/GameService.java`, `service/ProgressionService.java` | `detail(session, id)` kiểm chứng No Guess qua Statistics. `ensurePeriod` gửi định nghĩa đã chọn đến DAO. |
| `service/LeaderboardService.java`, `service/AdminCsvService.java` | Dùng chung kiểm nhóm xếp hạng. `export(session, Report, filter, page, all, destination)` xuất bảng hạng công bố hoặc các báo cáo; trả số dòng. |
| `Main.java`, `database/MySqlMigration.java` | `--mysql-test` chọn schema test và chạy `verifyReady()` để kiểm nhật ký/định nghĩa trước khi nạp preset và mở GameFrame. |
| `view/AccountPanel.java`, `view/AdminPanel.java`, `view/AdminResultsPanel.java` | Điều hướng theo role. Tab sao lưu MySQL hiển thị mốc 11A.5. Dialog hạng công bố mở CSV. Hai bundle `src/main/resources/i18n/messages*.properties` cung cấp thông báo. |
| `src/test/java/com/minefield/service/MySqlAnalyticsAdministrationIT.java` | Đối chiếu hai DB, EXPLAIN, quyền, cạnh tranh, JVM, phiên bản, audit, CSV và rollback. |
| `src/test/java/com/minefield/view/MySqlAnalyticsSwingIT.java`, `MySqlAccountSwingIT.java` | Hai ca mới qua GameFrame dùng chung helper EDT/Swing. Ca Account giữ hành vi từ 11A.3a. |

`StatisticsService` và `DataAdminService` giữ API và đi qua các DAO đã chuyển. `ShopService` dùng tiếp khóa giá InnoDB từ 11A.3b.

## Đối chiếu suite SQLite

Mỗi dòng là một ca gốc có phép kiểm tương đương về nghiệp vụ. Một ca MySQL có thể bao phủ nhiều ca gốc. Khác biệt fixture hoặc GUI được ghi dưới bảng.

| Suite và ca SQLite | Phép kiểm MySQL |
|---|---|
| AnalyticsServiceTest · emptyNullableAveragesAndSessionPermissions | `sevenModesAndVietnameseDatesMatchSqliteWithSameFacts` và `revokeAcrossServicesAndRollbackWhenAuditFails` |
| AnalyticsServiceTest · totalsDateEdgesWeekGroupingAndStreaksUseCorrectDenominators | `sevenModesAndVietnameseDatesMatchSqliteWithSameFacts` |
| AnalyticsServiceTest · tiesSearchPaginationAndBestPerAccount | `rankedTiesUnicodePaginationAndNoGuessProof`, `twentyThousandRowsAggregateThroughSqlAndExplainRelevantQueries` |
| AnalyticsServiceTest · verifiesNoGuessFromSeedAndOpeningBeforeRanking | `rankedTiesUnicodePaginationAndNoGuessProof` |
| AnalyticsServiceTest · dailySeparatesOfficialDatesAndComputesConsecutiveStreaks | `sevenModesAndVietnameseDatesMatchSqliteWithSameFacts` và unique Daily ở 11A.3a |
| AnalyticsServiceTest · adventureUsesIndependentRecordsAndRemovesExcludedContributions | `checkedDraftPublishesOnceAndOldArchivesKeepVersion`, `decisionIdAndGameplayTriggerSurviveConcurrentModeration` |
| AnalyticsServiceTest · rewardsGoldSpendingAndReplayUseIndependentPersistedFacts | `realWinFlowsToDashboardRankAndImmutableReplay`, `priceChangesAndDelistingSerializeWithRealPurchaseAndUsage` |
| AnalyticsServiceTest · reportReadsTwentyThousandFixturesThroughSqlAggregation | `twentyThousandRowsAggregateThroughSqlAndExplainRelevantQueries` |
| AdminServiceTest · locksRevokesOldSessionsAndKeepsPlayerDataAcrossUnlock | `aSecondJvmCannotReuseSessionAfterLockAndUnlock`, `revokeAcrossServicesAndRollbackWhenAuditFails` |
| AdminServiceTest · dashboardDistinguishesLifetimeStateFromDatedEvents | `realWinFlowsToDashboardRankAndImmutableReplay`, `concurrentAdminsCannotLockEachOtherAndDashboardUsesHalfOpenDates` |
| AdminServiceTest · auditFailureRollsBackLockAndRankingWrites | `revokeAcrossServicesAndRollbackWhenAuditFails`, `failedModerationAndCsvAuditRollBackBothChanges` |
| AdminServiceTest · moderationRecomputesBestAndKeepsReplayAndRewards | `decisionIdAndGameplayTriggerSurviveConcurrentModeration`, `realWinFlowsToDashboardRankAndImmutableReplay` |
| AdminServiceTest · restoreLeavesGameplayDisqualificationsAndLegacyExclusionsIntact | `decisionIdAndGameplayTriggerSurviveConcurrentModeration` |
| AdminServiceTest · concurrentAdminsCannotLockEachOtherOut | `concurrentAdminsCannotLockEachOtherAndDashboardUsesHalfOpenDates` |
| AdventureAdminServiceTest · catalogAndVersionPreserveArchivesProgressAndRewards | `checkedDraftPublishesOnceAndOldArchivesKeepVersion` |
| ContentAdminServiceTest · priceChangesRejectStaleOrdersAndRetainInventoryAndLedger | `priceChangesAndDelistingSerializeWithRealPurchaseAndUsage` |
| ContentAdminServiceTest · unlockedAchievementKeepsOriginalClaimAfterDisableAndRewardEdit | `earnedAchievementAndAssignedMissionRetainRewardDuringAdminChanges` |
| AdminCsvServiceTest · escapesVietnameseQuotesLineBreaksNullAndFormulaCells | CSV dùng chung, ca gốc kiểm xuống dòng/NULL, `csvRankingAndHistoryAreAuditedAndDoNotOverwrite` kiểm dữ liệu MySQL |
| AdminCsvServiceTest · exportUsesSameFilterAndPaginationKeepsNoCredentialsAndAuditsSuccess | `csvRankingAndHistoryAreAuditedAndDoNotOverwrite`, `failedModerationAndCsvAuditRollBackBothChanges` |
| DesktopTest · analyticsFiltersRanksAndReplaysInBothLanguages (vi) | `playerChartsRecordsReplayAndHomeUseMySqlAcrossLanguagesAndThemes` |

Mốc này đối chiếu thêm 20 ca, cộng dồn 54/118 và 64 ca ngoài bảng. Hai ca nâng phiên bản từ V005/V006 vẫn nằm trong hồi quy SQLite. Các kiểm tra bổ sung còn gồm tổ hợp luật phụ của bảng hạng, toàn bộ điểm vào Admin, rollback từng loại thay đổi, phân trang audit/danh sách người dùng, số mẫu tối thiểu và các kịch bản Swing thao tác ghi. 11A.4 kiểm mất kết nối và trạng thái commit. 11A.5 kiểm backup/import và dữ liệu lịch sử. 11A.6 kiểm hồi quy desktop và đóng gói.

## Rà 13 DAO và 12 Service của 11A.1

| Trạng thái | Thành phần |
|---|---|
| 13 DAO có tuyến MySQL | AccountDao, AdminDao, AdminHistoryDao, AdventureAdminDao, AdventureDao, CampaignDao, ContentAdminDao, DifficultyDao, EconomyDao, GameDao, LeaderboardDao, ProgressionDao, StatisticsDao. |
| 11 Service nghiệp vụ có tuyến MySQL | AccountService, AdminCsvService, AdminService, AdventureAdminService, ContentAdminService, DataAdminService, GameService, LeaderboardService, ProgressionService, ShopService, StatisticsService. |
| 11A.4 | Kiểm toán độc lập các giao dịch, timeout, deadlock và ACK commit trên các lớp trên. |
| 11A.5 | BackupRestoreService, DatabaseArchive, DatabaseGate và AdminBackupPanel giữ đường SQLite. MySQL Backup/Restore và import dữ liệu 0.7.0 chờ 11A.5. |
| 11A.6 | Launcher chính thức, smoke trên máy khác, GUI và đóng gói. `--mysql-test` là launcher kiểm chứng. |

Fixture chỉ ghi `minefield_adventure_test` sau kiểm JDBC URL, schema và tài khoản. Gameplay dọn theo owner và UUID; danh mục hoàn nguyên theo giá trị gốc. Hai actor thử audit cố định giữ khóa ngoại của bản ghi bất biến. Sau ca, các actor được khóa và thay mật khẩu ngẫu nhiên. Audit của fixture được giữ trong schema test. Hai tài khoản demo được kiểm riêng bằng script smoke. [Cấu hình](mysql-setup-guide.md).
