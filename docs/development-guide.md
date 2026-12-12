# Điểm chỉnh sửa theo trách nhiệm

## Lần lỗi và chọn đúng tầng sau 10B.2

1. Tái hiện trên fixture, ghi mode, hành động, role và lỗi hiển thị. Đối chiếu yêu cầu cùng mã phát hiện trước khi đổi hành vi.
2. Sai luật thì bắt đầu ở Engine và snapshot. Sai kết quả hoặc thưởng thì lần Service → DAO trong cùng connection, so UUID/revision trước và sau commit. Sai hiển thị thì kiểm thread, worker và card còn hiệu lực. [Các điểm vào](source-code-guide.md#bản-đồ-đọc-rc4-sau-10b2)
3. Khi có thay đổi dữ liệu, dùng MySQL cô lập, kiểm lại retry/rollback và không thay V001 đã phát hành. Với chỉnh sửa SQL tương lai, dùng migration mới đã được duyệt.
4. Chọn đúng regression theo nhóm và cập nhật ba nguồn bằng chứng gồm ma trận yêu cầu, sổ phát hiện và biên bản. Tách kiểm tự động, smoke, kiểm trực quan và hạn chế môi trường. [Eclipse và Debug](eclipse-guide.md) · [Kiểm thử](test-results.md)

## Build và chạy tuyến phát hành

Dùng thư mục build theo version để giữ artifact trước. Khởi động thường đọc profile từ `%LOCALAPPDATA%`, còn runner và fixture có entry point rõ ràng. [Lệnh build và cấu hình](mysql-release-0.8.0.md).

## Phát triển MySQL

Maven test chạy bộ kiểm thử nền; mvn -Pmysql-it test chạy suite kết nối thật trong schema test. [Cấu hình và migration](mysql-foundation.md).

Trong workspace MySQL bắt đầu từ 11A.2 theo phụ thuộc từng nhóm DAO. [Kiểm kê](mysql-migration-audit.md) · [Cấu hình máy](mysql-setup-guide.md).

## Phát triển đồ họa 10A.1

Sửa `scripts/GeneratePixelArt.java` rồi chạy `java scripts/GeneratePixelArt.java` bằng JDK 17. Đồng bộ thứ tự atlas với `GameArt` và chạy `mvn -Dtest=GameArtTest,DesktopTest test`. Khi lấy ảnh, chuẩn bị một thư mục thử rồi truyền `-Dminefield.screenDir=<thư mục ảnh>`. Thử theme mới trong hồ sơ tài khoản của DB riêng, với loại ví dụ ở [hướng dẫn demo](demo-guide.md).

Dùng bản sao `pom.xml` và `src` trong một thư mục thử để chạy Maven clean. `target` gốc đang giữ bản 0.6.0; thao tác clean trực tiếp ở gốc sẽ xóa các artifact trong đó. JAR thử được mang kèm `lib`, thông báo và giấy phép. Khi chuyển sang phiên bản Windows số, `package-windows.ps1` lấy icon ICO nguồn tự động. [Danh mục ảnh nguồn](assets-guide.md).

Trong 9B.2, sửa mô hình tile ở Adventure Engine, điều phối bản nháp ở `AdventureAdminService`, điều kiện nội dung có kiểu ở `ContentAdminService`. Giữ nguyên migration V001–V010 khi thêm schema mới. Sửa báo cáo trong `AdminCsvService.Report` và kiểm cùng bộ lọc tab tương ứng. Khi sửa lớp SQLite, thử WAL, lỗi hậu kiểm, DB cũ và lease hai tiến trình trên DB tạm. Dùng bản sao nguồn cho `mvn clean` nếu `target` đang lưu bản phát hành cần giữ.

- Đổi preset Classic bằng migration mới nối sau src/main/resources/database/V001__schema.sql và đăng ký trong Database.MIGRATIONS. Thêm khóa difficulty trong cả hai bundle. DifficultyDao đọc DB, GameFrame hiển thị danh sách.
- Giới hạn Custom ở BoardConfig, spinner/kiểm tra nhập ở GameFrame, ràng buộc cấu hình trong DB và thông báo invalid trong bundles cần thống nhất. BoardTest phải phủ biên mới.
- Đổi luật mở/cờ/chord ở Board và test engine trước. Giữ version sinh bàn khi thay thuật toán; tránh nạp ván cũ bằng generator mới. BoardCanvas chỉ vẽ Face và clue. Nút/phím mới đi qua GameController.Action.
- Đổi theme mặc định tại Main; hình, màu ô và focus tại BoardCanvas.tile; cỡ ô ở GameFrame. Nội dung UI tiếng Việt mặc định ở i18n/messages.properties, tiếng Anh ở messages_en.properties. Khi thêm ngôn ngữ phải có đủ khóa và kiểm font.
- Đổi quyền người chơi hoặc luật bootstrap ở AccountService, truy vấn có tham số ở AccountDao, không tin role từ form. Khi đổi thuật toán mật khẩu cần hỗ trợ đọc format v1 cũ; test lại đăng nhập và đổi mật khẩu qua restart.
- Đổi mức XP để hiển thị cấp tại AccountDao.Profile.level; khi có công thức cấp thưởng cần cùng hợp đồng ở service kinh tế. Số Gold và XP hiện được đọc trực tiếp từ user_profiles.
- Thêm bảng/giá/dữ liệu trên máy đang chạy bằng migration tăng user_version, giữ V001 đã phát hành. Phân cách statement bằng dòng “-- @next”. Chạy DatabaseTest trên DB tạm, bổ sung fixture nâng cấp và lỗi giữa migration. Mỗi DAO dùng kết nối của service nếu là giao dịch nhiều bảng.
- Thêm mode: thiết kế policy hỗ trợ/xếp hạng, engine dữ liệu và test trước, sau đó cập nhật danh mục và giao diện. Các lớp Solver, Adventure, kinh tế, tiến trình và Admin được nối theo [bản đồ mã nguồn](source-code-guide.md).
- Thêm file vào bảng README và docs/file-index.md; chạy scripts/check-file-index.ps1. Chạy lại lệnh trong docs/test-results.md, cập nhật CHANGELOG.md và PROJECT_STATUS.md. Không dùng DB thật cho fixture.

## Chỉnh sửa lưu ván

Sửa Board.Snapshot, GameRun.playback, GameDao.read/write cùng nhau khi nâng version. Kiểm GameServiceTest trên fixture DB tạm, đặc biệt lỗi ở giữa batch và hai writer cùng revision. Nút mới gọi GameController.command để lệnh xuất hiện ở Replay.

## Chỉnh sửa Solver và các chế độ nâng cao

1. Đổi luật suy luận ở engine/solver. Viết fixture Observation với −1/−2 và các clue trước khi đổi. Chạy `mvn -Dtest=SolverTest,ChallengesTest test` (PowerShell có thể đặt cả đối số -D trong dấu nháy). So oracle xác suất và thử cả ngân sách cạn, vô nghiệm và hủy.
2. Đổi quy tắc mode ở GameMode, GameRun và Challenges. Với Daily, version/cấu hình đã cấp phải đọc lại từ DB. Với Time Attack, kiểm tra hạn cả khi nhận lệnh. Chạy GameServiceTest trên DB tạm khi đổi hành vi của slot, official_attempt hoặc rank.
3. Từ khóa hiển thị mới cần có ở cả hai bundle messages. Lệnh từ Auto Solver vẫn đi qua GameRun. Khi rời màn hình, dừng timer/worker và bỏ callback có revision cũ. Kiểm GUI bằng `mvn "-Dtest=DesktopTest" test`. Chạy desktop thật để ghi lại ảnh bằng `mvn "-Dminefield.screenDir=$((Get-Location).Path)/docs" test`.
4. Kiểm trước bàn giao bằng `mvn clean test`, `mvn clean package`, script kiểm danh mục và package-windows. Import lại bản sao nguồn bằng m2e, thử JAR từ thư mục khác, rồi thử EXE và kiểm app/lib, app/licenses. Nếu dùng JavaCodeFormatter CLI trên Windows, truyền `-vmargs -Dfile.encoding=UTF-8` để giữ nguyên chú thích tiếng Việt.

## Bổ sung nội dung Adventure

Sửa mảng đối tượng trong src/main/resources/adventure/levels.json, dùng một chuỗi cho mỗi hàng. Cập nhật version khi sửa luật hoặc tọa độ. Cấu hình thử trước bằng AdventureLevel.decode, kiểm cấp 3 và, khi cần chứng nhận suy luận, kiểm thêm cấp 4. Chạy `mvn "-Dtest=AdventureTest,GameServiceTest" test` rồi `mvn "-Dtest=DesktopTest" test`. Khi đổi luật khóa phải sửa điểm chung AdventureMap.enter. Khi đổi dữ liệu Save/Load giữ codec v1 đọc được layout và toàn bộ log đã phát hành. Trong Eclipse chọn JDK 17 và Maven → Update Project rồi Run As → JUnit Test hoặc Java Application cho Main. [Trường dữ liệu và hướng dẫn kiểm đường đi](adventure-engine.md).

## Quy trình sửa một màn và tái kiểm (format 1)

1. Chọn một mục trong levels.json, đặt id ổn định, world, version, tên hai ngôn ngữ, author, reward và treasureValue. Thêm phần mô tả campaign.brief.<id> vào hai bundle.
2. Đặt rows và cols bằng đúng số dòng và số ký tự mỗi dòng của tiles. Điều chỉnh kích thước bằng cách sửa toàn bộ hàng liên quan.
3. Đặt mìn bằng dấu *, ô đất bằng dấu chấm. Mỗi hàng là một chuỗi ASCII, mỗi ký tự là một ô. Ô số do Engine đếm tám lân cận.
4. Đặt # cho vách. Kiểm đường vòng và vùng bị cô lập bằng cảnh báo cấp 3.
5. Đặt K/D cho từng chìa/cửa. Khóa mặt nạ theo thứ tự hàng, cửa tiêu đúng một chìa và giữ trạng thái mở.
6. Đặt T làm kho báu, khai báo số lượng bắt buộc và số phụ (nếu có).
7. Đặt đúng một S và X, thêm EXIT=1 cùng các ngưỡng KEY, DOOR, TREASURE hoặc HP trong required.
8. Đặt moves/seconds bằng 0 để bỏ giới hạn. Dùng đường C3 tối thiểu và đường ba sao làm mốc, thử với nhịp thật và chừa lượt thăm dò.
9. Đặt radius=0 cho toàn bộ địa vật, số dương cho bán kính Manhattan. Ô đã khám phá giữ clue ngoài bán kính, bản đồ không lộ mìn.
10. Cấu hình optional cho sao thứ hai và stars cho sao thứ ba. Ví dụ màn 30 cần bốn T, đủ 3 HP, không quá 59 lượt để được ba sao.
11. Chạy `mvn "-Dtest=AdventureTest" test`. Đọc từng dòng AUDIT và lý do C4. Chỉ gắn nhãn giải bằng quan sát khi inferred=true.
12. Test phát lại đường từ validate và threeStars bằng act(MOVE,…), kiểm WON, đủ HP, sao và Archive sau Gson/restore. Chạy CampaignTest để kiểm thêm SQLite và việc tải giữa đường.
13. Khi đổi layout, luật hoặc điều kiện sao của màn đã phát hành, tăng version và quyết định rõ tương thích tiến trình trước khi phân phối. Sao giữ theo level_key, nên thay đổi không tương thích cần chuyển tiến trình sang namespace lưu trữ hoặc dùng khóa mới.
14. Sửa cặp slot/key trong campaign.json. Bản 0.4.0 có hợp đồng 30 vị trí liên tiếp, sáu màn/chương. Thêm màn trong lúc thiết kế nghĩa là điền hoặc thay vị trí thuộc chương đó. Mở rộng quá 30 cần đặc tả và cập nhật hợp đồng Campaign.route, UI và test.
15. Snapshot nhúng nguyên level, giữ cách đọc format 1 và hành vi của journal cũ. Dùng fixture từ JAR cũ, đối chiếu archive, quyền tiếp tục, kỷ lục và lịch sử sau migration trên bản sao DB. Chạy clean test, clean package, kiểm Eclipse full build và app-image.

Trong Eclipse, chọn JDK 17, Import → Maven → Existing Maven Projects → chọn pom.xml. Maven → Update Project, Project → Clean, chạy JUnit ở src/test/java hoặc Run As → Java Application trên com.minefield.Main. Dùng VM argument `-Dminefield.data=<thư-mục-thử>` để tách dữ liệu thử.
