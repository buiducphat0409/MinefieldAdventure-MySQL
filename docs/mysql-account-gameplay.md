# Account và lưu ván trên MySQL

## Account và writer sau 11A.4

Đăng ký đối chiếu digest riêng của yêu cầu. Writer so UUID, owner, revision và archive. ProfileSnapshot đọc danh tính, Gold, XP, trang bị và cài đặt dưới cùng khóa owner. [Ma trận và bằng chứng](mysql-consistency-audit.md).

## Cập nhật sau 11A.3b

Luồng WON/LOST đã nối lại với Gold và XP qua giao dịch chung. AccountPanel MySQL nạp trạng thái trang bị và tiến trình từ cùng backend. Tài liệu bên dưới lưu phạm vi lúc bàn giao 11A.3a. [Tích hợp 11A.3b](mysql-adventure-economy-progression.md).

11A.3a cung cấp tuyến AccountService(MySqlConnectionFactory) và DifficultyDao(MySqlConnectionFactory) cho MySQL V001. Launcher chính tiếp tục khởi tạo SQLite bằng constructor Database. Cửa sổ hồ sơ trong ca Swing dùng đúng AccountService MySQL. MainFrame với Economy, Progression, Adventure, Analytics và Admin tiếp tục cần các mốc 11A.3b hoặc 11A.3c.

## Trách nhiệm và điểm vào

| File | API và luồng xử lý |
|---|---|
| src/main/java/com/minefield/service/AccountService.java | Cấp Session gắn với issuer, ID chủ và mốc audit khóa. create nhận username, char[] và cờ bootstrap. login dùng PBKDF2 hiện có. profile, update, changePassword, language, lightMode, motion và audio lấy chủ từ Session. Giao dịch truyền cùng connection và owner xuống DAO. Kiểm phiên và role ngay trong transaction. |
| src/main/java/com/minefield/dao/AccountDao.java | Constructor nhận cờ dialect từ AccountService. credentials và activeProfile đọc users, user_profiles và dấu USER_LOCK trong admin_logs. create lấy generated key, ghi hồ sơ và một hàng settings MySQL trong cùng giao dịch. option đọc scalar qua JSON_UNQUOTE(JSON_EXTRACT(...)) và cập nhật từng khóa bằng ON DUPLICATE KEY UPDATE/JSON_SET. |
| src/main/java/com/minefield/dao/DifficultyDao.java | Constructor nhận đúng backend. modes trả danh sách mã mode từ game_modes. presets đọc bốn hàng difficulty_levels, sắp theo diện tích và mã. BoardConfig giữ kích thước, số mìn, seed khởi tạo và luật mặc định. Custom tiếp tục lấy kích thước từ BoardConfig do engine kiểm tra. |
| src/main/java/com/minefield/dao/GameDao.java | write nhận connection, owner, archive, revision và số bước đã commit. Ghi game_sessions, game_moves, saved_games theo một transaction của caller và trả revision mới. read trả Loaded từ cùng snapshot transaction, kiểm JSON, revision và thứ tự seq. list/detail chỉ đọc analytics_sessions của owner, tăng ổn định bằng started_at và sequence. |
| src/main/java/com/minefield/service/GameService.java | writer, load, replay, discard, detail, list, daily, streak và recoverInterrupted dùng thao tác xác thực của AccountService. Writer chỉ tiến revision và số bước trong RAM sau commit. Luồng hoàn thành thắng/thua đợi tiến trình và phần thưởng cùng backend. load từ chối các mode thi, còn replay chỉ đọc. |
| src/main/java/com/minefield/view/AccountPanel.java | SwingWorker chạy JDBC/PBKDF2 ngoài EDT. Hồ sơ Account MySQL nạp profile, ngôn ngữ, giao diện, animation và âm thanh. Panel chỉ mở chức năng tài khoản trong harness MySQL. Trang thống kê, danh mục vật phẩm và quản trị tiếp tục thuộc launcher đầy đủ. |
| src/main/resources/i18n/messages.properties và messages_en.properties | Nhãn ngôn ngữ, thông báo theo loại lỗi quyền, schema, kết nối/TLS, timeout, giao dịch đang chờ chuyển đổi. |
| pom.xml | Profile mysql-it chọn MySql*IT, gồm suite foundation, persistence và Swing. Profile Maven mặc định tiếp tục chạy các suite SQLite và độc lập. |
| src/test/java/com/minefield/service/MySqlPersistenceIT.java | Fixture xác minh JDBC URL và tài khoản trên cổng 3306 trước thao tác. Dọn theo username ngẫu nhiên và ngày do từng ca tạo. Kiểm account, settings, preset, save lớn, JVM khác, Daily, đồng thời và rollback. |
| src/test/java/com/minefield/view/MySqlAccountSwingIT.java | Mở JFrame với AccountPanel, nhập tài khoản qua EDT. Kiểm hoàn thành login, chữ Anh sau đọc cấu hình, style/audio đã lưu, quyền hiển thị và logout. |
| scripts/MySqlSmokeAccounts.java | prepare tạo hai tài khoản smoke theo AccountService trong schema test và verify đăng nhập lại hai vai trò. Đọc và ghi hồ sơ local đã Git ignore, chỉ báo trạng thái xác minh ra terminal. |
| docs/mysql-account-gameplay.md | Hợp đồng giữa Account, DAO lưu ván, giao dịch và các mốc tiếp theo. |

## Account, cài đặt và khóa

Username được strip, vẫn theo tập ASCII từ 3 đến 32 ký tự. Unique key và collation của V001 xử lý cạnh tranh không phân biệt hoa thường, mã MySQL 1062 ánh xạ thành lỗi đăng ký trùng. Passwords giữ định dạng v1, 600.000 vòng PBKDF2-HMAC-SHA256 và salt riêng. Đổi mật khẩu lấy digest quan sát trước, xác thực mật khẩu cũ ngoài transaction ghi rồi kiểm digest chưa đổi dưới khóa chủ. Profile Unicode truyền dưới utf8mb4.

Backend MySQL dùng GET_LOCK theo SHA-256 của schema cho bootstrap Admin. Connection giữ khóa suốt transaction tạo user, profile và settings. Đây là connection vật lý, đóng sau commit hoặc rollback để nhả khóa. Kiểm phiên ghi lấy khóa đúng một hàng users rồi đọc role, locked và audit; đọc nhiều câu dùng REPEATABLE READ và read-only để snapshot và journal đồng nhất. Giao dịch ghi dùng READ COMMITTED. Lỗi rollback/commit giữ mã SQLState và vendor đã làm sạch, caller tự đối soát khi chưa biết kết quả commit. Mã 1062, 1451/1452, 3819, 1644, 1213 và 1205 có thông báo riêng. Các lỗi slot, revision và dữ liệu dùng 02000, 40001 và 22000.

Settings lưu appearance, language, motion và audio trong options_json. Profile cũ được đọc với mặc định tối, tiếng Việt, đầy đủ chuyển động và giá trị AudioSettings.DEFAULT. Motion FULL, REDUCED, OFF bao gồm chính sách animation. AudioSettings giữ hai công tắc và volume tổng, hiệu ứng, nền có ràng buộc 0–100. JSON_SET giữ khóa cũ kể cả khóa chưa dùng. Tùy chọn được xác thực theo chủ. Hình đại diện hồ sơ giữ whitelist cũ. Skin và theme mở khóa bằng Shop vẫn theo Inventory và được tích hợp lại ở 11A.3b.

## Session, Save/Load, Replay và Daily

UUID canonical được giữ khi Load và khi ghi lại. Dialect MySQL insert session mới với ended_at, elapsed_ms và trạng thái theo archive. Ghi lần kế tiếp kiểm header, tiền tố journal đã commit và revision. UPDATE có điều kiện owner, revision từ JSON và trạng thái ngoài terminal. Ngay sau UPDATE, batch nối game_moves với seq theo index của engine. UPSERT saved_games giữ đồng bước revision và snapshot JSON. Xóa slot cho ván thi hoặc khi bỏ dở bằng DELETE trong cùng giao dịch. Thứ tự lịch sử dựa vào sequence V001. Hai writer cùng revision chỉ có một tiến được. Rank eligibility chỉ hạ, rank_reason ưu tiên dấu cũ. Trigger trong V001 bảo vệ cả truy cập SQL ngoài Service.

Board, archive và replay tiếp tục dùng cấu trúc v1 và Gson strict. Replay lấy dữ liệu bằng transaction read-only, không thay đổi kết quả và không phát phần thưởng. Undo/Redo của Custom và Training được dựng từ journal. Thi Daily và Time Attack không giữ slot để phục hồi đồng hồ. RecoverInterrupted sử dụng PID và thời điểm khởi động tiến trình theo chính sách một máy cục bộ.

§12 quy định Undo/Redo miễn phí cho Custom và Training. Từ 10B.2.3, ván có tài khoản chỉ Undo/Redo trước khi thắng, thua hoặc bỏ cuộc. Khi kết quả đã chốt, người chơi có thể bắt đầu ván khác. Chưa có nhánh luyện tiếp từ kết quả đã chốt. Ván khách trong RAM vẫn cho hoàn tác thắng/thua để luyện tập. Replay/Load vẫn đọc nhật ký v1 có Undo cuối ván từ dữ liệu cũ. UUID và revision đã chốt giữ nguyên, slot vẫn đóng và phần thưởng đã ghi được bảo toàn. [Chênh lệch đặc tả R16](final-audit-requirements-matrix.md#cập-nhật-c-02-sau-10b23).

GameFrame lấy HomeSnapshot qua AccountService trong một giao dịch. MySQL dùng REPEATABLE READ và cùng kết nối cho Gold/trang bị, XP/nhiệm vụ và slot. Giao dịch vẫn có quyền ghi để gán nhiệm vụ theo kỳ. RecoverInterrupted chạy trước lần đọc Home.

Daily tính day theo Asia/Ho_Chi_Minh với Clock do caller cấp. UPSERT theo day chỉ giữ cấu hình đã commit. Giao dịch khóa owner trước khi đọc lượt chính thức và bảo vệ thêm bằng unique index trên official_day. Lượt sau là DAILY_PRACTICE. Hết ngày sinh seed mới theo thuật toán engine phiên bản 1. Hai ngày liền nhau được thử tại đúng ranh giới nửa đêm Việt Nam.

GameDao đã kiểm thắng/thua bằng fixture cô lập và rollback. Kết quả WON/LOST qua GameService trả err.mysql.pending trước khi ghi để lượt hoàn thành về sau commit nguyên tử cùng Gold, XP và tiến trình. Kết quả bỏ dở dùng đường lưu ván thường. Chứng nhận No Guess khi truy vấn thống kê và rank moderation thuộc 11A.3c. Người chơi có thể kiểm persistence của sáu mode bàn; dữ liệu danh mục có Adventure nhưng nghiệp vụ Adventure vẫn thuộc 11A.3b.

## Ánh xạ kiểm thử

| Ca hoặc nhóm nền SQLite | Đối chiếu MySQL 11A.3a |
|---|---|
| AccountServiceTest tạo, bootstrap, profile, quyền và đổi mật khẩu | registrationLoginUnicodeAndPasswordFormat, competingCaseVariantsCreateOnlyOneCompleteAccount, bootstrapsOnlyOneAdminAndEnforcesRoleAndSession |
| AccountServiceTest appearance, motion, audio | persistsSettingsAcrossLoginAndPreservesOtherJsonKeys và ca Swing |
| GameServiceTest autosaveRestartHistoryReplayAndDeletion | savesLargeGameAndRestoresInAnotherJvmWithReadOnlyReplay và preventsOtherUsersAndStaleWritersAndKeepsAbandonedHistory |
| GameServiceTest ownerLockGuestStaleWriterAndStickyRank | preventsOtherUsersAndStaleWritersAndKeepsAbandonedHistory và onlyOneConcurrentWriterAdvancesTheSameRevision |
| GameServiceTest failedAppendRollsBackAndCorruptSaveIsRetained | journalSnapshotAndRevisionRollBackTogether đối chiếu rollback. Kiểm dữ liệu không hợp lệ vẫn chạy ở suite SQLite và mapper chung. |
| GameServiceTest dailyAttemptIsUniqueAcrossAccountsAndConcurrentRequests | dailyClaimSurvivesRestartAndUsesVietnamMidnight. Kết quả thắng chính thức và phần thưởng được tích hợp ở 11A.3b. |
| GameServiceTest interruptedTimedGameCannotBeResumedOrLeftInCompetition | interruptedTimeAttackClosesAndCannotResume |
| GameServiceTest hai ca Adventure | Tiếp tục kiểm SQLite, thuộc phạm vi 11A.3b. |
| Engine Undo/Redo và mode | trainingRetainsUndoAndNoGuessKeepsAssistanceReason và readsSevenModesAndFourOfficialPresets. Suite engine độc lập giữ nguyên. |

Chạy mvn -Pmysql-it test với config/migration.local.properties hiện có. Phiên này dùng server 8.0.46 trên 127.0.0.1:3306 và schema minefield_adventure_test. Các ca hồi quy mặc định vẫn chạy trên SQLite tạm hoặc engine độc lập. Xem số ca thực chạy theo suite trong [biên bản](test-results.md).
