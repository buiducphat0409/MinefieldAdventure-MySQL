# Kiến trúc và các quyết định kỹ thuật

## Kiến trúc đang dùng sau 10B.2

MVC kết hợp Service và DAO giữ luật chơi độc lập với cách vẽ và lưu trữ. `GameFrame` quản lý card và dispatcher UI, `GameController` chuyển hành động thành lệnh, Engine giữ trạng thái xác định để kiểm luật và Replay. Service quyết định quyền, nghiệp vụ và thời điểm COMMIT. DAO phụ trách SQL tham số hóa trên connection do Service truyền. `model` và `i18n` chứa hợp đồng dùng chung giữa các tầng. [Bản đồ lớp và phương thức](source-code-guide.md#bản-đồ-đọc-rc4-sau-10b2)

MySQL là backend của launcher bình thường. SQLite phục vụ chẩn đoán tường minh, dữ liệu nguồn migration và các test cục bộ. JDBC và Solver chạy nền. EDT trình bày kết quả cho card và phiên còn hiệu lực. Với autosave, worker giữ ảnh đang ghi và yêu cầu chờ mới nhất, đủ để tái tạo journal mà tránh tích lũy nhiều bản sao.

## 10B.2.5 · Vòng đời GameFrame và dữ liệu dùng chung

`GameController` tạo và khởi động lại bàn theo mode, giữ lượt mở bắt buộc của Time Attack, ô đã chứng minh của No Guess và bài Training. Daily vẫn nhận lượt chính thức từ `GameService`. `GameFrame` thu nhận lựa chọn và điều phối card. Callback Resume kiểm phiên, card nguồn và số yêu cầu trước khi mở ván hoặc báo lỗi.

`GameStorage` dùng một worker ghi nối tiếp. Khi worker đang xử lý autosave, EDT giữ một yêu cầu chờ chưa sao chép journal, cập nhật nó theo writer. Lúc gửi worker mới sao chép ảnh bất biến. Lưu thủ công, chuyển ván và đóng cửa sổ thay yêu cầu chờ bằng ảnh đầy đủ của cùng writer. Adventure gửi ảnh trước khi tính revision của lệnh dùng vật phẩm. Vòng đời card chờ xác nhận lưu, tạm dừng input và luồng tự chơi, giữ màn hình ở lại khi lỗi để cho phép thử lại. [Biên bản kiểm thử](test-results.md).

`model.AdminHistory` và `model.PlayerProfile` chứa dữ liệu dùng chung cho DAO, Service và UI. `i18n.Messages` nạp bundle cho launcher, Swing và bootstrap CLI. CSV định dạng cột ở `AdminCsvService`. [Ma trận yêu cầu](final-audit-requirements-matrix.md).

## Tuyến launcher phát hành MySQL

`Main` mặc định tạo route từ hồ sơ ngoài artifact và chạy kiểm READY trước khi mở GameFrame. Engine và Swing dùng các DAO/Service hiện hành. SQLite phục vụ migration ảnh cũ, lệnh chẩn đoán tường minh và hồi quy. [Chi tiết 11A.6](mysql-release-0.8.0.md).

## Profile JDBC triển khai

`Main` chọn profile tường minh. `MySqlMigration` kiểm READY chỉ đọc. `MySqlRecoveryRoute` giữ factory runtime cho nghiệp vụ và chuyển factory recovery cho `MySqlRecoveryService` khi nạp candidate đã định trước. [Trình tự và cấu hình](mysql-deployment-accounts.md).

## Phân lớp recovery MySQL

Lớp database lưu archive và lease, lớp Service kiểm quyền và audit, Swing dùng worker hiện có. Tầng DAO đi qua route ở launcher recovery. [Kiến trúc và khóa](mysql-backup-restore.md).

## CLI chuyển dữ liệu 11A.5a

MySqlFoundation gọi SqliteMigrationSource và MySqlDataMigration. Luồng đọc nguồn và staging dùng JDBC, tách khỏi Swing và khỏi đường ghi Engine/Service. Kiểm nghiệp vụ sau import đi qua Service như khi chạy game. [Luồng và lớp](mysql-data-migration.md#hướng-dẫn-đọc-mã).

## 11A.4 · Biên COMMIT và kết quả Swing

ProfileSnapshot gộp dữ liệu của một lần dựng hồ sơ. Giao diện chuyển phản hồi kết thúc ván sang callback xác nhận. Khi chưa xác minh được commit, CommitUnknown mang SQLSTATE 08007 và mã đối chiếu của thao tác. [Ma trận và bằng chứng](mysql-consistency-audit.md).

## Điểm vào Swing kiểm chứng MySQL

`Main --mysql-test` chọn schema test, xác minh readiness rồi mở GameFrame trên EDT. GameFrame, AnalyticsPanel và AdminPanel đi qua cùng AccountService. Tuyến mặc định vẫn dùng SQLite. Backup/Restore MySQL thuộc 11A.5. [Các lớp và luồng](mysql-analytics-administration.md).

## Tích hợp giao dịch 11A.3b

AccountService sở hữu JDBC transaction và truyền Connection xuống các DAO trong cùng backend. Các lời gọi phân hệ để hoàn thành màn, cộng điểm hoặc đánh giá thành tích đi theo Connection của Writer. Engine độc lập với JDBC. [Mô tả transaction](mysql-adventure-economy-progression.md).

## Ranh giới backend ở 11A.3a

AccountService chọn backend khi khởi tạo. Mỗi giao dịch thuộc một DB. View Account chạy trên MySQL trong harness hồ sơ. Main Swing tiếp tục chọn SQLite cho các nghiệp vụ tích hợp. [Ranh giới và API](mysql-account-gameplay.md).

## Ranh giới MySQL 11A.2

CLI vận hành dùng factory JDBC độc lập với launcher và DAO SQLite trong giai đoạn chuyển đổi. [Luồng kết nối](mysql-foundation.md).

Đích 11A dùng ConnectionFactory JDBC, Service sở hữu transaction, DAO dùng chung connection. Duy trì biên độc lập của Engine và Swing. [Thiết kế 11A](mysql-migration-plan.md).

## Lớp trình bày 10A.1

`Main → GameStyle.preload → GameArt` chuẩn bị ảnh classpath trước khi mở EDT. `GameFrame` vẫn sở hữu CardLayout và các worker. Card Profile trả kết quả `AccountService.lightMode` cùng trang bị đọc từ Shop. View áp dụng token FlatLaf trên EDT và tiếp tục dùng các thành phần, controller và phiên hiện hành. Lựa chọn lâu dài theo tài khoản đi qua `AccountDao` trong bảng user_settings.

`BoardCanvas` và `AdventurePanel.Surface` chỉ chọn hình theo mặt ô, quan sát và hướng công khai. Preview dành cho Admin vẽ nguồn khác là `AdventureLevel` đã parse từ đối tượng mà tab quản trị được quyền đọc. [Nguồn dữ liệu và hiển thị](assets-guide.md) · [Design System](ui-design-system.md).

Quản trị 9B.2 nối `AdminPanel.Tab` → Admin service → DAO và SQLite. Cả phần đọc lẫn ghi có cổng quyền `AccountService.adminTransaction`. Validator nhận `AdventureLevel` bất biến và chạy ngoài EDT. Kiểm chứng duyệt tìm ngoài database transaction, rồi so ảnh khi ghi kết quả. CSV đọc theo snapshot và dùng file staging trong thư mục đích. `DatabaseGate` bao mỗi connection bằng một lease, đợi nghiệp vụ cũ và phối hợp khóa hệ điều hành khi khôi phục. [Hướng dẫn mã nguồn](source-code-guide.md#quản-trị-9b2) · [Sơ đồ khôi phục](backup-restore.md).

Sơ đồ mô tả kiến trúc đích. README và PROJECT_STATUS phân biệt đường chạy hiện có với phần thiết kế.

```mermaid
flowchart LR
    View[Swing, Graphics2D, CardLayout] --> Controller
    Controller --> Service
    Controller --> Engine
    Service --> Security
    Service --> DAO --> DB[(SQLite)]
    Engine --> Model
    Solver --> Visible[Public board]
    Model --> Visible
    Adventure --> Model
    Worker[Sinh No Guess] --> Solver
    Worker --> Engine
    Replay --> Engine
    Engine --> Events[Sự kiện đã áp dụng]
    Events --> Service
```

| Quyết định | Lý do, hợp đồng và tác động |
|---|---|
| Một module Maven Java 17; chia package theo trách nhiệm | Nhóm hai người chạy test engine độc lập. Main chỉ ghép phụ thuộc; model/engine/adventure không import java.awt, javax.swing hoặc java.sql. Controller chuyển input thành lệnh và yêu cầu repaint. |
| Model tách nội dung ẩn khỏi trạng thái ô | Vị trí mìn và số lân cận nằm trong engine; renderer chỉ đọc ô quan sát được và kết quả terminal. Solver tương lai nhận DTO bất biến, không nhận reference đến engine, seed, snapshot bí mật hoặc DAO. |
| Strategy + Factory theo mode | Factory chọn preset, generator, policy thời gian/hỗ trợ/xếp hạng. Policy được service áp dụng cả với load/undo. Không cần tạo 7 engine chỉ khác nhau ở điều kiện thắng. Adventure có trạng thái nhân vật riêng. |
| Command + Memento + event sau khi lệnh hợp lệ | Lệnh lưu loại, tọa độ, phiên bản, thời gian tương đối; checkpoint có trạng thái trước/sau cần thiết. Undo cắt nhánh redo, không khôi phục ledger. Replay chạy với bộ tiếp nhận sự kiện chỉ đọc, seek bằng checkpoint gần nhất. |
| Thời gian không dựa số lần timer tick | Classic tính khoảng chơi bằng đồng hồ đơn điệu; pause tích lũy elapsed. Swing Timer chỉ cập nhật nhãn. Daily/Time Attack dùng deadline, chặn resume làm kéo dài; thoát vòng thi xử lý bỏ cuộc. |
| Một giao dịch cho một nghiệp vụ lâu dài | Service sở hữu transaction, DAO dùng cùng Connection. Hoàn tất ván, thưởng, tiến trình, audit có khóa duy nhất. Ghi revision khi autosave để ngăn ghi đè snapshot mới. |
| Worker cô lập và có thể hủy | DB, băm mật khẩu, sinh No Guess, CSP chạy ngoài EDT. Kết quả trả về EDT kèm ID phiên và revision; bỏ kết quả cũ khi đã chuyển màn/đổi ván. Worker kiểm tra hủy và ngân sách trong vòng lặp. |
| Tệp dữ liệu thuộc người dùng | SQLite dùng LOCALAPPDATA/MinefieldAdventure, fallback user.home; tài nguyên chỉ đọc từ classpath. Log lỗi kỹ thuật không chứa mật khẩu; UI hiển thị thông báo có thể hành động. |
| Nội dung có phiên bản | Level JSON có ID + version, validator chạy trước khi bật. Giữ snapshot khởi đầu và layout thật của ván cũ; migration không thay đổi lịch sử, vô hiệu hóa nội dung có tham chiếu. |
| Thiết kế màn hình | Một frame chuyển card Home/Setup/Game/Result và các phân hệ §19. Board đưa trong scroll pane, layout co giãn, icon phân biệt bằng hình và chữ, focus thấy được; VI/EN qua ResourceBundle. Tùy chọn theme/âm thanh lưu theo user. |

Các ranh giới lỗi: SQLite bận → chờ hữu hạn, rollback và cho thử lại; migration mới hơn ứng dụng → từ chối mở trong chế độ ghi, giữ dữ liệu. Hỏng asset → fallback đồ họa/âm thanh im lặng và log. Không coi khả năng sửa file SQLite cục bộ là một mối đe dọa có thể ngăn tuyệt đối.

## Tích hợp giai đoạn 5

Controller → GameRun → Archive bất biến → executor JDBC của GameFrame → GameService.Writer → GameDao. Thao tác phát lại chỉ đọc GameRun.Replay. Worker xác thực lại session ở transaction, callback về EDT.

## Tổ chức giai đoạn 5–6

```mermaid
flowchart LR
  View[GameFrame / LibraryPanel] --> Controller[GameController]
  Controller --> Run[GameRun / Replay]
  Run --> Board
  View --> Service[GameService]
  Service --> Account[AccountService.activeId]
  Service --> DAO[GameDao]
  DAO --> DB[(SQLite V001)]
  Training[SolverPanel] --> Observation
  Board --> Observation
  Generator[Challenges.verify] --> Board
  Generator --> Solver
  Training --> Solver
  Solver --> Observation
  Solver --> Counter[ModelCounter]
```

GameFrame sở hữu CardLayout, một executor JDBC tuần tự, Timer hiển thị và worker sinh bàn hiện hành. Trên EDT, GameRun là trạng thái có thể sửa của người chơi. Archive và Observation tách dữ liệu trước khi giao cho worker. Bên ghi có UUID và revision. Bên hiển thị đối chiếu lượt yêu cầu, ván và màn hình trước khi dùng kết quả trả muộn. Replay giữ Board riêng với đồng hồ ảo. Khi rời màn, LibraryPanel.stop dừng timer/hủy seek, SolverPanel.stop dừng hẹn giờ/hủy phân tích và GameFrame.stopWorkers hủy sinh bàn. Khi đóng, executor hoàn tất các tác vụ ghi theo thứ tự rồi kết thúc phiên đăng nhập.

Quyền đọc/ghi ván vào cùng transaction với kiểm tra chủ và tài khoản còn hoạt động. Lớp engine cũng kiểm tra lệnh bị cấm theo mode để chặn đường gọi ngoài nút Swing. Phần mở rộng Adventure có thể đưa trạng thái đặc thù và lệnh đã tiêu hao vào phiên bản archive mới. Cần codec đọc v1 và sự kiện tiêu hao nguyên tử trước khi nối vật phẩm vào Undo.

## Ranh giới Adventure 0.3.0

GameFrame quản lý chọn màn, worker kiểm chứng và vòng đời card. AdventurePanel chuyển ý định người chơi thành Action, nhận kết quả và vẽ Cell công khai. AdventureLevel và AdventureMap giữ layout bất biến. AdventureEngine sở hữu trạng thái thay đổi. LevelValidator dùng chung chuyển trạng thái Mission với Engine. Service xác thực session trong transaction rồi giao Connection cho DAO, chỉ executor I/O của GameFrame làm việc với SQLite. Replay tạo engine mới từ archive đã kiểm, không có writer. [Sơ đồ tương tác và chuỗi 14 lời gọi](adventure-engine.md).

## Campaign 7B.1

GameFrame và CampaignPanel xử lý điều hướng. Campaign.route quyết định nội dung phát hành, GameService quyết định quyền và ranh giới transaction, CampaignDao giữ dữ liệu cá nhân. AdventureEngine tiếp tục sinh Result và archive độc lập với Swing/JDBC. View hiển thị ảnh tiến trình từ Service, mọi lệnh bắt đầu quay lại kiểm quyền dưới khóa SQLite. [Chuỗi gọi và lớp](source-code-guide.md#campaign-7b1).

## Ranh giới trong Campaign 0.4.0

CampaignPanel và AdventurePanel đọc Stage, Progress và Completion. Quyết định cho phép chơi thuộc GameService và CampaignDao. Layout chính thức xuất phát từ classpath. AdventureEngine và LevelValidator dùng AdventureMap, không phụ thuộc Swing/JDBC. Thứ tự hành động đã commit do revision tại AdventureDao bảo vệ. Thread I/O của GameFrame tuần tự hóa ghi ván và mở bản đồ tiếp theo. DAO trả biên nhận trong transaction, View nhận callback trên EDT sau commit. Mã lượt chơi dùng một UUID từ startAdventure cho tới khi kết thúc. [Luồng đầy đủ theo phương thức](adventure-engine.md#campaign-chính-thức-040).

## Shop và Gold 8A.1

ShopPanel dùng cùng JFrame/CardLayout và hàng đợi I/O với Adventure. DTO Overview và Ledger mang số dư cùng dữ liệu truy vấn được chụp trong một transaction đọc. Hàng đợi giữ thứ tự giữa thao tác mua và lịch sử vừa mở. View xác nhận tổng đơn rồi gửi Purchase bằng UUID. ShopService sở hữu các điều kiện mua và trao thưởng. EconomyDao viết debit, kho, ledger và credit trên Connection của AccountService.transaction. Sau commit callback nhận kết quả trên EDT để cập nhật màn hình. Reward chạy từ GameService ngay khi ghi kết quả thắng, dùng chung transaction với journal, bản lưu và tiến trình. Game Engine giữ nguyên ranh giới độc lập SQLite. [Chuỗi gọi và API](source-code-guide.md#shop-và-gold-8a1).

## Tiêu hao vật phẩm trong Adventure

AdventurePanel gửi Archive và thời điểm nhấn tới hàng đợi I/O vốn cũng ghi autosave. AdventureWriter giữ revision, đọc bản lưu theo chủ dưới khóa SQLite và phục hồi một AdventureEngine riêng để chạy hiệu ứng. Giao diện giữ Engine hiện tại trong lúc chờ. COMMIT trả Engine mới và số bình cho EDT. Khi rollback, callback giữ HP và lượt trong RAM. Việc đóng cửa sổ chờ thao tác xong rồi lưu trạng thái tương ứng. Replay dùng cùng bộ luật Engine nhưng chỉ đọc Turn từ Archive. [API và sơ đồ](source-code-guide.md#bình-hồi-phục-8a2a).

## Vật phẩm và hiển thị 0.5.0

Writer dành một transaction cho quyền, kho và hiệu ứng. Engine nhận ItemUse và thời điểm, trả Turn có thể phát lại, giữ độc lập với DAO và Swing. Memento nội bộ theo dõi nước đi/cờ của bàn, kho SQLite chỉ giảm tại thao tác thực. AdventurePanel khóa điều khiển khi đang ghi và đổi ảnh Engine trên EDT sau commit. ShopPanel gọi ShopService.equip, GameFrame áp lựa chọn của tài khoản lên màu sắc và áo choàng Java2D. Trang trí tách khỏi Adventure.Result.

## Luồng tiến trình 8B

`AccountService` cấp `ProgressionService` dùng cùng Database và kiểm quyền trong `transaction`. `GameService.Writer` và `AdventureWriter` ghi biên nhận kết thúc và gọi dịch vụ tiến trình với Connection đang giữ khóa ghi. `ProgressionDao` đọc kết quả, journal, Campaign và sổ kinh tế, rồi ghi trạng thái thành tích và nhiệm vụ. `PlayerLevel` là hàm thuần Java. Engine và Solver tiếp tục độc lập với JDBC, Swing và XP.

`GameFrame` sở hữu CardLayout và hàng đợi I/O. `ProgressionPanel` đọc, claim và phân trang trên hàng đợi đó rồi cập nhật Swing trên EDT. `AccountPanel` dùng SwingWorker để nạp hồ sơ. Bộ hẹn giờ đổi kỳ chạy khi trang chủ hay card tiến trình đang mở. Biên nhận được hiển thị sau khi giao dịch thành công. [Sequence diagram và các quyền](progression-system.md#nghiệp-vụ-thứ-tự-cập-nhật-và-lỗi).

## Đường đọc phân tích 9A

AccountService cung cấp StatisticsService và LeaderboardService. Cả hai dùng view SQLite chung để xác nhận điều kiện và tổng hợp theo chủ/nhóm. Kết quả bảng hạng và thống kê truy vấn trực tiếp sau lần lưu, đồng thời giữ dấu chứng nhận No Guess để dùng lại. Engine vẫn độc lập SQL và Swing. `AnalyticsPanel` chạy một worker hiện hành theo tab và bộ lọc; `StatisticsChart` vẽ ảnh dữ liệu đã nhận. `GameFrame` chuyển tới Replay hiện có, các worker bị hủy khi đổi lọc hoặc rời card. [Luồng gọi](statistics-leaderboard.md#dòng-dữ-liệu-và-lỗi).

## Ranh giới quản trị 9B.1

AccountService là điểm xác nhận phiên, role và mốc khóa. AdminService dùng adminTransaction trên cùng SQLite với nghiệp vụ, lấy actor từ Session và kiểm lại mục tiêu dưới khóa ghi cho thay đổi. AdminDao tổng hợp báo cáo và ghi audit. StatisticsDao, LeaderboardDao và ProgressionService tiếp tục cung cấp công thức/ảnh đọc, với cùng logic ở Admin và người chơi. GameFrame gắn AdminPanel vào luồng CardLayout, tách mỗi tab vào một lớp và dừng truy vấn đọc khi rời card. Replay quản trị dùng viewer hiện có với archive chỉ đọc. [Hợp đồng và luồng](admin-system.md).
