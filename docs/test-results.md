# Kết quả kiểm chứng

## Trình chỉnh sửa màn Adventure

- Trình chỉnh sửa cũ đóng hộp thoại trước khi parse/lưu và dùng chung thông báo cho cấu hình sai và trường bất biến. Ca Swing mới thử xóa điểm bắt đầu, sửa lại bản đồ, lưu với ID trùng và tiếp tục ngay trong hộp thoại. Ca này cũng kiểm mục tiêu rương vượt số ô, JSON sai rồi áp dụng JSON hợp lệ, khóa ID khi chỉnh, kiểm chứng, phát hành và mở màn từ tài khoản PLAYER.
- Lượt tập trung `mvn test package` với `DesktopTest#publishedStandaloneLevelAndEffectEditorAreReachableThroughSwing,AdventureAdminServiceTest` đạt 4/4, gồm hai locale trên Swing và hai ca Service về phiên bản, Replay, bảo toàn Campaign và rollback. Log `.cache/adventure-editor-swing-final.log`.
- `AdminBootstrapIT#adventureDraftEditorUsesReleaseRuntimeGrants` đạt 1/1 trên MySQL fixture cổng 33531. Ca kiểm từ chối ID trùng Campaign, từ chối đổi chương của bản nháp, lưu sửa trên cùng bản nháp, kiểm chứng và phát hành màn độc lập. Kết quả giữ đủ 30 màn Campaign và đúng bốn audit event thành công. Log `.cache/adventure-editor-mysql.log`.
- `target/adventure-editor-verification/minefield-adventure.jar` chạy `--mysql-release-check` từ thư mục tạm và báo V001 READY trên fixture 33531. Đã xác minh thư mục dữ liệu rồi dừng instance thử.
- Hồi quy `mvn -B -o -Dminefield.build.directory=target/adventure-editor-final clean test package` với Temurin 17.0.21.1+2 và Maven 3.9.11 đạt 241/241, trong đó có 30 ca Swing. Log `.cache/adventure-editor-maven.log`.
- `scripts/check-file-index.ps1` đối chiếu README và danh mục 324 file. Các bản kê SHA-256 khớp 434 file 0.8.0, 185 file RC4 và 185 file ứng viên 1.0.0. Bốn tài nguyên MySQL V001 khớp JAR 0.8.0.

## Hồ sơ hai cột và quyền Admin

- `AdminBootstrapIT#adminManagesPlayersWithReleaseRuntimeGrants` đạt 1/1 trên fixture MySQL 8.0.46 cổng 33531. Admin xác thực với grant tương đương phát hành, mở chức năng quản lý PLAYER và nhận từ chối khi gọi Daily hoặc truy cập số dư theo luồng người chơi. Kết quả truy vấn cho tab Người chơi chỉ có tài khoản PLAYER vừa tạo. Log `.cache/admin-profile-role-mysql.log`.
- Lượt Maven đầu đạt 239/240. Ca Swing xác định hồ sơ cao 664 px trong vùng xem 632 px. Đã đưa hình xem trước lên cạnh ô chọn avatar và kiểm lại kích thước nút, thanh cuộn và luồng chọn chế độ.
- Ba ca Swing tập trung đạt sau chỉnh bố cục. Kiểm hồ sơ ở cửa sổ 960 × 700 và luồng quản trị tiếng Việt, tiếng Anh. `mvn test package` với nhóm này tạo `target/admin-profile-role-verification/minefield-adventure.jar`. Log `.cache/admin-profile-role-swing-final.log`.
- Chạy JAR bằng Java 17 từ thư mục tạm với `--mysql-release-check` trỏ đến fixture 33531, nhận `MySQL release V001 READY minefield_adventure`. Đối chiếu thư mục dữ liệu trước khi dừng instance thử nghiệm.
- Hồi quy cuối `mvn -B -o -Dminefield.build.directory=target/admin-profile-role-final clean test package` với Temurin 17.0.21.1+2 và Maven 3.9.11 đạt 240/240, gồm 29 ca Swing. JAR được tạo trong thư mục build riêng. Log `.cache/admin-profile-role-maven-final.log`.
- So sánh SHA-256 của 434 file 0.8.0, 185 file RC4 và 185 file ứng viên 1.0.0 với bản kê đều khớp. Bốn tài nguyên MySQL V001 đối chiếu trực tiếp với JAR 0.8.0 đều khớp.

## Phí Tự giải và hoàn thành Daily

- Java 17 và fixture MySQL 33531, `AdminBootstrapIT#recoveryAndBoardRewardsWorkWithReleaseRuntimeGrants` đạt 1/1. Hai lần mở Tự giải cùng ván thu một lần 100 Gold, ván thắng trả 12 Gold/14 XP, số chi hiện 100 Gold. `.cache/daily-auto-mysql-it.log`.
- `DesktopTest#formatsDatesAndDurationsIndependentlyOfHostZone` đạt 1/1, gồm hai trường hợp giờ hoàn thành cùng ngày hoặc qua ngày bàn tại UTC+7. JAR dựng từ mã cuối chạy `--mysql-release-check` từ thư mục khác và báo READY. Đã dừng fixture. `.cache/daily-auto-format.log`.
- Hồi quy Maven khởi chạy 239 ca, 238 đạt và một ca Swing lỗi dọn `analytics-ui.db` vì worker còn giữ tệp. Đã chờ tác vụ hồ sơ xong và đóng hàng đợi lưu trước khi JUnit dọn fixture. Chạy lại 4/4 ca Swing tập trung trên mã cuối, gồm xác nhận và hủy phí Daily, hai locale của bảng hạng cùng định dạng ngày. `.cache/daily-auto-maven.log`, `.cache/daily-auto-swing-final.log`.
- Đối chiếu SHA-256 của 434 file 0.8.0, 185 file RC4, 185 file ứng viên 1.0.0 và bốn resource V001 MySQL đều khớp.

## Xếp hạng ưu tiên và trợ giúp Daily

- Fixture MySQL 33531 mới, chạy `AdminBootstrapIT#recoveryAndBoardRewardsWorkWithReleaseRuntimeGrants` bằng tài khoản runtime và grant phát hành. Đạt 1/1. Kiểm Classic 30/30, No Guess 40/45, Custom và Training 30/30, Daily lượt đầu có trợ giúp 60/72, truy lại hàng Classic và Daily có lý do HELP trên bảng công khai, và biên nhận luyện cũ một lần mỗi ngày. Log `.cache/assisted-leaderboard-mysql-it.log`.
- Chạy lại `ChallengesTest` 4/4 sau khi bổ sung phép kiểm áp một suy luận chắc chắn vào Daily rồi phát lại archive có HINT. Log `.cache/assisted-leaderboard-engine.log`.
- Maven `clean test package` đạt 237/237, gồm 29/29 ca Swing. Swing Việt/Anh xác minh thứ tự hai nhóm ván thắng. Ca giao diện Daily xác minh nút phân tích, một bước và Auto Solver, với chế độ đoán dành cho Training. JAR ở `target/assisted-leaderboard-verification` trả `MySQL release V001 READY` khi chạy từ thư mục khác trên fixture 33531. Đã dừng fixture sau kiểm thử. Log `.cache/assisted-leaderboard-maven.log`.
- Danh mục 323 file, liên kết Markdown hợp lệ. Bốn tài nguyên V001 khớp JAR ứng viên. Đối chiếu SHA-256 đủ 434 file 0.8.0, 185 file RC4 và 185 file ứng viên 1.0.0.

## Phản hồi demo Eclipse

- Maven tập trung chạy `DesktopTest#playerRecoversPasswordThroughSwingWithoutAdmin+analyticsFiltersRanksAndReplaysInBothLanguages` đạt 3/3. Đã tạo mã, đăng xuất, đặt lại và đăng nhập từ Swing. Hai locale xác nhận cột lý do ngoài hạng và Replay của kỷ lục chính thức. Log `.cache/demo-feedback-swing.log`.
- MySQL fixture 33531 chạy `AdminBootstrapIT#recoveryAndBoardRewardsWorkWithReleaseRuntimeGrants` đạt 1/1. Hai yêu cầu đồng thời dùng một mã chỉ một yêu cầu thắng. Phiên cũ bị từ chối. Cùng runtime kiểm Classic 30 Gold/30 XP, Daily chính thức 120/145, lượt luyện thắng đầu tiên 60/72 và lượt luyện tiếp theo 0/0. Đã đối chiếu kỷ lục, chuỗi Daily và grant trong bài kiểm. Log `.cache/demo-feedback-mysql-it.log`.
- `mvn clean test package` bằng Temurin 17.0.21.1+2 đạt 233/233 trước khi thêm ca UI khôi phục mới. Ba ca Swing tập trung trên bản cuối gồm ca mới và hai ca kỷ lục đã mở rộng. Log `.cache/demo-feedback-maven.log`. JAR kiểm chứng ở `target/demo-feedback-verification` chạy `--mysql-release-check` từ thư mục khác, trả MySQL V001 READY trên fixture. Đã dừng instance thử nghiệm.
- Danh mục 323 tệp và 1.005 liên kết hợp lệ. SHA-256 đối chiếu đủ 434 tệp 0.8.0, 185 tệp RC4, 185 tệp ứng viên 1.0.0 và bốn tài nguyên V001 MySQL.

## Bổ sung quản trị người chơi và định dạng Swing

Temurin 17.0.21.1+2, Maven 3.9.11, fixture MySQL 33531 được dựng mới bằng `scripts/start-mysql-release-fixture.ps1` và ứng viên 1.0.0 hiện có. Ca `AdminBootstrapIT#adminManagesPlayersWithReleaseRuntimeGrants` đạt 1/1 với 54 dòng grant runtime. Ca này kiểm tạo PLAYER qua procedure, từ chối trùng tên và người gọi PLAYER, sửa hồ sơ và xung đột, tăng/giảm Gold/XP và vật phẩm, từ chối số âm sau điều chỉnh và tràn số, thu hồi phiên khi đặt lại mật khẩu, và đối chiếu audit của bảy thay đổi thành công. Log `.cache/admin-demo-fixture-it.log`.

Lượt Maven đầu gặp `AccessDeniedException` khi archive và file SQLite tạm gọi `toRealPath` trong AppData. Lượt sau dùng `clean test package`, `-Dminefield.build.directory=target/admin-demo-final-verification`, và đặt `TEMP`, `TMP`, `java.io.tmpdir` của Surefire ở `.cache/admin-demo-test-tmp`. Đạt 231/231, gồm 28/28 DesktopTest. Hai ca Swing Việt/Anh mở form, tạo người chơi và điều chỉnh Gold/XP từ giao diện. Ca định dạng kiểm giờ Việt Nam qua mốc đổi ngày, nhập ngày nhuận và thời lượng dưới một giây. Log `.cache/admin-demo-maven-final.log`.

Đối chiếu SHA-256 đạt 434/434 file 0.8.0, 185/185 file RC4 và 185/185 file trong manifest ứng viên 1.0.0. Bốn resource V001 MySQL, bao gồm definitions và checksum, khớp JAR ứng viên.

JAR kiểm chứng mới chạy `--mysql-release-check` từ thư mục tạm và báo `MySQL release V001 READY minefield_adventure` trên fixture 33531. Đã dừng instance cô lập sau kiểm thử.

## 10B.4 · Nghiệm thu ứng viên 1.0.0

Ngày 03/12/2026, chạy Temurin 17.0.21.1+2 và Maven 3.9.11. Build và log dùng thư mục riêng, giữ các gói cũ. [Hồ sơ ứng viên và SHA-256](release-1.0.0.md)

| Phép kiểm | Kết quả |
|---|---|
| Maven và Eclipse | `clean test` đạt 230/230 trên build dir mới, có 27 ca Desktop. `clean package -DskipTests` và jpackage app-image đạt. m2e import và full build bản sao POM/nguồn trong workspace kiểm riêng, 0 lỗi và 14 cảnh báo. `.cache/10b4/{clean-test,clean-package,jpackage,eclipse-m2e}.log`. |
| Đọc archive cũ | Một ca MySQL đọc fixture staging dành riêng trên 3306, xuất tệp trong thư mục tạm và kiểm version 1.0.0. Với payload fixture, chỉnh manifest thử 0.7.0/0.8.0 vẫn đọc được, 9.0.0 và lỗi dữ liệu/checksum bị từ chối. `archive-it.log`. |
| Runtime và grant | Hai launcher chạy từ CWD ngoài gói. Mỗi launcher trả 0 với CA đúng, 1 với CA sai, 1 khi thiếu profile. Cả hai tạo GameFrame, EXE chạy JVM đóng kèm 17.0.21.1+2. Các phép thử âm không tạo SQLite. Script fixture xác nhận thiếu/thừa grant bị từ chối rồi khôi phục 54/29 grant. `grants.log`. |
| JAR trên fixture 33531 | JUnit nạp lớp `com.minefield.Main` và mã ứng dụng từ JAR đóng gói 1.0.0. 5/5 ca bootstrap, grant, TLS và ACL đạt. 1/1 ca Swing/Restore đạt, kiểm Player/Admin/Guest, shop, tiến trình, Save/Load/Replay, archive v4, từ chối bản cắt và giữ dữ liệu khi thất bại. Sau cutover, launcher báo READY trên candidate. `packaged-bootstrap.log`, `packaged-swing.log`, `post-cutover.log`. |
| Payload và bảo toàn | Metadata POM/JAR/EXE là 1.0.0. Hai bố cục khớp JAR/lib/giấy phép, giữ 8 dependency và runtime/legal. So với RC4, JAR chỉ đổi metadata và lớp `MySqlBackupArchive` cùng các lớp lồng. SHA-256 của 185 file RC4 và 434 file 0.8.0 khớp baseline. `package-verification.log`. |

Smoke trên máy hiện tại và cửa sổ Swing trên fixture không thay thế biên bản Windows sạch. D-02 còn mở. Giữ các kết quả MySQL 107 ca, 8/8 bổ sung và 3/3 legacy ở mốc trước, ngoài những ca chạy lại ở bảng trên.

## 10B.3 · Kiểm tài liệu · 03/12/2026

Danh mục README và file-index khớp 321 file. Đã kiểm đường dẫn Markdown nội bộ và anchor trong workspace, đủ 12 mục chính README, 26 phát hiện và 38 yêu cầu. SHA-256 của 185 file RC4, 434 file 0.8.0 và 149 đầu vào `src/main` + POM khớp snapshot. Không chạy thêm hồi quy ứng dụng ở mốc tài liệu. [Bàn giao](handoff-10b3-to-10b4.md)

## 10B.2.7 · Trải nghiệm và cài đặt · 03/12/2026

- **A-04** · GameFrame mở từ bundle Việt, đăng nhập hồ sơ Anh, qua Home/Shop, đổi sang Việt và kiểm các card, đăng nhập lại, đổi về Anh. `MySqlAccountSwingIT` kiểm thêm hồ sơ đổi locale trên fixture MySQL. Lượt đầu thử đổi locale khi worker hồ sơ vẫn đang khóa form. Oracle đã chờ nút khả dụng và kiểm form đăng nhập xuất hiện sau logout.
- **A-05** · `adventurePotionUpdatesHpAndStockThenReplaysWithoutAnotherDebit` lùi qua lượt hồi máu, tua về cuối và chạy lại ở bốn tốc độ. Đối chiếu HP 2/3 → 3/3, hiệu ứng hồi máu, kho đã trừ đúng một lượt và số biên nhận giữ nguyên. Nhật ký SQLite có lỗi trigger chủ động để kiểm rollback trước khi dùng lại potion.
- **A-06** · `historyFiltersVietnameseDayAndPaginatesWithinOwner` dùng `minefield_adventure_test`, so ván bắt đầu ở 16:59:59 UTC và 17:00:00 UTC. Điều kiện kết hợp trả 20 + 1 ván của đúng owner, chặn khoảng ngày đảo đầu/cuối.
- **A-07** · `startupSplashHandsOffToGameOrLocalizedError` kiểm Swing có Splash khi công đoạn chuẩn bị chưa kết thúc, rồi đóng khi GameFrame xuất hiện hoặc trước hộp lỗi tiếng Việt. Đây là hồi quy điểm bàn giao của launcher, chưa phải smoke EXE trên Windows sạch.
- **A-09** · `controlPreferencesSurviveAnotherServiceWithoutCrossingOwners` xác nhận hai tài khoản MySQL giữ settings khác nhau qua AccountService mới và từ chối phím trùng. Swing kiểm kích cỡ ô và phím thực, chỉnh trong form, đăng nhập lại và kiểm mặc định Guest.

**7 ca tập trung riêng biệt đạt.** Java 17, JUnit Platform 1.11.0, lớp biên dịch trong `target/10b2.7-verification`. Hai ca History/Splash dùng log `.cache/10b27-focused.log`. MySQL settings, MySQL Account Swing và hồi quy mode/Replay lấy từ `.cache/10b27-resume.log`. Hai ca sửa oracle Swing đạt ở `.cache/10b27-ui-final.log`. SHA-256 434 file 0.8.0 và 6 đầu vào V001/POM khớp baseline. Hai danh mục đạt 314 file, README có 12 mục.

## 10B.2.6 · Adventure và vật phẩm · 02/12/2026

| Hạng mục | Kết quả |
|---|---|
| A-03 | `FeedbackTest` đối chiếu sáu mã duy nhất với seed V001 và pixel icon trên atlas. Sáu invocation MySQL dùng từng vật phẩm, đối chiếu mã, kho, số lượng, journal, biên nhận và retry. |
| A-08 | Engine kiểm tổ hợp sáu tham số, gồm giới hạn hồi HP, giữ thời gian và số lần khiên đã tiêu qua Undo, hai mìn và hai ô an toàn kề. MySQL chỉnh HEAL từ 1 lên 2 và EXTRA_TIME từ 30 lên 50. Bản cũ giữ HP 2 và giới hạn 40 giây, bản mới lên HP 3 và 60 giây trên màn gốc 10 giây. Nạp, Replay và gửi lại UUID giữ hiệu ứng, revision và kho theo biên nhận. Thử chỉnh trái quyền, giá trị sai, editor cũ và lỗi ghi snapshot. Swing chỉnh trường HP và kiểm dữ liệu đã commit. |
| C-04 | MySQL kiểm tạo mới, sao chép sang chương khác, từ chối ID Campaign và thao tác trái quyền, từ chối bản nháp thiếu Validator, phát hành, tắt và bật lại. Mô phỏng lỗi trước COMMIT khi tắt và khi publish bản v2 giữ DB, audit, trạng thái bản v1 và bản nháp. Màn khác vẫn bật; slot và Replay v1 vẫn đọc được, v2 có archive riêng. Đối chiếu Campaign đủ 30 màn và 90 sao, quyền mở khóa, thắng đầu, tiến trình/kỷ lục và Save/Load phiên bản cũ. Swing tạo bản nháp, kiểm chứng, phát hành và mở màn độc lập từ tài khoản người chơi. |

**22/22 ca tập trung đạt.** Java 17 với JUnit Platform 1.11.0, output `target/10b2.6-verification`. Lượt đầu đạt 19 ca trong `.cache/10b26-focused.log`. Hai ca MySQL bổ sung về khóa/rollback vật phẩm và kỷ lục theo phiên bản đạt ở `.cache/10b26-adjacent.log`. Lượt `.cache/10b26-ui-and-catalog.log` đạt ca Swing mới và kiểm lại C-04 khi bổ sung điều kiện chỉ mở màn đã publish. Ca Swing ban đầu cần chờ trang Admin tải xong trước khi chọn tab. Chỉ ghi MySQL `minefield_adventure_test` tại 3306 và SQLite tạm.

SHA-256 của 434 file 0.8.0 khớp manifest 10B.2.4, POM và 5 đầu vào V001 khớp snapshot 11A.6. Không cần migration. Hai danh mục khớp 313 file, README giữ 12 mục chính. Kiểm thử theo phạm vi 10B.2.6. Archive v4 đọc bằng bản có codec mới. [Hướng dẫn Admin](admin-guide.md).

## 10B.2.5 · Điều hướng, autosave và ranh giới lớp · 02/12/2026

| Hạng mục | Phép kiểm và kết quả |
|---|---|
| D-03 | Dùng lại slot Adventure và oracle Resume ở `AuditGameplayFixture ui-adventure-resume`. Trên Swing/MySQL test, mở từ Home khi chưa tạo Library, từ Library và từ Home sau khi rời Library. Giữ khóa JDBC ở `users`, đổi card rồi quay lại hoặc đăng xuất khi truy vấn đang chờ. Callback cũ không mở bàn. |
| D-04 · Hàng lưu | Giữ khóa cùng người dùng trên MySQL và phát 120 lệnh đánh dấu cùng một lệnh mở thắng. Trong 6 lô, có tối đa một ảnh đang gửi và một yêu cầu chờ chưa chụp journal. Heartbeat EDT lần chốt đo 2,52–6,29 ms, điểm giữa trên 2,82 ms. Từ nhả khóa đến worker dừng đo 180,17 ms. Đây là số đo một lượt fixture. Sau đăng nhập lại, kiểm WON, revision 3, đủ journal, slot đã đóng và Gold chỉ hiện sau commit. Unit test gửi 200 yêu cầu sau một lần ghi chủ động lỗi và chỉ lấy thêm ảnh mới nhất. |
| D-04 · Adventure | Giữ khóa qua ba lượt di chuyển, lưu thủ công, dùng Shield và yêu cầu đóng khi item đang chờ. Sau đăng nhập lại, journal có đúng ba MOVE trước USE_ITEM, đúng một receipt và Shield đã trừ kho một lần. Ca SQLite chặn ghi Potion ở trigger thử, xác nhận rollback rồi dùng và Replay thành công. |
| A-02 | `GameController` tạo bàn và giữ quy tắc mở đầu từng mode. Swing chạy No Guess, Time Attack, Daily chính thức/luyện lại và Replay. Ca MySQL giữ khóa qua lệnh về Home cùng sự kiện đóng cửa sổ. Socket timeout làm UI giữ ván và ảnh cũ vẫn trong DB. Thử lại sau nhả khóa đóng cửa sổ, lần đăng nhập mới đọc đủ lệnh và cờ ở slot đã lưu. |
| A-01 | `jdeps --multi-release 17 -verbose:class -filter:none` đối chiếu `AdminHistoryDao`, `AccountPanel`, `AdminAdventurePanel` và `AdminBootstrap`. Các cạnh tới contract lịch sử, hồ sơ và bundle dùng `model` hoặc `i18n`. Ca SQLite/MySQL kiểm lọc, phân trang, CSV và từ chối khi không đủ quyền. Swing MySQL kiểm đổi locale trên hồ sơ. |

**12/12 đạt**, 0 lỗi và 0 bỏ qua. Dùng `javac` Java 17 và JUnit Platform 1.11.0 với output riêng `target/10b2.5-verification`. Script thực chạy `.cache/run-10b25.ps1` và báo cáo `.cache/10b25-focused.log`. Bộ chọn gồm `GameStorageTest`, bốn ca `MySqlAnalyticsSwingIT` nêu trên, ba ca `DesktopTest` về mode/Replay, Adventure mở lại và Potion, `AdminCsvServiceTest`, ca `csvRankingAndHistoryAreAuditedAndDoNotOverwrite` và `MySqlAccountSwingIT`. Lỗi kết nối và SQLite trigger trong log thuộc các ca mô phỏng thất bại. MySQL ghi vào schema cô lập `minefield_adventure_test`.

SHA-256 của 434 file 0.8.0 khớp manifest 10B.2.4. POM và 5 đầu vào V001 khớp snapshot 11A.6. `check-file-index.ps1` xác nhận 313 file ở hai danh mục. README giữ 12 mục chính. Kiểm thử giới hạn ở đường gọi 10B.2.5, số đo queue chưa đại diện cho phiên chơi dài hoặc máy khác.

## 10B.2.4 · No Guess, Daily và bảng hạng · 02/12/2026

| Hạng mục | Đối chứng và kết quả |
|---|---|
| C-01 | Tái sử dụng seed 176, ô đầu 0 và trễ 450 ms ở bước Solver từ 10B.1c. Trước sửa oracle trả `false` khi hạn chung vẫn còn. Sau sửa, MySQL giữ `NULL` khi hủy hoặc hết giới hạn bước. Bảng hạng chưa có kết quả trong lúc chờ. Lần đọc thử lại trên cùng UUID lưu `1` và xếp hạng. Engine kiểm bàn mơ hồ, lượt đầu sai, hết hạn và hủy. Ca hạng MySQL kiểm thêm lượt đầu sai lưu `0`. |
| C-03 | MySQL kiểm ba ngày Daily chính thức liên tiếp. Loại ngày giữa rồi khôi phục bằng đúng ID quyết định, chuỗi ở Daily và dashboard cùng đổi 3 → 1 → 3. Ngày bị loại rời leaderboard, Gold/XP giữ nguyên. SQLite kiểm ngày không liên tiếp, chơi lại và bản ghi sai seed. |
| C-05 | MySQL so kết quả commit với Lịch sử và leaderboard cho WON, LOST, HELP, Daily chính thức và luyện lại. Swing thật kiểm click vào mìn và lý do LOST ở cả Việt/Anh. Ca Training kiểm khách hiển thị ngoài bảng hạng và vẫn có Undo trong RAM. |

**22/22 ca 10B.2.4 đạt**, 0 lỗi và 0 bỏ qua. Dùng `javac` Java 17 với lớp thay đổi trong `target/10b2.4-verification`, phụ thuộc đã có và JUnit Platform 1.11.0. Lượt 19 ca gồm `ChallengesTest`, `SolverTest`, bốn ca `MySqlAnalyticsAdministrationIT`, Daily của `AnalyticsServiceTest` và ba lượt `DesktopTest` bằng hai bundle giao diện. Lượt bổ sung 3 ca gồm Daily duy nhất của `GameServiceTest` và hai ca kết quả terminal của `MySqlPersistenceIT`. Báo cáo `.cache/10b24-focused.log` và `.cache/10b24-adjacent.log`. MySQL chỉ dùng schema thử `minefield_adventure_test` ở 3306 trong bước này. Kết quả trên màn ván là ảnh chụp khi lưu, các lần mở báo cáo sau đó đọc kiểm duyệt và proof hiện hành.

Giữ gói 0.8.0 có 434 file. JAR và EXE khớp SHA-256 release, POM và năm tệp đầu vào MySQL V001 khớp byte với snapshot. Danh sách SHA-256 của 434 file lưu ở `.cache/10b24-release-sha256.txt`. Kiểm danh mục 308 file và 12 mục chính README đạt. Phạm vi kiểm thử là các ca tập trung, dùng baseline EXE hiện có.

## Nghiệm thu B-02 trên fixture release · 02/12/2026

MySQL 8.0 trên `127.0.0.1:33531` dùng datadir mới và hai catalog V001 READY. Script dùng SQL 11A.6, tài khoản chỉ dùng trong fixture và CA riêng có SAN `127.0.0.1`. Kiểm launcher bằng JAR ứng viên 10B.2.3. `test-mysql-release-grants.ps1` báo READY qua `VERIFY_IDENTITY`, từ chối CA khác, từ chối grant runtime thiếu và grant recovery thừa. Cuối mỗi ca, grant ban đầu được phục hồi và launcher lại báo READY.

8/8 ca JUnit chạy dưới tài khoản Windows vận hành bằng Java 17 và JUnit Platform offline. Bốn ca `AdminBootstrapIT` kiểm đủ 54/29 dòng, quyền SQL thực tế và procedure chỉ tạo PLAYER ở hai catalog, TLS hai danh tính và tranh bootstrap hai JVM chỉ tạo một Admin. Các thao tác bị từ chối gồm runtime INSERT trực tiếp vào `users`, cập nhật role, recovery đọc `users` nguồn, cập nhật role hoặc EXECUTE procedure. Service chặn bootstrap từ cả runtime và recovery. Ba ca `ReleaseGrantPolicyTest` kiểm nguồn manifest và loader fixture. `ProtectedArchiveDirectoryTest` kiểm owner-only qua file tạm và atomic move, từ chối quyền đọc của principal khác trên fixture ACL. Đã dừng 33531 bằng `mysqladmin shutdown` và xác nhận 3306 vẫn lắng nghe. [Lệnh tái hiện](admin-guide.md#xác-nhận-trong-fixture-tách-khỏi-phát-hành).

## 10B.2.3 · Undo, Home và import · 02/12/2026

Đối chứng C-02 bằng `AuditGameplayFixture terminal-undo` với JAR phát hành 0.8.0 trên fixture 11A.5c. Cả Custom và Training đều trả RAM `READY`, MySQL `WON` revision 2 và SQLSTATE `40001`. Phép thử B-04 tái tạo cách đọc cũ trên hai kết nối vật lý và thu được Gold 0 / XP 120 từ hai thời điểm khác nhau. `data-status` trên staging đã nhập trả `MATCHED` trước khi chạy regression A-12.

| Nhóm | Bằng chứng sau sửa |
|---|---|
| Engine và Swing | 4 ca `GameRunTest` và 1 ca `DesktopTest` trong cửa sổ Swing. Ván tài khoản khóa Undo/Redo sau kết quả. Training khách vẫn Undo sau khi thắng, journal v1 cũ vẫn đọc được. |
| MySQL Undo | 1 ca `MySqlPersistenceIT` kiểm WON/LOST ở cả Custom và Training, Undo/Redo trước terminal, hai writer, revision 2, replay, slot đã đóng và không phát sinh thưởng/xếp hạng. |
| MySQL Home | 1 ca `MySqlPersistenceIT` chèn commit 60 Gold / 120 XP từ kết nối thứ hai giữa hai phần đọc. Home trả 0/0 cùng slot trong snapshot trước commit; lần đọc sau trả 60/120. |
| MySQL import | 5 ca `MySqlDataMigrationIT`. Fixture mới 33318 bắt đầu ở `READY_TO_IMPORT`, kiểm token/hash sai, lỗi ghi và JVM thoát trước COMMIT giữ nguyên digest seed. Mất ACK mô phỏng sau COMMIT thật trả `08007`, xác minh lại bằng `MATCHED`. Staging 3306 có ca riêng bắt đầu từ `MATCHED`, probe từ chối nếu chạm mốc ghi. Cả hai kiểm retry song song, digest, UUID/revision và khôi phục qua Service. |

Lượt Maven `clean package` dùng Java 17, repo offline `.cache/11a5a-maven` và thư mục build riêng `target/10b2.3-candidate`. Bộ chọn thực chạy nằm dưới đây. Ca import mới dùng profile từ `scripts/start-mysql-import-fixture.ps1` qua `-Dminefield.migration.fresh.profile`, cùng nguồn SQLite fixture trong `.cache/11a5a-fixture` qua `-Dminefield.migration.fixture`.

```text
GameRunTest,MySqlDataMigrationIT,MySqlPersistenceIT#terminalPracticeKeepsReplayRevisionAndRewardsAcrossTwoWriters+homeKeepsGoldXpAndSlotFromOneSnapshotAcrossAnotherCommit,DesktopTest#trainingAnalyzesOnWorkerAndAutoSolvesWithoutGuessing
```

**12/12 đạt**, 0 lỗi, 0 bỏ qua. XML và báo cáo theo suite nằm ở `target/10b2.3-candidate/surefire-reports`. JAR ứng viên chạy `--mysql-runtime-check` trả `MySQL runtime V001 READY minefield_adventure_restore_lp_test`. `data-status` lần cuối trên 33318 trả `MATCHED` và digest `c02258513547362e531eb6df07db2a20b635660a6f55144a1d9d2a733e532bdc`. Đã dừng instance mới 33318 và xác nhận 3306 vẫn lắng nghe. POM, lịch sử SQL, các tệp V001 và 434 file của gói 0.8.0 khớp baseline. Hai danh mục khớp 306 file. Phạm vi kiểm thử là 12 ca nêu trên. Grant hiệu dụng, bootstrap và TLS `VERIFY_IDENTITY` ở fixture 33531 vẫn chờ nghiệm thu B-02. [Lệnh ACL và fixture 33531](admin-guide.md).

## 10B.2.1 B-03 và 10B.2.2 · 02/12/2026

Chạy Maven 3.9.9 ngoại tuyến với Java 17.0.5 trong app-image baseline. Dùng cache Maven Temp đã có, đặt thư mục tạm dưới `.cache/10b22-test-tmp`. Lượt clean test đầu phát hiện oracle đếm hai GRANT lặp do khác cách quote. Chuẩn hóa dấu backtick khi tổng hợp nguồn SQL cho test, rồi chạy lại dưới đây. Các tham số build đổi thư mục target, giữ gói phát hành cũ.

```powershell
$focused = 'ProtectedArchiveDirectoryTest,ReleaseGrantPolicyTest,AccountServiceTest,MySqlReleaseConfigurationTest,MySqlRecoveryRouteIT,MySqlPersistenceIT#changePasswordRevokesSessionInAnotherJvmOnlyAfterSuccessfulChange+registrationLoginUnicodeAndPasswordFormat'
mvn -o -B -ntp "-Dminefield.build.directory=target/10b2.2-candidate" "-Dtest=$focused" clean package
mvn -o -B -ntp "-Dminefield.build.directory=target/10b2.2-candidate" "-Dtest=MySqlAnalyticsAdministrationIT#aSecondJvmCannotReuseSessionAfterLockAndUnlock" test
```

| Nhóm | Kết quả |
|---|---|
| ACL Windows | 1/1. Script đặt DACL owner-only ở fixture. Java kiểm thư mục, file tạm, file sau atomic move, từ chối khi ACL có ACE đọc cho principal khác. Phép thử riêng với file trắng cũng cho một ACE FullControl kế thừa. Không mở ACL AppData hay thử đọc với tài khoản Windows khác. |
| Quyền và bootstrap | 3/3 unit. Manifest khớp 54/29 dòng của SQL 11A.6, kiểm từng quyền bị thiếu, quyền thừa, role, cột role và schema wildcard. Loader fixture bootstrap chặn cổng 3306 và không đổi thuộc tính JVM. Fixture tương đương release 33531 chưa chạy. Chưa xác nhận hai danh tính đầy đủ, cuộc tranh bootstrap mới hoặc VERIFY_IDENTITY thành công. |
| Phiên và recovery | 7 ca tài khoản SQLite, 5 ca cấu hình release, 3 ca recovery trên MySQL 3306, 2 ca đăng ký/đổi mật khẩu và 1 ca khóa/mở khóa hai JVM đều đạt. Đổi mật khẩu sai giữ phiên JVM khác. Sau đổi thành công, thao tác ghi bằng phiên cũ bị từ chối. Route sau cutover có generation đúng trong regression B-05. |
| Tổng và artifact | 21/21 trong clean package, 1/1 bổ sung. Java 17 chạy JAR mới với `--mysql-runtime-check`, thấy READY trên fixture 11A.5c. POM, V001 và 434 file của gói gốc khớp byte/SHA-256 baseline. Hai bảng danh mục đạt 305 file, README có đủ 12 mục. |

Không chạy lại suite toàn bộ. Ca giao diện đổi mật khẩu được lần theo callback đăng xuất, chưa mở cửa sổ thực cho ca này. [Lệnh ACL và xác minh 33531 cho người vận hành](admin-guide.md).

## 10B.2.1 · 02/12/2026

Maven 3.9.9 ngoại tuyến với Java 17 của app-image. Lượt sandbox dừng khi compiler truy cập JAR trong cache Temp. Lượt được cấp quyền dùng lại cache, ghi build trong workspace và chạy thành công. Hai lệnh tương ứng dùng Maven repo local đã có và `.cache/10b21-test-tmp` cho thư mục tạm.

```powershell
mvn -o -B -ntp "-Dminefield.build.directory=target/10b2.1-verification" "-Dtest=MySqlReleaseConfigurationTest,MySqlRecoveryRouteIT" clean test
mvn -o -B -ntp "-Dminefield.build.directory=target/10b2.1-candidate" -DskipTests clean package
```

| Bộ kiểm | Kết quả |
|---|---|
| MySqlReleaseConfigurationTest | 5/5. Kiểm profile/candidate, trạng thái sau cutover, route thiếu nhưng còn vật chứng, journal sai hoặc COMMITTED mâu thuẫn với generation, generation thiếu hoặc không nguyên. |
| MySqlRecoveryRouteIT | 3/3 trên cặp catalog 11A.5c MySQL 3306. Kiểm đúng CURRENT_USER, port và catalog trước truy vấn. Chặn khởi tạo mới khi mất cả thư mục nếu còn audit, hoặc khi candidate có tài khoản game dù nguồn không có audit. Dừng JVM trước/giữa công bố route và journal. SQL đọc thật trả initial/0 trước cutover, candidate/1 sau cutover; hai JVM mở lại đồng thời đều chọn candidate. Chỉ còn PREPARED hoặc chỉ còn COMMITTED đều bị chặn. |
| Gói kiểm chứng | JAR và tám thư viện tại `target/10b2.1-candidate`. Test chạy ở lượt riêng trước khi build này. Java của app-image chạy JAR mới với `--mysql-runtime-check`, nhận `MySQL runtime V001 READY minefield_adventure_restore_lp_test`. |
| Baseline và danh mục | Byte của V001, POM và 434 file phát hành khớp mốc. Tập nguồn chỉ khác ở sáu đường dẫn đã dự kiến, kể cả fixture test mới. Danh mục 298 file, giữ 12 mục README. |

Các ca dừng JVM dùng event tổng hợp trong thư mục route tạm, không chạy restore payload hoặc ghi SQL. Cặp schema thử đã có dữ liệu; nhánh provision mới với candidate nguyên seed chưa được thao tác trên một cặp MySQL tươi. Ca gen 0 dùng file route hợp lệ đã dựng trước khi nối DB. B-03 và ACL archive vẫn mở. [Hướng dẫn Admin](admin-guide.md) · [Hành vi recovery](mysql-backup-restore.md).

## 10B.1d · 02/12/2026

So cấu trúc gói, classpath, 55 tài nguyên, bản sao, giấy phép và metadata EXE/runtime. Readiness CLI qua MySQL fixture đạt 5/5, trung vị 8.498 ms. `AuditGameplayFixture.java ui-adventure-resume` tái hiện lỗi callback EDT qua Swing trên SQLite riêng. Đối chiếu SHA-256 180 file nguồn/POM và 434 file release đạt. Tổng suite Maven dùng bằng chứng lịch sử. [Điều kiện và giới hạn đo](final-audit-deployment.md).

## 10B.1c · 02/12/2026

Công cụ chạy qua Java 17 và JAR 0.8.0 nguyên bản. `terminal-undo` tái hiện 40001 trên MySQL ở cả Custom và Training, rồi xác minh rollback. `proof-budget` trả false khi giới hạn cục bộ hết và đạt lại khi thử bình thường. Ba lượt fixture SQLite kiểm 30 mã thành tích, nhãn ván thua và điều khiển History/Replay. Dùng lại kết quả suite lịch sử, giữ nguyên số ca JUnit. [Kết quả từng phép đo](final-audit-gameplay.md#c6--kết-quả-kiểm-chứng-tập-trung).

## 10B.1b · 02/12/2026

JAR nguyên bản chạy --mysql-runtime-check đạt READY. AuditMySqlFixture chạy cùng JAR trên MySQL 8.0.46 cổng 3306: hai danh tính × hai catalog fixture đều 26 DONE, TLSv1.3. Có đủ file sau cutover, kết nối chọn candidate/1; chỉ khôi phục hai journal, kết nối chọn initial/0, oracle báo B-05 REPRODUCED. Event tổng hợp, không ghi SQL. Đã đối chiếu SHA-256 của 179 file nguồn + POM và toàn bộ 434 file phát hành. [Lệnh và kết quả B5](final-audit-security-mysql.md) · [Độ bao phủ](final-audit-test-coverage.md).

## 10B.1a · Đọc lại kết quả nghiệm thu 0.8.0

So log theo suite, assertion/helper và các phương thức được tham số hóa. Lượt tập trung 12/12 chọn lại các ca thuộc bộ hồi quy 213/213. MySQL có 94 ca tích lũy trên 3306 và 1 bootstrap riêng trên 33531. m2e ghi 14 cảnh báo marker mức 1 và M2E_IMPORT_OK. Kiểm toán chỉ đọc, không chạy lại JUnit, Maven, GUI hoặc SQL. Bảng kiểm phân biệt ca nguồn SQLite, MySQL migration và quyền tối thiểu, test headless/offscreen và cửa sổ thật. [Bảng độ bao phủ](final-audit-test-coverage.md) · [Tổng hợp và phép kiểm danh mục](final-audit-10b1.md)

## 11A.6 · Runtime phát hành

### Chốt phát hành MySQL 0.8.0

Ngày 01/12/2026, 11A.6 đạt nghiệm thu phát hành trên MySQL 8.0.46 tại `127.0.0.1:3306`. Giữ artifact đã build ở mốc E3. Không build lại.

| Tiêu chí | Kết quả và nguồn bằng chứng |
|---|---|
| V001 và procedure đăng ký | Truy vấn chỉ đọc dùng tài khoản migration xác nhận cả hai journal có 26 `DONE` và cùng checksum gốc. Procedure trong `minefield_adventure_deploy` khớp toàn bộ thân và ba tham số IN trong script, đúng `DEFINER=minefield_dev@127.0.0.1`, `SQL SECURITY DEFINER`, `MODIFIES SQL DATA`. Hai nhánh cố định ghi PLAYER vào hai catalog được phép. Log `.cache/11a6-bootstrap-final-3306.log`. |
| Grant và chống nâng quyền | Người vận hành xác nhận Workbench có 54 dòng runtime, 29 recovery. JAR cuối chạy `--mysql-release-check` bằng runtime trên 3306 và chỉ báo READY sau khi kiểm SELECT, UPDATE `locked/password_hash` trên hai bảng `users`, EXECUTE đúng procedure và từ chối grant mức schema hoặc role cấp rộng. Session migration không có quyền xem các dòng grant của runtime trong `information_schema`. Các phép ghi từ chối, từ chối bootstrap trái quyền và tranh hai JVM đã kiểm trên fixture 33531, không lặp phép ghi vào catalog phát hành. |
| ACL và launcher | Log tài khoản Windows vận hành xác nhận cả hai file profile có ACL bảo vệ, ba mục tường minh mỗi file. JAR và EXE cùng qua readiness, mở GameFrame từ working directory khác và không tạo SQLite. Hai giá trị SHA-256 trong log khớp artifact cuối. Log `.cache/11a6-bootstrap-operator.log`. |
| Artifact và tính toàn vẹn | POM và 179 file nguồn, tài nguyên, test vẫn khớp snapshot build. JAR độc lập, JAR trong app-image và JAR Maven giống từng byte. Danh mục 434 file đóng gói khớp lần rà E3. [SHA-256 và cách chạy](mysql-release-0.8.0.md#build-và-phát-hành). |
| Baseline | 94 ca MySQL riêng biệt trên 3306, thêm 1 ca bootstrap trên 33531, 12/12 ca tập trung, 213/213 Maven và Eclipse/m2e 0 lỗi, 14 cảnh báo đã biết. Danh mục khớp 286 file sau khi thêm hồ sơ bàn giao. |
| Giới hạn còn lại | Từng xác nhận TLS 1.3 với `REQUIRED` và nhánh từ chối chứng chỉ. Nối thành công với `VERIFY_IDENTITY` cần CA và SAN phù hợp. Mỗi cặp catalog hỗ trợ một lần chuyển sang candidate. Chưa kiểm triển khai trên máy Windows thứ hai. Bằng chứng Desktop trên MySQL bao phủ các luồng đại diện, các biến thể còn lại tiếp tục có hồi quy SQLite và bảng đối chiếu bên dưới. |

[Bàn giao 10B.1](handoff-11a6-to-10b1.md).

### Mốc E3 · Bootstrap vận hành và đăng ký PLAYER

| Phép kiểm | Bằng chứng |
|---|---|
| Quyền vận hành và hai JVM | `AdminBootstrapIT` đạt 1/1 trên MySQL 8.0.46 cô lập 33531. Hai JVM, hai username và cùng một khóa schema cho đúng một transaction ghi Admin, profile và settings. Xác nhận Admin đăng nhập, từ chối lần sau và từ chối bootstrap từ runtime, candidate runtime, recovery hoặc API đăng ký cũ. Log `.cache/11a6-bootstrap-mysql-it.log`. |
| Runtime và phân quyền | Script chạy trên grant cũ rồi chạy lại thành công. Fixture có 54 dòng grant runtime, 29 recovery. SQL runtime không có quyền chèn ADMIN hoặc đổi cột `role`. Service đăng ký và đăng nhập PLAYER, đổi mật khẩu ở cả hai catalog và khóa người chơi bằng Admin. PLAYER và Guest bị từ chối nghiệp vụ ADMIN. |
| UI và Service | 12/12 tập trung gồm Swing đăng ký/đổi mật khẩu vi/en, không có nút bootstrap công khai, xác nhận lệch, mật khẩu 9/129 bị từ chối và 10 hợp lệ. Test Admin đăng nhập, moderation/audit bằng cùng cửa sổ và Guest chơi không lưu. PBKDF2 và thông báo lỗi giữ nguyên. Log `.cache/11a6-bootstrap-focused-retry.log`. |
| Maven, Eclipse và artifact | `clean test` đạt 213/213, `clean package -DskipTests` và jpackage đạt. Eclipse 0 lỗi, 14 cảnh báo đã biết. Gói mới tại `target/release-0.8.0-bootstrap`. Đã so khớp 179 file nguồn/test với snapshot Eclipse, 398 lớp/tài nguyên với Maven, 8 thư viện và 3 bản JAR. |
| Rà gói, SHA-256 | 434 file, 19 JAR, 6.212 entry ZIP. 21 entry thay đổi trong hai bản JAR thuộc mã bootstrap, tài khoản/UI và hai bundle. Các file còn lại giống từng byte với gói E2. Gói không chứa hồ sơ local, mật khẩu hay backup. JAR `7db9b1faacae41911545d9a452a12d1e14fa7852d4d19d5c7d4a8ccc72a0376b`. EXE `0501d7078548c107c6ca64447c8fc0a88fb1b311bd971c8b9775b13d9eabad5d`, đo lại sau jpackage. Log `.cache/11a6-bootstrap-artifact-security.log`. |
| Smoke artifact | JAR READY, JAR và EXE mở GameFrame từ working directory khác bằng profile fixture 33531, đóng bình thường và không tạo SQLite. CLI từ chối nếu thiếu console tương tác. Log `.cache/11a6-bootstrap-jar-smoke.log` và `.cache/11a6-bootstrap-native-smoke.log`. |
| Cầu nối tới phát hành | Mốc E3 hoàn thành ca mới trên 33531 và giữ baseline 94 ca trên 3306. Kết quả cài script và smoke bằng tài khoản Windows vận hành nằm ở biên bản chốt phát hành phía trên. |

### Mốc E2 · Nhãn đăng ký và kiểm bản cuối

| Phép kiểm | Bằng chứng |
|---|---|
| Đăng ký vi/en | Hai lượt Swing hiển thị đúng “Mật khẩu mới” và “New password”, dùng nhãn đầy đủ ở bootstrap Admin, báo lỗi xác nhận khác nhau, từ chối 9 và 129 ký tự, chấp nhận 10 ký tự rồi đăng nhập, sửa hồ sơ và đăng xuất. Ca tập trung gồm 9/9 khi chạy cùng `AccountServiceTest`. Log `.cache/11a6-label-final-focused-retry.log`. |
| Build và hồi quy | `clean test` đạt 213/213, tăng một biến thể ngôn ngữ của test đăng ký. Chạy tiếp `clean package -DskipTests` từ nguồn đó và jpackage vào thư mục riêng. Eclipse/m2e import/full build đạt 0 lỗi, 14 cảnh báo JDT đã biết. Log `.cache/11a6-label-final-clean-test.log`, `.cache/11a6-label-final-clean-package.log`, `.cache/11a6-label-final-jpackage.log`, `.cache/11a6-label-release-m2e.log`. |
| Gói mới và SHA-256 | `target/release-0.8.0-final`. Nguồn khớp snapshot Eclipse, 397 lớp và tài nguyên khớp Maven, 8 thư viện và 3 bản JAR đã đối chiếu. JAR SHA-256 `4d6142a19806c600b0cea15926f2803e5ea59c43c48ff0a2ff310e33e153505b`. EXE SHA-256 `0501d7078548c107c6ca64447c8fc0a88fb1b311bd971c8b9775b13d9eabad5d`, đo mới trên EXE vừa tạo. |
| Bảo mật gói mới | Rà 434 file, 19 JAR, 6.210 entry ZIP. Hai bản JAR sản phẩm chỉ khác gói đã rà ở `AccountPanel.class` và hai bundle vi/en. Những file còn lại giống từng byte. Không có profile AppData, tài liệu chứa bí mật hoặc database backup. Hai mẫu có mật khẩu trống. Không đọc lại mật khẩu AppData. Log `.cache/11a6-label-final-package-verification.log`. |
| Smoke sandbox | JAR và EXE mới chạy từ working directory khác với hồ sơ thử trống. Cả hai dừng mã 1 và không tạo SQLite. Phép smoke không mở hai hồ sơ đã bảo vệ. Log `.cache/11a6-label-final-sandbox-artifact.log`. |
| ACL sau khi người vận hành đổi | Người vận hành báo ba quyền Full Control tường minh cho tài khoản vận hành, SYSTEM và Administrators. Sandbox bị từ chối khi truy vấn bằng `Get-Acl` và `icacls`. Bản phát hành được kiểm lại bằng tài khoản Windows vận hành. [Cách chạy](mysql-release-0.8.0.md#smoke-bằng-tài-khoản-windows-vận-hành). |

Các hàng bên dưới ghi bằng chứng chung và gói trước mốc E2. Giá trị băm và smoke của gói trước dùng để theo dõi lịch sử. Bản mới có phép kiểm và hash riêng.

| Phép kiểm | Kết quả tại checkpoint |
|---|---|
| Catalog và V001 trên 3306 | Catalog chính giữ 26 `DONE`, 24 bảng, 1 view và 4 trigger. Sau provision, `MySqlFoundation stage-migrate minefield_adventure_restore_release_candidate` dừng ở 1419. Candidate có 24 bảng, 1 view, 0 trigger, 25 `DONE` và bước 26 `STARTED`. Hai catalog có 26 dòng journal cùng checksum V001 gốc, đủ 25 đích grant và chưa có người dùng, ván hoặc audit. Log `.cache/11a6-release-candidate-baseline.log` và `.cache/11a6-release-candidate-objects.log`. |
| JDBC bằng hai tài khoản phát hành | Đọc qua bộ nạp profile release và kết nối JDBC không chọn catalog. Cả hai tài khoản đúng danh tính `@127.0.0.1`, phiên TLS 1.3 với `REQUIRED`, role `NONE`, mỗi tài khoản một grant `USAGE` và mã 1044 khi mở catalog tương ứng trước lượt cấp quyền. Log `.cache/11a6-release-jdbc-auth.log`. |
| V001 sau Workbench | Runner đưa candidate từ 25 `DONE` và 1 `STARTED` lên 26 `DONE`. Profile phát hành kiểm khớp thân, timing, event, bảng đích và DEFINER `minefield_dev@127.0.0.1` của tám trigger. Hai view analytics dùng `INVOKER`. Log `.cache/11a6-release-candidate-ready.log`. |
| Ma trận quyền và metadata hiệu dụng | Đối chiếu theo từng bảng và cột khớp 53 dòng runtime, 29 dòng recovery, role `NONE`, TLS 1.3. Mỗi profile đọc đủ 29 đối tượng và 4 trigger ở mỗi catalog qua hai view. Hai hàm JSON khớp định nghĩa, không tham số, chỉ đọc hai catalog và dùng `SQL SECURITY DEFINER`. SQL truy cập catalog ngoài phạm vi, view fixture, DDL thử, sửa audit, ghi phiên bằng recovery và gọi trực tiếp hai hàm đều bị từ chối. Log `.cache/11a6-release-{effective-grants,metadata-routines}.log`. |
| ACL hồ sơ phát hành | Hai file 451 và 395 byte có ACL kế thừa. Ngoài ADMIN, SYSTEM và Administrators có Full Control, nhóm `CodexSandboxUsers` được `ReadAndExecute, Synchronize` trên từng file và có thể đọc thông tin xác thực. Đây là rủi ro phạm vi quyền đọc. Kiểm tra chỉ đọc. |
| Launcher khi lỗi | Chạy `com.minefield.Main` không tham số từ thư mục khác với classpath build kiểm chứng. Thiếu hồ sơ và account migration trong hồ sơ release trả `db.mysqlConfiguration`. Endpoint không lắng nghe trả `db.mysqlConnection`. Cả ba dừng mã 1 và không tạo đường dẫn SQLite chỉ định. |
| Xác thực và TLS trên 3306 | Dữ liệu xác thực giả lập trả `db.mysqlAuthentication`. `VERIFY_IDENTITY` với truststore chứa chứng chỉ không liên quan trả `db.mysqlConnection`. Cả hai lần chạy mặc định từ thư mục khác dừng mã 1, giữ mật khẩu ngoài log và không tạo SQLite. Log `.cache/11a6-live-startup-failures-*/{auth,tls}/startup.stderr.log`. |
| Ca tập trung | `MySqlReleaseConfigurationTest` đạt 2/2, kiểm tách writer, archive nguồn và trạng thái sau cutover. `DesktopTest#adventureSurvivesClosingAndReplaysInFreshDesktop` đạt 1/1 với SQLite fixture khởi tạo tường minh trong JVM thử. Log `.cache/11a6-launcher-focused-retry.log`. |
| Tương thích fixture | `--mysql-runtime-check` với lớp Java 11A.6 và lib hiện có báo V001 READY của fixture 11A.5c trên 3306. Log `.cache/11a6-fixture-readiness.log`. |
| Swing Windows trên fixture 11A.5c | Với lớp Java 11A.6 và hai profile 11A.5c trên 3306, đã đăng nhập PLAYER/ADMIN, kiểm tiêu đề và bộ lọc chọn archive MySQL, từ chối archive hỏng, hiển thị SHA-256 đúng và hủy xác nhận Restore khi route vẫn ở thế hệ 0. Log `.cache/11a6-fixture-gameframe.log`. Đây là smoke tương thích, tổng 94 ca JUnit MySQL riêng biệt giữ nguyên. |
| Launcher mặc định và guest | `--mysql-release-check` và launcher không tham số dùng profile phát hành từ working directory khác. GameFrame thực trên Windows kiểm guest Classic, Custom, Training, giới hạn quyền Shop, hai kích cỡ và hai ngôn ngữ. Runtime đọc seed đủ 7 chế độ từ MySQL. Đường dẫn canh SQLite vẫn trống. Log `.cache/11a6-release-default-guest-{vi,en}.log`. |
| Backup/Recovery trên cặp phát hành | Hai profile thật dùng archive seed 130 dòng trên 23 bảng. Runtime tạo và đọc lại manifest/SHA-256. File hỏng và nạp bằng runtime bị từ chối. Recovery đối chiếu candidate đã khớp và commit idempotent. Route tạm kiểm khóa JVM thứ hai, chuyển thế hệ 1, đọc candidate trong JVM mới và chặn writer vào catalog cũ. Digest hai catalog, dữ liệu và route AppData giữ nguyên. Log `.cache/11a6-release-seed-recovery.log`. |
| Restore có tài khoản game | Trên fixture 11A.5c, Swing với mã 11A.6 kiểm PLAYER/ADMIN, backup MySQL qua UI, từ chối archive lỗi, hủy rồi xác nhận Restore, đối chiếu 358 dòng ở 23 bảng và đăng nhập lại trên candidate. Khoảng đợi khóa còn đáp ứng trên EDT. Các ca thu hồi phiên và bảo toàn audit đã có trong bằng chứng 11A.5. Log `.cache/11a6-authenticated-fixture.log`. |
| Quyền và trigger theo script | Script cấp 52 grant trực tiếp cho runtime và 28 cho recovery. Mỗi account có thêm `USAGE` như kết quả quyền hiệu dụng ở trên. Bốn trigger cài ở candidate khớp đầu ra `stage-trigger-sql` trên 3306. Recovery không có grant nghiệp vụ trên catalog ban đầu. |
| Maven và Eclipse | Ứng viên 0.8.0 đạt `clean test` 212/212, gồm 21 ca `DesktopTest`. Lượt đầu gặp Temp bị từ chối. Lượt đạt giữ nguyên assertion và timeout, đặt thư mục tạm vào workspace. `clean package -DskipTests` chạy tuần tự sau hồi quy với cùng mã nguồn và build dir `target/build-0.8.0`. Eclipse/m2e import và full build có 0 lỗi, 14 cảnh báo JDT đã biết. Log `.cache/11a6-080-clean-test-retry.log`, `.cache/11a6-080-clean-package.log`, `.cache/11a6-080-m2e.log`. |
| Khớp mã nguồn và artifact | POM và 176 file nguồn, tài nguyên và test khớp snapshot Eclipse. Đủ 397 lớp/tài nguyên khớp thư mục Maven. Cả ba bản JAR giống từng byte, manifest 0.8.0 và Main class `com.minefield.Main`. Tám thư viện khớp giữa thư mục Maven, JAR và app-image. JAR SHA-256 `f20aea361dd92215535e89687bf75928d18c1412e7379da182624a903159cf01`. EXE SHA-256 `0501d7078548c107c6ca64447c8fc0a88fb1b311bd971c8b9775b13d9eabad5d`. |
| JAR và EXE/app-image | Cả hai đạt readiness trên 3306, mở cửa sổ GameFrame từ working directory khác và đóng bình thường, không tạo SQLite. Lượt đầu không nhận diện được cửa sổ EXE bằng chỉ báo cửa sổ chính. Dò Win32 xác nhận cửa sổ Swing hiển thị và EXE thoát bình thường. Log `.cache/11a6-080-artifact-windows.log`, `.cache/11a6-080-native-window.log`. |
| Bảo mật gói và archive tương thích | Rà 434 file, 19 JAR, 6.210 entry ZIP. Không phát hiện hai mật khẩu SQL đối chiếu, file `*.local.properties`, tài liệu bí mật, đường dẫn workspace/AppData hay bản sao dữ liệu trong gói. Hai mẫu dùng mật khẩu rỗng. JAR viết archive 0.8.0 và đọc archive 0.7.0 với cùng SHA-256 payload. Log `.cache/11a6-080-artifact-security.log`, `.cache/11a6-080-archive-version.log`. |
| Bảo toàn bằng chứng | Hai ảnh SQLite, hai manifest và JAR 11A.5c khớp SHA-256 trước đó. `MySqlFoundation data-status` xác nhận cả bốn digest đích 11A.5a không đổi. Log `.cache/11a6-protected-{main,test,stage,fixture}.log`. `DEMO_ACCOUNTS.local.md` tồn tại và được Git ignore. |
| Danh mục và liên kết | `scripts/check-file-index.ps1` xác nhận `README.md` và `docs/file-index.md` cùng 281 file. Kiểm tra đường dẫn tới file đích của các liên kết Markdown tương đối trong tài liệu cập nhật. |
| Phạm vi kiểm | Luồng Player/Admin có dữ liệu dùng fixture riêng. Hai catalog phát hành dùng cho smoke và kiểm grant/metadata chỉ đọc tại mốc chốt. Các giới hạn TLS, recovery và máy thứ hai ghi trong biên bản chốt. [Quy trình phát hành](mysql-release-0.8.0.md). |

### Bảng đối chiếu 11A.6 tại checkpoint

| Nhóm ca nguồn | Cách dùng kết quả |
|---|---|
| 118 ca phụ thuộc SQLite | Giữ [danh sách theo method và tham số](mysql-consistency-audit.md#phân-loại-64-ca-nền-ngoài-bảng-11a3c) cùng đối chiếu 11A.5 bên dưới. Trong 20 biến thể Desktop được gắn 11A.6, toàn bộ chạy trong hồi quy SQLite. Các lượt Swing MySQL bổ sung bằng chứng theo từng lát cắt, chưa lặp toàn bộ assertion của từng ca nguồn. |
| Guest, resize và bản địa hóa | Trên launcher phát hành đã mở đúng ba chế độ guest, kiểm hai kích cỡ và hai ngôn ngữ, kiểm ẩn Shop và không phát sinh SQLite. Test nguồn còn có thao tác pause, restart, phím tắt và đổi motion. |
| Đăng nhập, Admin, Analytics và recovery | Luồng GameFrame có Player/Admin, quyền ADMIN, Backup và xác nhận Restore được kiểm trên cặp fixture. 11A.3c–11A.5 có bằng chứng MySQL cho analytics, moderation, audit, CSV, session và recovery. Kết hợp với test UI nguồn cho chuỗi filter/rank/replay song ngữ và biểu mẫu tài khoản. |
| Adventure, Shop, Progression và bảy chế độ | Runtime phát hành đọc seed bảy chế độ. Dùng bằng chứng Service/Engine và các ca MySQL thật cho thắng/thua, archive, Campaign, reward, ledger và idempotency. Hồi quy Swing giữ kiểm UI đầy đủ, gồm vật phẩm, replay cũ, lưu lại và mở JVM mới. |
| Launcher, recovery và artifact phát hành | Đã kiểm năm lỗi launcher, lần bật mặc định thành công, recovery seed và JVM thứ hai bằng profile phát hành. JAR và EXE/app-image đạt readiness và mở GameFrame từ working directory khác. |
| WAL/SHM và chép database SQLite | Giữ cho migration/legacy và hồi quy SQLite. |

## 11A.5c · Deployment Accounts

| Phép kiểm | Bằng chứng hoặc điểm tiếp tục |
|---|---|
| Provision và TLS ngày 01/12/2026 | Hai profile local xác thực `minefield_app@127.0.0.1` và `minefield_recover@127.0.0.1` qua TLS 1.3 trên MySQL 8.0.46 cổng 3306. Cả hai chỉ có `USAGE` và nhận 1044 khi chọn trực tiếp từng fixture trước grant. Log `.cache/11a5c-provision-accounts.log`. |
| Runner và quyền operator | `stage-probe` xác nhận `SELECT, INSERT, UPDATE, CREATE, REFERENCES, CREATE VIEW, SHOW VIEW, TRIGGER` của `minefield_dev` trên đúng hai fixture. `stage-migrate` chạy cả hai đến 1419. Mỗi schema có 24 bảng, 1 view, 0 trigger, 25 `DONE` và bước 26 `STARTED`. Đối chiếu đủ 25 đối tượng grant ở mỗi schema. Log `.cache/11a5c-provision-grant-targets.log`. [Quy trình Workbench](mysql-deployment-accounts.md#trình-tự-workbench-và-foundation). |
| V001 sau Workbench | Kiểm đủ tám trigger khớp body, timing, event và bảng V001, cùng `DEFINER=minefield_dev@127.0.0.1`. `stage-migrate` đưa cả hai fixture lên READY với 26 `DONE`. Hai view `analytics_sessions` truy vấn được và có `SQL SECURITY INVOKER`. Log `.cache/11a5c-final-trigger-bodies.log`. |
| Đối chiếu grant | JDBC bằng cả hai profile trên cả hai fixture xác nhận quyền theo đối tượng khớp script. `minefield_app` có 53 dòng grant, `minefield_recover` có 55, mỗi phiên dùng TLS 1.3 và `CURRENT_ROLE()` là `NONE`. Log `.cache/11a5c-final-effective-grants.log`. |
| Kiểm metadata dưới quyền hạn chế | View cũ lọc trigger theo phiên gọi và chỉ trả 25 đối tượng. Sau khi áp dụng script mới trên 3306, đối chiếu chính xác body của cả hai hàm với script, không tham số, `READS SQL DATA`, `SQL SECURITY DEFINER`, chỉ hai fixture. Cả hai tài khoản đọc 29 đối tượng và 4 trigger trên mỗi fixture qua view, gọi trực tiếp cả hai hàm bị từ chối mã 1370. Log `.cache/11a5c-final-metadata-3306.log`. |
| Từ chối vượt quyền | `MySqlDeploymentAccountsIT#rejectsOperationsOutsideDeploymentGrants` đạt 1/1 trên 3306. Kiểm DDL trên tên thử, schema ngoài phạm vi, cấp quyền, audit và ghi phiên từ recovery. Với binary log, `CREATE TRIGGER` có thể dừng ở 1419 trước kiểm quyền bảng. Ca kiểm thêm `SHOW CREATE TRIGGER` bị từ chối và đối chiếu grant không có `TRIGGER`. Log `.cache/11a5c-final-denials-retry.log`. |
| Đọc có khóa bằng recovery | `minefield_recover` đọc journal có 26 `DONE` và chạy `SELECT … FOR UPDATE` đủ 23 bảng nghiệp vụ trên mỗi fixture cổng 3306. Cuối mỗi transaction thực hiện rollback. Log `.cache/11a5c-final-recovery-lock-read.log`. |
| Launcher và xác thực | `--mysql-runtime-check` báo READY trên fixture 3306 bằng `minefield_app`. Ca mật khẩu sai của account này trả mã 1 và `db.mysqlAuthentication`. Dùng lại bằng chứng file thiếu, cấu hình trỏ schema chính, endpoint không phục vụ và metadata thiếu trigger. Đường dẫn SQLite chỉ định vắng mặt ở các ca MySQL. |
| JDBC nền | Chạy lại ba ca Foundation chỉ đọc cho kiểm cấu hình/exception, đăng nhập TLS và từ chối `VERIFY_IDENTITY` khi CA local chưa tin cậy. Ba ca đều đạt trên 3306 bằng operator hoặc dùng cấu hình lỗi có kiểm soát. Log `.cache/11a5c-mysql-operator-read-only.log`. |
| Maven, Eclipse/m2e và danh mục | `mvn clean test` lần đầu có 1 ca hết thời gian chờ JVM con. Ca `forcedExitOnEitherSideOfCommitPreservesExactlyOneReward` đạt khi chạy lại riêng và trong lượt `mvn clean package`. Dùng lại lượt đóng gói 210/210 và Eclipse/m2e 0 lỗi, 14 cảnh báo JDT đã biết từ JAR cùng SHA-256. Test tích hợp cuối biên dịch và chạy qua Maven. README và `docs/file-index.md` khớp 275 file. |
| Kiểm tra độ ổn định JVM con ngày 01/12/2026 | Chạy tập trung hai lượt liên tiếp với `-Dtest=ProgressionServiceTest#forcedExitOnEitherSideOfCommitPreservesExactlyOneReward`. Cả hai lượt đều đạt ở hai biên commit, thời gian toàn ca lần lượt 26,90 và 26,35 giây. Log lỗi cũ chỉ xác định JVM con chưa thoát trong thời hạn, chưa xác định nguyên nhân gốc. Assertion và timeout giữ nguyên. |
| JAR kiểm chứng | `target/11a5c/minefield-adventure.jar`, SHA-256 `67b74c0bcd4162dd0ee6c3fbc9d9a10ba3198deb42d49e02469d7cd7056f18c8`, với `lib/` đi kèm. Smoke `--check` đạt trên một DB SQLite mới trong `.cache`. |
| Runtime trên MySQL thật | `MySqlDeploymentAccountsIT#verifiesRuntimePrivilegesAndRecoversViaDedicatedWriter` đạt 1/1 trên 3306. Kiểm đăng ký, settings, Daily cùng ngày, vai trò, khóa/mở tài khoản và hai trigger xếp hạng. Lượt đầu fixture thiếu hàng có `rank_exclusion`. Ca thử đặt dấu loại trong transaction, xác minh từ chối với `45000`, rollback và đối chiếu digest để giữ nguyên snapshot. Log `.cache/11a5c-final-runtime-recovery-it-retry.log`. |
| Backup/Restore và nghiệp vụ | `minefield_app` tạo archive 351 dòng trên 23 bảng. `minefield_recover` nạp candidate, digest đọc lại khớp archive. Đổi route làm hết phiên cũ. Tài khoản thử tạo sau backup còn đăng nhập được tại catalog cũ và vắng ở candidate. `MigrationBusinessFixture.verify` đọc lại hồ sơ, Save/Load, Replay, Adventure phiên bản cũ, Gold/XP/Inventory, Reward Claims, Daily và audit. |
| Maintenance và GameFrame | JVM độc quyền chặn backup ADMIN và ghi hồ sơ PLAYER từ JVM thứ hai. GameFrame thực tế từ JAR kiểm backup, checksum, archive hỏng, hủy rồi xác nhận restore, đăng nhập lại trên candidate. JVM mới đọc đúng candidate bằng `minefield_app` và thấy journal `PREPARED`/`COMMITTED`. Log `.cache/11a5c-final-maintenance.log`, `.cache/11a5c-final-gameframe.log`, `.cache/11a5c-final-reopen.log`. |
| Bảo toàn nguồn | Hồ sơ trước xác minh sáu schema cũ V001 READY, 26 `DONE`, bốn trigger cùng DEFINER và view `INVOKER`. Sau khi hoàn tất hai journal mới, đọc lại digest `main`, `test`, `stage`, `fixture` và kiểm SHA-256 của hai ảnh SQLite cùng hai manifest. Tất cả khớp mốc 11A.5b. |
| Cấu hình và artifact | Đã kiểm Git ignore và Git index của hai cấu hình mới cùng hồ sơ demo. Rà soát 185 tệp văn bản và 11 JAR với hai profile local hiện có, chỉ xuất số lượng, không thấy bí mật đã biết hoặc entry cấu hình cục bộ, archive hay route. JAR khớp SHA-256 của bản qua `clean package` 210/210 và Eclipse/m2e. Danh mục cập nhật khớp 275 file. |
| Tài khoản demo | `DEMO_ACCOUNTS.local.md` hiện là hồ sơ smoke MySQL của schema `minefield_adventure_test`. Ca đọc hồ sơ, dùng `AccountService` đúng schema và xác minh cả PLAYER/ADMIN đã đạt, không ghi lại file. Script xác minh demo SQLite đã chuyển vào staging dành cho định dạng hồ sơ 11A.1 riêng. Log `.cache/11a5c-provision-demo-readonly.log`. |
| Tổng hợp | 94 ca JUnit MySQL riêng biệt trên 3306, gồm 92 ca nền và hai ca Deployment Accounts. Ca GameFrame và maintenance được ghi riêng. |

### Đối chiếu nghiệm thu tổng hợp 11A.5

| Hạng mục | Bằng chứng nghiệm thu trên 3306 |
|---|---|
| 11A.5a · Chuyển SQLite | Dry run, import/rollback, validate, nhập lại, 351 dòng trên 23 bảng và bảo toàn nguồn. [Bảng đối chiếu 11A.5a](#xác-nhận-11a5a-trên-cổng-3306--30112026). |
| 11A.5b · Backup/Restore | Snapshot nhất quán, checksum và archive hỏng, lỗi ghi, timeout, dừng JVM, phục hồi qua journal/route và luồng Admin. [Bảng đối chiếu với SQLite](#đối-chiếu-backuprestore-nguồn-sqlite). |
| 11A.5c · Deployment Accounts | TLS thực, kiểm READY chỉ đọc, từ chối DDL và sửa audit, nghiệp vụ Player/Admin, archive, nạp candidate, maintenance liên JVM, thu hồi phiên và GameFrame với profile hạn quyền. |

Launcher mặc định và kiểm tra phát hành trên catalog chính thuộc 11A.6. Kết quả TLS 1.3 với `REQUIRED` xác nhận phiên mã hóa local. Kết nối qua `VERIFY_IDENTITY` còn cần CA tin cậy và hostname khớp SAN.

## 11A.5b · MySQL Backup/Restore

Ngày 30/11/2026. MySQL 8.0.46, Connector/J 9.7.0, Java 17.0.5 và Maven 3.9.9. Client `mysql` và `mysqldump` tại máy cùng phiên bản 8.0.46. Backup dùng JDBC theo [thiết kế](mysql-backup-restore.md).

| Phép thử | Kết quả và bằng chứng |
|---|---|
| Backup dữ liệu thật cổng 3306 | Archive từ `minefield_adventure_stage_fixture` có 23 bảng, 351 dòng, 26 checkpoint và payload 79.091 byte. SHA-256 payload `c11fc0fbde3964b3e699f3a01f0c8a80875b5888904abad501239f2f5c17cee3`. Log `.cache/11a5b-backup-fixture.log`. |
| Archive lỗi | MySqlBackupArchiveIT trên 3306 đạt 1/1. Từ chối archive bị cắt, sai SHA-256, sai engine, entry ngoài định dạng, đích bị bảo vệ và thư mục backup không tồn tại. |
| Restore, snapshot và quyền | Ca recovery đã đạt trên 33317 và 3306. Backup lấy snapshot nhất quán trong lúc một transaction khác cập nhật `user_profiles` và `user_inventory` chưa commit. Service từ chối PLAYER/guest, giữ archive bảo vệ và audit, đối chiếu từng hàng của 23 bảng và kiểm luồng AUTO_INCREMENT trước đổi route. |
| Multi-JVM và recovery | Ca recovery trên 3306 đạt 1/1. JVM con dừng trước/sau COMMIT candidate và trước/sau đổi route. Retry candidate khớp, giữ dữ liệu cũ, đổi thế hệ và thu hồi phiên cũ. Route vẫn đọc đúng đích nếu JVM dừng trước mirror COMMITTED. Restore bị từ chối khi JVM khác đang giữ lease chia sẻ. Harness riêng xác nhận JVM đang giữ maintenance độc quyền chặn backup ADMIN và ghi hồ sơ PLAYER. Log `.cache/11a5b-final-3306-recovery-it.log` và `.cache/11a5b-final-3306-maintenance.log`. |
| Ngắt kết nối và lỗi I/O | Trên 3306, timeout khóa migration đủ 10 giây. Ngắt riêng kết nối restore của harness trước COMMIT, route và digest giữ nguyên. Mô phỏng báo mất ACK sau COMMIT, retry khớp digest. Mô phỏng lỗi sau khi ghi 512 byte vào `.partial`, ứng dụng dọn file tạm và thư mục không có archive công bố. Log `.cache/11a5b-final-3306-faults.log` và `.cache/11a5b-final-3306-write-fault.log`. |
| Nghiệp vụ sau restore | `MigrationBusinessFixture.verify` đạt trên candidate tại 33317 và 3306. Đăng nhập PLAYER/ADMIN, đối chiếu 10 phiên, Replay, slot thường và Adventure, tải phiên Adventure dùng level version 1 sau khi Campaign công bố version 2, hồ sơ Unicode, Gold/XP/Inventory, Reward Claims, Daily và lịch sử audit. UPDATE thử lên `admin_logs` bị từ chối với SQLSTATE 45000. Log `.cache/11a5b-final-3306-business.log`. |
| GameFrame MySQL trên 3306 | Harness Swing mở cửa sổ thật từ JAR cuối với `--mysql-recovery`. PLAYER không thấy thao tác ADMIN. Tab ADMIN tạo `.mfmysql`, hiển thị version, schema và SHA-256, từ chối tệp hỏng và giữ nút Restore tắt, xử lý hộp thoại hủy, lý do và xác nhận cuối. EDT vẫn phản hồi khi backup đang chờ khóa. Thành công chỉ xuất hiện khi route đã sang generation 1. Cửa sổ cũ đóng, ADMIN đăng nhập lại vào candidate và audit ở schema cũ có đúng lý do. Đường dẫn SQLite chỉ định vẫn vắng mặt. Log `.cache/11a5b-final-3306-gameframe.log`. |
| Eclipse/m2e và danh mục | FULL_BUILD trên bản sửa thông báo archive hỏng tạo `Main.class`, 0 lỗi, 14 cảnh báo JDT đã biết. Log `.cache/11a5b-final-m2e.log`. Lỗi suy luận generic đã gặp ở lượt trước được xử lý bằng `Callable<Path>`. |
| Hồi quy và Maven | `mvn clean test` rồi `mvn clean package` trên bản sửa cuối đều đạt 210/210, 0 lỗi và 0 bỏ qua. Log `.cache/11a5b-final-clean-test.log` và `.cache/11a5b-final-clean-package.log`. Ở lượt trước, đã sửa ca Windows để đợi worker Swing đóng file SQLite trước khi JUnit dọn fixture. |
| JAR | `target/11a5b-final/minefield-adventure.jar` SHA-256 `859afad65988e1db32d50155b9aa26e0c6a7bdeb8c0cb345b0699a7bc0a681a6`. Harness mở GameFrame và chạy archive MySQL với JAR này. Đã kiểm danh sách entry và xác nhận cấu hình local, archive, route và dữ liệu thử vắng mặt trong JAR. |
| Provision, cả hai schema cổng 3306 | `stage-probe` xác nhận `minefield_dev@127.0.0.1` có `SELECT, INSERT, UPDATE, CREATE, REFERENCES, CREATE VIEW, SHOW VIEW, TRIGGER` trên từng schema recovery. |
| V001 recovery, cổng 3306 | Sau 1419 và lượt cài trigger trong Workbench, metadata xác minh đủ 8 trigger, đúng body, `BEFORE`, event, bảng, `FOR EACH ROW` và `DEFINER=minefield_dev@127.0.0.1`. `stage-migrate` tiếp tục từ 25 `DONE`, 1 `STARTED`. Cả hai schema READY với 24 bảng, 1 view, 4 trigger, 26 `DONE` và 0 `STARTED`. SHA-256 V001 là `469bf4cf5cea726846bb71c039df5b669c34a14b315234f480b285da16953335`. Log `.cache/11a5b-accept-trigger-status.log` và `.cache/11a5b-final-ready.log`. |
| Bảo toàn dữ liệu 11A.5a | `data-status` xác nhận digest `main`, `test`, `stage` và `fixture` khớp mốc trước nghiệm thu. `Get-FileHash -Algorithm SHA256` xác nhận ảnh SQLite 11A.1, fixture SQLite và hai manifest khớp mốc 11A.5a. Log `.cache/11a5b-final-protected-*.log`. |
| Demo và danh mục | Dùng lại bằng chứng đăng nhập PLAYER và ADMIN trên test và stage (`.cache/11a5b-demo-test.log`, `.cache/11a5b-demo-stage.log`). `scripts/check-file-index.ps1` kiểm lại và xác nhận cả README lẫn `docs/file-index.md` có đủ 268 mục. |

Tổng cộng **92 ca JUnit MySQL riêng biệt đạt trên cổng 3306** qua các mốc, gồm 90 ca nền và hai ca `MySqlBackupArchiveIT`. Hai ca của 11A.5b cũng đạt trên instance riêng 33317. Các harness GUI, nghiệp vụ và mô phỏng lỗi được ghi riêng. Các lệnh nghiệm thu gồm `stage-migrate` cho hai catalog, `archive-create fixture` và `mvn -Pmysql-it -Dminefield.recovery.it=true "-Dtest=MySqlBackupArchiveIT#restoresAndSwitchesRouteWithCrashProtectionAndRevokesSessions" test`.

### Đối chiếu Backup/Restore nguồn SQLite

| Nhóm ca nguồn | Bằng chứng MySQL |
|---|---|
| `DatabaseArchiveTest.backsUpFreshDatabaseAndMigratesVerifiedV007Copy` | Ảnh SQLite cũ đã kiểm ở 11A.5a. Backup MySQL đọc baseline V001, manifest mang version/checksum và từ chối payload khác version. |
| `DatabaseArchiveTest.failureAfterInstallRestoresProtectedSnapshotWhileOperationsAreStopped` | Thử tương đương nghiệp vụ bằng candidate và route. Dừng JVM tại biên DML và đổi route, catalog cũ cùng archive bảo vệ vẫn tồn tại. Việc chép lại file DB là đặc thù SQLite. |
| `DatabaseArchiveTest.waitsForActiveConnectionAndRejectsAnotherPinnedProcess` | JVM thứ hai giữ lease JDBC và chặn restore. Khóa vòng đời cửa sổ của SQLite là đặc thù SQLite. MySQL thu hồi phiên bằng thế hệ route. |
| `BackupRestoreServiceTest.walSnapshotAndRestorePreserveEconomyArchivesAndRevokeAllSessions` | InnoDB snapshot kiểm hai bảng đang ghi; đối soát candidate, tài khoản, profile và phiên cũ. WAL và SHM thuộc SQLite. |
| `BackupRestoreServiceTest.rejectsNonSqliteDamagedChecksumForeignSchemaAndNewerFilesBeforeTouchingLive` | MySQL từ chối format, checksum, engine, entry ngoài cấu trúc và catalog cấm. App version/schema checksum được kiểm theo chính sách V001. |

Thử ngắt kết nối chỉ nhắm vào kết nối JDBC do harness tạo trong candidate. Ca unknown commit mô phỏng lỗi ở phía ứng dụng sau COMMIT. Ca lỗi ghi dùng ngưỡng byte do harness kiểm soát. Không chạy external dump process trong luồng archive JDBC.

## Xác nhận 11A.5a trên cổng 3306 · 30/11/2026

| Phép thử | Kết quả |
|---|---|
| V001 cho ảnh 11A.1 | Sau thao tác provision và cài trigger của người vận hành, `stage-migrate stage` trả READY. |
| Ảnh SQLite V010 | Dry Run trả READY_TO_IMPORT. Import chèn 18 hàng. Validate trả MATCHED trên 23 bảng với 148 hàng đích, gồm 113 hàng đối chiếu với nguồn và 35 hàng seed Campaign V001. Digest đích `3d950c161936936d6662bdf0992e88f78790da71bb9816c0cf8dd05cb216b392` khớp lượt trước. |
| Nhập lại và demo | Import với token từ lần Dry Run đầu trả MATCHED và giữ digest. `VerifyMigratedDemoAccounts.java` xác nhận hai vai trò có sẵn trong ảnh đăng nhập thành công trên stage. `MySqlSmokeAccounts.java verify` xác nhận PLAYER và ADMIN của test cũng đăng nhập thành công. |
| Trigger fixture | Đối chiếu `INFORMATION_SCHEMA.TRIGGERS` khớp thân trigger, timing, sự kiện và bảng của `keep_admin_log_delete`, `keep_admin_log_update`, `keep_disqualified` và `keep_rank_exclusion`. Cả bốn dùng DEFINER `minefield_dev@127.0.0.1`. |
| V001 READY | Sau khi Workbench xử lý 1419, runner tiếp tục từ 25 DONE và bước 26 STARTED. Cả bốn schema trên MySQL 8.0.46 cổng 3306 đều có 26 DONE, 0 STARTED, 24 bảng, 4 trigger và 1 view. |
| Fixture · Dry Run và ca tích hợp | READY_TO_IMPORT trên seed nguyên thủy, kế hoạch chèn 221 dòng và cập nhật 24 seed đã đối chiếu. Maven đạt 1/1, 0 lỗi, 0 bỏ qua. Ca kiểm thử token sai, rollback khi lỗi game_moves, JVM dừng trước/sau COMMIT, hai lượt nhập lại đồng thời và tính đúng của dữ liệu qua Service. |
| Fixture · Validate độc lập | MATCHED trên 23 bảng và 351 dòng. Digest `c02258513547362e531eb6df07db2a20b635660a6f55144a1d9d2a733e532bdc` khớp lượt cô lập. Không phát sinh chèn hoặc cập nhật khi nhập lại trong ca kiểm. [Số dòng từng bảng](mysql-data-migration.md#số-dòng-đối-chiếu-trên-mysql-thật). |
| Bảo toàn và danh mục | SHA-256 của hai ảnh SQLite, hai manifest và JAR khớp lần kiểm trước. Hai digest main/test khớp giữa lần đọc trước và sau ca fixture. Danh mục khớp 261 file. |

Lượt chốt chạy `stage-migrate fixture`, `data-dry-run fixture`, `mvn -Pmysql-it -Dtest=MySqlDataMigrationIT#importsOnStagingAcrossRollbackAbruptJvmExitAndRetryThenVerifiesServices -Dminefield.migration.fixture=<thư mục fixture> test` và `data-validate fixture`. Lệnh Maven dùng Java 17, Maven 3.9.9, kho Maven có sẵn trong workspace và cấu hình JDBC hiện hữu. Log hai lượt có tiền tố `.cache/11a5a-3306-accept-` và `.cache/11a5a-3306-final-`.

Lượt này dùng JAR đã nghiệm thu trong `target/11a5a`. Kết quả tổng hợp trên cổng 3306 là 90 ca MySQL riêng biệt qua các lượt, gồm 86 ca hồi quy và 4 ca 11A.5a. Các lượt `clean test` và `clean package` đạt 210/210, Swing smoke và Eclipse/m2e lấy từ lần nghiệm thu cùng JAR. Lượt chốt xác minh lại tài khoản qua Service.

| Đối tượng | SHA-256 hoặc digest khớp trước và sau |
|---|---|
| Ảnh SQLite 11A.1 | `5584da0939f77e9a14e803318e193fc84e205533a936f486de38cd3ea175bc8d` |
| Manifest ảnh 11A.1 | `dba55386eb9e401fabb54da9730f0ee3cdb0b04d3711605eab7c135a4b1cad96` |
| Ảnh SQLite fixture | `6a2de54cd3af9a3d03c5e74e125aba35e2767cbc94dddc4ac97c2e55f7c292c6` |
| Manifest ảnh fixture | `34578c60890d04446bd7095c21677d5da4cbf6cf79d29fdee558aa5550a546c4` |
| Digest main | `6b9f75d35e20c04b0af21bea874a9649ba3a12207de09c6e8c7b5ed2dabd72f8` |
| Digest test | `208bd92cafdc9eec998c37fc462aaab13ddc96145246061a0c4c75c96d3f4225` |

## 11A.5a · SQLite Data Migration · 30/11/2026

| Phép thử | Kết quả |
|---|---|
| Ảnh 11A.1 | Kiểm SHA-256 trước và sau, manifest 0.7.0, V010, 23 bảng, 113 hàng, integrity đạt, FK không có hàng lỗi, không có WAL/SHM. |
| Dry Run trên server cấu hình | Main là seed V001 nguyên thủy, chỉ đọc. Test có tài khoản và audit riêng, bị chặn vì dữ liệu đích ngoài ảnh. Ca JUnit so cùng digest trước/sau và tạo va chạm PK, username, UUID không hợp lệ, Unicode username và độ chính xác thời gian. |
| Ảnh 11A.1 trên instance cô lập | MySQL Community 8.0.46 tại loopback cổng 33316, datadir và cấu hình thử trong workspace. Dry Run READY_TO_IMPORT, IMPORTED 18 hàng, 95 hàng nguồn trùng seed, đối chiếu cả 23 bảng MATCHED. Chạy lại với token cũ trả MATCHED. PLAYER/ADMIN demo chuyển từ SQLite đăng nhập qua AccountService với mật khẩu có sẵn. 35 hàng Campaign chỉ có ở seed MySQL được báo riêng. |
| Fixture nghiệp vụ trên instance cô lập | 351 hàng qua Engine/Service. Cả 23 bảng có dữ liệu, 22 seed Adventure và hai seed cửa hàng cần cập nhật trên catalog nguyên thủy. Validate MATCHED. Thử lỗi sau ghi game_moves, JVM halt trước COMMIT giữ digest seed, JVM halt sau COMMIT giữ toàn bộ fixture. Hai lượt nhập cạnh tranh sau commit trả MATCHED. Cùng fixture có 10 ván, 126 game move, 2 slot, 31 version, 5 audit và 14 reward claim. |
| Nghiệp vụ sau import | Kiểm PBKDF2 hai vai trò, hồ sơ và cài đặt, Gold/XP, kho, 10 Replay, Load slot Classic/Adventure cũ, thứ hạng và dấu loại, 5 chương/30 màn, một lượt Daily chính thức, biên nhận đã claim và Admin audit. |
| Maven | `mvn -o -B -ntp clean test` và `clean package` chạy tuần tự, mỗi lượt đạt 210/210, gồm 8 ca mới và 202 ca hồi quy. Dùng Java 17.0.5 và Maven 3.9.9 với cache Maven và thư mục JUnit trong workspace. |
| MySQL profile | 90 ca duy nhất đạt qua ba lượt. Endpoint cấu hình chạy 84 ca JDBC đạt với 1 ca staging riêng bỏ qua theo cấu hình và 5 Swing đạt. Ca staging đó chạy thành công trên instance cô lập. Các tập ca đạt gồm 86 ca hồi quy và 4 ca 11A.5a. |
| Eclipse/m2e | Probe Eclipse 2022-12 import Maven và FULL_BUILD đã tạo Main.class, 0 lỗi và 14 cảnh báo JDT cũ. Xem `.cache/11a5a-m2e-final.log`. |
| JAR và smoke GUI | `target/11a5a/minefield-adventure.jar` có SHA-256 `ddf6ab146b60e841cf9a6f75c5e189dac039027a3e36cf9c31792dd61e405dbd`. `--check` khởi tạo SQLite workspace riêng, `--mysql-test` mở GameFrame trên schema test, hai vai trò demo test đăng nhập. JAR được kiểm entry cấu hình và thông tin đăng nhập bằng probe. |
| Nghiệp vụ mới sau import | Fixture cô lập ghi một Daily luyện tập cùng ngày qua Service, Gold/XP giữ nguyên và vẫn có một lượt chính thức. UPDATE audit trả SQLSTATE 45000. Thử nghiệm cần DELETE riêng trên saved_games để chạy Service, chỉ cấp quyền đó trên fixture cô lập. Status sau ghi mới trả BLOCKED. |

Log từng lượt trong `.cache/11a5a-*.log`. Hai lỗi môi trường khi chuyển phiên là javac bị từ chối ở kho Maven ngoài workspace và JUnit không xác minh được real path dưới TEMP mặc định. Đã chuyển bản sao cache Maven và `-DargLine=-Djava.io.tmpdir=<workspace>/.cache/11a5a-junit-tmp` vào workspace. Phép thử V007 phát hiện Windows `Files.isSameFile` cần kiểm file đích đã tồn tại trước. Fixture sửa thời điểm/loại nhiệm vụ theo lịch xoay và nhập mô tả Shop hợp lệ qua AdminService.

Các lệnh chính gồm `data-inspect`, `data-dry-run main/test`, `stage-migrate stage/fixture`, `data-import`, `data-validate`, `data-status`, `VerifyMigratedDemoAccounts.java`, `mvn -Pmysql-it -Dtest=MySqlDataMigrationIT#importsOnStagingAcrossRollbackAbruptJvmExitAndRetryThenVerifiesServices -Dminefield.migration.fixture=<thư-mục-fixture> test` và `scripts/check-file-index.ps1`. Instance cô lập đã dừng sau khi thử. Main/test cổng 3306 vẫn READY, digest main trước và sau khớp `6b9f75d35e20c04b0af21bea874a9649ba3a12207de09c6e8c7b5ed2dabd72f8`. Schema test chỉ có hoạt động kiểm thử hiện hữu và lượt Dry Run đọc. Quyền và trigger hai schema staging trên cổng 3306 đã hoàn tất ở lượt chốt nêu trên.

### Đối chiếu 11 ca nguồn chờ từ 11A.4

| Ca gốc | Bằng chứng trong 11A.5a |
|---|---|
| DatabaseArchiveTest.backsUpFreshDatabaseAndMigratesVerifiedV007Copy | Kiểm `data-prepare` nâng ảnh V007 trên bản mới, cả hai ảnh đúng hash theo từng mốc. |
| DatabaseArchiveTest.failureAfterInstallRestoresProtectedSnapshotWhileOperationsAreStopped | Phạm vi 11A.5b. Ca import có rollback nhưng chưa thực hiện restore/cutover. |
| DatabaseArchiveTest.waitsForActiveConnectionAndRejectsAnotherPinnedProcess | Phạm vi 11A.5b. Import có named lock nhưng chưa có maintenance toàn ứng dụng. |
| AdminServiceTest.upgradesV006AndPreservesOldAuditAndExclusions | Một phần. Đã nhập audit và dấu loại qua fixture tạo ở V010. Chưa nhập fixture V006 đã nâng. |
| AnalyticsServiceTest.migrationPreservesV005RowsAndDoesNotDuplicateThem | Một phần. Đã kiểm view và import lặp với fixture V010. Chưa nhập hàng gốc V005 đã nâng. |
| BackupRestoreServiceTest.walSnapshotAndRestorePreserveEconomyArchivesAndRevokeAllSessions | Phần snapshot WAL đã kiểm trong 11A.5a. Khôi phục logical và thu hồi phiên thuộc 11A.5b. |
| BackupRestoreServiceTest.rejectsNonSqliteDamagedChecksumForeignSchemaAndNewerFilesBeforeTouchingLive | Đã kiểm ở cửa nguồn 11A.5a. Nửa luồng Admin restore thuộc 11A.5b. |
| CampaignTest.migratesTrialRecordsAndRestrictsOldSlotsWithoutLosingTheirJournal | Một phần. Đã mở lại version cũ qua Service sau import. Chưa nhập riêng trial trước Campaign đã nâng. |
| CampaignTest.migratesActualV001SessionWithoutCampaignCredit | Chưa có fixture MySQL tương đương. Hồi quy SQLite giữ ca nguồn. |
| ProgressionServiceTest.upgradesV004AndRecognizesHistoryWithoutReplayingRewards | Một phần. Giữ nguyên biên nhận và chặn claim lặp sau import. Chưa nhập fixture V004 đã nâng. |
| ShopServiceTest.upgradesV003WithoutChangingBalancesOwnedItemsOrRewardingHistory | Một phần. Đã đối chiếu kho/giá lịch sử/Gold/XP của V010. Chưa nhập fixture V003 đã nâng. |

## Nghiệm thu 11A.4 · 30/11/2026

| Phép kiểm | Kết quả và bằng chứng cục bộ |
|---|---|
| MySQL 8.0.46, Connector/J 9.7.0, Java 17 | **86/86**, 0 lỗi, 0 thất bại, 0 bỏ qua. MySqlFoundationIT 11, MySqlPersistenceIT 14, MySqlAdventureEconomyIT 27, MySqlAnalyticsAdministrationIT 29, MySqlAccountSwingIT 1, MySqlAnalyticsSwingIT 4. target/11a4-acceptance-final.log |
| Hồi quy mặc định | **202/202**, gồm 84 ca độc lập và 118 ca thuộc suite SQLite. target/11a4-regression-final.log |
| Lỗi và sửa | 4 High và 4 Medium đã xử lý. Mã 1213 và 1205 phát sinh do phép thử giữ khóa. Kiểm dữ liệu của cả giao dịch thắng lẫn giao dịch rollback. Có phép thử socket timeout thật, hai phía commit, chặn reconnect và khôi phục bằng receipt. [Bằng chứng theo từng phát hiện](mysql-consistency-audit.md#phát-hiện-cách-tái-hiện-và-sửa) |
| V001 | main và test đều READY, mỗi schema 24 bảng, 168 cột bảng, 63 index, 4 trigger, 1 view, 26 DONE. Tám nhóm seed và định nghĩa/DEFINER của trigger khớp. verifyReady chạy từ JAR vừa package. target/11a4-schemas.log và target/11a4-launcher.log |
| Eclipse/m2e | Import Maven và FULL_BUILD thành công trên bản sao workspace, 0 lỗi và 14 cảnh báo JDT đã ghi từ trước. So hash 164 file trong src và pom.xml với snapshot đã build. target/11a4-m2e-archive.log |
| Maven/JAR | Package thành công sau hồi quy. 369 mục trong JAR khớp từng byte với output hồi quy, gồm 314 class và 55 tài nguyên. SHA-256 của target/11a4/minefield-adventure.jar là `98965201e6685ffda1db6c012d48614b2b28e91b69d27f5d4cc575bb13c0880b`. target/11a4-package-final.log |
| Launcher và demo | GameFrame hiển thị bằng --mysql-test. PLAYER và ADMIN đăng nhập thành công trên schema test. SQLite --check trả đủ bốn preset ở thư mục thử riêng. Khi ép lỗi kết nối trên cổng loopback riêng, mã thoát 1 và đường dẫn dữ liệu SQLite dành cho phép thử vẫn vắng mặt. target/11a4-demo.log, target/11a4-sqlite-smoke.log, target/11a4-no-fallback.log |
| Danh mục và đối chiếu | README và docs/file-index liệt kê 249 file. Đã phân loại từng ca trong 64 ca ngoài bảng cũ. Tổng cộng 65/118 có đối chiếu nghiệp vụ. Chi tiết 53 ca còn lại ở [bảng phân loại](mysql-consistency-audit.md#phân-loại-64-ca-nền-ngoài-bảng-11a3c). |

**Các lệnh nghiệm thu.** Java 17 và Maven 3.9.9 dùng kho phụ thuộc cục bộ. Các lệnh dưới đây viết gọn phần đường dẫn tới Maven và kho cache. Hai lệnh clean thực hiện tuần tự. Hồi quy và package sử dụng thư mục output riêng.

~~~powershell
mvn -o -B -ntp "-Dminefield.build.directory=.cache/11a4-build" -Pmysql-it test
mvn -o -B -ntp "-Dminefield.build.directory=.cache/11a4-build" clean test
mvn -o -B -ntp "-Dminefield.build.directory=target/11a4" clean package -DskipTests
$cp4 = "target/11a4/minefield-adventure.jar;target/11a4/lib/*"
java -cp $cp4 target/VerifyV001Both.java ready
java -cp $cp4 .cache/11a4-smoke/Probe11A4Launcher.java
java -cp $cp4 scripts/MySqlSmokeAccounts.java verify
java "-Dminefield.data=.cache/11a4-smoke/sqlite" -jar target/11a4/minefield-adventure.jar --check
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/check-file-index.ps1
~~~

Các probe Java trong target và .cache là hiện vật nghiệm thu cục bộ. Profile mysql-it và các regression test trong src/test là phần được quản lý chính thức. Mất ACK sau commit được giả lập tại JDBC trên transaction đã commit thật. VERIFY_IDENTITY trên máy triển khai khác chưa được xác minh. Nếu tiến trình dừng giữa di chuyển CSV và commit audit, cần đối chiếu tệp với nhật ký.

## 11A.4 · Đối chiếu mã sau gián đoạn

Ngày 30/11/2026, kiểm hash 164 file trong src và pom.xml với bản sao m2e. Kết quả khớp. Lượt ngày 29/11 đạt 86/86 MySQL ở target/11a4-acceptance-final.log và 202/202 mặc định ở target/11a4-regression-final.log. Hồ sơ tám phát hiện và hai lượt đỏ của archive nằm trong [kiểm toán giao dịch](mysql-consistency-audit.md). Checkpoint E1 xác nhận đủ cơ sở tái sử dụng kết quả test cho lần package cuối. E2 xác minh JAR và hai launcher. E3 kiểm danh mục, 29 nhóm giao dịch, 8 phát hiện và đủ 64 dòng phân loại.

## Nghiệm thu 11A.3c · 29/11/2026

| Phép kiểm | Kết quả |
|---|---|
| MySQL thật | 62/62 trên MySQL 8.0.46 tại 127.0.0.1:3306 với Connector/J 9.7.0. 15 ca mới gồm 13 ca Service/DAO/Engine và 2 ca Swing. Toàn profile có 3 ca Swing gồm ca Account cũ. Không thất bại, lỗi hoặc bỏ qua. |
| Analytics | Cùng fixture SQLite và MySQL cho kết quả tổng hợp tương đương ở bảy chế độ, mốc nửa đêm đầu năm Việt Nam, NULL, mẫu số, ngày/tuần/tháng, thử Adventure, Daily, hạng, kỷ lục và Replay. SQL mode ONLY_FULL_GROUP_BY bật trong phiên test. |
| Leaderboard | Kiểm đồng hạng, thứ tự ổn định và phân trang 20 dòng với 22 chủ, tìm tên có dấu, lọc khóa, chứng nhận seed/ô mở No Guess, kỷ lục theo phiên bản và Replay từ bản cũ. |
| Admin | Dashboard đọc ledger/tiến trình thật. Quyền ADMIN, từ chối PLAYER/Guest, thu hồi phiên hai JVM, Admin khóa chéo và loại/khôi phục đồng thời. Đã kiểm bản nháp cũ, Validator, phát hành một lần và bảo toàn archive. |
| Nội dung và sổ | Mua đồng thời với đổi giá/ngừng bán, kho và giá lịch sử, ghi dùng vật phẩm và nhận thưởng, giữ phần thưởng đã mở và đã giao khi chỉnh template. |
| Audit và CSV | Thử rollback khóa tài khoản, khôi phục xếp hạng và file CSV khi CHECK từ chối audit. Kiểm bốn trigger, CSV BOM/Unicode/formula, dữ liệu riêng, lỗi đường dẫn và từ chối ghi đè. Cú pháp CSV xuống dòng và NULL còn được kiểm trong suite dùng chung. |
| Swing MySQL | GameFrame kiểm hồ sơ, trang chủ, chín biểu đồ, records, Replay, leaderboard, Shop, Inventory, progression, lịch sử, Campaign và mở màn Adventure. Kiểm bundle vi/en và vẽ Dark, Light, Dusk. Admin tải bảy biểu đồ, danh sách, preview Tile Map, audit và thông báo sao lưu 11A.5. Validator, SQL audit/rollback và ghi nội dung được kiểm qua Service/Engine. |
| Hồi quy | Maven sạch đạt 202/202, gồm 84 ca độc lập và 118 ca thuộc suite SQLite, trong đó 21 ca Swing SQLite. Maven clean package chạy riêng với -DskipTests và thành công. |
| Eclipse/m2e | Import `pom.xml` và FULL_BUILD trên bản sao cô lập, 0 lỗi và 14 cảnh báo JDT về phân tích tài nguyên đã có. Probe tắt auto-build lúc import và bổ sung Java builder vào bản sao để tránh đua tạo target/test-classes. Log `target/11a3c-eclipse-final.log` ghi lớp sản xuất và hai lớp tích hợp. |
| Bản chạy kiểm chứng | JAR trong `target/11a3c` mở GameFrame qua `--mysql-test` và cho đủ bốn độ khó khi chạy `--check` trên SQLite tạm. Kiểm JAR không có thông tin đăng nhập cục bộ. Demo PLAYER/ADMIN đăng nhập qua JAR, hồ sơ local AVAILABLE. |
| V001 | Cả hai schema READY, 26 DONE, 24 bảng, 168 cột, 63 index, 4 trigger giữ DEFINER và nội dung, một view `analytics_sessions`. Tám nhóm seed khớp từng dòng, bao gồm tiếng Việt. Schema chính được đối chiếu chỉ đọc. |
| Danh mục | README và docs/file-index khớp 247 file. SHA-256 bản JAR cũ 0.7.0 và source.tar sao lưu khớp trước phiên. |

20 ca gốc được đối chiếu trong mốc này. Cộng dồn 54/118 ca, còn 64 ngoài bảng. Không tính hai lần khi chạy lại profile. [Ánh xạ và phạm vi](mysql-analytics-administration.md#đối-chiếu-suite-sqlite).

EXPLAIN JSON trên fixture 20.000 ván, với truy vấn đại diện cho lọc ngày theo owner, lịch sử, Dashboard và CTE hạng. `analytics_by_owner_date` và `history_by_user` nằm trong possible_keys tương ứng. Optimizer chọn `daily_attempt` để lấy các dòng theo owner trong fixture; lịch sử và hạng có filesort, nhóm Dashboard/hạng có bảng tạm. Dashboard cá nhân ở lượt cuối đo 7.980 ms; leaderboard 3.930 ms. Đây là phép đo một fixture trên máy kiểm, các truy vấn chạy ngoài EDT. Không thêm index hay sửa V001. Plan đầy đủ trong `target/11a3c-mysql-it.log`.

Lượt đầu phát hiện collation 1253 vì username dùng ASCII và AVG BIGINT làm tròn sớm. Chuyển cả hai vế của tìm kiếm sang utf8mb4 và tính AVG theo Double đã khớp phép kiểm đối chiếu. Trong chuẩn bị test, sửa thứ tự dọn FK của bản màn và hoàn nguyên đúng văn bản seed JSON thay vì serialize lại. Lượt cuối so đầy đủ hai schema sau dọn fixture.

~~~powershell
mvn -o -B -ntp "-Dminefield.build.directory=.cache/11a3c-build" -Pmysql-it test
mvn -o -B -ntp "-Dminefield.build.directory=.cache/11a3c-build" clean test
mvn -o -B -ntp "-Dminefield.build.directory=.cache/11a3c-build" clean package -DskipTests
$cp = "target/11a3c/minefield-adventure.jar;target/11a3c/lib/*"
java -cp $cp scripts/MySqlSmokeAccounts.java verify
java -cp $cp target/Probe11A3cLauncher.java
java "-Dminefield.data=.cache/11a3c-sqlite-jar-smoke" -jar target/11a3c/minefield-adventure.jar --check
java -cp $cp target/VerifyV001Both.java ready
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/check-file-index.ps1
~~~

Java 17 và Maven 3.9.9 dùng kho Maven cục bộ đã tải dependency. Log tương ứng `target/11a3c-mysql-it.log`, `target/11a3c-clean-test.log`, `target/11a3c-clean-package.log`, `target/11a3c-smoke.log`, `target/11a3c-v001-inventory.log`. SHA-256 JAR kiểm chứng là `88a49b94787cef6cf76e0c86cc7840c1c335e579f5fab0d8ba13b5d3a4913454`.

## Nghiệm thu 11A.3b · 27/11/2026

| Phép kiểm | Kết quả |
|---|---|
| JDBC MySQL thật | MySQL 8.0.46 trên 127.0.0.1:3306, Connector/J 9.7.0, Java 17. Profile mysql-it đạt 47/47, gồm 11 foundation, 14 persistence, 21 Adventure/Economy/Progression và 1 Swing. 0 thất bại, 0 lỗi, 0 bỏ qua. |
| Campaign | Qua 30 màn của năm chương, 90 sao, 4.200 Gold và 6.350 XP. Save/Load, Replay, kết thúc chương và Campaign, thử phiên bản active mới, giữ layout cũ, kỷ lục theo phiên bản, sao cải thiện và trial được xác minh. |
| Store và vật phẩm | Sáu vật phẩm tiêu hao và hai trang trí. Kiểm báo giá khi giá đổi, ngừng bán, tranh số dư, UUID trùng, lỗi CHECK tại snapshot, tranh bình cuối, kho/HP trước và sau commit, kiểm log và Replay. |
| XP và claim | Kiểm ngưỡng 50 cấp, 55 thành tích, 13 mẫu nhiệm vụ. Kiểm Classic, No Guess, Time Attack, Daily, Custom, Training, nhận cùng claim qua hai kết nối, thay mẫu nhiệm vụ sau khi giao, ranh giới ngày/tuần và rollback khi XP tràn. |
| Ngắt JVM | Mở archive Adventure ở JVM khác. Ngắt JVM trước commit làm rollback journal, log, snapshot và kho. Ngắt sau commit tải lại đúng HP và stock. |
| Hồi quy mặc định | 202/202 gồm 84 ca suite độc lập và 118 ca suite SQLite, 21 ca Swing nằm trong tổng số này. 0 lỗi, 0 bỏ qua. |
| Đóng gói/Maven | clean test thành công, clean package -DskipTests tạo JAR từ nguồn vừa qua hồi quy. JAR kiểm chứng ở target/11a3b, chứa lib và không có tệp cấu hình cục bộ. |
| Eclipse/m2e và GUI | Import và FULL_BUILD đạt, 14 cảnh báo JDT đã có và 0 lỗi. Swing Account trên MySQL đăng nhập và hiển thị cài đặt. Kiểm gameplay Adventure qua Service và Engine. |
| Tài khoản và schema | PLAYER và ADMIN đăng nhập từ JAR 11A.3b, hồ sơ local AVAILABLE. Hai schema READY với 26 checkpoint DONE, 4 trigger, seed và checksum V001 khớp. Fixture chỉ ghi schema test và dọn dữ liệu thử theo owner. |

22 ca nền được đối chiếu về nghiệp vụ trong mốc này. Cộng 12 ca từ 11A.3a có 34 ca đã đối chiếu trong nhóm 118 ca phụ thuộc SQLite, 84 ca nằm ngoài hai bảng hiện tại. Xem danh sách theo suite trong [bảng đối chiếu](mysql-adventure-economy-progression.md#cách-đếm-ca-nền-đã-đối-chiếu).

Lượt đầu truy vấn đánh giá Adventure bị MySQL từ chối khi truyền cột ngoài phạm vi vào JSON_TABLE. Đổi sang JSON_SEARCH trên tiles và effect giải quyết lỗi. Truy vấn ledger thêm alias bảng dẫn xuất để phù hợp MySQL. Ca hồi máu được chỉnh kỳ vọng theo archive v2, năm vật phẩm còn lại dùng v3. Các lượt tổng hợp sau sửa đạt.

~~~powershell
mvn -o -B -ntp -Pmysql-it test
mvn -o -B -ntp "-Dminefield.build.directory=.cache/11a3b-build" clean test
mvn -o -B -ntp "-Dminefield.build.directory=.cache/11a3b-build" clean package -DskipTests
$cp = "target/11a3b/minefield-adventure.jar;target/11a3b/lib/*"
java -cp $cp scripts/MySqlSmokeAccounts.java verify
java -cp $cp target/VerifyV001Both.java ready
java -cp $cp com.minefield.database.MySqlFoundation migrate test
java -cp $cp com.minefield.database.MySqlFoundation migrate main
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/check-file-index.ps1
~~~

Java 17, Maven 3.9.9 và repository cục bộ. Log tương ứng trong target/11a3b-mysql-it.log, target/11a3b-clean-test.log, target/11a3b-clean-package.log, target/11a3b-eclipse.log và target/11a3b-v001-inventory.log. SHA-256 JAR là 86638e63451d05aca3c67fe5498722cd3f9128a730ee3d6c065b9035ec9cb427.

## Nghiệm thu 11A.3a · 27/11/2026

| Phép kiểm | Kết quả |
|---|---|
| MySQL 8.0.46 tại 127.0.0.1:3306 | Profile mysql-it đạt 26/26, gồm 11 FoundationIT, 14 MySqlPersistenceIT và 1 MySqlAccountSwingIT. 0 thất bại, 0 lỗi, 0 bỏ qua. |
| Account và cài đặt | Đăng nhập hai vai trò, PBKDF2, generated keys, hồ sơ Unicode, bootstrap và đăng ký tranh chấp, rollback, đổi mật khẩu, tài khoản khóa, session khác issuer, settings JSON và hai kết nối ghi theo owner. |
| Ván và Daily | Cạnh tranh revision, UUID, rollback ba bảng, thứ tự move, save bàn 60×60 mở qua JVM khác, Replay chỉ đọc, Undo/Redo, Daily qua nửa đêm Việt Nam, hai lượt đồng thời, Time Attack bị gián đoạn và ràng buộc rank. WON/LOST được kiểm trong fixture DAO cô lập. |
| Swing | AccountPanel MySQL trong JFrame thật trên EDT, JDBC ngoài EDT, đăng nhập, hiển thị ngôn ngữ/cấu hình theo tài khoản và đăng xuất. Launcher đầy đủ tiếp tục được kiểm bởi 21 ca DesktopTest SQLite. |
| Maven mặc định | clean test đạt 202/202, gồm 84 ca suite độc lập và 118 ca suite phụ thuộc SQLite theo cách đếm 11A.1, 0 lỗi, 0 bỏ qua. clean package -DskipTests tạo JAR từ cùng nguồn sau khi hồi quy đạt. |
| Eclipse/m2e | Import và FULL_BUILD thành công trên bản sao workspace. Có 14 cảnh báo JDT đã có ở AudioManagerTest, 0 lỗi. |
| V001 sau kiểm thử | Mỗi schema 26 checkpoint DONE, bốn trigger với DEFINER cũ, cấu trúc và seed khớp. Schema chính được kiểm chỉ đọc, có 0 users và 0 game_sessions. |
| Smoke từ JAR | PLAYER và ADMIN đều đăng nhập được bằng JAR 11A.3a. Hồ sơ local AVAILABLE chỉ dùng schema test. JAR và dependencies tại target/11a3a. |

Đối chiếu 7 ca AccountServiceTest và 5 ca lưu ván bảng trong GameServiceTest với suite MySQL. Các phép kiểm chung như salt và clamp âm lượng được giữ trong suite nền. Hai ca Adventure của GameServiceTest và 104 ca SQLite thuộc các suite khác nằm ngoài bảng đối chiếu 11A.3a. Trong các ca đã đối chiếu, hoàn thành ván kèm tiến trình và phần thưởng vẫn thuộc 11A.3b. [Bảng ánh xạ](mysql-account-gameplay.md#ánh-xạ-kiểm-thử).

Lượt tập trung đầu ghi mặc định settings trên SQLite làm fixture appearance trùng khóa. Đã giữ hành vi SQLite tạo hàng settings khi cần và tạo đủ ba hàng trong transaction đăng ký MySQL. Ca Training ban đầu đánh dấu ô đã mở của bài soạn sẵn. Đã đổi sang ô chưa mở và xác nhận journal có thao tác trước khi kiểm undo/redo. Các lượt tổng hợp sau sửa đều đạt.

~~~powershell
mvn -o -B -ntp -Pmysql-it test
mvn -o -B -ntp "-Dminefield.build.directory=.cache/11a3a-build" clean test
mvn -o -B -ntp "-Dminefield.build.directory=.cache/11a3a-build" clean package -DskipTests
$cp = "target/11a3a/minefield-adventure.jar;target/11a3a/lib/*"
java -cp $cp scripts/MySqlSmokeAccounts.java verify
java -cp $cp target/VerifyV001Both.java ready
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/check-file-index.ps1
~~~

Lượt Maven sử dụng Java 17, Maven 3.9.9 và repository cục bộ. Log ở target/11a3a-mysql-it.log, target/11a3a-clean-test.log, target/11a3a-clean-package.log, target/11a3a-eclipse.log và target/11a3a-v001-inventory.log. SHA-256 JAR là 2739a5812e71e9d38604b1b6ebe6bdf118ce659c8cef44a9ea4fab96008d776d.

## Nghiệm thu 11A.2 · 27/11/2026

| Phép kiểm | Kết quả |
|---|---|
| MySQL dự án | MySQL 8.0.46 tại 127.0.0.1:3306. Đã xác minh trigger bằng minefield_dev sau khi quản trị viên cài bốn trigger trên main qua Workbench. |
| Migrate main và test | Cả hai lệnh báo READY. Runner kiểm định nghĩa các đối tượng và chỉ hoàn tất checkpoint trigger của main sau khi xác minh. Mỗi schema có 26 checkpoint DONE, tất cả có applied_at và cùng checksum V001. |
| Cấu trúc | Mỗi schema có 24 bảng gồm 23 bảng nghiệp vụ và schema_history, 168 cột bảng, 63 index và view analytics_sessions. |
| Trigger | Cả hai schema có keep_admin_log_delete, keep_admin_log_update, keep_disqualified và keep_rank_exclusion. DEFINER là minefield_dev@127.0.0.1. Đã đối chiếu tên, bảng đích, timing, event và nội dung với V001 và giữa hai schema. |
| Seed | Tám nhóm seed khớp từng hàng và từng cột. Có 7 chế độ, 4 độ khó, 5 chương, 30 màn, 8 vật phẩm, 8 giá bán, 55 thành tích và 13 nhiệm vụ. Chuỗi tiếng Việt đọc qua JDBC khớp. Main có 0 users và 0 game_sessions. |
| Kiểm thử tích hợp | Dùng kết quả 11/11 ca từ lượt trước trên cùng server và schema test, 0 thất bại, 0 lỗi, 0 bỏ qua. Lượt chốt dùng các phép kiểm migration và metadata. |

SHA-256 V001 là 469bf4cf5cea726846bb71c039df5b669c34a14b315234f480b285da16953335. Log lượt chốt nằm trong target/mysql-v001-11a2-acceptance.log. Log 11 ca tích hợp nằm trong target/mysql-it-3306-11a2.log.

~~~powershell
$cp = "target/minefield-adventure.jar;target/lib/*"
java -cp $cp target/TriggerInventory11A2.java main
java -cp $cp com.minefield.database.MySqlFoundation migrate main
java -cp $cp com.minefield.database.MySqlFoundation migrate test
java -cp $cp target/VerifyV001Both.java ready
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/check-file-index.ps1
~~~

## 11A.2 · Kết quả trước khi quản trị viên cài trigger main

| Phép kiểm | Kết quả |
|---|---|
| Xác minh trigger test | Cả bốn tên, DEFINER minefield_dev@127.0.0.1, timing, event, bảng và nội dung khớp V001. migrate test báo READY trước và sau suite. |
| mvn -Pmysql-it test | 11/11 đạt, 0 thất bại, 0 lỗi, 0 bỏ qua. JDBC kết nối thực tới 127.0.0.1:3306. Suite chỉ tạo và dọn bảng thử drift trong schema test, rollback dữ liệu fixture và phục hồi giá catalog sau test. |
| migrate main | Đã xác minh schema trống, sau đó áp dụng baseline và seed. MySQL 1419 tại CREATE TRIGGER. |
| Đọc metadata main | 24 bảng gồm 23 nghiệp vụ và schema_history, 168 cột bảng, 63 index, 1 view analytics_sessions. 25 checkpoint DONE, triggers STARTED. |
| Seed main | Đối chiếu từng hàng và từng cột của cả tám nhóm seed với test. Tiếng Việt được kiểm trực tiếp qua JDBC. Bảng users và game_sessions của main rỗng. |
| Checksum | Cả hai schema ghi V001 với checksum 469bf4cf5cea726846bb71c039df5b669c34a14b315234f480b285da16953335. |

Lệnh thực chạy bằng Java 17 và Maven 3.9.9 với repository cục bộ. Log suite nằm tại target/mysql-it-3306-11a2.log, log migration chính tại target/mysql-v001-main.log và bản đối chiếu metadata tại target/mysql-v001-3306-inventory.log.

~~~powershell
java -cp "target/minefield-adventure.jar;target/lib/*" com.minefield.database.MySqlFoundation migrate test
mvn -o -B -ntp -Pmysql-it test
java -cp "target/minefield-adventure.jar;target/lib/*" com.minefield.database.MySqlFoundation migrate main
java -cp "target/minefield-adventure.jar;target/lib/*" com.minefield.database.MySqlFoundation trigger-sql main
~~~

Kết quả 202 ca SQLite và Eclipse/m2e bên dưới thuộc lượt triển khai nền tảng. Phiên này xác minh MySQL trên server dự án và thay đổi tài liệu cùng script Workbench.

## 11A.2 · Kết quả trước khi quản trị viên cài trigger test

| Phép kiểm | Kết quả |
|---|---|
| JDBC cổng 3306 | MySQL 8.0.46, minefield_dev@127.0.0.1, hai schema kết nối được, TLSv1.3 với TLS_AES_256_GCM_SHA384, utf8mb4/utf8mb4_0900_ai_ci cho phiên, UTC, READ-COMMITTED, SQL mode strict và ONLY_FULL_GROUP_BY. Phiên dùng REQUIRED. Kiểm thiếu truststore với VERIFY_IDENTITY trả lỗi. |
| SHOW GRANTS | USAGE toàn cục. SELECT, INSERT, UPDATE, DELETE, CREATE, DROP, REFERENCES, INDEX, ALTER, CREATE VIEW, SHOW VIEW, TRIGGER riêng hai schema. log_bin=1 và log_bin_trust_function_creators=0. |
| Migrate test cổng 3306 | JVM dừng mã 44 sau DDL game_modes. Hai JVM sau chạy tiếp cùng schema. CHECK, unique có điều kiện, FK, seed, view và 25 checkpoint DONE đã kiểm. Bước triggers nhận lỗi 1419 và giữ STARTED. |
| Schema cổng 3306 | Test có 23 bảng nghiệp vụ với 161 cột gồm 153 nguồn và 8 kỹ thuật, 1 bảng lịch sử 7 cột, 63 index tính cả PK, 1 view. Schema chính kiểm chỉ đọc, còn trống. |
| MySQL Integration Test cổng 3306 | 11 ca đã chạy, 10 đạt và 1 lỗi 1419, 0 skip. |
| MySQL Integration Test trên tiến trình 8.0.46 độc lập | Sau khi cài trigger bằng SQL quản trị sinh từ checkpoint, 26 bước DONE, 4 trigger có DEFINER là tài khoản dự án. 11/11 ca đạt, 0 lỗi, 0 skip, gồm từ chối sửa và xóa audit, cấm khôi phục hạng. Tiến trình đã dừng. |
| SQLite và ca độc lập | 202/202 với mỗi lệnh clean test rồi clean package ở thư mục build cô lập, gồm 84 ca độc lập và 118 ca cần chuyển môi trường về sau. 0 lỗi, 0 skip. |
| Đóng gói Maven | Gói cuối có Connector/J 9.7.0, protobuf-java 4.31.1 và đủ 5 tài nguyên migration. JAR không chứa file cấu hình cục bộ. |
| Eclipse 2022-12/m2e | Import và FULL_BUILD thành công trên bản sao cô lập. JDT có 14 cảnh báo và 0 lỗi. Kiểm thấy MySqlFoundation.class và V001__baseline.sql trong output. |
| Danh mục | scripts/check-file-index.ps1 trả 236 file cho cả README và docs/file-index. File migration.local.properties đang bị ignore và không nằm trong Git index. |

Checksum V001 là 469bf4cf5cea726846bb71c039df5b669c34a14b315234f480b285da16953335. Lần chạy ban đầu phát hiện ràng buộc liên cột cần CHECK cấp bảng và lỗi thời gian 0000 khi index trên cột sinh từ started_at có DEFAULT. Đã đưa CHECK lên cấp bảng, dùng index tổ hợp mốc thời gian và chạy lại trên MySQL 8.0.46. Lỗi 1419 trên cổng 3306 cần cài đặt trigger qua phiên quản trị.

Lệnh đã chạy với Java 17, Maven 3.9.9 và cache cục bộ. Các log nằm dưới target của workspace MySQL.

~~~powershell
mvn -Pmysql-it test
mvn -Dminefield.build.directory=.cache/11a2-build clean test
mvn -Dminefield.build.directory=.cache/11a2-build clean package
mvn -DskipTests package
mvn dependency:tree -Dincludes=com.mysql:*,com.google.protobuf:*
powershell -ExecutionPolicy Bypass -File scripts/check-file-index.ps1
~~~

[Quy trình xử lý 1419 và kiểm Workbench](mysql-foundation.md).

## 11A.1 · 27/11/2026

Đối chiếu SHA-256 219 source và 493 file release, chạy DatabaseArchive.backup/stage, integrity_check, foreign_key_check, đối chiếu 23 số đếm; replay V001–V010 trong SQLite RAM để đo seed. TCP greeting 8.0.46; mysql.exe mặc định trả 1045. Bộ 202 ca là kết quả nền, chưa chạy MySQL integration hoặc build lại trong phiên phân tích. [Bằng chứng và giới hạn](mysql-migration-plan.md).

## Nghiệm thu 0.7.0

Ngày 26/11/2026. Windows x64, Temurin 17.0.5+8, Maven 3.9.9 offline và Eclipse 2022-12/m2e. Artifact và log ở `target/release-0.7.0`. Maven chạy trên bản sao mã nguồn để giữ các bản phát hành sẵn có.

| Phép kiểm | Kết quả |
|---|---|
| Tập trung 10A.2b | 36/36 gồm DatabaseTest, AccountServiceTest, AdventureItemTest, AudioManagerTest, FeedbackTest, MotionEffectsTest và ba ca Swing chọn lọc. Thiết bị giả xác nhận giới hạn bốn cue, một track, cập nhật gain, mute, switch và giải phóng toàn bộ voice. |
| Build | `mvn -o -B -ntp -Dmaven.repo.local=<cache> clean test` rồi `mvn -o -B -ntp -Dmaven.repo.local=<cache> clean package` đạt 202/202 mỗi lượt, 0 lỗi, 0 bỏ qua. 21 ca desktop mỗi lượt. |
| SQLite startup | Probe cùng JVM sau bản sửa đạt 0 lỗi trên 80 đường dẫn. Probe riêng dùng hai launcher Java trên cùng mỗi DB mới, 8 JVM trong 4 cặp đều trả `SQLite OK`. V010 giữ 23 bảng. Ca Swing đóng cửa sổ và đợi executor lưu dừng trước khi dọn DB thử. |
| Eclipse/m2e | `M2E_IMPORT_OK`, có `AudioManager.class` và `audio/menu.wav`. JDT báo 14 cảnh báo phân tích tài nguyên ở `AudioManagerTest` khi tham chiếu fake voice. JUnit kiểm từng voice giả đã đóng và worker đã dừng. |
| Đóng gói | `scripts/package-windows.ps1 -Destination <release>/app-image` tạo app-image. JAR trong EXE có byte giống bản rời. Cả hai có đủ 19 WAV, 16 file hình, sáu JAR phụ thuộc, giấy phép app và `runtime/legal`. Payload không chứa hồ sơ mật khẩu hay DB demo. |
| Launcher | Chạy thực tế bằng `java -jar` và `MinefieldAdventure.exe` từ thư mục khác. Mỗi launcher dùng một bản sao SQLite demo. Player đặt cờ Classic, chuyển Reduced Motion, đổi âm lượng, đi một bước Adventure và đăng xuất. Admin đăng nhập và mở tám tab. `integrity_check` đạt, `foreign_key_check` rỗng. SHA-256 của DB demo nguồn giữ nguyên. |
| Thiết bị âm thanh | Cả hai launcher thấy sáu mixer và mở được Clip từ WAV bên trong JAR. Ca giả lập thiết bị lỗi chạy đường fallback. Chưa nghe trực tiếp để đánh giá âm sắc, mức âm lượng cảm nhận hay độ liền mạch của hai vòng nhạc. |
| Danh mục và bảo toàn | `scripts/check-file-index.ps1` khớp 219 file ở hai bảng. SHA-256 của JAR và EXE 0.6.0, cùng JAR 10A.1, khớp biên bản cũ. |

SHA-256 JAR 0.7.0 là `12BC90619321DC2F98D537292A9054FBD14D22EBCF9ACCF94A2299C69EBE274E`. SHA-256 EXE là `23AC3854AE9250CDB1DD05F0B6F2B08A48A1E133E411AA18AFB8C0A5435A6DCD`. Bản này hoàn thành 10A. Mốc nghiệm thu độc lập tiếp theo là 10B.1.

## Kiểm chứng 10A.2a

Windows 11 x64, Temurin 17.0.5+8 và Maven 3.9.9 với cache offline. Build trong bản sao `src` và `pom.xml` để bảo toàn artifact 0.6.0 và 10A.1.

- Lượt đầu `mvn -Dtest=GameArtTest,AccountServiceTest,AdventureItemTest test` đạt 20/20.
- Lượt tích hợp `mvn -Dtest=MotionEffectsTest,GameArtTest,BoardTest,AdventureTest,AdventureItemTest,AccountServiceTest,DesktopTest#<ba ca motion-vật phẩm> test` đạt 86/86, gồm 3 ca Swing. Tạo trigger trong SQLite tạm để ép giao dịch bình hồi HP rollback. Ca Swing kiểm HP/tồn kho và hiệu ứng sau rollback rồi tháo trigger để kiểm commit. Cảnh báo SQLite này là kết quả của fixture.
- Clock giả thử batch 3.600 ô và dừng lịch khi cue hết hạn. Chưa đo FPS hoặc CPU.

Log ở `target/10a2a`. Lượt song song cũ báo `SQLITE_CANTOPEN` tại `NativeDB._open_utf8`, trước `BEGIN IMMEDIATE`. Hai build có `target` riêng. Probe chạy một JVM trên 80 database tạm với hai instance đồng thời tái hiện hai lỗi `SQLITE_READONLY` trên JAR cũ. Các lỗi tập trung vào thời điểm tạo file và bắt đầu journal, trước khi cơ chế khóa ghi của migration có thể bảo vệ toàn bộ startup. Lượt Maven chạy riêng trước bản sửa gặp lỗi khác ở JUnit cleanup vì worker lưu ván Swing còn dùng `expedition.db`. Ca Swing hiện đợi executor lưu dừng sau khi đóng cửa sổ.

`DatabaseGate.initialize` giữ lease và khóa startup byte 2 trên file `.lck` từ trước JDBC open đến hết COMMIT/rollback. Hai JVM phối hợp qua khóa file và các instance cùng JVM dùng cổng chung. Giữ thời hạn chờ 5 giây, khóa SQL `BEGIN IMMEDIATE` và chính sách journal hiện hành. V010 gồm 23 bảng. Suite bổ sung 24 lượt tạo DB đồng thời.

`mvn clean test` rồi `mvn clean package` trên bản sao sửa startup đều đạt **196/196**, 0 lỗi, 0 bỏ qua. JAR kèm lib ở `target/10a2a/verified`. Probe JAR trả `MOTION_JAR_OK`, kiểm cue Bật, giữ cờ khi Giảm, idle khi Tắt và sau tháo card.

## Kiểm chứng 10A.1

Ngày 26/11/2026 trên Windows 11 x64. Dùng Temurin 17.0.5+8, Maven 3.9.9 offline, Eclipse 2022-12/m2e. PATH hệ thống vẫn trỏ JDK 15. Mỗi lệnh Maven sạch chạy trong một bản sao `src` và `pom.xml` dưới `target`. Đối chiếu SHA-256 trên cả 122 đầu vào của hai bản sao với workspace.

| Phép kiểm | Chứng cứ |
|---|---|
| Lượt đầu | `mvn clean test` trước vòng chỉnh ảnh đạt **187/187**. Ảnh đầu chỉ ra khoảng trống ở trang chủ và sidebar. Vòng kiểm sau phát hiện nhãn chỉ có icon không tương thích truy vấn test, XP quá thấp để vẽ chữ và nhãn Classic được tạo trước khi đổi theme. |
| Lượt khoanh vùng | `mvn '-Dtest=DesktopTest#appearancePersistsAcrossLoginsAndHomeResizesWithoutLosingControls+adventureToolbarUsesSixItemsAndInventoryEquipsBothCosmetics,GameArtTest,AccountServiceTest' test` đạt 10/10 sau khi sửa nhãn, cỡ thanh XP, cập nhật UI delegate cho toolbar Classic và đồng bộ trang phục cùng phiên đăng nhập. Lượt Dusk có mua, trang bị, tháo, đăng xuất, đăng nhập lại và dùng sáu vật phẩm. |
| Hồi quy Maven | `mvn -o -B -ntp -Dmaven.repo.local=<cache> clean test` và `mvn -o -B -ntp -Dmaven.repo.local=<cache> clean package` đạt **188/188** mỗi lượt, 0 failure, 0 error, 0 skipped. Gồm 183 ca cũ và 5 ca bổ sung, tổng cộng 20 ca Swing mỗi lượt. |
| Tài nguyên | `java scripts/GeneratePixelArt.java` tạo lại 16 tệp giống từng byte trong bản sao. ICO có năm PNG đúng header và kích thước. GameArtTest kiểm tám icon, hai outfit × bốn hướng, kích thước, cache và fallback; cảnh báo ảnh thiếu trong lượt fallback là chủ đích. |
| Hai bundle | Kiểm bảy khóa mới có mặt trong cả tiếng Việt và tiếng Anh. Ca UI chọn Sáng/Tối, kiểm hồ sơ khác dùng thiết lập riêng và hồ sơ đầu khôi phục Sáng. Ảnh Dusk có bảng màu cập nhật và sprite kiểm lâm. |
| Desktop và viewport | Ca UI kiểm nội dung trang chủ ở 1280×720, 1366×768, 1600×900, 1920×1080 và bounds của nút, combo, chữ XP. Đã mở cửa sổ Windows tại 1280×720 và 1366×768. Windows giới hạn cửa sổ lớn theo vùng làm việc, nên 1600×900 và 1920×1080 được kiểm ở layout Swing. Probe JAR ghi Java2D scale 1.25 ở cửa sổ 1366×768. |
| Eclipse/m2e | Nhập `pom.xml` vào workspace tạm và chạy FULL_BUILD. Lần đầu runner thêm Java nature nhưng thiếu Java builder. Probe tạm bật builder theo JDT rồi nhập lại với `M2E_IMPORT_OK`, kiểm `Main.class`, `GameFrame.class`, `GameArt.class`, `GameStyle.class` và `AdminAdventurePanel.class`. |
| Hoạt động 0.6.0 | SHA-256 JAR và EXE cũ khớp biên bản phát hành. Maven dùng bản sao để tránh xóa artifact cũ khi clean. |
| JAR và demo | Từ thư mục thử, `java -Dminefield.data=<db-thử> -jar <jar> --check` báo SQLite OK và bốn preset. Probe nạp Main từ chính JAR, đăng nhập Player và Admin trên DB demo tách riêng, đối chiếu quyền mở quản trị, xuất ảnh tiến trình rồi đăng xuất. Lượt đầu cần đợi worker hồ sơ bật lại nút đăng xuất. Lượt sau trả `JAR_UI_OK`. JAR chứa 16 tệp hình ảnh và bộ phân phối có sáu thư viện runtime. Đối chiếu ZIP xác nhận hồ sơ nội bộ và DB demo nằm ngoài JAR. |
| Danh mục và SQLite | `scripts/check-file-index.ps1` xác nhận 191 file trong cả hai bảng, gồm 21 ảnh Swing. DB demo có hai vai trò đang hoạt động, `integrity_check` trả `ok` và `foreign_key_check` không có dòng. |

JAR thử ở `target/10a1/minefield-adventure.jar`, SHA-256 `F0637BCF96DE8948B4FF23A4DA1CC706DB9D369D6651E1C4F7107D6AAFBFA3BF`. Đặt cạnh `lib`, `licenses` và `THIRD_PARTY_NOTICES.md`. Đường dẫn DB và hai tài khoản nằm trong hồ sơ nội bộ đã Git ignore. SQLite giữ V010 với 23 bảng. Các ca tiền, XP, Replay, quyền và mở khóa vẫn chạy trong hồi quy.

Log lệnh, smoke, ảnh nguồn xuất từ Swing và probe ở `target/10a1`. [Ảnh đã chọn và nguồn](screens-10a1/README.md).

## Nghiệm thu 9B.2 · 0.6.0 · 26/11/2026

Môi trường Windows x64, Java 17.0.5+8, Maven 3.9.9 và Eclipse 2022-12/m2e. Build Maven sạch được chạy trên bản sao nguồn đã đối chiếu hash để bảo toàn các bản phát hành trong `target`.

| Phép thử | Kết quả |
|---|---|
| `mvn -o -B -ntp -Dmaven.repo.local=<cache> clean test` | **183 đạt, 0 lỗi, 0 bỏ qua**. |
| `mvn -o -B -ntp -Dmaven.repo.local=<cache> clean package` | **183 đạt, 0 lỗi, 0 bỏ qua**. JAR, manifest 0.6.0 và sáu thư viện runtime được tạo. |
| Swing DesktopTest | **19 ca đạt** trong hai lượt tích hợp. Hai ca mới thao tác preview, lịch sử, chooser CSV, backup và xác nhận restore thật trên DB thử. Cửa sổ Anh/Light đạt 1366×768. Windows thu cửa sổ Việt/Dark xuống 1554×882 theo vùng làm việc. Test kiểm thêm layout Swing bằng render chính giao diện tại 1920×1080 và xác nhận vùng nút thao tác. |
| SQLite | V010/23 bảng ở DB mới và bản nâng từ V007 tạo bằng JAR 9B.1. `integrity_check` trả `ok`, `foreign_key_check` trống. Case WAL có commit trong sidecar, ca lỗi hậu kiểm phục hồi bản bảo vệ, khóa bản dùng bởi tiến trình thứ hai, từ chối checksum/schema không hợp lệ và thu hồi phiên đều qua. |
| Bảo toàn nghiệp vụ | Adventure có 30 chuỗi thắng và đường ba sao qua Engine, các kết quả inference giữ verdict riêng. Ca quản trị xác nhận ván lưu/Replay và quyền thưởng trước thay layout. Shop, tiến trình, các chế độ cũ và audit 9B.1 qua hồi quy. |
| Eclipse/m2e | Hai lượt import sớm chưa thấy `Main.class`. Các lượt kiểm lại trong workspace tạm trả exit 0 và `M2E_IMPORT_OK`. Probe cuối chờ cấu hình m2e/JDT, chạy FULL_BUILD và xác nhận `Main.class`, `AdminAdventurePanel.class`, `AdminBackupPanel.class`, `AdminCsvService.class` và `DatabaseArchive.class`. |
| App-image Windows | `scripts/package-windows.ps1 -Destination <release>/app-image` thành công. App-image dùng runtime 17.0.5+8, đấu nối đủ JAR/lib và `app/licenses`, `runtime/legal`. SHA-256 JAR trùng giữa bản rời và app-image. |
| Login bản phát hành | Chạy JAR và launcher EXE thật, mỗi tiến trình dùng DB thử riêng. Probe Swing tạm đã đăng nhập Player rồi Admin, kiểm quyền nút Admin, tám tab, bảy chế độ, 30 màn, tám vật phẩm, 55 thành tích và 13 mẫu nhiệm vụ. Cả hai tiến trình đóng với exit 0. |
| Danh mục | `powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File scripts/check-file-index.ps1` xác nhận 146 file ở cả README và docs/file-index. |

Các lỗi trong lượt tập trung được sửa gồm trùng tên `validate` với Swing, accessor test dùng nhầm kiểu biên nhận, import `Action` và `Event` mơ hồ, fixture cột `items`, mô tả thành tích cũ và số đếm cấp chương khi xuất. Kiểm tra SQLite ngoài JAR được chạy lại bằng script Python qua stdin sau lỗi dấu nháy PowerShell trong lệnh ngắn.

Biên bản Maven, Surefire, ảnh Swing, Eclipse, login JAR/EXE và kiểm SQLite nằm trong `target/release-0.6.0/evidence`. Tất cả thao tác khôi phục thực hiện trên database thử. Kiểm bản đóng gói thực hiện trên một máy Windows x64. Các bản 0.5.0, 9B.1 được so lại SHA-256 và giữ nguyên.

Sau khi bổ sung kiểm kích thước Swing, hai lệnh Maven sạch lại đạt 183/183. Đã so byte của 286 mục JAR từ build cuối với JAR phát hành, toàn bộ nội dung khớp.

Đối chiếu trực quan ảnh cửa sổ và ảnh layout của tab Sao lưu và khôi phục sau lượt `mvn -o -B -ntp -Dminefield.screenDir=<evidence/screens> -Dtest=DesktopTest#adminContentPreviewHistoryCsvAndBackupUseTheSameFrame test`. Cả hai ca đạt, dải tab, nút thao tác và dữ liệu xác minh hiển thị đủ trong ảnh. Lượt thử ép cửa sổ native 1920×1080 xác nhận giới hạn hệ điều hành, sau đó kiểm kích thước layout trực tiếp trong Swing.

| Tệp | SHA-256 |
|---|---|
| `target/release-0.6.0/minefield-adventure.jar` | `D5D3A1A51566980455C9A4A81B02A7220C367F6B1F95DE20DD2D274354751DD4` |
| `target/release-0.6.0/app-image/MinefieldAdventure/MinefieldAdventure.exe` | `9F23EED5B7940C270577415BA0C8755D263E6446D51F2049549580ACAE55D820` |

## Nghiệm thu 9B.1

Ngày 26/11/2026 trên Windows 11, Temurin 17.0.5, Maven 3.9.9 và Eclipse 2022-12. PATH mặc định trỏ Java 15, nên JDK và Maven được thiết lập trong tiến trình chạy. Dùng SQLite tạm và build trên bản sao nguồn để giữ app-image 0.5.0 cùng JAR 8B/9A.

| Phép kiểm | Kết quả |
|---|---|
| Nền tảng | `mvn -o -B -ntp -Dmaven.repo.local=<cache> -Dtest=AdminServiceTest,DatabaseTest,AccountServiceTest,AnalyticsServiceTest test` đạt 29/29. |
| Tập trung | `-Dtest=AdminServiceTest,DesktopTest#administratorLocksModeratesAuditsAndReplaysFromSwing test` đạt 13/13, gồm 11 ca nghiệp vụ và 2 luồng GUI. |
| Quyền và dữ liệu | Kiểm guest, PLAYER, Admin khóa, issuer khác, tranh giữa hai Admin, chặn tự khóa, thu hồi phiên sau mở khóa, phân trang và tìm kiếm. Trigger lỗi audit kiểm rollback khóa/loại/khôi phục. Đổi kỷ lục đúng trận còn hợp lệ. Kết quả HELP và dấu cũ V006 giữ hiệu lực. Adventure giữ sao tiến trình, lịch sử, Replay, Gold và XP. |
| Dashboard | Kiểm game rỗng, tài khoản khóa, W/L, chiến thắng hạng, đăng ký theo ngày, giá trị Gold phát hành/chi/lưu hành và ranh 17:00 UTC. Đối chiếu dữ liệu biểu đồ với hàng tổng hợp và kết quả Engine trong DB tạm. |
| Hồi quy | `mvn -o -B -ntp -Dmaven.repo.local=<cache> clean test` và `clean package` với cùng cache. Mỗi lượt **169/169**, 0 failure, 0 error, 0 skipped. Gồm 156 ca hồi quy và 13 ca mới. 17 ca Swing trong mỗi lượt. |
| Eclipse/m2e | Kiểm import và FULL_BUILD vào workspace thử, thấy Main.class, AdminService.class và AdminPanel.class. Lần đầu probe chưa thấy Main.class. Chạy lại từ workspace mới trả M2E_IMPORT_OK, có một cảnh báo import Mission chưa dùng trong Admin.java. |
| Swing và bố cục | JUnit điều khiển xác nhận và nhập lý do, khóa/mở khóa, loại/khôi phục, audit, Replay và đăng nhập Player. Kiểm trực quan ảnh Dashboard, hoạt động và nhật ký. Light tiếng Anh 1366×768, Dark tiếng Việt 1440×810. |
| Smoke JAR và migration | `java -Dminefield.data=<thử> -jar minefield-adventure.jar --check` in bốn preset. JAR 9A tạo V006, JAR 9B.1 nâng dữ liệu đó lên V007. Python sqlite3 kiểm integrity_check, khóa ngoại, view, cột và 23 bảng. Probe javac/java dùng chính JAR để bootstrap Admin trong DB tạm, từ chối Player, khóa/mở khóa, xác nhận phiên cũ hết hiệu lực, đọc audit sau mở lại SQLite. Cửa sổ Swing mở và đóng với mã thoát 0. |
| Danh mục và bản phân phối | `scripts/check-file-index.ps1` khớp 122 mục. 62 khóa Admin Việt/Anh đồng nhất khi phân biệt hoa thường. So SHA-256 80 file src và pom.xml với bản build, cùng JAR/EXE 0.5.0 và JAR 8B/9A trước và sau. |

Trong lúc tích hợp, đã sửa tên Dashboard/Action trùng kiểu, gọi nhầm phương thức của Component ở Pager và cách tìm nút Quay lại trong Swing test. Các lượt Maven cuối đều đi qua những entry point đã sửa. Không dùng dữ liệu người chơi thật.

JAR có SHA-256 `41BBB20CF31E67EBFAF72ED7FE5038AB6D170E7861F567722D22D6A1F5F0E3F9`. Tệp chạy, log `clean-test.log`, `clean-package.log`, `eclipse.log`, `smoke.log` và các ảnh nằm dưới `target/admin-9b1`.
## Nghiệm thu 9A

Ngày 26/11/2026, Windows 11, Intel Core i7-13620H, Temurin 17.0.5, Maven 3.9.9 offline và Eclipse 2022-12. Thiết lập JAVA_HOME/PATH trong tiến trình vì PATH mặc định có Java 15. Cơ sở dữ liệu của JUnit và smoke nằm trong thư mục thử riêng.

| Phép kiểm | Kết quả thực tế |
|---|---|
| Lượt nền và chuyên biệt | `-Dtest=DatabaseTest,GameServiceTest,ProgressionServiceTest test` đạt 28/28. `-Dtest=AnalyticsServiceTest test` đạt 10/10. `-Dtest=DesktopTest#analyticsFiltersRanksAndReplaysInBothLanguages test` đạt 2/2. |
| Build sạch | `mvn -o -B -ntp -Dmaven.repo.local=<cache> clean test` và `clean package` chạy từ bản sao nguồn. **156/156 ở mỗi lượt**, 0 lỗi, 0 bỏ qua. Gồm 144 ca hồi quy và 12 ca mới, 15 ca Swing tổng cộng. Ca DatabaseTest xác minh schema version 6. |
| Thống kê và luật hạng | Kiểm ranh 17:00 UTC, mẫu số/tổng/thời gian, hai loại chuỗi, No Guess qua hai lô chứng nhận, cấu hình Time Attack, Daily chính thức, loại hỗ trợ và phiên bị vô hiệu hóa. Kiểm 20 dòng mỗi trang, hạng 1/1/3, tìm tên có dấu và tài khoản khóa. Adventure dùng ba UUID khác nhau. Replay giữ nguyên số ván. |
| Benchmark 20.000 ván | `AnalyticsServiceTest.reportReadsTwentyThousandFixturesThroughSqlAggregation` tạo phiên metadata trong DB tạm, chạy báo cáo một lượt làm nóng và đo truy vấn qua Service. Lượt clean test cuối cho **224 ms báo cáo, 48 ms bảng hạng**. Lượt clean package cuối cho **228 ms, 49 ms**. Mẫu dùng Classic và một chủ chính để đo lượng phiên, không gồm thời gian chứng nhận No Guess. |
| Eclipse/m2e | Import Maven vào workspace thử, FULL_BUILD trả `M2E_IMPORT_OK`. Có Main.class, StatisticsService.class và AnalyticsPanel.class. Lần đầu có hai cảnh báo import dư và một cảnh báo serialVersionUID. Lượt cuối đã dọn và chạy lại. |
| Swing trực tiếp | JUnit điều khiển chọn bộ lọc, làm mới, biểu đồ, bảng hạng và Replay bằng hai ngôn ngữ. Ảnh Light 1366×768. Desktop hiện tại giới hạn cửa sổ Dark ở 1554×882. Kiểm bằng mắt các ảnh kết xuất. |
| Bố cục 1920×1080 | Biên dịch `AnalyticsLayoutProbe.java` vào thư mục smoke bằng javac 17 và chạy `java -Djava.awt.headless=true -cp <probe>;<jar>;<lib/*> com.minefield.view.AnalyticsLayoutProbe`. Kết xuất card thống kê và bảng hạng Dark từ JAR, trên dữ liệu ván được chơi bằng Engine, ở đúng 1920×1080. |
| Smoke JAR và migration | `java -Dminefield.data=<thử> -jar minefield-adventure.jar --check` in bốn preset. JAR 8B tạo V005, JAR 9A mở cùng DB lên V006. Kiểm integrity_check, khóa ngoại, 23 bảng, view và hai cột. JAR 9A mở cửa sổ Swing, đóng với mã 0 rồi mở lại SQLite. |
| Kiểm hiện vật | `scripts/check-file-index.ps1` khớp 111 file trong cả hai bảng. 83 khóa analytics/reason Việt và Anh khớp khi phân biệt hoa/thường như Java. 70 file dưới src cùng pom.xml khớp SHA-256 với bản build. JAR/EXE 0.5.0 và JAR 8B giữ hash cũ. |

Lượt xem ảnh đầu phát hiện trục đếm có chia lẻ khi mẫu nhỏ và độ chính xác hiển thị thời gian có thể che chênh lệch vài mili giây. Đã sửa và chạy lại. Sau đó chuyển chứng nhận No Guess sang đọc theo lô có con trỏ, giữ trạng thái chờ khi hết ngân sách và bổ sung dữ liệu hai lô vào test. Công cụ so bundle ban đầu gộp khóa DAY/day và MONTH/month do PowerShell mặc định phân biệt không đúng cách của Java. Đã kiểm lại theo chế độ phân biệt chữ hoa/thường.

JAR thử cùng giấy phép, lib và ảnh ở `target/analytics-9a`. SHA-256 của JAR là `AE8C33B84B512A9B85DB46F8D1710EE5B3D7217AD6105DAA8C941FAAA5C0D63B`. Xem `clean-test.log`, `clean-package.log`, `eclipse.log` và `smoke.log` trong cùng thư mục.
## Nghiệm thu 8B

Ngày 26/11/2026, Windows 11, Temurin 17.0.5 cùng Eclipse 2022-12, Maven 3.9.9 và cache cục bộ. PATH mặc định có Java 15, thiết lập JAVA_HOME/PATH theo tiến trình. Chạy JUnit trên dữ liệu tạm, build sạch trên bản sao `src` và `pom.xml` để giữ bản Windows 0.5.0.

| Phép kiểm | Lệnh đã chạy và kết quả |
|---|---|
| Tập trung | `mvn -o -B -ntp -Dmaven.repo.local=<cache> -Dtest=ProgressionServiceTest,DesktopTest#progressionShowsCommittedAdventureAndClaimsMissionInBothLanguages test` đạt 19/19. 17 ca nghiệp vụ và hai ca Swing. |
| Hồi quy | `mvn -o -B -ntp -Dmaven.repo.local=<cache> clean test` và `mvn -o -B -ntp -Dmaven.repo.local=<cache> clean package` đạt **144/144 mỗi lượt**, 0 failure, 0 error, 0 skipped. 125 ca hồi quy chạy lại, hai kỳ vọng cập nhật theo V005 và XP mới. Có 13 ca Swing. |
| SQLite và giao dịch | Kiểm fixture V001–V004, UUID trùng, revision cũ, Save/Load, Replay, Undo, tài khoản riêng, hết hạn, chuyển tuần qua Clock, nhận đồng thời, lỗi ghi XP/mission/biên nhận, tràn số và dừng JVM trước/sau COMMIT. Campaign đạt 30 màn, 90 sao, 6.350 XP tự động. Cải thiện từ 1★ lên 3★ cộng thêm 50 XP và 40 Gold. |
| Eclipse/m2e | Import Existing Maven Projects từ workspace thử, `FULL_BUILD` trả `M2E_IMPORT_OK`, có `Main.class`, `ProgressionService.class`, `ProgressionPanel.class`. |
| Smoke JAR | `java -Dminefield.data=<dữ-liệu-thử> -jar minefield-adventure.jar --check` in bốn preset. JAR 0.4.0 tạo V003 và JAR 0.5.0 tạo V004, JAR 8B mở từng bản rồi SQLite kiểm `integrity_check`, khóa ngoại, V005, 23 bảng, 55 thành tích và 13 mẫu nhiệm vụ. |
| Swing | JUnit điều khiển Adventure và claim từ card Tiến trình bằng tiếng Việt/Anh, kiểm Gold, XP và đăng nhập lại. Đọc trực quan hai ảnh chụp thật trong `target/progression-8b`. Smoke JAR mở cửa sổ Swing, gửi lệnh đóng, nhận mã thoát 0 rồi đọc lại SQLite. |
| Danh mục và hiện vật | `scripts/check-file-index.ps1` khớp **101 file** ở cả hai bảng. 52 khóa tiến trình VI/EN đồng nhất. SHA-256 khớp 61 file nguồn/tài nguyên cộng `pom.xml` giữa workspace và bản build. SHA-256 JAR và EXE 0.5.0 khớp trước/sau. |

Các lỗi trong quá trình tích hợp gồm thiếu giá trị `OPEN` khi tạo nhiệm vụ, test 8A chờ XP bằng 0, fixture Daily chờ phần thưởng Beginner trong khi Daily v1 dùng Intermediate, và ngân sách Validator quá thấp cho một số màn dài. Đã sửa giá trị insert, kỳ vọng XP và ngân sách fixture theo luật thực tế. Lần build đầu của thông báo Shop sai tên biến callback, đã sửa và chạy lại Maven, Eclipse. Smoke Windows lần đầu thiếu handle khi đọc mã thoát. Lần chạy lại giữ handle cho tiến trình thử và xác nhận đóng sạch.

Bản thử ở `target/progression-8b`. SHA-256 của JAR là `B6738B798ADCBB311FB6C0D7A218798C6EE0111E6E9839904638F0E8D70CD186`. Log Maven, m2e và smoke nằm cùng thư mục. App-image đã kiểm có phiên bản 0.5.0. Đổi kỳ được kiểm bằng Clock trên Service đang hoạt động. Kiểm thử trực quan dùng ảnh Swing và một lần mở/đóng JAR trên máy hiện tại.

## 8A.2a và 8A.2b · 0.5.0 · 25/11/2026

| Phép kiểm | Kết quả |
|---|---|
| 8A.2a khôi phục từ phiên trước | Lượt cũ clean test đạt 113/113 và m2e qua. Lượt clean package bị lỗi focus Robot và mã hóa thông báo. Bản sao 8A.2a chạy lại AdventureItemTest và hai ca Adventure Swing đạt 7/7. 73 là số ca của một lượt tập trung trước đó. |
| Shield, Detector, Lantern, Extra time và Undo | AdventureTest, AdventureItemTest và ShopServiceTest đạt 70/70 ở mốc đầu. Kiểm đúng một ô, một lần khả năng bảo vệ, đúng 30 giây, hoàn tác move/flag và giữ khiên đã mất, kho cùng đồng hồ. Mỗi vật phẩm tiêu hao qua cùng DAO/Service, kiểm lỗi snapshot, số lượng, retry UUID và Replay. |
| Crash và UI tích hợp | AdventureItemTest cùng ca Swing toàn bộ vật phẩm đạt 13/13. JVM con dừng trước COMMIT giữ HP/kho/usage ban đầu, dừng sau COMMIT giữ hiệu ứng và kho đã giảm. Swing kiểm sáu nút trong cùng ván, trang phục, chủ đề, trang bị lại và hiệu ứng hiển thị. |
| Maven cuối | `mvn -o -B -ntp -Dmaven.repo.local=<cache> clean test` và `clean package` đạt **125/125** mỗi lượt, 0 failure, 0 error, 0 skipped. Gồm 11 ca Swing, 12 AdventureItemTest và 50 AdventureTest. |
| Lỗi phát hiện lúc hồi quy | Bàn phím Robot mất focus khi chạy liên tiếp. Ca hai JVM dùng InputMap và SwingUtilities.notifyAction với phím D đã đăng ký, giữ kiểm tra di chuyển thật, pause, lưu, đóng, mở lại và Replay. JVM con ghi UTF-8. |
| Eclipse/m2e | Import và FULL_BUILD từ workspace mới trả M2E_IMPORT_OK, có Main.class, AdventureEngine$Gameplay.class và các class hiệu ứng. Lần đầu helper báo chưa có Main.class, dùng lại cấu hình đã kiểm ở 8A.2a và workspace sạch đã qua. |
| Danh mục | scripts/check-file-index.ps1 khớp 93 file, khóa Adventure/Shop tiếng Việt và tiếng Anh khớp. |

Windows 11, JDK 17.0.5 kèm Eclipse 2022-12, Maven 3.9.9/cache cục bộ. Build dùng bản sao nguồn và mọi kiểm thử SQLite dùng dữ liệu tạm.

`powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File scripts/package-windows.ps1` đã tạo app-image 0.5.0. Lần thử đầu có lỗi cú pháp ở regex đọc version. Sau khi thay mốc neo bằng `\\A` và `\\z`, script chạy lại thành công từ JAR đã build. JAR rời, JAR trong app và 6 lib đã so hash, kèm 2 giấy phép, THIRD_PARTY_NOTICES.md và runtime/legal. SHA-256 JAR là `80AD7EAE266CB87DF585E9BF113C3C316E4430167FD2FC22A23BBB17FD62AA01`.

Runtime bên trong app-image đã chạy ba ca Swing về Shop, Bình hồi phục với Save/Load/Replay, và cả sáu vật phẩm với trang bị. Khôi phục v2 trên DB V004 được tạo bởi chính lớp đã biên dịch ở mốc 8A.2a, xác nhận HP 3, kho 0 và archive đúng. JAR và launcher đều qua `--check`. EXE thực đã đăng ký, đăng nhập, mở bản đồ 30 màn và vào màn đầu bằng driver tự động. Phạm vi là máy Windows hiện tại và DB tạm. Bản đã kiểm tại `target/release-0.5.0`, log kèm theo trong cùng thư mục.

## Nghiệm thu 8A.1 · 0.4.1-SNAPSHOT · 25/11/2026

Cơ sở dữ liệu thử riêng trong @TempDir và thư mục tạm. Windows 11, Eclipse 2022-12, JDK 17.0.5 và Maven 3.9.9 với cache cục bộ. PATH mặc định có Java 15, nên build dùng JAVA_HOME theo từng tiến trình và cache đã có.

| Phép kiểm | Kết quả |
|---|---|
| `mvn -o -B -ntp -Dtest=ShopServiceTest,DatabaseTest,CampaignTest,GameServiceTest test` ở mốc nghiệp vụ | 26/26 trước khi thêm kiểm phân trang. Bộ cuối có 9 ca ShopServiceTest. Kiểm mua, hết Gold, giá thay đổi, ngừng bán, giới hạn, UUID trùng, tranh số dư, rollback, cách ly tài khoản, V003 và không thưởng khi replay. |
| `mvn -o -B -ntp -Dtest=DesktopTest#shopBuysWithEarnedGoldAcrossInventoryLedgerAndProfile test` | Bắt đầu với 140 Gold từ chiến thắng Adventure qua Engine/Service thật. Kiểm tìm bình hồi phục, mở hộp xác nhận, mua giá 100, sở hữu 1, sổ Gold hai dòng, Gold 40 ở hồ sơ và ẩn Shop ở chế độ khách. |
| `mvn -o -B -ntp -Dmaven.repo.local=<cache> clean test` và `clean package` | Cả hai đạt **106/106, 0 failure, 0 error, 0 skipped**. Bộ hồi quy 96 ca giữ nguyên, cộng 9 ca Service và 1 ca Swing. Build từ bản sao nguồn để giữ bản app-image 0.4.0. Có đối chiếu SHA-256 toàn bộ src và pom.xml với bản build. |
| Eclipse/m2e | Import Maven và FULL_BUILD trả M2E_IMPORT_OK. Có Main.class và ShopPanel.class. Lần đầu có marker trường GameService.database không còn dùng. Đã bỏ trường và chạy lại với workspace mới. |
| JAR smoke | `java -Dminefield.data=<thư-mục-tạm> -jar minefield-adventure.jar --check` in đủ bốn preset. Dùng JAR 0.4.0 tạo SQLite V003, dùng JAR thử mở cùng file rồi xác nhận V004, 23 bảng và 8 giá. Luồng Shop Swing cũng chạy lại từ JAR đã đóng gói. |
| Danh mục và bản chạy | scripts/check-file-index.ps1 khớp 92 file, hai bundle khớp bộ khóa Shop, MinefieldAdventure.exe ổn định vẫn là 0.4.0. |

Ca Swing từng bấm Shop trước khi worker điều hướng hoàn tất, sau đó gặp bấm Đăng xuất khi profile đang tải. Đã chờ đúng card chứa nhãn chế độ và nút được bật trước khi bấm. Hai lượt hồi quy cuối và smoke từ JAR đều qua. Log Maven, Surefire và Eclipse nằm trong `target/shop-8a1`. SHA-256 của JAR thử là `A1E24B493A4F7B61D760E016954473C6792AE2042FC2A00310AF1E2306082B6E`. Kiểm Swing bằng driver tự động trên máy Windows hiện tại. Tính năng dùng và trang bị nằm ở mốc 8A.2.

## Nghiệm thu 7B.2 · 0.4.0 · Windows 11, ngày 25/11/2026

| Hạng mục | Lệnh hoặc phép kiểm đã chạy | Kết quả |
|---|---|---|
| Đầu phiên | Git status, cây nguồn và file ẩn, manifest 7B.1, báo cáo Surefire cũ, VersionInfo EXE | 83 file nguồn, 5 layout thật, 68/68 ca trước nâng cấp, EXE 0.3.0. PATH máy dùng Java 15, Maven ngoài PATH. |
| Môi trường | java -version, mvn -version với JAVA_HOME tạm theo tiến trình | Eclipse 2022-12/Temurin 17.0.5, Maven 3.9.9 và cache sẵn có. |
| Luật và dữ liệu | `mvn -Dtest=AdventureTest test` | 45 ca, gồm 30 lượt tham số hóa. C1–C3, chuỗi WON và điều kiện 3★ đạt từng màn. C4 chứng nhận 20 màn. [Bảng đo C1–C4](level-design.md). |
| Hồi quy đầy đủ | `mvn -o -B -ntp -Dmaven.repo.local=<cache> clean test`, rồi `clean package` với cùng cache | **96 đạt, 0 failure, 0 error, 0 skipped ở mỗi lượt**. Có 45 Adventure, 7 Campaign, 8 Swing, 4 Database, 7 GameService, 4 AccountService, 7 Board, 3 GameRun, 4 Challenges, 7 Solver. Bản sao nguồn sạch để giữ bộ chạy trước. 48 file dưới src khớp SHA-256 với bản đã build. |
| Campaign và lưu trữ | CampaignTest, GameServiceTest | Hoàn thành 1–30 đúng tài khoản, đối chiếu từng ô giữa đường sau load, đạt 90/90, kỷ lục tốt nhất và UUID idempotent. Màn 29 giữ cờ, mìn nổ, HP, sương và đồng hồ ở trạng thái PAUSED, hết giờ sau resume. Mất lượt, bỏ cuộc, Replay và bản lưu thử giữ nguyên quyền. |
| Nâng cấp | DB mới, fixture V001 và V002 ở @TempDir, lỗi trigger giữa migration | 23 bảng V003. Giao dịch lỗi giữ user_version cũ và dữ liệu, lần sau nâng cấp thành công. Năm kỷ lục trial và snapshot được bảo toàn, không phát sinh sao chính thức. |
| DB phát hành thật | Sao chép fixture 0.2.0, 0.3.0. Dùng JAR 7B.1 tạo DB V002 khác có 4 ván thắng và 1 ván tạm dừng, sau đó dùng runtime và JAR mới đọc | 0.2.0 đăng nhập, đọc lại cờ Classic (8,8) và replay một lệnh. 0.3.0 đọc lại Adventure PAUSED một bước. Cả 5 archive 7B.1 bằng dữ liệu trước nâng cấp, slot màn 25 còn trong thư viện, tài khoản chính thức có 1 màn mở và 0 sao. |
| Eclipse/m2e | importProjects, FULL_BUILD, kiểm Java/Maven nature và class trên bản sao trong workspace tạm | M2E_IMPORT_OK, Main.class và Campaign$Completion.class tồn tại. Không có error marker. PowerShell từng coi SLF4J trên stderr là lỗi, chạy lại và đọc exit code của Eclipse thành công. |
| Swing | DesktopTest dùng component và key binding trong cửa sổ thật. Hai visit dùng hai JVM và Robot | Đi qua 30 màn, biển báo hoàn thành, 6→7 bằng nút kế, chơi lại, bản đồ 30/30 và resume/replay qua restart. Đã chạy cửa sổ ở 1366×768 và 1920×1080. Lần chạy FlatDarkLaf với runtime phát hành, Java2D ở 100%, tạo ảnh 1920×1080 của bản đồ và màn 30. Luồng Swing đi đường thắng ngắn nhất đạt 62/90, còn luồng Service kiểm đường ba sao đạt 90/90. |
| Phân phối | scripts/package-windows.ps1, kiểm VersionInfo, SHA-256 JAR và 6 lib, runtime/legal và licenses | EXE 0.4.0. Hash JAR rời và JAR nhúng `C80EBCF3BEFF43B3B1090E012C330CFC76C6CD72B726E4E88EB3F694D71F4B1A`. Runtime trong app-image chạy validator 30 màn và cả hai kịch bản Swing Adventure. |
| Launcher thật | Chạy MinefieldAdventure.exe với DB tạm, driver kiểm thử cửa sổ bên ngoài bản phân phối | Đăng ký, đăng nhập qua form, chọn Adventure, đọc 5 × 6 tên qua danh sách, xác minh màn 1 mở và vào Creek trail. Thoát 0. Driver lần đầu dùng ZIP có dấu phân cách Windows trong MANIFEST, sau đó dò nhầm combobox khi hồ sơ vừa đăng nhập. Dùng jar.exe và chờ đúng nhãn Mode đã giải quyết. |
| Bàn giao | JAR --check và EXE --check ngay trong target, DB thử riêng. scripts/check-file-index.ps1 | In bốn preset, EXE tạo DB và thoát 0, hai danh mục khớp 87 file. Bản 0.3.0 còn tại target/app-image/MinefieldAdventure-0.3.0. |

Các log Maven, báo cáo Surefire, log m2e và danh sách tiếng Anh đọc từ cửa sổ EXE nằm ở `target/verification-0.4.0`. Kiểm thử diễn ra trên máy Windows hiện tại. Chưa có thử nghiệm độ khó với người chơi hoặc thử trên máy Windows sạch.

## Khảo sát môi trường ngày 25/11/2026

- Get-ChildItem -Force và rg --files --hidden chỉ thấy MASTER_PROMPT.md. git status báo chưa phải repository. Không có mã cũ cần chuyển đổi.
- java -version và javac -version trên PATH trả 15.0.1; mvn và jpackage không trên PATH. Tìm thấy javac và jpackage 17.0.5 trong Eclipse 2022-12, m2e đã cài. Maven 3.9.9 từ Apache Maven Central chạy với JVM 17.0.5 khi đặt JAVA_HOME cục bộ cho tiến trình.
- Đối chiếu API GitHub với README và cây file: 6/6 nguồn chỉ định có commit xác định, gồm hai nguồn ban đầu web cache không trả trang. URL bản quốc tế itiel.me/play không lấy được qua web cache; đối chiếu trang chính thức bản tiếng Tây Ban Nha và trang giới thiệu. Không thực thi EXE/JAR của bên thứ ba.
- Giai đoạn 1 kiểm tra tài liệu, chưa có sản phẩm Java ở mốc này. Kiểm thử triển khai ghi riêng bên dưới.

## Kết quả chạy ngày 25/11/2026

Máy thử Windows 11 x64, javac 17.0.5, JVM Eclipse Adoptium 17.0.5+8, Maven 3.9.9. Phiên bản FlatLaf 3.5.4, SQLite JDBC 3.46.1.0 và JUnit 5.11.0 đã nạp thành công. Các lệnh Maven có -B -ntp, cache riêng và -o sau khi đã tải đủ phụ thuộc. Giai đoạn nền tảng biên dịch release 17 thành công. Tích hợp engine/DB đạt 11 test. Bản tài khoản đạt 16 test, thêm ca Custom tiếng Việt thành 17, thêm luồng tài khoản qua form thành 18.

| Bộ test / số ca đạt | Input và kết quả quan sát |
|---|---|
| BoardTest / 7 | countCluesAndFloodMatchIndependentOracleAcrossSeeds so đúng 10 mìn/81 ô, clue và BFS ở 36 seed rồi thắng không cần cờ. validateConfigAndPublicBounds chặn kích thước/mìn/tọa độ sai. denseAndSparseBoardsTerminateWithSafeStart đạt cho 2×2/3 và 60×60/1. flagsProtectCellsIncludingDuringFirstFlood chặn mở cờ, chuyển nghi vấn, bỏ qua thao tác lặp. chordChecksCountAndIncorrectFlagsCanLose kiểm thiếu cờ, đúng cờ và nổ do cờ sai. sameSeedAndFirstCellRecreateEveryMine đối chiếu toàn layout. clockStopsWhilePausedAndAfterAbandon cho 52 ms như dự kiến. |
| DatabaseTest / 4 | initializesOnceAndPreservesData thấy 23 bảng, 7 mode, 4 preset, user_version=1, account vẫn còn sau lần hai. refusesFutureVersionAndRollsBackPartialMigration giữ nguyên bản ghi sentinel sau lỗi/conflict, không thay version 25. concurrentFirstLaunchSerializesMigration cho hai kết nối khởi tạo cùng DB thành công. keysLedgerAndRankConstraintsAreEnforced chặn FK sai, Gold/kho âm, equip kho 0, claim trùng, nâng eligibility đã mất. |
| AccountServiceTest / 4 | bootstrapIsAtomicAndPlayersCannotRequestAnotherAdmin cho đúng một ADMIN trong hai yêu cầu. accountCredentialsAndAvatarSurviveRestart chặn tên trùng, xử lý đúng mật khẩu cũ/mới, logout và đọc lại avatar/name. lockedAccountsAndForeignSessionsCannotWrite từ chối phiên khóa, phiên từ service khác và khách. digestsUseDifferentSaltsAndValidateInputs xác nhận hai digest khác nhau và chặn thông tin không hợp lệ. |
| DesktopTest / 3 | guestCanPlayPauseRestartAndReturnHomeWithoutPersisting dùng JFrame thật, cờ qua bàn phím, mở bằng chuột, chơi lại/bàn mới, quay về account, game_sessions vẫn trống. customSeedAndVietnameseKeyboardControlsWork đi qua form Custom, seed 42, phím điều hướng/mở, xác nhận ngôn ngữ Việt, xuất ảnh thật. playerCanRegisterSignInEditProfileAndLogOutThroughForms đăng ký, đăng nhập, lưu tên hiển thị mới và đăng xuất qua SwingWorker. |

- Lệnh cuối mvn clean test và mvn clean package đều BUILD SUCCESS, Tests run 18, Failures 0, Errors 0, Skipped 0. Báo cáo Surefire ở target/surefire-reports. GUI được điều khiển tự động trên desktop thật; đã xem ảnh kết xuất của cửa sổ, chưa có buổi chơi thử dài bởi người dùng.
- Đã chạy Eclipse 4.26/m2e 2.0.5 bằng eclipsec.exe, plug-in kiểm thử tạm gọi IProjectConfigurationManager.importProjects trên bản sao sạch của pom.xml/src, sau đó full build trong workspace tạm. Kiểm cả Java nature, Maven nature, problem markers và target/classes/com/minefield/Main.class. Kết quả cuối M2E_IMPORT_OK minefield-adventure 1 Main.class. Chưa thao tác thủ công wizard trên workspace của người dùng.
- scripts/build.ps1 và scripts/run.ps1 --check chạy từ ngoài thư mục dự án hai lần với dữ liệu tạm. Mỗi lần JAR trả SQLite OK cùng BEGINNER, INTERMEDIATE, EXPERT, MASTER. jpackage 17 tạo app-image thực tế. Launcher EXE --check tạo DB ở thư mục dành riêng; chạy EXE không tham số đã thấy tiêu đề Minefield Adventure, đóng cửa sổ bình thường. Kiểm đủ runtime/legal và app/licenses/SLF4J-LICENSE.txt.
- scripts/check-file-index.ps1 xác nhận **49 file** khớp trong cả hai tài liệu. Đã đối chiếu 23 CREATE TABLE, 131 khai báo cột/ràng buộc với dictionary, kiểm toàn bộ link Markdown nội bộ và 62 khóa dịch của mỗi locale.

## Lỗi đã tìm và xử lý

| Hiện tượng | Cách xử lý và xác minh |
|---|---|
| BoardCanvas.move(int,int) trùng phương thức Component, không biên dịch do mức truy cập | Đổi thành moveCursor, Maven clean test đạt. |
| Giao diện yêu cầu tiếng Việt nhưng hiển thị tiếng Anh trên Windows locale en_US; nút pause ở ảnh đầu bị co | Main.messages dùng ResourceBundle không fallback sang locale hệ điều hành; đặt nhãn trước khi layout, căn giữa mặt vẽ. Test kiểm trực tiếp chuỗi “Trang chủ”, ảnh docs/gameplay.png đã được xem lại. |
| CHECK của trang bị có thể chặn hàng tồn kho bằng 0 dù slot NULL | Cho phép slot NULL, test kho 0 vẫn không thể trang bị; số âm bị chặn. Chỉnh V001 trước khi phát hành và chỉ trên DB tạm. |
| Môi trường mặc định sai Java, không có Maven trên PATH; Windows chặn script | JAVA_HOME/PATH giới hạn trong tiến trình test; tải Maven chính thức vào thư mục tạm; chạy script cục bộ với RemoteSigned theo tiến trình. Không sửa policy Windows chung. |
| Probe Eclipse thử chữ ký đọc model không đúng bản cài, sau import có warning serialVersionUID | Dùng readModel(InputStream), khai báo UID cho các lớp Swing/exception; Eclipse full build lại thành công. |
| Smoke launcher dò nhầm PID cha của jpackage | Đối chiếu đường dẫn exe và PID con có JFrame thật. Chạy lại end-to-end, mở và đóng được đúng cửa sổ. |

Ở mốc giai đoạn 4, các ca T04–T10 cho nghiệp vụ chưa triển khai, kiểm tra âm thanh, đổi theme, nạp bản cũ từ bản phát hành thật, khả năng phục hồi trong sự cố nguồn điện và kiểm thử trên Windows sạch còn mở. Các test ràng buộc SQL không thay cho kiểm thử nghiệp vụ cửa hàng hoặc thưởng.

## Giai đoạn 5

Baseline 18/18 đạt. Java 17.0.5, Maven 3.9.9. clean test đạt 25/25, gồm snapshot, replay từng bước, hai nhánh undo, revision tranh chấp, rollback khi INSERT move bị lỗi, dữ liệu hỏng, khóa tài khoản, ngăn đọc chéo và lưu–đóng–mở lại qua hai JFrame đăng nhập. DB dùng @TempDir. Không thay đổi migration V001.

## Giai đoạn 6 — bản 0.2.0, Windows x64

| Bộ kiểm thử | Đạt | Phạm vi |
|---|---:|---|
| DatabaseTest | 4 | Migration, FK, dữ liệu sau khi mở lại, rollback và cạnh tranh. |
| BoardTest | 7 | BFS, bố trí, clue, cờ/chord, đồng hồ và biên. |
| GameRunTest | 3 | Snapshot, replay từng bước, undo/redo có giới hạn, nhánh và mất hạng. |
| AccountServiceTest | 4 | Xác thực, khóa tài khoản, bootstrap và hồ sơ. |
| GameServiceTest | 5 | Slot, owner, revision, rollback, journal lỗi, Daily cạnh tranh, streak và ván thi gián đoạn. |
| SolverTest | 7 | Basic/Subset/CSP, mâu thuẫn, ngân sách/hủy và so từng xác suất với oracle trên 90 ảnh nhỏ. |
| ChallengesTest | 4 | Chứng nhận 8 seed, ứng viên mơ hồ bị loại, timer thắng/thua, giao ngày Việt Nam và Training. |
| DesktopTest | 6 | Swing thật VI/EN, tài khoản, Classic/Custom, hai JVM tiếp tục bàn có cờ, Training tự giải, ba mode thi và Replay. |
| **Tổng** | **40** | **0 failure, 0 error, 0 skipped.** |

- Mốc 5: `mvn -o -B -ntp clean test` và `clean package` đạt 25/25. Bản sao nguồn được import/build trên m2e. Tới mốc 6, ca phục hồi desktop đã dùng hai JVM độc lập thực thi Main và cùng thư mục dữ liệu tạm.
- Mốc 6: `mvn -o -B -ntp "-Dminefield.screenDir=$((Get-Location).Path)/docs" clean test` và `scripts/build.ps1` (Maven clean package). Java 17.0.5, Maven 3.9.9, biên dịch 22 lớp nguồn và 8 file test. Ba ảnh Swing thật ở [hướng dẫn sử dụng](user-guide.md).
- `scripts/package-windows.ps1` tạo app-image 0.2.0. Thử JAR hai lần ở thư mục ngoài dự án, dùng DB tạm. Mở/đóng JFrame bằng launcher EXE, kiểm hash JAR và sáu thư viện. Chạy sáu kịch bản Swing bằng runtime và JAR trong app-image. Ca lưu/đóng/mở lại đi qua hai tiến trình riêng.
- Eclipse 2022-12 với m2e 2.0.5 import bản sao nguồn làm Existing Maven Project, full build tạo Main.class. JavaCodeFormatter CLI ban đầu đọc sai mã tiếng Việt theo charset Windows. Đã khôi phục nguồn UTF-8, chạy formatter với `-Dfile.encoding=UTF-8`, so từng ký tự ngoài ASCII rồi build lại. Khi xem ảnh phát hiện dòng hướng dẫn Training bị cắt, đã căn trái và tách hàng tùy chọn.
- Kiểm thử dùng DB tạm, không tác động dữ liệu mặc định. Chưa kiểm trên máy Windows sạch hoặc tất cả cấu hình DPI. Ngân sách No Guess có thể từ chối yêu cầu hợp lệ trên bàn khó. Daily chịu ảnh hưởng đồng hồ offline.

Đối chiếu hiện vật cuối: SHA-256 của cả target/minefield-adventure.jar và JAR trong app-image là `FB069A37F312F51C3D39552D08E7BED64EF89ACC685F6D84C6938BCE494A5680`. Sáu thư viện khớp từng hash. Probe dùng runtime đóng gói báo `PACKAGED_GUI_TOTAL 6`. Probe Eclipse báo `M2E_IMPORT_OK minefield-adventure 1 Main.class`. Chạy riêng JAR của bản sao mốc 5 hai lần từ một thư mục ngoài dự án đều trả đủ bốn preset. Script check-file-index xác nhận README và docs/file-index cùng liệt kê 67 file.

## Mốc 7A — kiểm chứng 0.3.0

Máy Windows 11, JDK Eclipse 17.0.5, Maven 3.9.9, cache Maven offline. PATH mặc định dùng Java 15.0.1. Lệnh dưới đây dùng JAVA_HOME/PATH trong tiến trình thử và `-Dmaven.repo.local` trỏ cache đã có. Tất cả ca JDBC dùng SQLite tạm.

| Chương và màn | Cấp 1/2/3 | Lời giải an toàn ngắn nhất | Số trạng thái BFS cấp 3 | Cấp 4 theo quan sát |
|---|---|---:|---:|---|
| Rừng khởi đầu · Lối mòn ven suối | VALID | 6 bước | 49 | VALID, 6 bước |
| Mỏ khoáng sản · Đường hầm thạch anh | VALID | 15 bước | 71 | VALID, 35 bước |
| Sa mạc cổ đại · Hai cổng cát | VALID | 14 bước | 138 | INCONCLUSIVE |
| Vùng đất băng giá · Đèo sương trắng | VALID | 10 bước | 40 | VALID, 10 bước |
| Thành trì dung nham · Hầm tro đỏ | VALID | 14 bước | 281 | INCONCLUSIVE |

- Baseline `mvn -o -B -ntp test` trên 0.2.0 đạt 40/40. Danh mục ban đầu khớp 67 file. Dữ liệu schema và các JAR đã đối chiếu trong workspace.
- `mvn "-Dtest=AdventureTest" test` đạt 20/20 sau khi sửa hành lang dung nham. Có ca INVALID khi lối an toàn bị chặn và INCONCLUSIVE khi cạn ngân sách hoặc hủy. Phát lại từng chứng cứ vào engine đến WON, so trạng thái round-trip Gson.
- `GameServiceTest` đạt 7 ca, gồm dữ liệu Adventure/Classic song song, mìn, HP, chìa, cửa, báu, cờ trong journal, tạm dừng, owner/lock, stale writer, rollback và định dạng đã lưu. Đếm trực tiếp bảng transactions, reward_claims, user_level_progress và số dư Gold/XP trước khi kết luận replay không trao thưởng.
- `DesktopTest` đạt 8 ca. Hai ca mới dùng UI thật. Một ca đi từ chọn từng chương qua Key Bindings đến thắng ở cả năm màn, có ảnh chương băng. Một ca bấm phím D bằng Robot, pause/lưu và đóng Main, chạy JVM khác để tiếp tục rồi xem từng bước replay. Các thao tác được tự động hóa. Ảnh Swing được kiểm tra trực quan ở màn Băng.
- Sửa lỗi cấu hình dung nham khi validator tìm ra khóa bị ngăn khỏi cửa, sửa import Action trùng với Swing, sửa điều kiện chờ trang chủ/màn chọn trong ca GUI. Lần đầu m2e báo hai marker cảnh báo. Đã bỏ import thừa và đặt serialVersionUID cho Action. Lần import cuối trong workspace mới báo `M2E_IMPORT_OK minefield-adventure 1 Main.class`, có LevelValidator.class và không có marker được báo.
- `mvn -o -B -ntp clean test` đạt **64/64**, gồm 40 ca hồi quy và 24 ca mới. Không có failure, error hay skipped. Sáu chế độ trước vẫn có kiểm thử qua các tầng tương ứng.

### Đối chiếu hiện vật Windows 0.3.0

- `mvn -o -B -ntp clean package` chạy lại 64 ca, 0 failure, 0 error, 0 skipped rồi tạo target/minefield-adventure.jar và target/lib. `scripts/package-windows.ps1` tạo target/app-image/MinefieldAdventure/MinefieldAdventure.exe. Product/FileVersion và cấu hình jpackage là 0.3.0. SHA-256 của JAR build và JAR nhúng cùng bằng `5A64AFC50F67EFB6F7A5179147CB4F8DBADED72DC5528DBD58694513280792A7`, cả sáu thư viện khớp từng hash. App chứa THIRD_PARTY_NOTICES.md, licenses/Apache-2.0.txt, licenses/SLF4J-LICENSE.txt và runtime/legal.
- Chạy JAR với `--check` từ thư mục tạm cho đủ bốn preset. Trước clean, tạo SQLite tạm bằng JAR trong app-image 0.2.0, đăng ký tài khoản, lưu ván Classic sau khi đặt cờ. Dùng JAR/runtime mới trên cùng file: đăng nhập đúng chủ, resume thấy cờ cũ và replay có đúng một hành động. Schema vẫn user_version=1. Các DB của người chơi không được dùng làm fixture.
- Chạy validator cấp 3 qua classpath chỉ trỏ tới sản phẩm và lib trong app-image, thu được lần lượt 6/15/14/10/14 bước. Chạy lại hai kịch bản desktop Adventure với mã sản phẩm từ chính JAR và runtime trong bundle. Cả năm ván thắng qua Swing, hai JVM đóng/mở lại và replay đều đạt. Test driver/JUnit ở ngoài bản phân phối.
- EXE `--check` tạo DB tạm riêng và trả mã 0. Lần dò cửa sổ đầu chỉ xét PID launcher nên không tìm thấy JFrame. Kiểm lại cây tiến trình đúng của launcher, tìm thấy cửa sổ “Minefield Adventure” ở PID con, gửi lệnh đóng và launcher thoát 0.
- `scripts/check-file-index.ps1` xác nhận README và docs/file-index khớp đủ 77 file. Phạm vi thử GUI và app-image là máy Windows 11 hiện tại. Chưa kiểm máy Windows sạch hoặc toàn bộ mức DPI.

## Giai đoạn 7B.1 — 0.3.1-SNAPSHOT

Windows, JDK 17.0.5 đi kèm Eclipse, Maven 3.9.9 offline. DatabaseTest và GameServiceTest đạt 11/11; hai kịch bản Adventure desktop qua Swing đạt 2/2; CampaignTest đạt 4/4. Clean test và clean package ở bản sao nguồn tạm đều đạt **68/68, 0 failure, 0 error, 0 skipped**. Bao gồm đủ 64 ca hồi quy đã điều chỉnh fixture cho V002/Campaign. Đã thử bốn mức sao 0–3, owner, retry, rollback sau cập nhật phiên, kỷ lục xấu hơn, mở lại tiến trình, DB V001 có ván Adventure legacy và năm chương chơi được theo tuyến thử. Không chạy thử trực quan trên máy Windows khác.

JAR ở target/campaign-7b1 chạy --check bằng Java 17 với DB tạm, trả đủ bốn preset. Bản EXE 0.3.0 nằm trong target/app-image. Lần đầu probe m2e chưa thấy Main.class sau import. Lặp lại trên cấu hình và workspace Eclipse riêng đã trả M2E_IMPORT_OK, tìm thấy Main.class và CampaignPanel.class. Script kiểm cả hai danh mục nguồn ở workspace.
## 10B.2.8 · Hồ sơ ứng viên RC4

Bộ chuyển máy `target/10b2.8-rc4-windows-test` được so SHA-256 và danh sách mục trong ZIP với RC4, JDK đã ghim và các file đã chọn. Các khối PowerShell trong hướng dẫn qua kiểm cú pháp. Đây là kiểm gói bàn giao, chưa có kết quả chạy trên máy thứ hai. [Checklist gửi lại](windows-clean-test-guide.md).

Ngày 03/12/2026 trên Windows x64, Temurin 17.0.21.1+2 và Maven 3.9.11. Dùng Maven offline với kho `.cache/11a5a-maven`, thư mục tạm trong workspace và thư mục build riêng cho từng suite. Tách `argLine` khỏi môi trường của JVM con để tiền tố `JAVA_TOOL_OPTIONS` không đi vào kênh kết quả của test subprocess.

| Nhóm | Kết quả và bằng chứng |
|---|---|
| Maven và Swing | `clean test` đạt 230/230, gồm 27 ca Desktop và ca Replay cả ba dạng archive cũ. Hai lượt đầu để lộ oracle Campaign bấm bản đồ khi retry chưa thay panel. Đợi panel mới cùng tên màn rồi cả suite đạt. `.cache/10b28/clean-test-verified.log`. |
| MySQL integration | Profile `-Pmysql-it test` đạt 107, lỗi 0, điều kiện bỏ qua 6. Nhánh chờ Home Resume được đồng bộ trước khi giữ khóa. Oracle kỷ lục sao chấp nhận hai ván cùng layout cũ khi chúng cùng số sao và có thể trùng thời điểm kết thúc. Hai ca import được chạy riêng trên fixture 33318 mới và staging MATCHED chỉ đọc, đạt 2/2. `mysql-it-final.log`, `import-it.log`. |
| MySQL release | JAR trả READY với CA/SAN hợp lệ và từ chối CA sai. Script thử quyền runtime thiếu và recovery thừa, rồi phục hồi 54/29 dòng và xác nhận READY. Fixture mới đạt 5/5 ca bootstrap, quyền, TLS và ACL cùng 1/1 ca GameFrame/restore. Hai JVM tạo đúng một Admin. Test ACL kiểm đích do owner Windows sở hữu và từ chối principal khác. Lần phối hợp đầu dùng bootstrap cũ ghi PLAYER vào candidate, nên restore từ chối candidate khác seed. Phép kiểm đăng ký và đổi mật khẩu ở candidate được chuyển sang sau cutover của ca Swing. `grants-rc4.log`, `bootstrap-rc4.log`, `swing-rc4-verified.log`. |
| Archive v4 | Ca GameFrame dùng grant phát hành, đọc file v4 bằng codec 0.8.0 và xác nhận codec từ chối. Cắt archive Backup ở fixture rồi gọi Restore, kiểm generation 0 và Replay nguồn giữ nguyên. Archive hợp lệ cho generation 1, phiên cũ bị thu hồi và lần mở mới khớp Gold, HP, dữ liệu Save/Load, Replay, revision và receipt. Legacy v1–v3 được serialize riêng và replay lại trong `AdventureTest`. |
| MySQL legacy | 3/3 đạt trên fixture loopback 33532 mới. `MySqlBackupArchiveIT` kiểm lỗi trước/sau COMMIT và trước/sau đổi route, lease cạnh tranh và thu hồi phiên. Hai ca `MySqlDeploymentAccountsIT` kiểm quyền SQL hạn chế, trigger, dashboard và restore qua danh tính được cấp riêng. Oracle lỗi sau activate dùng lại route generation 0 đã xác minh vì B-05 chặn tự dựng route trên catalog đã có dấu restore. Lượt cuối dùng snapshot đã kiểm hash trong bộ bàn giao, từ chối seed sai trước khi mở MySQL. Script dừng 33532 và 3306 tiếp tục lắng nghe. `legacy-accept-final.log`, `legacy-reject-seed.log`. |
| Eclipse/m2e | Import và full build bản sao nguồn trong workspace riêng của Eclipse 2022-12 bằng JDK đã ghim. Probe m2e báo `M2E_IMPORT_OK minefield-adventure 1 Main.class` và 14 marker warning, 0 marker error. `eclipse.log`. |
| Build và smoke | `clean package -DskipTests` sau chốt mã chính rồi jpackage vào `target/10b2.8-rc4`. Hai bố cục có cùng JAR, tám lib, licenses và notices. JAR có 19 WAV, 16 PNG/ICO và không có file cấu hình bí mật, DB hoặc kho chứng chỉ. ZIP JDK thiếu/sai bị từ chối trước tạo đích. RC3 thiếu `java.naming`, tái hiện `NamingException` khi chạy với các module của RC3. RC4 bổ sung module, EXE trả mã 0 khi READY và 1 khi CA sai. `jcmd` xác nhận GameFrame thực sự được tạo trong JVM EXE 17.0.21.1+2; JAR cũng tạo GameFrame từ working directory khác. |
| SHA-256 | 434 file 0.8.0 và sáu đầu vào được bảo vệ, gồm POM, V001 và dữ liệu checksum, khớp baseline. Manifest RC4 gồm 185 file lưu tại `.cache/10b28/rc4-sha256.txt`. Danh mục nguồn README và file-index khớp 317 file. |

Probe Java Sound trên máy hiện tại dùng JAR RC4 và tập module app-image. Mixer có hardware gain. Menu lặp qua 130.528 frame, Adventure lặp qua 116.416 frame. Chuyển sang bàn thường đóng clip Menu. Probe kiểm master và nhạc nền giảm gain, tắt nhạc vẫn phát cue, hiệu ứng 0 tắt cue trong khi nhạc chạy, mute tắt cả hai và shutdown đóng line. `.cache/10b28/audio-accept-device.log`. Biên bản nghe và thao tác trên Windows sạch vẫn đang chờ. [Checklist Windows sạch](handoff-10b2-to-10b3.md)

Nguồn Connector/J tải từ Oracle có JAR trùng SHA-256 với RC4. Nguồn OpenJDK khớp SHA-256 Adoptium và script build khớp `BUILD_SOURCE`. Bộ nguồn kèm license và manifest tại `target/10b2.8-corresponding-source`. [Hồ sơ nguồn](rc4-source-distribution.md)

