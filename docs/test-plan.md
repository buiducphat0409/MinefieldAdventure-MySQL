# Kế hoạch xác minh theo giai đoạn

## Đọc kế hoạch sau 10B.2

Xác định yêu cầu R01–R38 và phát hiện liên quan trước khi chọn suite. Engine dùng test luật và replay, MySQL IT kiểm quyền, race, rollback và dữ liệu bền vững, Swing test dùng desktop thật cho hành vi cần cửa sổ. Kiểm đóng gói theo checksum và smoke riêng. D-02 cần thêm checklist vận hành và kiểm nghe trên Windows sạch. [Ma trận](final-audit-requirements-matrix.md) · [Sổ phát hiện](final-audit-findings.md) · [Checklist](windows-clean-test-guide.md)

## 11A.6 · Cổng phát hành

Kiểm startup mặc định, profile không fallback, grant/metadata trên 3306 và các thao tác runtime/recovery trên fixture đại diện. Sau khi nghiệp vụ và Swing đạt, kiểm tuần tự Maven, Eclipse, JAR và Windows app-image trên artifact phát hành. [Trình tự](mysql-release-0.8.0.md).

Ca `AdminBootstrapIT` cần MySQL 8.0.46 riêng trên 33531, cặp tên catalog phát hành được tạo riêng trên instance đó, V001, grant đã harden và thư mục profile fixture. Dùng `-Dtest=AdminBootstrapIT -Dminefield.bootstrap.it=true -Dminefield.bootstrap.fixture=<thư-mục-fixture>` khi chạy `mvn test`. Instance phải còn seed trước phép tranh hai JVM. Ca kiểm cổng và danh tính thật trước khi ghi. Cổng 3306 dùng đối chiếu chỉ đọc ở mốc chốt và smoke artifact bằng tài khoản Windows vận hành. [Biên bản](test-results.md#chốt-phát-hành-mysql-080).

## Nghiệm thu account triển khai 11A.5c

Chạy `MySqlDeploymentAccountsIT` sau khi cả hai account đọc đủ 29 đối tượng và 4 trigger mỗi fixture. Kiểm hai ca DDL/từ chối quyền và nghiệp vụ/restore, rồi kiểm GameFrame, maintenance liên JVM, audit và khởi động lại. Các ca này đã nghiệm thu trên 3306. [Lệnh và phạm vi](mysql-deployment-accounts.md#kiểm-thử-và-điểm-tiếp-tục).

## Kiểm thử MySQL Backup/Restore 11A.5b

MySqlBackupArchiveIT đọc nguồn 351 dòng, kiểm archive hỏng và dùng hai catalog recovery khi bật `-Dminefield.recovery.it=true`. Lượt cold test cần catalog chưa dùng. Dừng JVM ở các biên COMMIT candidate và đổi route, kiểm phiên cũ và catalog trước phục hồi qua JDBC. [Biên bản](test-results.md#11a5b--mysql-backuprestore).

## Kiểm thử import 11A.5a

SqliteMigrationSourceTest kiểm tệp hợp lệ, hỏng, version, manifest, WAL, FK, upgrade và fixture. MySqlDataMigrationIT kiểm dry run trên test chỉ đọc và đặt import thật vào schema fixture riêng. Enable phép thử staging qua `-Dminefield.migration.fixture=<thư mục fixture có thể dùng lại>`. [Điều kiện và biên bản](mysql-data-migration.md).

Lượt chốt cổng 3306 dùng fixture còn nguyên seed để chạy đầy đủ nhánh rollback và dừng JVM quanh COMMIT. Sau lần nhập đầu, chạy lại cùng snapshot xác nhận import lặp và các luồng Service trên dữ liệu giữ nguyên. [Kết quả](test-results.md#xác-nhận-11a5a-trên-cổng-3306--30112026).

## Phép thử 11A.4

Lấy hai khóa trước barrier cho deadlock. Giữ hàng suốt transaction cạnh tranh và dùng timeout cấp session. Kiểm giá trị cuối và receipt. Tách thử mất kết nối socket, crash JVM, giả lập mất ACK sau commit, lỗi close và đọc lại khi DB offline. [Ma trận và bằng chứng](mysql-consistency-audit.md).

## Kiểm thử 11A.3c

Profile `mysql-it` chạy MySQL thật. Đối chiếu hai DB theo bảy chế độ, ngày Việt Nam, NULL và hạng. Kiểm EXPLAIN, khóa/thu hồi phiên từ JVM thứ hai, race quản trị, rollback audit, phiên bản Adventure, quyền thưởng, CSV và Swing. Sau đó kiểm V001, trigger, seed và chạy hồi quy mặc định. [Bảng đối chiếu](mysql-analytics-administration.md#đối-chiếu-suite-sqlite).

## 11A.3b · Adventure và giao dịch liên phân hệ

MySqlAdventureEconomyIT kiểm đúng schema trước khi tạo fixture. Test lần lượt đủ 30 màn, đổi version, mua và dùng đồ đồng thời, lỗi CHECK snapshot, XP tràn, nhận thưởng qua ngày/tuần, dừng JVM trước và sau commit. [Ánh xạ ca](mysql-adventure-economy-progression.md).

## Kiểm thử 11A.3a

Xác minh fixture test trước khi ghi, tạo tên ngẫu nhiên, dọn theo owner, giữ nguyên V001 và trigger. Kiểm đồng thời, rollback, round-trip JVM khác và giao diện tài khoản. [Ánh xạ ca kiểm](mysql-account-gameplay.md).

## MySQL Foundation

Chạy probe thật hai schema, tập trung migration và SQL DML trong schema test. Kiểm lỗi TLS, mật khẩu, timeout, metadata, checksum, FK, CHECK và UNIQUE. [Hướng dẫn chạy](mysql-foundation.md).

## Kiểm tra Java Sound 0.7.0

- Giải mã WAV classpath và tải từ JAR. Dùng voice giả để quan sát một track, bốn hiệu ứng, gain, mute, đổi màn, thiết bị lỗi và worker đóng.
- Kiểm dữ liệu biên nhận, thông báo theo hai locale và Replay. Ca rollback vật phẩm xác nhận state UI và Inventory giữ giá trị trước khi commit có hiệu lực.
- Kiểm GUI từ hai launcher, tài khoản demo trên bản sao SQLite, thay âm lượng giữa ván và Reduced Motion. Ghi rõ thiết bị thực và những phần phải nghe trực tiếp.

## 10A.2a · Animation gameplay

- `MotionEffectsTest` dùng clock giả thử hai khung bước, input liên tiếp, hạn cue, Giảm/Tắt và batch 3.600 ô. So Archive Adventure trước/sau tick và pixel của đất ẩn với mìn ẩn.
- `GameArtTest` vẽ đủ 24 frame. `AccountServiceTest` kiểm quyền, bảo toàn Light/Dark và khôi phục lựa chọn từ SQLite.
- `DesktopTest` đổi cài đặt trong ván, giữ cờ, rời card khi timer đang chạy và đăng nhập lại. Ca hồi HP ép rollback rồi kiểm trước và sau commit. Các ca cũ tiếp tục kiểm Save/Load, Replay và mở khóa đủ 30 màn.
- Nếu cần benchmark, thử Custom 60×60 và ghi số lượng repaint, CPU hoặc thời gian vẽ trên máy đích. Nhịp Timer cấu hình 16 ms không đồng nghĩa với FPS thực.

## 10A.1 · Giao diện và tài nguyên

- `GameArtTest` đối chiếu dimensions classpath, cache, ảnh thay thế và hình phân biệt tám món, hai trang phục và bốn hướng. Kiểm JAR riêng ở working directory khác.
- `AccountServiceTest` xác minh lưu tùy chọn không làm mất khóa JSON khác, phiên đã thu hồi và phiên do Service khác cấp bị từ chối. `DesktopTest` đổi Light trong hồ sơ và kiểm tách theo tài khoản, kiểm Dusk qua mua/trang bị, đăng xuất và đăng nhập lại.
- Kiểm Swing với tài khoản tạm, hai bundle, bảy chế độ, 30 màn qua tuyến mở khóa, thao tác chuột/phím, Replay, Shop, Inventory, Tiến trình, thống kê, bảng hạng, Admin, Level Editor và backup/restore. Kết xuất từ component Swing thật.
- Kiểm bố cục 1280×720, 1366×768, 1600×900 và 1920×1080. Ghi riêng viewport Swing, kích thước cửa sổ đo được và mức scaling của máy thử.
- Smoke bản build, hai vai trò trên SQLite demo riêng, kiểm artifact không có hồ sơ nội bộ; so hash bản Windows 0.6.0 với bằng chứng phát hành. [Biên bản](test-results.md).

## Mốc 9B.2

| Nhóm | Ca có giá trị hồi quy |
|---|---|
| Adventure | Danh mục 30 màn, dữ liệu sai, đường ba sao, hủy, lưu và phát hành có audit, archive cũ và quyền thưởng logic. |
| Nội dung | Giá đổi giữa xem và mua, giữ tồn kho và ledger, rollback audit, snapshot thành tích và nhiệm vụ đã giao, chu kỳ và số mẫu tối thiểu. |
| Lịch sử/CSV | Tìm người chơi và ngày, trang hoặc toàn bộ, BOM, tiếng Việt, dấu quote/phẩy/xuống dòng, ô công thức, key không lộ dữ liệu xác thực. |
| SQLite | DB mới và nâng V007, WAL đang mở, file sai kiểu hoặc sai checksum, foreign key, dữ liệu phiên trước/sau, khóa tiến trình và mô phỏng hậu kiểm lỗi. |
| Desktop | Hai ngôn ngữ, Light/Dark, layout 1366×768 và 1920×1080, chọn file thật, thông báo và đóng sau restore. Kiểm riêng kích thước cửa sổ native và kích thước render Swing. Kiểm import Eclipse/m2e, JAR và launcher Windows bằng dữ liệu thử. |

Mỗi lần tích hợp chạy mvn clean test và mvn clean package trên Java 17. Dùng thư mục tạm riêng với SQLite; các test engine phải chạy headless. Ghi kết quả thật vào test-results.md. Các ca dưới đây là tiêu chí, không mặc định đã đạt.

| ID | Fixture / thao tác | Oracle và tình huống lỗi |
|---|---|---|
| T01 | DB trống → migration → mở lại; DB có dữ liệu, phiên bản cũ/mới hơn; đường dẫn không ghi được; import Eclipse/m2e | Đếm đủ bảng/preset, foreign_keys mỗi connection, không nhân seed, rollback khi migration lỗi, giữ dữ liệu cũ. Kiểm tra đúng JDK 17 và classpath Maven. |
| T02 | Đăng ký hai tên chuẩn hóa trùng, mật khẩu sai/đúng, khóa sau đăng nhập, 2 bootstrap đồng thời | Hash có salt, unique chặn bản sao; service từ chối thao tác người bị khóa/khách/admin giả. |
| T03 | Nhiều seed, mở góc/cạnh/giữa, bàn cực dày, nhiều cờ, lặp lệnh và tọa độ sai. Đối chiếu số bằng oracle duyệt 8 ô; BFS bằng vùng biết trước | Đúng số và duy nhất mìn, an toàn ô đầu, vùng 3×3 nếu đủ chỗ, flag không mở, chord đủ/sai/thiếu cờ, thắng dù không cờ; seed và cùng bàn tái tạo được. Pause cố định đồng hồ. |
| T04 | Ràng buộc {a,b}=1 và {a,b,c}=1; cụm tách rời; không có nghiệm; ô rời biên; hai layout có cùng ảnh quan sát | An toàn c, cảnh báo mâu thuẫn, tần số nghiệm có trọng số; solver trả kết quả giống nhau cho cùng dữ liệu công khai. Hết hạn trả chưa biết, kiểm lại toàn bộ chuỗi No Guess độc lập. |
| T05 | Đồng hồ giả qua deadline/mốc nửa đêm VN; cùng cấu hình hai tài khoản; thi lại; pause/hủy auto Training | Time Attack hết giờ thua, Daily cùng layout, một lượt thi/một thưởng; Training giải thích được và không xếp hạng. |
| T06 | Chạy validator trên mọi version hoạt động của 30 màn; hoán đổi vị trí chìa/cửa, vượt biên, kẹt tường, mìn lặp, shield, timeout | Chỉ chấp nhận màn tới exit đủ mục tiêu, phân biệt chứng minh logic; đúng HP, số sao, mở khóa và best score. |
| T07 | Snapshot rồi restart, log hành động có mốc giờ, seek tiến/lùi; undo rồi đi khác; tải snapshot trước khi dùng hint | Trạng thái, thời gian và layout khớp; redo bị cắt, eligibility chỉ giảm; ledger không đổi qua replay/undo. |
| T08 | Hai giao dịch tranh một số dư, lỗi giữa trừ tiền và ghi kho, claim cùng event nhiều lần, trang bị/tiêu hao sai mode | Không âm tiền/kho, rollback toàn bộ, thưởng đúng một lần, ngưỡng XP 49/50 và 30 thành tích đạt được. |
| T09 | Fixture chứa win/loss/abandon nhiều ngày, ván trợ giúp, cùng thời gian, danh sách rỗng | So truy vấn tay với biểu đồ, chuỗi và BXH; sắp xếp ổn định, không chia 0, phân trang không mất dòng. |
| T10 | Admin sửa/sao chép/ẩn level, loại hạng có lý do, xuất CSV, khôi phục bản tốt/hỏng khi có kết nối | Giữ khóa ngoại và lịch sử, xác thực quyền, audit nguyên tử, xác nhận trước restore và rollback vận hành. |
| T11 | 1366×768/1920×1080, chuột + chỉ bàn phím; zoom, tab/focus, VI/EN, theme/âm thanh; thiếu asset/audio và chuyển màn khi CSP chạy | Không treo EDT, không mất thao tác, listener/timer/clip được dọn, UI không lộ stack trace. |
| T12 | Kiểm tra danh mục file, chạy JAR từ thư mục khác, khởi động lần hai, đóng gói app-image, mở trên Windows sạch | JAR đủ thư viện/native SQLite, DB ở nơi ghi được, tên file thật khớp README và file-index, ghi rõ phần chưa kiểm tra. |

## T07 đã tự động hóa

GameRunTest so từng bước với trạng thái gốc. GameServiceTest mở lại DB, thử owner sai, journal lỗi và writer cũ. DesktopTest đăng nhập, lưu, gửi WINDOW_CLOSING và resume từ cửa sổ mới.

## Các ca hồi quy T04, T05, T07 và T12

SolverTest đối chiếu xác suất với phép liệt kê độc lập, phân biệt cờ sai và hệ vô nghiệm, ép thiếu ngân sách, kiểm hủy. ChallengesTest sinh và giải lại 8 seed từ ô đầu góc/giữa, thử tình huống đối xứng, timeout ngay trước nước đi và ngày đổi lúc 17:00 UTC. GameServiceTest chạy hai yêu cầu Daily đồng thời, kiểm trạng thái sau khi tiến trình mất và slot của ván thi. DesktopTest chạy lại qua Main ở hai JVM cùng DB tạm và qua màn hình của cả bốn chế độ mới. Khi nghiệm thu app-image so hash, chạy EXE ở thư mục khác và kiểm lại các kịch bản Swing với runtime đóng gói.

## T06/T07/T12 cho năm chương thử nghiệm

AdventureTest chạy layout riêng cho biên, va tường, cửa, tiêu hao chìa, cờ, HP, clue, sương, số lượt và hạn giờ, thêm các đồ thị không thể hoàn thành, hủy/ngân sách và lựa chọn mơ hồ. Kiểm năm đường BFS bằng Engine rồi serialize/restore và so toàn bộ archive. GameServiceTest kiểm lại byte dữ liệu logic sau mở DB, rollback khi chèn move thất bại, stale writer, owner/lock và tác dụng phụ kinh tế. DesktopTest dùng Swing để thắng cả năm chương, thêm hai JVM độc lập cùng SQLite tạm để đóng/lưu/mở và xem replay. Lưu riêng kết quả clean test, clean package, smoke JAR/EXE và Eclipse. [Số liệu theo từng màn](test-results.md).

## Campaign 7B.1

Chạy CampaignTest với SQLite tạm, ép lỗi ở INSERT mở khóa, thử lại cùng writer và cùng UUID, kiểm các giá trị MIN/MAX, wins, attempts, first_win_at qua lần đăng nhập mới. Test GUI chọn màn đang khóa và vị trí trống trước khi thắng từng chương, kiểm bản đồ sau commit. Chạy DatabaseTest, GameServiceTest, AdventureTest và DesktopTest khi sửa hợp đồng.

## Nghiệm thu chính thức 7B.2

| Phép thử | Dữ liệu và điều kiện đạt |
|---|---|
| AdventureTest | Đọc catalog thật, kiểm bốn cấp, phát lại đường thắng an toàn, đối chiếu snapshot, chạy threeStars ở 1 giây/lượt. Sáu màn hướng dẫn phải có chứng cứ quan sát. Kiểm đường sai, budget và hủy bằng fixture nhỏ. |
| CampaignTest | DB mới và thực thi migration cũ với dữ liệu thử. Lần lượt mở đủ 30 màn, pause/save/load giữa đường, đối chiếu từng ô, replay, retry và 90 sao. Màn 29 kiểm đồng thời mìn đã nổ, cờ, HP, giờ, bán kính và hết giờ sau resume. |
| DatabaseTest / GameServiceTest | Rollback, migration đồng thời, schema 23 bảng, chủ tài khoản, khóa, revision cũ, bản lưu legacy, Classic và archive lỗi. |
| DesktopTest | Luồng đăng nhập, bản đồ, chơi 30 màn bằng key binding, chuyển trực tiếp qua ranh giới 6→7, chơi lại, về bản đồ, thấy 30/30 và chúc mừng. Hai JVM cho lưu và replay. |
| Phân phối | Maven clean test và clean package độc lập, Eclipse m2e full build, thực thi JAR, kiểm launcher và dùng runtime trong app-image, so hash thư viện và giấy phép. |

## Giao dịch, thưởng và Swing 8A.1

ShopServiceTest dùng JDBC và @TempDir. Kiểm giá nguồn, số lượng, tồn kho, khóa tài khoản, UUID cùng/khác nội dung và chủ, tranh số dư và race gửi trùng, rollback khi lỗi ledger, tiền vào/ra, phân trang, XP=0 và V003 có dữ liệu thật trong các bảng được nâng cấp. Adventure test phát đường thắng thật, tải trước thắng và kiểm lại sau replay, retry và mua. Kiểm Classic, Daily chính thức/luyện tập, No Guess, Time Attack và loại trừ Custom cùng bàn đã biết. DesktopTest đi từ form đăng nhập qua mua thực bằng Gold Adventure, xác nhận, xem kho, ledger, hồ sơ rồi vào khách để kiểm quyền hiển thị. Chạy lại toàn bộ JUnit với Maven clean test, clean package, rồi smoke JAR bằng dữ liệu tạm.

## Kiểm thử tiêu hao 8A.2a

AdventureTest kiểm hồi 1 HP và chặn đầy HP, tạm dừng, hết giờ và UUID lặp trong Replay. AdventureItemTest mua bình thật, kiểm owner và phiên Classic, khóa tài khoản, ván thắng/thua/tạm dừng, hai ván tranh bình cuối và rollback khi ghi Snapshot. Sau lỗi so ảnh trong RAM, SQLite, số lượng và usage. Dùng lại UUID, tải lại bằng account service mới và phát lại, rồi kiểm số lượng. DesktopTest xác minh nút dùng sau mất HP, tạm dừng, commit HP 3/3, tồn kho 0, tải lại và phát lại qua Swing.

## Nghiệm thu 8A.2b

AdventureTest kiểm từng luật, tầm nhìn, hết giờ, hoàn tác khiên đã mất và kho báu/chìa/cửa. AdventureItemTest kiểm từng vật phẩm qua điều kiện sai, trừ đúng kho, trigger rollback, UUID, Save/Load và Replay. Test JVM dừng đột ngột bao gồm ghi SQL trước COMMIT và lần dùng thực ngay sau COMMIT. Kiểm trang bị/tháo, tải lại tài khoản, sở hữu và Gold. DesktopTest dùng sáu nút trong một ván, kiểm biến đổi HP, khiên, đồng hồ, dấu xác nhận, thao tác hoàn tác và hai lựa chọn trang trí.

## Nghiệm thu tiến trình 8B

| Trục | Thực thi và tiêu chí |
|---|---|
| XP và Level | `ProgressionServiceTest` quét 49 mốc, XP âm và long tối đa. Đối chiếu bốn mode cấp XP, hai mode thực hành, lượt bỏ cuộc và Adventure. Kiểm hồ sơ sau phiên mới. |
| Kết quả và Campaign | Chạy journal gameplay, Save/Load, phát lại, gửi UUID trùng, Snapshot cũ và hoàn tác. 30 màn chứng minh 90 sao và các mốc XP chương, Campaign, chơi lại. Bộ test hiện có tiếp tục kiểm luật bàn, Solver, tám món Shop/Inventory, GameRun và Adventure. |
| Thành tích | Kiểm win, Expert, tốc độ Beginner, chuỗi thua/thắng, Daily bảy ngày, XP cấp tối đa, Adventure, kho báu, sao, mua, trang bị và UUID tiêu hao. Kiểm nhiều mục tiêu mở đồng thời và một lần nhận có thể mở mục tiêu mới. |
| Nhiệm vụ | Clock giả đi qua Chủ nhật 23:59, thứ Hai 00:00, quay lùi và vắng nhiều ngày. Thử kết quả mới, slot 3★ phân biệt, người sở hữu, hết hạn và kỳ trước đã hoàn thành. |
| Gold và nguyên tử | Cài trigger lỗi tại ghi XP, cập nhật mission và sổ thưởng. Đối chiếu trạng thái giao dịch và thử lại. Hai Session cạnh tranh quyền nhận. JVM con dừng trước COMMIT ở bước DAO và sau COMMIT qua Service. |
| Migration và Swing | Fixture V004 có lịch sử, số dư, inventory và ván đang lưu. Chạy lại fixture cũ V001–V003. DesktopTest với hai bundle chơi màn Adventure, kiểm XP, thành tích, lọc/tìm, nhiệm vụ, claim và đăng nhập lại. |
| Build | Chạy kiểm danh mục, Maven clean test/clean package từ bản sao nguồn để giữ sản phẩm 0.5.0, smoke JAR riêng, Eclipse/m2e FULL_BUILD. |

## Nghiệm thu 9A

| Trục | Phép kiểm |
|---|---|
| Công thức | Mẫu rỗng, trung bình chung và thắng, win rate, dở dang, bỏ cuộc, XP, Gold, vật phẩm và chuỗi. |
| Bộ lọc | Cùng ngày Việt Nam trước/sau 17:00 UTC, tuần bắt đầu thứ Hai, tháng, tách mode/preset và eligibility. |
| Kỷ lục | UUID thật qua Replay, loại hỗ trợ, bàn đã biết, quy tắc Time Attack, chứng nhận No Guess, từng ngày Daily và ba UUID Adventure độc lập. |
| Bảng hạng | Đồng hạng, một bản ghi mỗi tài khoản, tìm tiếng Việt, vị trí ngoài trang, tài khoản khóa, tài khoản khác, kết quả bị loại và phân trang. |
| Hồi quy và hiệu năng | V005 fixture và các migration cũ, 20.000 phiên metadata trong DB tạm, Maven sạch, JAR, Eclipse/m2e và bảng danh mục. |
| Swing | Thống kê từ hồ sơ, đổi nhanh bộ lọc, làm mới sau ván mới, mở Replay kỷ lục và bảng hạng cục bộ. Kiểm Anh/Light 1366×768 trên cửa sổ và kết xuất Việt/Dark 1920×1080 khi desktop giới hạn kích thước. |

## Nghiệm thu 9B.1

| Trục | Ca kiểm và dữ liệu |
|---|---|
| Quyền | API Admin từ session Admin, Player, khách, issuer khác và Admin bị khóa. Bootstrap một Admin, không tự khóa, tranh khóa của hai Admin. |
| Người chơi | Tìm tên Unicode qua SQL bind, role, trạng thái, thứ tự XP, phân trang, chi tiết kho/missions/achievements/history. Sau mở khóa, test phiên cũ của hai AccountService và xác nhận phiên đăng nhập mới còn dữ liệu. |
| Xếp hạng và Replay | Hai ván cùng mode, loại ván tốt và đọc kỷ lục thay thế, khôi phục. Lý do HELP và dấu V006 giữ nguyên. Kiểm Adventure sao, Campaign, Replay và Gold/XP. |
| Audit | Trigger lỗi trước chèn audit để thử rollback khóa/loại/khôi phục, JSON trước/sau, actor, lý do, thời điểm, phân trang và lọc. Trường xác thực vắng trong DTO. |
| Dashboard | Mẫu rỗng, số người chơi/khóa, Gold phát hành/lưu hành/chi, tỷ lệ và biên 17:00 UTC, Campaign. |
| Tích hợp | Fixture V006, phiên app cũ, hồi quy Maven, Eclipse/m2e, smoke riêng, danh mục file, Swing Việt/Anh ở chủ đề sáng/tối. |
