# Kiểm toán gameplay và nghiệp vụ 10B.1c · MySQL 0.8.0

## C1 · Board, Solver và chứng nhận No Guess

| Hợp đồng | Đường gọi và phép phân biệt |
|---|---|
| BoardConfig → generate → openArea/chord | Kích thước 2–60 mỗi chiều, 1 ≤ mines < N. Lượt mở hợp lệ đầu tiên lấy mẫu không hoàn lại bằng seed; dành vùng 3×3 nếu đủ chỗ, nếu không giữ ô đầu. Clue chỉ tăng cho hàng xóm trong biên. BFS đánh dấu lúc đưa vào deque, bỏ ô cờ. Chord yêu cầu số cờ khớp clue dương, cờ sai vẫn có thể gây LOST. WON khi opened = N−mines, không cần đủ cờ. BoardTest cũ có góc/cạnh/giữa, board dày, 60×60 và đồng hồ kiểm soát. |
| Board.observe → Solver.analyze | Observation sao chép mảng chỉ gồm clue mở, cờ và ô che cùng kích thước/tổng mìn. Cờ vẫn là biến chưa biết. Basic xét tổng bằng 0/kích thước, Subset lấy hiệu hai tập bao hàm; CSP tách thành phần, DFS cắt nhánh và cân số nghiệm bằng số mìn toàn bàn, kể cả tổ hợp ngoài biên. Tử số bằng 0/mẫu số mới tạo proof; ESTIMATE có proof=-1. SolverTest so với liệt kê độc lập trên 90 mẫu nhỏ, có mâu thuẫn, sai cờ, giới hạn, hủy. Đây là kết quả lịch sử. |
| Auto và No Guess | SolverPanel.analyze chụp Observation, chạy worker, kiểm worker/run/revision trước áp kết quả; đoán cần Training và tùy chọn cho phép. HINT đi vào journal. Có nút dừng, hủy và bốn độ trễ. Challenges.generate dùng seed để sinh ứng viên; verify chỉ chọn lượt theo proof trên Observation, tiến tới WON. Mỗi bước tối đa 19 biến/thành phần, 100.000 node, 350 ms; UI thử tối đa 100 ứng viên trong 3 giây. Interactive Solver dùng 22/350.000/1.200 ms. Hết giới hạn hoặc không tiến triển không cấp chứng nhận. Xem C-01 cho việc lưu kết quả hậu kiểm. |

C1 không thấy đường đưa layout/seed vào phép suy luận. GameRun lưu layout cho phát lại, riêng phép xác nhận No Guess dùng Board.observe. [Thuật toán](algorithms.md) · [Độ bao phủ A4](final-audit-test-coverage.md).

## C2 · Chế độ, vòng đời ván và kết quả

| Mode | Điều kiện bắt đầu, lượt chơi và kết quả |
|---|---|
| Classic | Bốn preset từ DifficultyDao; Board sinh sau OPEN. Được chơi khách; guest không có writer. HINT tạo lý do HELP, chơi lại cùng bố trí tạo KNOWN_BOARD. |
| Custom | Spinner, seed, safeArea và questionMarks → BoardConfig. Kể cả bàn dày vẫn giữ ô đầu an toàn. Undo/Redo miễn phí, PRACTICE ngay khi tạo. |
| No Guess | Chốt first trước generate; worker chỉ bàn giao ứng viên verify đến WON và mở đúng first. Xem C-01 về hậu kiểm. |
| Time Attack | Tự mở giữa bàn, 90/240/420/600 giây, cảnh báo 10 giây. GameRun.execute xét hạn trước lệnh; EXPIRE chốt elapsed bằng limit. Timed competition chặn pause, Undo và HINT. |
| Daily | SHA-256 ngày Việt Nam + cấu hình/version, seed và ô giữa cố định. Service dùng cấu hình đã lưu; chỉ một official, lượt sau có DAILY_PRACTICE. Hai mode thi không có slot và load từ chối; recoverInterrupted kết thúc lượt thi bỏ dở. |
| Training | Lesson có bàn đã soạn và chỉ dẫn mở/cờ/chord, hoặc bàn ngẫu nhiên. Hỗ trợ bước, xác suất, Auto, chọn đoán, Undo. Không xếp hạng. |
| Adventure | Engine theo lượt và tài sản riêng, không đi qua GameRun.Header bàn. Xem C3. |

**Lưu và phát lại.** GameRun.execute ghi thời gian tương đối, before/after, snapshot lượt sinh, giữ tối đa 80 memento mỗi ngăn. OPEN/MARK/CHORD mới xóa nhánh redo. GameRun.restore dựng journal trên đồng hồ ảo, so snapshot đích và khôi phục undo/redo; snapshot đầu giữ layout thực để đọc ván cũ. GameDao kiểm version, owner, revision, seq, slot và tiền tố đã ghi. Writer kiểm restore trước khi ghi MySQL. GameRun.Replay.seek không nhận Service. LibraryPanel.playback chạy 0,5/1/2/4×, điều hướng từng bước và dùng worker nếu chi phí seek hơn 32 bước. Các hoạt động đọc lại không tạo receipt thưởng. C-02 ghi ngoại lệ về khả năng lưu tiếp sau Undo. Lọc History giữ A-06; trình phát Adventure giữ A-05.

## C3 · Adventure, Campaign và vật phẩm

Campaign.loadRoute kiểm slot liên tiếp 1–30, sáu màn mỗi world và dùng hết 30 level ID. AdventureLevel.check kiểm kích thước/terrain, một spawn/exit, số chìa/cửa/báu tối đa 63, HP/damage, mục tiêu và version. AdventureMap.enter chỉ đi bốn hướng, xét tường, biên và số chìa còn giữ; mask ngăn nhặt lại. ADV dùng GameService.startAdventure kiểm layout active và unlocked. CampaignDao.finish xác định first-win theo level_key, mở màn kế khi thắng lần đầu, chốt phiên bản qua level_id. Sao thứ ba đòi đồng thời sao thứ hai và tiêu chí cuối trên cùng lượt WON. Kỷ lục thời gian/lượt theo phiên bản; lưu sao tốt nhất theo màn logic. Bằng chứng lịch sử gồm chứng chỉ đường thắng cho từng màn trong AdventureTest, CampaignTest và ca MySQL 30 màn đạt 90 sao.

| Tình huống | Quyết định của Engine/Validator |
|---|---|
| Đặt cờ, di chuyển, sát thương | FLAG cạnh người chơi, MOVE chặn ô có cờ. Mìn chỉ kích hoạt lần đầu, trừ HP hoặc tiêu khiên. Thứ tự kết thúc sau bước là hết HP, đạt mục tiêu gồm EXIT, rồi hết lượt. advance xử lý hết giờ trước hành động; tạm dừng không tăng đồng hồ. |
| Tầng chứng minh | LevelValidator.search cấp 1 kiểm cấu trúc; cấp 2 tiếp cận từng mục tiêu qua đường tránh mìn; cấp 3 BFS trạng thái (vị trí, chìa, cửa, báu), xét giới hạn lượt và mục tiêu chung. Thời gian mô phỏng bằng 0 nên đường vật lý không đo tốc độ người chơi. Cấp 4 chỉ cấp inferred khi Engine đi đến WON bằng dữ liệu observe; hết budget hoặc chưa suy được trả INCONCLUSIVE. AdventureAdminService.validate phát lại đường ba sao ở nhịp 1 giây/bước và chặn publish nếu thiếu chứng cứ cần cho nhãn No Guess. Không kết luận 30/30 màn đều giải được bằng quan sát. |
| Tám vật phẩm | Khiên chặn một lần, Heal +1 dưới max HP, Detector tìm mìn chưa kích hoạt/dò, Lantern chỉ mở ô an toàn hợp lệ kề bên, Extra Time +30 giây trước hạn, Undo trả memento bước/flag gần nhất. Hai trang trí là outfit-ranger và theme-dusk. Khiên đã mất, receipt, lượt tiêu hao, thời gian thêm và lịch sử tài sản không được Undo hoàn lại. canRequest/useItem kiểm trạng thái, mục tiêu và event, ghi kho qua writer sau xác minh. Đây là cơ chế vật phẩm, không tham gia proof của Solver. |
| Khôi phục và Replay | AdventureEngine.restore phát lại action, effect, thời gian và item payload, so toàn snapshot; writer giữ level version lúc mở ván. Nút/lệnh thiếu của Replay Adventure giữ A-05. Thông số effect cố định thay vì theo catalog giữ A-08. Kiểm soát/zoom tùy chỉnh vẫn theo A-09. Không cộng lại các ID này. |

[Kiểm chứng theo từng màn](level-design.md) · [Engine và định dạng](adventure-engine.md) · [Các oracle lịch sử](final-audit-test-coverage.md).

## C4 · Economy và Progression

ShopService.buy nhận 1–99 đơn vị, đối chiếu đơn giá, số dư, quyền sở hữu, giới hạn trang trí và khóa UUID/payload. Giá gốc của shield/heal/detector/lantern/clock/undo là 150/100/200/120/180/250 Gold; outfit và theme 500/750. Kết quả hợp lệ cho 60 Gold Classic, 80 No Guess/Time Attack, 120 Daily official; Campaign 80 lần đầu + 20 cho mỗi sao tốt nhất tăng thêm. ProgressionDao.recordResult xét status, mode, official_attempt và rank_eligible trước khi ghi progression_at; thua có thể ngắt chuỗi nhưng không có XP thắng. Replay, slot cũ, Undo/Redo không thay receipt. Các điều kiện ghi nhiều bảng đã kiểm tại B3.

Ngưỡng vào cấp L là 50×L×(L−1). Biên cấp 2 là 100, cấp 50 là 122.500; vẫn giữ XP sau trần. ProgressionService.boardXp dùng bảng theo mode/preset trong xp.properties. Campaign +100 XP lần đầu, +25/sao tăng thêm, +150/chương và +350 hoàn thành tuyến; 30×100 + 90×25 + 5×150 + 350 = 6.350. Profile hiển thị level dẫn xuất từ XP.

ensurePeriod gán tối đa ba mẫu active mỗi kỳ theo danh sách đã sắp, ngày Việt Nam và tuần bắt đầu thứ Hai. updateMissions chỉ tăng tiến trình OPEN, tính sự kiện trong [đầu kỳ, đầu kỳ sau); nếu đồng hồ lùi về trước kỳ mới nhất thì không mở lại kỳ cũ. Rule của nhiệm vụ lưu lúc gán; thành tích lưu rule khi đạt. COMPLETE giữ quyền claim sau hết kỳ, unique key theo người + mã + kỳ; quyền đã mở tồn tại cả khi tắt mẫu. Hai điều kiện SPEED phân biệt speed-30 dưới 30 giây, các mốc khác cho phép bằng ngưỡng.

### Đối chiếu seed V001 với điều kiện đánh giá

Số trong ngoặc là target. Nhóm achievements đọc từ achievementMetrics/evaluate; missions đọc từ missionMetrics/updateMissions. Đây là danh mục điều kiện, không phải 68 kết quả mở khóa. Các assertion lịch sử đã chỉ tên classic-1, wins-1, speed-30, expert, daily-streak, streak-10, logic-1, nhóm chapter/campaign và tài sản. Một số phép kiểm cũ đặt trước XP hoặc kho nên không dùng làm chứng cứ toàn hành trình. Phép kiểm riêng C6 ghi các ID thực đạt.

| Bảng và metric | Mã (ngưỡng) |
|---|---|
| achievements/CHAPTERS | chapter-1 (1), chapter-2 (2), chapter-3 (3), chapter-4 (4) |
| achievements/CLASSIC | classic-1 (1), classic-10 (10), classic-50 (50) |
| achievements/DAILY | daily-1 (1), daily-7 (7), daily-30 (30) |
| achievements/DAILY_STREAK | daily-streak (7) |
| achievements/EQUIPPED | style (1) |
| achievements/EXPERT | expert (1) |
| achievements/GOLD | gold-10000 (10000), gold-100 (100), gold-1000 (1000), gold-5000 (5000) |
| achievements/LEVEL | level-max (50) |
| achievements/MISSIONS | missions-10 (10), missions-50 (50) |
| achievements/NO_GUESS | logic-1 (1), logic-10 (10), logic-5 (5), logic-20 (20) |
| achievements/ONE_HP | survivor (1) |
| achievements/OWNED | collector (8) |
| achievements/PURCHASES | buyer (1) |
| achievements/SPEED | speed-30 (30), speed-180 (180), speed-120 (120), speed-60 (60) |
| achievements/STAGES | campaign (30), stages-1 (1), stages-12 (12) |
| achievements/STARS | stars-15 (15), stars-45 (45), stars-90 (90), stars-3 (3), stars-30 (30) |
| achievements/STREAK | streak-10 (10), streak-3 (3), streak-5 (5) |
| achievements/TIME_ATTACK | timed-1 (1), timed-10 (10) |
| achievements/TREASURES | treasure-1 (1), treasure-20 (20), treasure-100 (100) |
| achievements/UNDAMAGED | unscathed (1) |
| achievements/USES | item-20 (20), item-1 (1), item-10 (10), item-50 (50) |
| achievements/WINS | wins-1 (1), wins-10 (10), wins-50 (50) |
| missions/ADVENTURE | day-adventure (2), week-exploration (10) |
| missions/CLASSIC | day-classic (3), week-classic (10) |
| missions/DAILY | day-challenge (1), week-daily (5) |
| missions/NO_GUESS | day-logic (1), week-reasoning (5) |
| missions/PERFECT | day-star (1), week-perfection (5) |
| missions/TIME_ATTACK | day-timed (2) |
| missions/TREASURES | day-treasures (5) |
| missions/WINS | week-wins (15) |

[Quy tắc và công thức](progression-system.md) · [Giao dịch 10B.1b](final-audit-security-mysql.md).

**Kết quả động theo mã thành tích.** Chạy JAR 0.8.0 với fixture SQLite mới, chỉ dùng public Service/Engine để tạo sự kiện. Sau 12 Classic Beginner và 1 Expert, thắng 18 màn đầu với 54 sao, mua đủ 8 loại, trang bị outfit và dùng shield. Đăng nhập lại, đọc 55 định nghĩa; đúng 30 ID có unlockedAt và progress = target. Các ID là buyer, chapter-1, chapter-2, chapter-3, classic-1, classic-10, collector, expert, gold-100, gold-1000, item-1, speed-120, speed-180, speed-30, speed-60, stages-1, stages-12, stars-15, stars-3, stars-30, stars-45, streak-10, streak-3, streak-5, style, treasure-1, treasure-20, unscathed, wins-1, wins-10. Driver Classic đọc layout để chọn input hợp lệ cho phép đo thưởng. Driver Campaign phát lại đường validator với 1 giây/lượt. Không chỉnh trước số dư, XP, inventory, progress hoặc đồng hồ DB. Đây là bằng chứng mới cho ngưỡng tối thiểu 30 của §30; 25 mã còn lại không được mở trong hành trình này và chưa có phép chứng minh theo ID tương đương trên MySQL.

## C5 · Analytics, quản trị và trải nghiệm desktop

StatisticsDao.where phân owner, ngày Việt Nam theo khoảng nửa mở, mode, preset, trạng thái và eligibility. summarize tách ván bỏ dở khỏi mẫu số win rate; trung bình thắng, tốc độ kỷ lục và trend dùng các tập khác nhau. AnalyticsPanel.drawCharts lấy activity, mode totals, trend, ledger và progress; thiếu mẫu hiển thị khoảng trống. Ledger chỉ lọc theo ngày; tiến trình chương là số toàn thời gian. LeaderboardDao.rank lọc kết quả hợp lệ và account chưa khóa, chọn thời gian tốt nhất mỗi user hoặc tổng sao tốt nhất theo slot, RANK trước lọc tên/phân trang. StatisticsDao.personal/stages giữ UUID đúng với tiêu chí được chọn. Bằng chứng cũ có đồng hạng 1,1,3, exclusion/restore và kiểm truy vấn lớn. C-03 ảnh hưởng chỉ số Daily đưa lên màn chơi.

AdminPanel → AdminService chạy lại phân quyền, truy cập lịch sử, kiểm duyệt có audit và xuất CSV. ContentAdminService quản giá/tình trạng, rule/threshold và template, bảo toàn quyền đã đạt. AdventureAdminService chỉ công bố sau kiểm source và proof, giữ phiên bản cũ. Điểm thiếu so §17 ghi ở C-04. Trạng thái bảo mật/rollback đã đối chiếu trong B1–B4. [Cách tính báo cáo](statistics-leaderboard.md) · [Phạm vi Admin](admin-system.md).

**Swing, Settings và kết quả.** GameFrame.task chạy storage ngoài EDT, kiểm phiên hiện tại khi đưa callback về EDT. SolverPanel đối chiếu revision; AnalyticsPanel.stop, AdminPanel.stop, LibraryPanel.stop, AdventurePanel.stop và windowClosed hủy worker/timer phù hợp, đóng AudioManager và yêu cầu shutdown executor. Cùng session chưa đủ xác định card còn hiển thị; các callback có thêm guard khác nhau. Chưa đo backlog qua một phiên dài. Theme mặc định/trang bị và reduced motion áp qua GameFrame/GameStyle; AudioManager điều phối clip, gain, mute và đóng thiết bị. Kết quả A-04 (locale toàn frame), A-05 (điều khiển Replay Adventure), A-06 (lọc lịch sử), A-07 (Splash), A-08/A-09 và B-04 tiếp tục mang ID cũ.

**C-05, phép kiểm UI mới.** Trên GameFrame thật với bundle Việt và SQLite riêng, đăng nhập, vào Chọn chế độ, tiếp tục một slot Classic Beginner PLAYING, bấm ô mìn qua BoardCanvas. Sau callback lưu thành công, nhãn kết quả thực chứa cả “Đã chạm mìn” và “Đủ điều kiện xếp hạng”. Service đọc cùng UUID trả reason=LOST. Assertion so nội dung Unicode trong JVM, độc lập với code page của console.

Lượt Swing `ui-library` đã mở Lịch sử và Replay Adventure qua giao diện. Lịch sử hiện một ô tìm kiếm và hai combobox mode/trạng thái. Replay mở đúng ván Adventure, có Về đầu và nhận thao tác Sau. Thành phần hiển thị thiếu Trước, thanh tua và lựa chọn tốc độ. Bằng chứng động bổ sung cho hai ID A-05 và A-06. Locale toàn frame và cấu hình điều khiển cá nhân vẫn dựa trên mã của A-04 và A-09.

## C6 · Kết quả kiểm chứng tập trung

Chạy từng trường hợp ở gốc workspace bằng Java 17 từ app-image, JAR và các lib 0.8.0. Mỗi trường hợp dưới đây đã chạy riêng thành công theo điều kiện xác nhận của công cụ. Các trường hợp nhỏ này bổ sung cho các suite đã lưu ở A4.

```powershell
$java = 'target/release-0.8.0-bootstrap/MinefieldAdventure/runtime/bin/java.exe'
$cp = 'target/release-0.8.0-bootstrap/minefield-adventure.jar;target/release-0.8.0-bootstrap/lib/*'
& $java -cp $cp scripts/AuditGameplayFixture.java <case>
```

Thay `<case>` bằng một trong các tên ở bảng. Hai ca `ui-*` cần phiên desktop Windows.

| Trường hợp | Kết quả thực và phạm vi |
|---|---|
| `proof-budget` | JAR thật, seed 176 và ô đầu 0. Verify ban đầu đạt. Driver tạm chặn lần kiểm ngân sách đầu trong Solver 450 ms, vượt giới hạn cục bộ 350 ms. Verify trả false với 2.541 ms còn lại ở hạn chung. Thử lại bình thường đạt. Đã tái hiện việc gộp kết quả hết ngân sách ở Engine. Hành vi ghi false và không chọn lại trên MySQL được lần qua mã, chưa đo bằng bản ghi No Guess thực. |
| `terminal-undo` | JAR thật, MySQL fixture 11A.5c `minefield_adventure_restore_lp_test` cổng 3306, `minefield_app@127.0.0.1`. Board 2×2 có ba mìn. Hai UUID riêng của Custom và Training đều lưu WON revision 2 trong giao dịch, Undo về READY, archive khôi phục được. GameDao từ chối ghi tiếp với 40001. Đọc lại thấy WON/revision 2, rollback rồi đếm không còn hàng theo UUID. Không có commit thử nghiệm; mức AUTO_INCREMENT của fixture có thể tiến khi insert được rollback. Đường Swing gọi Writer được lần qua mã. |
| `achievements` | SQLite tạm, 30 mã khác nhau mở qua Engine và Service, đọc lại sau đăng nhập. Danh sách mã, số thắng và sao ở C4. Các bộ test lịch sử trên MySQL kiểm những nhóm progression đại diện. |
| `ui-loss` | GameFrame Việt trên SQLite tạm. Màn kết quả hiện đủ điều kiện xếp hạng sau khi thua; dữ liệu lịch sử cùng UUID trả LOST. |
| `ui-library` | GameFrame Việt trên SQLite tạm. Đã kiểm bộ lọc Lịch sử và nút của Replay Adventure, bổ sung bằng chứng A-05/A-06. |

Các thư mục fixture mới nằm dưới `.cache`: `10b1c-progress-13160356388597320847` có `gameplay.db`; `10b1c-ui-14330001965651760952` và `10b1c-ui-13101209064645870152` có `ui.db`. SQLite có thể tạo file khóa/sidecar cùng thư mục. Công cụ ở [scripts/AuditGameplayFixture.java](../scripts/AuditGameplayFixture.java).

C-01 tái hiện ở bước proof, C-02 ở ranh giới Engine/DAO, C-05 trên cửa sổ thật. C-03 dựa trên hai truy vấn và đường kiểm duyệt. C-04 là chức năng chưa đáp ứng §17 với thiết kế slot hiện hành. Không có lượt chạy toàn bộ suite mới. Chưa đo hành trình UI bằng grant release, toàn bộ 55 ID trên MySQL, vòng đời desktop dài hạn hoặc thiết bị âm thanh thật. Bằng chứng 30 màn/90 sao MySQL tiếp tục dùng ca tích hợp đã lưu.
