# Kiểm toán giao dịch và tính nhất quán MySQL · 11A.4

## Ranh giới quyền SQL 11A.5c

Quyền theo bảng được ánh xạ từ các câu SQL và nhóm giao dịch đã audit. Account nạp archive dùng quyền khóa cần cho `FOR UPDATE` trên candidate. Cùng cơ chế lease, kiểm revision và receipt phục vụ mọi profile. [Ma trận quyền](mysql-deployment-accounts.md#ma-trận-dml-runtime-theo-sql).

## Phạm vi lease 11A.5b

Launcher recovery giữ lease đến khi đóng JDBC Connection, kể cả kết nối đối chiếu COMMIT. Các truy vấn và khóa hàng đã kiểm ở 11A.4 vẫn đi qua AccountService. Route đổi sau khi candidate đã commit và kiểm lại dữ liệu. [Ranh giới recovery](mysql-backup-restore.md#maintenance-restore-và-audit).

## Áp dụng kết quả 11A.4 vào import

CLI lấy named lock chung với V001, khóa hàng staging theo đồ thị, kiểm read-back trong transaction, và đối soát dataset khi COMMIT chưa rõ. Đây là transaction tách khỏi giao dịch của Service trong ma trận 11A.4. [Kiểm nhất quán import](mysql-data-migration.md).

**Kết quả kiểm chứng ngày 30/11/2026.** 86/86 ca MySQL, 202/202 ca hồi quy, m2e FULL_BUILD và smoke JAR đều đạt. Tám phát hiện đã có bản sửa trong JAR. Cả hai schema READY trên V001. [Biên bản và lệnh kiểm chứng](test-results.md#nghiệm-thu-11a4--30112026).

## Phạm vi và cách đọc kết quả

Bản kiểm toán dùng mã trong D:\MinefieldAdventure-MySQL và MySQL 8.0.46 trên cổng 3306. Fixture xác minh URL, catalog và CURRENT_USER trước khi ghi. Chỉ schema test nhận dữ liệu thử. Phần đọc schema chính kiểm V001 và seed. [Các lệnh nghiệm thu](test-results.md)

Kiểm kê tại thời điểm audit có 13 DAO và 12 Service. AccountDao, GameDao, AdventureDao, CampaignDao, EconomyDao, ProgressionDao, StatisticsDao, LeaderboardDao, AdminDao, AdminHistoryDao, AdventureAdminDao và ContentAdminDao nhận Connection từ caller cho các thao tác trong ma trận. DifficultyDao mở kết nối riêng cho truy vấn cấu hình độc lập. AccountService điều phối 11 Service có tuyến MySQL, kể cả chính nó. BackupRestoreService là Service thứ 12 và còn gắn với DatabaseArchive của SQLite. DataAdminService và LeaderboardService chủ yếu sở hữu điểm vào đọc. Bước chứng minh No Guess đi qua StatisticsService. [Bản đồ lớp](mysql-analytics-administration.md)

## Ranh giới giao dịch

Ma trận đếm **29 nhóm nghiệp vụ** theo điểm vào hoặc ranh giới commit. Các setter cùng cách khóa và cùng bảng được gộp vào một dòng. Số này không phải số lần gọi JDBC trong một ván. Ký hiệu U là hàng users của actor, G là game_sessions của UUID, P là user_profiles. Với tài khoản đã đăng nhập, AccountService.transaction mở một kết nối vật lý từ MySqlConnectionFactory, tắt auto-commit, khóa U khi ghi ở READ COMMITTED rồi kiểm lại issuer, trạng thái khóa, mốc USER_LOCK và quyền. Callback chuyển cùng kết nối cho tất cả DAO con. inTransaction chỉ trả kết quả bền vững sau COMMIT hoặc sau khi receipt khớp. Lỗi SQL hoặc nghiệp vụ trước COMMIT dẫn tới rollback toàn giao dịch. usingConnection đóng kết nối, do đó trạng thái isolation/read-only không được cho người dùng khác mượn lại. Kết nối sau đã nhận commit có lỗi lúc đóng chỉ sinh chẩn đoán.

Các transaction chỉ đọc dùng REPEATABLE READ, read-only và auto-commit tắt. Trang dashboard sử dụng nhiều SELECT trong cùng snapshot. Hai lần chuyển trang là hai lần đọc hợp lệ và có thể phản ánh dữ liệu khác nhau. Đọc login, profile đơn lẻ và DifficultyDao dùng kết nối ngắn với auto-commit. PBKDF2 dùng salt riêng, tính digest ngoài transaction. Login chỉ cấp Session sau đối chiếu digest. Logout thu hồi session cục bộ. Khóa tài khoản ghi USER_LOCK, vì vậy cả JVM vừa mở lại lẫn session cũ sau unlock đều phải chịu kiểm tra ở Service.

| Nhóm | Entry point và bảng theo thứ tự nghiệp vụ | Xung đột, bằng chứng và kết quả trả về |
|---|---|---|
| 01 | AccountService.create ghi users → user_profiles → user_settings | Unique username theo collation. Bootstrap dùng GET_LOCK theo schema, kiểm hasAdmin bên trong. Đối soát username, digest vừa tạo và role. |
| 02 | lightMode, motion, audio, language ghi user_settings sau U | JSON_SET theo khóa, đọc lại tùy chọn của chủ. UI cập nhật sau callback thành công. |
| 03 | update ghi display_name, avatar vào P sau U | Setter theo giá trị. Đọc lại profile khi kết quả chưa rõ. |
| 04 | changePassword đọc digest, tính PBKDF2 rồi khóa U và so lại digest trước UPDATE | Hai yêu cầu từ cùng digest cũ không cùng thay mật khẩu. Đối chiếu qua login mới, không ghi digest vào log. |
| 05 | GameService.Writer.save → GameDao.write → G, game_moves, saved_games → EconomyDao, ProgressionDao nếu terminal | UUID/chủ, revision CAS, tiền tố journal và seq. WON/LOST, claim, XP, tiến trình và xóa slot trong cùng commit. Đối soát revision và toàn archive. |
| 06 | GameService.daily ghi daily_challenges theo ngày → G, moves → phần thưởng nếu terminal | Ngày Asia/Ho_Chi_Minh, lượt official có unique riêng. Bản ghi practice là lượt mới. Đối soát archive của UUID vừa tạo. |
| 07 | recoverInterrupted đọc G đang thi, kiểm PID/start, ghi ABANDON và journal | Theo từng owner trong một giao dịch. Đọc lại lịch sử của UUID, không chạy lại đồng hồ. |
| 08 | discard đọc slot và archive, cập nhật G, moves rồi xóa slot | Có owner và revision. Sau sự cố đối chiếu trạng thái ABANDONED và slot. |
| 09 | campaign → CampaignDao.prepare/list đọc chapters, levels, G, saved_games và khởi tạo user_level_progress | Upsert mở màn đầu. Danh sách ghép theo cặp level_key/version đã đọc. |
| 10 | startAdventure đọc route → G, slot → user_level_progress.attempts và liên kết level_id | Chốt UUID trước transaction. Khi mất ACK so archive, revision đầu và cờ campaign. |
| 11 | loadAdventure đọc slot, turns, level_id và kiểm unlock qua CampaignDao.prepare | Có thể khởi tạo progress màn đầu. Restore Engine riêng sau khi transaction trả về. |
| 12 | AdventureWriter.save cập nhật G → moves → slot → CampaignDao.finish → EconomyDao.grant → ProgressionService | Logical level_key quyết định first-win, level_id quyết định phiên bản kỷ lục. Receipt lưu trên G. So archive và revision khi reconnect. |
| 13 | AdventureWriter.useItem đọc G và receipt → trừ user_inventory → item_usage_logs → journal/slot → kết quả | event UUID, owner, session, item, cell, expectedRevision. Chỉ giao Engine mới cho UI khi request và archive lưu trùng. |
| 14 | discardAdventure đọc archive và ghi ABANDON vào G/moves, xóa slot | UUID và revision. Đối chiếu Replay và trạng thái đã kết thúc. |
| 15 | ShopService.buy đọc transactions → khóa shop_items → debit P → user_inventory → transactions → achievements | Khóa nghiệp vụ là UUID đơn cùng chủ, code, số lượng và đơn giá. SQL debit kiểm đủ tiền. Sau đối soát đúng receipt mới trả Overview. |
| 16 | equip kiểm sở hữu rồi ghi equipped_slot ở user_inventory → xét achievements | Slot OUTFIT/THEME theo chủ. Đặt cùng giá trị trả Overview, có thể đọc lại trạng thái khi reconnect. |
| 17 | AccountService.profileSnapshot / ProgressionService.overview → assignments theo kỳ → metrics, user_achievements | DAY/WEEK dùng đầu kỳ VN. Unique assignment và earned_rule_json/assigned_rule_json giữ quy tắc lúc phát sinh quyền. |
| 18 | claimAchievement đọc user_achievements → reward_claims → P → xét achievements | event achievement:code theo chủ. Đối soát cả Gold và XP của receipt. |
| 19 | claimMission đổi trạng thái user_missions → reward_claims → P → xét achievements | event mission:code:period_start. Điều kiện COMPLETE bảo toàn quyền đã đạt qua ranh giới kỳ. |
| 20 | StatisticsService.verifyNoGuess đọc batch, giải ngoài SQL, ghi có điều kiện vào G | Chỉ cập nhật cờ đang chờ. Có thể đọc lại trạng thái chứng minh. Quyền và điều kiện được kiểm ở Service. |
| 21 | AdminService.setLocked lấy actor/target theo ID tăng dần → users → admin_logs | Kiểm lại vai trò và trạng thái. ID USER_LOCK là mốc thu hồi bền vững. |
| 22 | exclude/restore khóa G → audit/decision → G hoặc G → audit tùy hướng | CAS ID quyết định đã quan sát, giữ dấu gameplay vĩnh viễn. Quyết định và log cùng commit. |
| 23 | AdventureAdminService.chapter khóa adventure_worlds → sửa mô tả → audit | So sánh chương mà biểu mẫu đã hiển thị với hàng hiện hành trước UPDATE. |
| 24 | AdventureAdminService.save khóa hàng version 1 → sửa hoặc tạo draft → audit | So toàn source/version. Đầu ra là chính bản nháp đã lưu. |
| 25 | validate đọc draft → LevelValidator/Engine ngoài khóa → khóa lại, so draft → lưu proof + audit | Hủy hoặc stale không công bố bản mới. Proof gắn nội dung/chế độ đã xét. |
| 26 | publish khóa hàng version 1 → audit → cập nhật active/draft và FK quyết định | Unique phiên bản và vị trí. Lịch sử cũ tham chiếu bản cũ. |
| 27 | ContentAdminService.editShop khóa shop_items → đọc source → đổi items/shop_items → audit | Đối chiếu giá/cấu hình trước khi ghi. Người mua dùng FOR SHARE trên cùng hàng. |
| 28 | editTemplate/createMission khóa achievements theo code hoặc missions theo kỳ và thứ tự code → sửa catalog → audit | Chống trùng code, thiếu số mẫu và xung đột source. Quyền đã mở/giao đọc từ snapshot. |
| 29 | AdminCsvService.export kiểm quyền, ghi tệp tạm từ snapshot đọc → một transaction ghi riêng kiểm quyền lại, di chuyển tệp và chèn admin_logs | Không ghi đè đích hiện có. Đối chiếu khóa chính audit của chính thao tác. Chi tiết cửa sổ sự cố ở dưới. |

MySqlMigration.run là giao thức triển khai riêng. GET_LOCK theo schema tuần tự hóa initialize/verifyReady. DDL có implicit commit, nên checkpoint STARTED được ghi trước DDL, sau đó kiểm định nghĩa trước DONE. verifyReady chỉ kiểm tra. Catalog seed dùng transaction riêng. [DDL và checksum](mysql-foundation.md)

## Thứ tự khóa và kết quả cạnh tranh

| Luồng | Khóa thực tế hoặc điều kiện SQL | Khi giao nhau |
|---|---|---|
| Người chơi và Admin khóa tài khoản | Ghi gameplay lấy X trên U trước khi xác thực. Admin lấy X trên hai hàng users theo ID tăng dần. | Khi đã ghi terminal nhưng chưa commit, setLocked chờ và có thể nhận 1205. Giao dịch thắng trước vẫn giữ XP. USER_LOCK về sau chặn giao dịch mới của session cũ. |
| Kiểm duyệt và terminal | Admin lấy U của Admin, sau đó X trên G. Gameplay lấy U của player rồi X trên G. | exclude phải chờ UUID đang ghi, chỉ kiểm điều kiện kết quả sau khi có khóa. Restore chỉ gỡ đúng quyết định Admin đã chọn. |
| Mua và đổi giá | U → shop_items S → P → inventory → receipt. Admin lấy U của Admin → shop_items X → items và audit. | Giá được kiểm sau khóa. Thay giá hoặc ngừng bán dẫn tới mua ở báo giá đã chốt hoặc từ chối và rollback. |
| Dùng đồ và hoàn thành ván | U → G/receipt đã thấy → inventory/log → G/moves/slot → progress, P và claims nếu hoàn thành | Cùng U tuần tự hóa writer, kể cả hai kết nối/JVM. UUID toàn cục chống mượn receipt giữa chủ và giữa ván. |
| Progression và sửa template | U bảo vệ progress cá nhân. Template Admin khóa theo code/kỳ. FK từ assignment/achievement có thể cần S trên parent | Người nhận đã có quyền đọc luật đã chụp. UNIQUE(user,event_key) khóa bản ghi receipt. Hai owner khác nhau vẫn có thể tranh index/FK. |
| Campaign và phát hành | U → G/progress và FK level_id. Admin lấy U → bản đại diện level/version → hàng active/draft và audit | Map và kỷ lục đọc cùng phiên bản. Hoàn thành bản cũ được tính theo logical key. Hai lượt hoàn thành màn cuối chỉ một lượt có first-win/mốc chương/Campaign. |
| Báo cáo | SELECT thường trong read-only RR | MVCC giữ snapshot xuyên nhiều SELECT, writer vẫn commit. Có thể có hai snapshot khác nhau ở hai lần bấm chuyển trang. |

Khóa UNIQUE của UUID, khóa kiểm tra FK, cập nhật secondary index và phạm vi quét SELECT FOR UPDATE đều do InnoDB quyết định. READ COMMITTED giảm khóa khoảng trong các tìm kiếm thông thường. FK/unique vẫn có thể chờ hàng hoặc khoảng chỉ mục. Với missions, điều kiện period trên scan khóa chính khác với chỉ lấy một PK. Đồ thị trên mô tả quan hệ khóa nghiệp vụ và thứ tự SQL, không suy diễn toàn bộ lock trace từ Java.

Hai transaction thử lấy hai hàng users ngược thứ tự, gặp nhau tại CyclicBarrier sau khi mỗi bên đã ghi XP. Một bên nhận 1213, bên kia commit. Phép đo đọc cả hai số dư sau đó. Phép kiểm 1205 giữ hàng bằng kết nối riêng, ghi một thay đổi trước câu SQL chờ khóa. Timeout chỉ áp dụng trong session thử. Service rollback cả thay đổi trước đó và phép ghi tiếp theo lấy lại được khóa. Connector/J 9.7.0 trên máy kiểm trả 40001 cho cả hai trường hợp, CAS revision cũng dùng 40001 với vendor code 0. Phải phân biệt bằng vendor code. Không có vòng retry tự động. Sau 1205/1213 đã rollback, caller muốn thử lại phải bắt đầu transaction mới với cùng định danh và trạng thái đã kiểm.

## Commit, dữ liệu bền vững và tệp CSV

- **Trước COMMIT.** Lỗi SQL, constraint, trigger hoặc mất kết nối trong callback chưa gửi COMMIT. Statement lỗi không tự bảo đảm rollback các statement trước. Service chủ động rollback, đóng socket và giữ nguyên biên nhận trong RAM. Thử cả kết nối fixture đóng trong callback lẫn JVM con dừng trước commit.
- **Sau COMMIT.** MySqlCommitProbe gọi commit thật rồi làm Java nhận 08S01. Service không phát lại callback. Nó mở kết nối khác, kiểm lại phiên/quyền và đối chiếu theo từng dòng ma trận. Nếu thành công, nó trả kết quả đã tính. Lỗi giải phóng socket sau xác nhận cũng không biến thành một lần mua mới.
- **Chưa rõ.** Khi không thể đối chiếu, CommitUnknown mang SQLSTATE 08007 và tham chiếu nếu có. Giao diện Việt/Anh hướng người dùng kiểm tra lịch sử. Với đơn mua, nút gửi lại giữ UUID và đúng nội dung. Đối chiếu trong JVM khác dùng receipt ở DB. Tác vụ đặt giá trị như cài đặt, trang bị, cập nhật hồ sơ cần đọc lại giá trị hiện hành. Những tác vụ không có receipt bất biến có thể vẫn chưa xác định được tác giả lần ghi sau cùng.
- **CSV.** Stage được tạo cùng thư mục đích. Di chuyển thành công trước khi ghi audit. AdminDao.audit lấy generated key của đúng INSERT vào biến session MySQL trên kết nối vật lý riêng. Kết nối đối soát khóa actor trước khi tạo snapshot đọc audit theo ID/actor. Sau khi khóa cũ đã nhả, ID bất biến vắng mặt chứng minh rollback và cho phép dọn tệp. Khi DB còn offline, giữ tệp và hiển thị audit ID. Đối chiếu ID đó ở lịch sử quản trị khi kết nối trở lại. Nếu JVM dừng trước move, có thể còn tệp .minefield-csv-*.tmp. Nếu dừng sau move và trước commit, có thể còn CSV thiếu audit. Người vận hành đối chiếu đích và nhật ký trước khi phân phối hoặc dọn tệp. JDBC không cung cấp commit nguyên tử với filesystem. Khi tiến trình chết trước khi UI nhận ID, cần đối chiếu thủ công theo actor, report, thời điểm và số dòng, có thể không phân biệt được hai export giống nhau.
- **Tài nguyên.** Statement, ResultSet, Connection và named lock có phạm vi đóng cụ thể. Driver tắt autoReconnect, thời hạn kết nối 5 giây, đọc socket 20 giây. Cấu hình test có thể giảm timeout riêng trên kết nối thử. SwingWorker và executor I/O chuyển kết quả về EDT sau khi Service trả về, kiểm session/khung còn hiển thị. Khi kết quả terminal đang chờ lưu, hiệu ứng thắng và số hạng chờ xác nhận. Replay chạy hiệu ứng từ journal đã lưu.

## Bất biến kiểm chứng

Gold Classic hợp lệ 60, No Guess/Time Attack 80, Daily official 120. Campaign cấp 80 cho first-win và 20 mỗi sao cải thiện. XP có receipt riêng theo game, theo chế độ và theo mốc Campaign. Claim thành tích/nhiệm vụ dùng số Gold/XP trong quy tắc đã chụp. Tổng giao dịch mua một mình không thể giải thích số dư. Mua kiểm số dư bằng UPDATE có điều kiện, lưu quantity và unit_price rồi tăng kho. Tiêu hao kiểm quantity > 0, ghi item_usage_logs và hiệu ứng trong cùng transaction. Tràn số hoặc lỗi snapshot phải hoàn tác mọi bảng của thao tác. Test 5 chương, 30 màn, 90 sao kiểm tổng XP theo first-win, sao, 5 mốc chương và mốc cuối. Hai ván cùng nâng từ một sao lên ba sao chỉ cấp phần tăng một lần. Kiểm đủ 50 cấp, 55 thành tích và 13 mẫu. Hai lần tính cùng operation phải giữ nguyên số dư, số lượng và số dòng ledger.

## Tuyến SQLite và giới hạn

SQLite có chủ đích trong Main mặc định, JDBC legacy, migration cũ, regression và so sánh kết quả. DatabaseGate, DatabaseArchive, BackupRestoreService thuộc công việc lưu trữ tiếp theo. --mysql-test xác minh V001 và inject MySqlConnectionFactory vào AccountService/DifficultyDao. Nhánh lỗi dừng launcher này. BEGIN IMMEDIATE, PRAGMA, rowid và ON CONFLICT nằm trong nhánh SQLite hoặc archive cũ. Các truy vấn MySQL chọn sequence, SQL tương ứng và bảo vệ Service Backup/Restore. Smoke GameFrame, test UI và bằng chứng đường gọi chưa phát hiện ghi nhầm SQLite hay chuyển sang SQLite sau lỗi kết nối.

Lỗi mất ACK sau COMMIT được chèn tại biên JDBC, dữ liệu và COMMIT chạy thật. Không đánh đồng với gói ACK bị mất trên mạng diện rộng. JVM con dừng chỉ chứng minh các phía đã chọn của ranh giới commit. Các test dùng điểm hẹn sau khi có khóa, transaction giữ hàng, timeout thật và kiểm hậu trạng thái. Các ca cũ dùng barrier ở đầu request chỉ cung cấp bằng chứng bổ sung về kết quả hợp lệ. Phân trang offset ổn định theo khóa sắp xếp trong một snapshot. Khi dữ liệu thay đổi giữa hai lần xem trang, UI có thể cần làm mới. VERIFY_IDENTITY và triển khai trên máy thành viên khác chưa được kiểm trong phiên này.

## Phát hiện, cách tái hiện và sửa

| ID và mức độ | Bằng chứng trước sửa và hậu quả | Sửa tại nguồn | Bằng chứng sau sửa và giới hạn |
|---|---|---|---|
| A4-01 · High | inTransaction dùng chung catch cho work và commit. Sau khi proxy cho InnoDB commit một đơn rồi trả lỗi truyền thông, buy báo mất kết nối. Không phân biệt mất ACK với rollback. Biểu mẫu có thể phát sinh UUID khác. Log 11a4-red-order và 11a4-red. | AccountService tách work, COMMIT, đối soát và close. ShopService so owner, UUID và payload. GameService so archive/revision hoặc receipt vật phẩm. ProgressionService kiểm reward_claims. AccountDao.credentials đối chiếu digest riêng của yêu cầu đăng ký. ShopPanel giữ đơn đang đối soát. | purchaseReconcilesAckLossAndRejectsDifferentPayload, registrationAndRewardUseDurableReceipts, disconnectedPurchaseKeepsIdentityAcrossReconnect, unacknowledgedTerminalSaveRestoresWriterAndRewardsOnce, sáu biến thể vật phẩm. Khi DB offline trả 08007. |
| A4-02 · High | AdminCsvService.export di chuyển tệp rồi catch SQLException và xóa tệp, kể cả khi audit đã commit. lostCommitReplyKeepsAuditedCsv trước sửa dừng tại lỗi SQL sau commit thực. | AdminDao.audit trả generated key, gắn ID vào session vật lý. AccountService đối soát hàng audit và actor. CSV phân biệt rollback chứng minh được với kết quả còn mở. | lostCommitReplyKeepsAuditedCsv, csvCanBeReconciledByAuditIdAfterRecoveryWasOffline, missingAuditAfterOwnerLockRemovesUncommittedCsv, failedModerationAndCsvAuditRollBackBothChanges. Còn cửa sổ crash liên tài nguyên đã mô tả. |
| A4-03 · Medium | CampaignDao.list ghép map đã đọc với kỷ lục của hàng active tại lần SELECT sau. Ép publish giữa hai bước cho kết quả bestMs NULL thay vì 600 ms của bản cũ. Log 11a4-locks. | Truyền cặp level_key/version từ route vào truy vấn tổng hợp dùng tham số bind. | checkedDraftPublishesOnceAndOldArchivesKeepVersion kiểm cả hai phiên bản, hai publisher, read/load và terminal cũ trong cửa sổ publish. |
| A4-04 · High | Hai Admin đọc cùng một chương. Sau khi một người sửa, người dùng biểu mẫu cũ vẫn nhận ok và ghi đè nội dung mới. Log 11a4-chapter-red tái hiện với dữ liệu input hợp lệ. | AdminAdventurePanel gửi source quan sát. AdventureAdminService.chapter khóa chương, so source trước update và audit. Overload cũ đọc source ở thời điểm gọi. | staleChapterEditorCannotOverwriteNewerText xác nhận admin.conflict, giữ bản mới và hoàn nguyên dữ liệu fixture. Client cũ chỉ gửi giá trị đích không thể xác minh một bản đã hiển thị từ trước khi gọi API. |
| A4-05 · Medium | GameFrame.changed và AdventurePanel.action gọi audio/animation và hiện kết quả terminal trước persist. Khi MySQL chờ khóa, người chơi có thể thấy báo thắng dù ván còn ở revision cũ. Bằng chứng ban đầu là thứ tự gọi trong mã. | Giữ trạng thái phản hồi terminal và chỉ hiện kết quả/hạng, phát cue thắng sau callback ghi thành công của writer tương ứng. Engine cục bộ vẫn giữ lượt để có thể lưu lại. | blockedTerminalSaveKeepsEdtResponsiveAndResultPending giữ X lock, EDT chạy tiếp, DB chưa trao Gold và kết quả còn ẩn. Nhả khóa mới thấy kết quả, Gold và Replay WON. Ca socketFailureShowsConnectionMessageWithoutSavingProfile kiểm nhánh lỗi hiển thị của Account. Chưa dùng thiết bị thu âm vật lý. |
| A4-06 · Medium | try-with-resources có thể ném lỗi close sau khi đã nhận COMMIT, khiến caller báo thất bại cho cập nhật đã lưu. Bằng chứng ban đầu qua đường trả về của phương thức. | usingConnection tách lỗi work và lỗi khi giải phóng tài nguyên sau kết quả đã xác minh. Sanitization giữ vendor code/SQLSTATE. | confirmedCommitSurvivesPhysicalCloseError đóng kết nối thật rồi mô phỏng lỗi close, xác minh caller và profile đều thành công. |
| A4-07 · Medium | AccountPanel.readProfile lấy Gold, XP, trang bị và cài đặt qua nhiều transaction. Nếu một ván commit giữa hai lần đọc, một khung có thể chứa Gold trước thưởng và XP sau thưởng. Phát hiện theo mã. | AccountService.profileSnapshot giữ U trong một transaction vì việc chuẩn bị nhiệm vụ có ghi. ProgressionService.overview nhận cùng Connection. AccountPanel áp một kết quả từ worker. | moderationAndRevocationMeetAnUncommittedGameResult kiểm profileSnapshot chờ writer đang ghi terminal, rồi khớp Gold và XP sau commit. GUI đăng nhập, cài đặt và tính liền mạch kiểm qua hồi quy Swing. |
| A4-08 · High | Hai writer từng chấp nhận journal và snapshot khác thời điểm vào cùng revision. Lượt đỏ 11a4-archive-before nhận được save thành công ở cả bàn cổ điển lẫn Adventure trong khi archive mâu thuẫn. Slot hợp lệ vì vậy có thể bị thay bằng dữ liệu không mở lại được. | GameService.Writer.save và AdventureWriter.save dùng cùng phép restore/kiểm nội dung như Load trước khi giữ khóa MySQL. Điều kiện prefix, owner, revision và cấm lượt dùng đồ qua save thông thường vẫn kiểm riêng. | mismatchedBoardSnapshotCannotReplaceCommittedSlot và mismatchedAdventureSnapshotCannotReplaceCommittedSlot kiểm từ chối đầu vào, slot trước đó còn đọc được, writer tiếp tục ghi được bản đúng. Replay thêm chi phí tuyến tính theo độ dài journal ở bước xác minh ngoài transaction. |

Tổng cộng 4 High và 4 Medium đã xử lý, không phát hiện Critical. 1205 và 1213 trong fixture là điều kiện thử. Chúng không được đếm là lỗi sản phẩm. Việc hai giao dịch tranh khóa có thể yêu cầu người dùng gửi lại một thao tác đã xác định rollback. Đồ thị chỉ bao quát các tuyến ứng dụng trong phạm vi này.

## Kiểm toán tài nguyên và giao thoa

MySqlConnectionFactory.open đặt isolation mặc định trên kết nối mới, đóng nếu bước thiết lập lỗi. Query được tham số hóa và ResultSet/statement đóng theo phạm vi. Khóa khởi tạo admin thuộc connection, còn MySqlMigration dùng đối tượng khóa trong try-with-resources. Khi COMMIT chưa rõ, bỏ kết nối cũ trước khi kiểm bằng kết nối khác. socketTimeoutBeforeCommitUndoesEarlierUpdates ép đọc socket hết hạn trên kết nối đã ghi Gold nhưng đang chờ hàng của fixture. Mở kết nối mới, lấy lại khóa và xác minh cả hai profile. Không can thiệp socket của Workbench.

- **Account, Admin và gameplay.** Các Admin khóa actor/target theo ID, mọi write kiểm role ngay trong transaction thực hiện. moderationAndRevocationMeetAnUncommittedGameResult giữ commit terminal trong lúc thử khóa player và exclude. Cả hai câu ghi chờ đúng khóa, sau unlock session cũ bị từ chối. aSecondJvmCannotReuseSessionAfterLockAndUnlock và các ca JVM con kiểm bằng hai tiến trình.
- **Economy và Progression.** twoPaidVictoriesKeepBothXpAndGoldEntries kiểm hai UUID cùng chủ, timeout trước commit đầu rồi ghi lại toàn giao dịch thứ hai. Tổng fixture đúng 120 Gold, 120 XP và bốn receipt. conflictingItemCommitsOnlyOneOfTwoRequestedEffects kiểm hai ván tranh một bình, chỉ một log và một Engine hồi HP. Đổi giá giữ X trên catalog khi thử mua, mua trùng/sai payload kiểm bằng ledger. Khi giữ transaction sửa template, ca earnedAchievementAndAssignedMissionRetainRewardDuringAdminChanges gửi claim từ connection khác và kiểm cả quyền đã giao, số tiền và số receipt. Màn cuối thử hai lượt hoàn thành trong khi một lượt đang ở sát COMMIT, chỉ một lượt ghi đủ các mốc, sao và XP.
- **Adventure và Analytics.** Khi giữ transaction xuất bản, một kết nối khác kiểm replay cũ, load và hoàn thành layout cũ hoặc timeout có giới hạn. Sau publish vẫn hoàn thành theo UUID và logical key, không thêm thưởng do thay version. reportSnapshotSurvivesWriterCommitBetweenQueries cho writer commit giữa hai SELECT RR và xác minh hai kết quả trong báo cáo giữ nguyên, lượt đọc kế thấy dữ liệu mới. Các ca analytics đối chiếu view, lịch sử cá nhân, hạng, Dashboard, loại trừ và phân trang.
- **Swing.** GameFrame.task dùng executor cho JDBC và invokeLater cho kết quả. AccountPanel.job và AdminPanel.submit dùng SwingWorker. Timer/worker/callback kiểm trạng thái màn và session khi công bố kết quả. Phép kiểm EDT giữ transaction chờ thật. Phép kiểm mất kết nối dùng 700 ms timeout cục bộ, đợi giao diện hiển thị thông báo kết nối và kiểm profile qua kết nối độc lập. Mất ACK sau commit vẫn là injection tại JDBC. Cấu hình timeout/toàn vẹn toàn server giữ nguyên.

## Phân loại 64 ca nền ngoài bảng 11A.3c

Đối chiếu từ tên method JUnit và từng tham số của 118 ca thuộc suite SQLite. 54 ca trước đây giữ nguyên. Trong 64 ca còn lại có 11 ca có bằng chứng hành vi tương đương, 11 ca thuộc 11A.5, 20 ca thuộc 11A.6, 3 ca riêng SQLite và 19 ca mới có bằng chứng từng phần. Tổng số có ánh xạ nghiệp vụ là 65/118. Những dòng chưa đủ vẫn chạy ở hồi quy mặc định. Các bất biến bắt buộc của 11A.4 được kiểm trực tiếp trong ma trận, dù một ca nguồn có thể còn các assertion phụ chưa được chuyển.

| Suite và phương thức gốc | Phân loại | Căn cứ và phần còn lại |
|---|---|---|
| DatabaseArchiveTest.backsUpFreshDatabaseAndMigratesVerifiedV007Copy | 11A.5 | Archive nguồn và nâng bản trước import. |
| DatabaseArchiveTest.failureAfterInstallRestoresProtectedSnapshotWhileOperationsAreStopped | 11A.5 | Rollback restore và cutover staging. |
| DatabaseArchiveTest.waitsForActiveConnectionAndRejectsAnotherPinnedProcess | 11A.5 | Maintenance lock cho snapshot/restore nhiều process. |
| DatabaseTest.initializesOnceAndPreservesData | Đã đối chiếu | commitsAndPreservesCatalogEditsAcrossAnotherMigrationAttempt, requiresAllTriggersAndCanReplayCompletedMigration. |
| DatabaseTest.refusesFutureVersionAndRollsBackPartialMigration | Riêng SQLite | Rollback DDL nguyên khối của file SQLite. MySQL dùng checkpoint và kiểm checksum trong rejectsNewerVersionAndTamperedJournal. |
| DatabaseTest.concurrentFirstLaunchSerializesMigration | Riêng SQLite | Khởi tạo cùng một file mới. MySQL dùng GET_LOCK theo schema, kiểm release trong refusesUnexpectedObjectAndReleasesAdvisoryLock. |
| DatabaseTest.keysLedgerAndRankConstraintsAreEnforced | Đã đối chiếu | checksUsernameForeignKeysNumericBoundsAndGeneratedKeys, enforcesPartialUniquenessAndValidatesSnapshotAndAnalytics và phép thử bốn trigger. |
| DatabaseTest.independentInstancesRaceOnFreshFilesAndPreserveTheMigratedSchema | Riêng SQLite | Hai file SQLite mới và khóa migration file. Đích MySQL được provision riêng. |
| AdminServiceTest.authenticatesEveryAdministratorEntryPoint | Chưa đủ | Đã kiểm role ở Service, thu hồi và CAS. Chưa gọi đủ mọi entry point quản trị với mọi dạng phiên sai. |
| AdminServiceTest.searchesVietnameseNamesAndPaginatesSortsAndFilters | Chưa đủ | Có so Unicode và phân trang hạng. Bộ lọc và phân trang danh sách users có hợp đồng riêng. |
| AdminServiceTest.adventureModerationKeepsCampaignProgressAndReplay | Chưa đủ | Kiểm độc lập Replay Adventure và moderation, chưa đối chiếu đủ từng trường Campaign sau từng thao tác moderation. |
| AdminServiceTest.upgradesV006AndPreservesOldAuditAndExclusions | 11A.5 | Import audit cũ và dấu loại lịch sử V006. |
| AdminServiceTest.filtersAndPaginatesAuditWithoutSavingFailedOperations | Chưa đủ | Audit thất bại đã rollback. Chưa đối chiếu đầy đủ phân trang lịch sử audit. |
| AdventureAdminServiceTest.cancellationAndInvalidProofCannotPublishAndAuditFailureRollsBack | Chưa đủ | checkedDraftPublishesOnceAndOldArchivesKeepVersion kiểm invalid proof và stale draft. Chưa đối chiếu đủ tổ hợp hủy Validator và lỗi audit của draft. |
| AdventureItemTest.consumesOnceAndRestoresHealWithoutReplenishingInventory | Đã đối chiếu | eachConsumableCommitsEffectJournalAndStockExactlyOnce[HEAL], conflictingItemCommitsOnlyOneOfTwoRequestedEffects. |
| AdventureItemTest.validatesFullPausedTerminalModeAndOwner | Chưa đủ | Có test đầy HP, quyền owner và phiên stale. Chưa lặp đủ tổ hợp mode/paused/terminal của ca gốc. |
| AdventureItemTest.staleWriterAndOrdinarySaveCannotApplyUnpaidEffects | Chưa đủ | Service kiểm tiền tố và cấm lượt dùng đồ qua save thường. Đã thử revision và item receipt, chưa chạy toàn bộ tổ hợp giả lập journal của ca gốc. |
| AnalyticsServiceTest.boardExclusionsAndTimeAttackRulesProduceDefensibleRecords | Chưa đủ | Có test nhiều chế độ, view và deadline. Chưa lặp đủ mọi tổ hợp loại hạng phụ của ca gốc. |
| AnalyticsServiceTest.migrationPreservesV005RowsAndDoesNotDuplicateThem | 11A.5 | Đối chiếu các bản ghi từ SQLite V005. |
| BackupRestoreServiceTest.walSnapshotAndRestorePreserveEconomyArchivesAndRevokeAllSessions | 11A.5 | WAL, staging restore, dữ liệu cũ và session sau restore. |
| BackupRestoreServiceTest.rejectsNonSqliteDamagedChecksumForeignSchemaAndNewerFilesBeforeTouchingLive | 11A.5 | Kiểm file nguồn hỏng, version và checksum trước cutover. |
| CampaignTest.authorizationFailureAndAbandonLeaveNextLocked | Chưa đủ | Đã thử từ chối mở màn khóa và rollback tiến trình, chưa lặp toàn bộ chuỗi bỏ cuộc/đổi quyền của ca gốc. |
| CampaignTest.twoStarsAndLossUseActualPerLevelRules | Chưa đủ | Đã kiểm 1 và 3 sao, trừ chênh lệch sao. Ca 2 sao và thua theo điều kiện riêng chưa đối chiếu trọn vẹn. |
| CampaignTest.newLayoutKeepsTriggeredMineFlagClockAndFogAcrossReload | Chưa đủ | Có kiểm archive/replay qua đổi version. Ca gốc đối chiếu thêm cờ/mìn/sương/clock trong cùng layout. |
| CampaignTest.migratesTrialRecordsAndRestrictsOldSlotsWithoutLosingTheirJournal | 11A.5 | Đọc dữ liệu trial từ phiên bản trước Campaign. |
| CampaignTest.migratesActualV001SessionWithoutCampaignCredit | 11A.5 | Chuyển các dòng phiên nguồn SQLite V001. |
| ContentAdminServiceTest.editingAndDisablingTemplateKeepsAssignedRuleAndRejectsMissingSlots | Chưa đủ | Đã kiểm giữ assigned_rule khi disable/edit. Kiểm số slot tối thiểu có trong SQL/Service và suite nguồn. |
| ProgressionServiceTest.derivesAllThresholdsAndCapsWithoutDiscardingXp | Đã đối chiếu | boardRewardsModesAndDailyReplayUseRealProgression đọc XP bền vững và kiểm ngưỡng 2–50 bằng PlayerLevel dùng chung. Các rìa số học chi tiết ở suite gốc. |
| ProgressionServiceTest.modesRespectEligibilityAndDifferentXpAmounts | Đã đối chiếu | boardRewardsModesAndDailyReplayUseRealProgression bao phủ Classic, No Guess, Time Attack, Custom, Training và hai loại Daily. |
| ProgressionServiceTest.officialDailyAwardsXpOnceAndUnlocksSevenConsecutiveDates | Chưa đủ | Đã kiểm official/practice, chuỗi ngày và biên VN. Chưa chạy chuỗi bảy lần thắng qua Engine MySQL trong một fixture. |
| ProgressionServiceTest.aLossBreaksEligibleWinStreakAndKnownWinDoesNotRepairIt | Chưa đủ | Bộ đếm streak có bằng chứng analytics. Chưa đối chiếu tổ hợp thua + bàn đã biết khi mở thành tích. |
| ProgressionServiceTest.missionRolloverPreservesClaimAndExpiresIncompleteRows | Đã đối chiếu | oldMissionRuleAndCompletedClaimSurviveDayAndWeekBoundary giữ phần thưởng gốc và kiểm qua ngày/tuần. |
| ProgressionServiceTest.purchasesItemsAndCosmeticsCountOnceAndLevelRewardDoesNotChain | Chưa đủ | Ledger, equip và idempotency đã kiểm. Ca gốc còn kiểm nhiều metric và quy tắc không tự nối chuỗi thưởng cấp. |
| ProgressionServiceTest.aSingleClaimCanAdvanceSeveralLevels | Chưa đủ | Kiểm cấp và receipt. Chưa ép riêng một claim đi qua nhiều ngưỡng cấp trong MySQL. |
| ProgressionServiceTest.failureRollsBackWholeResultAndCanRetry [xp] | Đã đối chiếu | boardRewardOverflowLeavesSaveSlotAndRevisionIntact và progressionFailureUndoesTerminalAdventureGoldAndUnlock ép lỗi tại XP rồi retry trên writer cũ. |
| ProgressionServiceTest.failureRollsBackWholeResultAndCanRetry [mission] | Đã đối chiếu | failedProgressionStepLeavesArchiveAndAllReceiptsRetryable[mission] ép CHECK tại tiến trình mission của fixture, đối chiếu archive, Gold, XP, receipt rồi lưu lại đúng writer. |
| ProgressionServiceTest.failureRollsBackWholeResultAndCanRetry [claim] | Đã đối chiếu | failedProgressionStepLeavesArchiveAndAllReceiptsRetryable[claim] ép CHECK khi INSERT receipt XP và xác nhận một lần thưởng sau retry. |
| ProgressionServiceTest.forcedExitOnEitherSideOfCommitPreservesExactlyOneReward | Chưa đủ | Crash JVM thật trước/sau dùng đồ, mất ACK thật về mặt trạng thái DB khi claim. Chưa dừng JVM ở cả hai phía của chính thao tác claim mission. |
| ProgressionServiceTest.upgradesV004AndRecognizesHistoryWithoutReplayingRewards | 11A.5 | Import lịch sử V004, tránh hồi tố thưởng. |
| ShopServiceTest.rejectsBadQuantityQuoteOverflowStockAndOverdraft | Chưa đủ | Đã kiểm giá cũ, kho, số dư và mua trùng. Ca gốc bao gồm cả tràn giá nhân và mọi biên số lượng. |
| ShopServiceTest.ledgerPaginatesPurchasesInStableOrder | Chưa đủ | Có stable sequence và history. Chưa tạo đủ nhiều trang trong chính sổ mua cá nhân. |
| ShopServiceTest.rejectsGuestsOtherIssuersLockedAccountsAndBorrowedPurchaseIds | Đã đối chiếu | purchaseRacePriceCheckAndDuplicateLedgerIdAreAtomic kiểm owner khác, moderationAndRevocationMeetAnUncommittedGameResult kiểm phiên cũ, bootstrapsOnlyOneAdminAndEnforcesRoleAndSession kiểm issuer/role dùng chung. |
| ShopServiceTest.onlyEligibleBoardVictoriesAndOfficialDailyGrantGold | Đã đối chiếu | boardRewardsModesAndDailyReplayUseRealProgression và realWinFlowsToDashboardRankAndImmutableReplay kiểm số dư, lượt official, practice và replay. |
| ShopServiceTest.upgradesV003WithoutChangingBalancesOwnedItemsOrRewardingHistory | 11A.5 | Import inventory và lịch sử V003. |
| DesktopTest.progressionShowsCommittedAdventureAndClaimsMissionInBothLanguages [en] | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
| DesktopTest.progressionShowsCommittedAdventureAndClaimsMissionInBothLanguages [vi] | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
| DesktopTest.analyticsFiltersRanksAndReplaysInBothLanguages [en] | 11A.6 | Swing MySQL đã mở biểu đồ bằng en. Chuỗi filter/rank/replay của biến thể en chưa chạy xuyên suốt. |
| DesktopTest.administratorLocksModeratesAuditsAndReplaysFromSwing [en] | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
| DesktopTest.administratorLocksModeratesAuditsAndReplaysFromSwing [vi] | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
| DesktopTest.guestSwitchesMotionMidGameAndAccountRestoresItsOwnSetting | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
| DesktopTest.appearancePersistsAcrossLoginsAndHomeResizesWithoutLosingControls | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
| DesktopTest.adminContentPreviewHistoryCsvAndBackupUseTheSameFrame [en] | 11A.6 | Kiểm cả luồng desktop sau khi chức năng storage 11A.5 đã tích hợp. |
| DesktopTest.adminContentPreviewHistoryCsvAndBackupUseTheSameFrame [vi] | 11A.6 | Kiểm cả luồng desktop sau khi chức năng storage 11A.5 đã tích hợp. |
| DesktopTest.playerCanRegisterSignInEditProfileAndLogOutThroughForms | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
| DesktopTest.shopBuysWithEarnedGoldAcrossInventoryLedgerAndProfile | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
| DesktopTest.adventurePotionUpdatesHpAndStockThenReplaysWithoutAnotherDebit | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
| DesktopTest.adventureToolbarUsesSixItemsAndInventoryEquipsBothCosmetics | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
| DesktopTest.savedBoardSurvivesClosingAndOpeningTheDesktop | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
| DesktopTest.adventureSurvivesClosingAndReplaysInFreshDesktop | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
| DesktopTest.fiveAdventureWorldsPlayThroughSwingToVictory | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
| DesktopTest.trainingAnalyzesOnWorkerAndAutoSolvesWithoutGuessing | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
| DesktopTest.advancedModesAndReplayUseTheDesktopEntryPoints | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
| DesktopTest.guestCanPlayPauseRestartAndReturnHomeWithoutPersisting | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
| DesktopTest.customSeedAndVietnameseKeyboardControlsWork | 11A.6 | Đối chiếu trọn luồng Desktop qua launcher phát hành. Swing MySQL hiện kiểm các lát cắt Account, Analytics, Admin và sự cố JDBC. |
