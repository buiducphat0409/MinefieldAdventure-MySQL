# MASTER PROMPT – PHÁT TRIỂN PHẦN MỀM GAME DÒ MÌN 2D

Giảng viên yêu cầu bản demo và bản nộp cuối dùng MySQL. Workspace bắt đầu từ SQLite 0.7.0 đã hoàn thành 10A. Đã hoàn thành 11A.6 và phát hành MySQL 0.8.0 trên 3306. Launcher mặc định dùng hồ sơ MySQL ngoài artifact. Người vận hành khởi tạo Admin bằng lệnh console riêng, runtime đăng ký qua procedure chỉ tạo PLAYER. SQLite phục vụ đọc ảnh nguồn, kiểm thử và công cụ tương thích tường minh. Thiết kế MySQL ưu tiên hơn các điều khoản SQLite lịch sử tại §§4, 18, 24, 27–30. Điều kiện nghiệm thu 1.0.0 gồm migration có checksum, kiểm bảo toàn dữ liệu, restore staging và hai launcher chạy MySQL thật. Điểm dừng hiện tại là 10B.1 – Independent Final Audit. [Lộ trình](docs/mysql-migration-plan.md) · [Trạng thái](PROJECT_STATUS.md) · [Hồ sơ bàn giao](docs/handoff-11a6-to-10b1.md).

## 1. Vai trò và mục tiêu

Hãy đóng vai trò là một Senior Java Software Engineer, Game Developer, Software Architect, Database Designer, UI/UX Designer và QA Engineer.

Nhiệm vụ của bạn là nghiên cứu, phân tích, thiết kế, lập trình, kiểm thử và hoàn thiện một dự án phần mềm có thông tin như sau:

- Tên đề tài: Phát triển phần mềm game Dò mìn 2D.
- Tên sản phẩm: Minefield Adventure.
- Hình thức: Đồ án sinh viên ngành Công nghệ thông tin.
- Số lượng thành viên: 2 người.
- Loại phần mềm: Desktop Application.
- Thể loại: Puzzle, Logic, Strategy, Adventure 2D.
- Nền tảng chính: Windows.
- Ngôn ngữ lập trình: Java 17.
- IDE sử dụng chính thức: Eclipse IDE.
- Giao diện: Java Swing kết hợp Java 2D.
- Cơ sở dữ liệu: SQLite.
- Hình thức hoạt động: Offline.

Yêu cầu của giảng viên là phát triển phần mềm desktop, không phải website, sử dụng Java kết hợp cơ sở dữ liệu hoặc các ứng dụng desktop như game và giải thuật.

Mục tiêu không phải tạo một bản sao Minesweeper đơn giản hoặc một sản phẩm demo. Hãy xây dựng một ứng dụng hoàn chỉnh, có gameplay thực sự, kiến trúc rõ ràng, giao diện hiện đại, cơ sở dữ liệu có ý nghĩa nghiệp vụ và các giải thuật nâng cao.

Sản phẩm phải có quy mô phù hợp với đồ án nhóm hai người, có khả năng trình diễn, bảo vệ trước giảng viên, mở rộng và bảo trì.

## 2. Nguyên tắc làm việc bắt buộc

- Kiểm tra toàn bộ thư mục dự án hiện tại trước khi tạo hoặc chỉnh sửa file.
- Kiểm tra môi trường Java, Maven, Git và khả năng tương thích với Eclipse.
- Nếu thư mục trống, khởi tạo dự án mới.
- Nếu đã tồn tại mã nguồn, nghiên cứu kiến trúc hiện tại trước khi sửa.
- Trực tiếp tạo và chỉnh sửa các file trong workspace, không chỉ đưa code mẫu trong cuộc trò chuyện.
- Không tự ý xóa, thay thế hoặc làm mất chức năng đang hoạt động.
- Không tạo hàng loạt chức năng giả, nút bấm không có sự kiện hoặc dữ liệu thống kê viết cứng.
- Không sử dụng placeholder để giả vờ rằng một chức năng đã hoàn thành.
- Không để lại TODO đối với chức năng được báo cáo là hoàn thành.
- Chia dự án thành các giai đoạn và thực hiện lần lượt.
- Sau mỗi giai đoạn phải biên dịch, kiểm thử, sửa lỗi và cập nhật tài liệu.
- Ưu tiên chất lượng triển khai thực tế hơn số lượng file hoặc số lượng dòng code.
- Không tự ý giảm phạm vi chức năng đã thống nhất.
- Khi gặp giới hạn kỹ thuật hoặc môi trường, ghi rõ nguyên nhân, phương án xử lý và phần chưa xác minh.
- Không báo cáo đã chạy thành công nếu chưa thực sự chạy chương trình hoặc kiểm thử.
- Không tự ý push code lên GitHub, xóa dữ liệu hoặc ghi đè những thay đổi chưa commit của thành viên khác.

Tạo file AGENTS.md tại thư mục gốc để lưu toàn bộ quy tắc phát triển lâu dài. Những lần làm việc tiếp theo phải đọc file này trước khi chỉnh sửa dự án.

Tạo PROJECT_STATUS.md để theo dõi tiến độ và trạng thái triển khai thực tế.

## 3. Khảo sát các dự án mã nguồn mở và sản phẩm hiện có

Trước khi lập trình, hãy nghiên cứu các repository công khai trên GitHub, GitLab hoặc các nền tảng mã nguồn mở khác.

Các nguồn tham khảo ban đầu:

1. https://github.com/harismuneer/Minesweeper-Desktop-Game
   - Tham khảo Java Swing, MVC, lập trình hướng đối tượng, lưu và tải ván chơi.

2. https://github.com/CroffZ/Minesweeper
   - Tham khảo kiến trúc MVC, Game Engine và tổ chức dự án Java Swing.

3. https://github.com/saiskee/minesweeper-solver
   - Tham khảo thuật toán giải Dò mìn bằng Java và khả năng tương thích với Eclipse.

4. https://github.com/DavidNHill/Minesweeper
   - Tham khảo Solver, suy luận logic, phân tích xác suất và các giải thuật nâng cao.

5. https://github.com/samyak1409/Minesweeper-for-PC
   - Tham khảo quy mô chức năng của game desktop, cơ sở dữ liệu, giao diện, âm thanh và thành tích.

6. https://github.com/phucan08/MinesweeperGame
   - Tham khảo giải thuật, Undo/Redo và hệ thống quản lý kết quả.

Chủ động tìm thêm các repository liên quan đến:

- Minesweeper Java Swing.
- Java 2D tile-based adventure game.
- Java puzzle game engine.
- Minesweeper No Guess generation.
- Minesweeper constraint solver.
- Java SQLite game database.
- Game replay system.
- Command Pattern và Memento Pattern.
- Java Swing custom painting.
- Java game inventory và shop system.
- Java 2D pixel art rendering.

Ngoài mã nguồn, cần khảo sát các sản phẩm hiện có:

- Microsoft Minesweeper.
- Minesweeper.Online: https://minesweeper.online/
- Minesweeper Classic: No Guess: https://itiel.me/minesweeper/play/
- Các game Dò mìn kết hợp Dungeon Crawler, Puzzle Adventure hoặc RPG 2D.

Phân tích những nội dung sau:

- Công nghệ sử dụng.
- Kiến trúc phần mềm.
- Gameplay.
- Các chế độ chơi.
- Giao diện và trải nghiệm người dùng.
- Thuật toán.
- Quản lý dữ liệu.
- Điểm mạnh và hạn chế.
- Những chức năng có thể học hỏi.
- Những cải tiến có thể áp dụng cho đề tài.

Kiểm tra URL, README, cấu trúc repository, giấy phép và phiên bản mã nguồn thực tế trước khi đưa ra kết luận.

Không giả định repository công khai đồng nghĩa với được phép sao chép mã nguồn.

Ưu tiên nghiên cứu ý tưởng và tự triển khai. Nếu sử dụng mã nguồn hoặc tài nguyên bên thứ ba, phải tuân thủ giấy phép và ghi rõ nguồn, tác giả, giấy phép, phiên bản hoặc commit và những phần đã sử dụng.

Không sao chép toàn bộ một dự án có sẵn rồi đổi tên hoặc đổi giao diện.

Lưu kết quả khảo sát tại:

- docs/research.md
- docs/competitive-analysis.md
- docs/references.md
- THIRD_PARTY_NOTICES.md

Nếu môi trường không cho phép truy cập Internet, phải ghi rõ nguồn nào chưa kiểm tra được, không tự tạo thông tin khảo sát.

## 4. Công nghệ bắt buộc

Sử dụng các công nghệ sau:

- Java Development Kit 17.
- Java Swing.
- Java 2D với Graphics2D.
- FlatLaf.
- SQLite.
- SQLite JDBC.
- Maven.
- JUnit 5.
- Java Sound API.
- JFreeChart hoặc thư viện biểu đồ Java Swing phù hợp.
- Thư viện JSON phù hợp như Gson hoặc Jackson.
- Git và GitHub.
- jpackage để đóng gói ứng dụng Windows khi môi trường hỗ trợ.

Kiểm tra phiên bản thư viện tương thích với Java 17 trước khi khai báo trong pom.xml.

Không sử dụng:

- JavaFX.
- Spring Boot.
- Website hoặc WebView.
- HTML, CSS, JavaScript làm giao diện chính.
- Electron.
- Unity, Unreal Engine hoặc Godot.
- Firebase hoặc MongoDB.
- API AI trả phí.
- Máy chủ backend bắt buộc.
- Python làm ngôn ngữ xử lý chính.

Dự án phải import được trong Eclipse thông qua Existing Maven Projects.

Không yêu cầu người dùng phải tạo thủ công từng class hoặc tải từng file JAR.

## 5. Kiến trúc hệ thống

Áp dụng MVC kết hợp Service Layer và DAO Layer.

Phân tách rõ:

- Model: đối tượng dữ liệu và trạng thái nghiệp vụ.
- View: giao diện Java Swing.
- Controller: tiếp nhận và điều phối thao tác người dùng.
- Service: xử lý nghiệp vụ.
- DAO: truy xuất SQLite thông qua JDBC.
- Engine: xử lý luật chơi.
- Solver: xử lý giải thuật suy luận.
- Adventure: xử lý gameplay phiêu lưu.
- Component: thành phần giao diện tái sử dụng.
- Security: xác thực, phân quyền và bảo mật mật khẩu.
- Utility: các hàm hỗ trợ dùng chung.

Game Engine không được phụ thuộc trực tiếp vào JFrame, JPanel, JButton hoặc SQLite.

Phải kiểm thử Game Engine độc lập với giao diện.

Áp dụng Design Pattern khi thực sự phù hợp:

- MVC Pattern.
- Strategy Pattern cho các chế độ chơi.
- Factory Pattern để khởi tạo chế độ và bàn chơi.
- Command Pattern cho hành động.
- Memento Pattern cho lưu trạng thái và hoàn tác.
- Observer Pattern cho các sự kiện trong game.
- DAO Pattern cho tầng dữ liệu.

Không lạm dụng Design Pattern làm kiến trúc phức tạp không cần thiết.

## 6. Cấu trúc thư mục

Xây dựng dự án Maven với cấu trúc dự kiến:

    MinefieldAdventure/
    ├── pom.xml
    ├── README.md
    ├── AGENTS.md
    ├── PROJECT_STATUS.md
    ├── CHANGELOG.md
    ├── THIRD_PARTY_NOTICES.md
    ├── .gitignore
    ├── docs/
    │   ├── research.md
    │   ├── competitive-analysis.md
    │   ├── requirements.md
    │   ├── use-cases.md
    │   ├── architecture.md
    │   ├── game-design.md
    │   ├── database-design.md
    │   ├── algorithms.md
    │   ├── source-code-guide.md
    │   ├── file-index.md
    │   ├── development-guide.md
    │   ├── eclipse-guide.md
    │   ├── user-guide.md
    │   ├── test-plan.md
    │   ├── test-results.md
    │   └── references.md
    ├── scripts/
    ├── src/
    │   ├── main/
    │   │   ├── java/com/minefield/
    │   │   │   ├── Main.java
    │   │   │   ├── config/
    │   │   │   ├── database/
    │   │   │   ├── model/
    │   │   │   ├── dao/
    │   │   │   ├── service/
    │   │   │   ├── controller/
    │   │   │   ├── security/
    │   │   │   ├── engine/
    │   │   │   │   ├── board/
    │   │   │   │   ├── rules/
    │   │   │   │   ├── modes/
    │   │   │   │   ├── solver/
    │   │   │   │   ├── command/
    │   │   │   │   └── replay/
    │   │   │   ├── adventure/
    │   │   │   │   ├── map/
    │   │   │   │   ├── player/
    │   │   │   │   ├── tile/
    │   │   │   │   ├── entity/
    │   │   │   │   └── level/
    │   │   │   ├── view/
    │   │   │   │   ├── auth/
    │   │   │   │   ├── home/
    │   │   │   │   ├── game/
    │   │   │   │   ├── adventure/
    │   │   │   │   ├── shop/
    │   │   │   │   ├── inventory/
    │   │   │   │   ├── profile/
    │   │   │   │   ├── statistics/
    │   │   │   │   ├── replay/
    │   │   │   │   ├── settings/
    │   │   │   │   └── admin/
    │   │   │   ├── component/
    │   │   │   ├── audio/
    │   │   │   └── util/
    │   │   └── resources/
    │   │       ├── database/
    │   │       ├── levels/
    │   │       ├── sprites/
    │   │       ├── textures/
    │   │       ├── icons/
    │   │       ├── sounds/
    │   │       ├── music/
    │   │       ├── themes/
    │   │       └── i18n/
    │   └── test/
    ├── data/
    └── target/

Được phép điều chỉnh cấu trúc nếu có lý do kiến trúc hợp lý, nhưng phải giải thích trong tài liệu.

Không tạo thư mục hoặc class rỗng chỉ để dự án trông có quy mô lớn.

## 7. Hệ thống tài khoản

Xây dựng hai vai trò:

- PLAYER: người chơi.
- ADMIN: quản trị viên, có hồ sơ và thiết lập riêng. Chức năng bắt đầu ván, tiến trình và kỷ lục cá nhân dành cho PLAYER. Service kiểm tra vai trò trong cùng giao dịch với nghiệp vụ.

Chức năng người chơi:

- Đăng ký tài khoản.
- Đăng nhập và đăng xuất.
- Chơi với tư cách khách.
- Cập nhật hồ sơ.
- Thay đổi avatar.
- Thay đổi tên hiển thị.
- Đổi mật khẩu.
- Tạo mã khôi phục khi còn đăng nhập để tự đặt mật khẩu mới về sau. Chỉ lưu dấu băm của mã dùng một lần.
- Xem Gold, XP và cấp độ.
- Xem thành tích.
- Xem lịch sử chơi.
- Xem tiến trình Adventure.
- Xem thống kê và xếp hạng.

Chế độ khách có thể sử dụng Classic, Custom và Training nhưng không được tham gia bảng xếp hạng tài khoản, nhận Gold hoặc lưu tiến trình lâu dài.

Sử dụng BCrypt hoặc PBKDF2 để băm mật khẩu.

Không lưu mật khẩu dạng văn bản thông thường.

Sử dụng PreparedStatement cho truy vấn SQL.

Kiểm tra quyền hạn ở tầng Service, không chỉ kiểm tra tại giao diện.

Tài khoản bị khóa không được phép đăng nhập hoặc tiếp tục các thao tác cần xác thực.

Cung cấp quy trình khởi tạo Admin an toàn khi chạy lần đầu, không sử dụng mật khẩu mặc định cố định trong bản phát hành.

## 8. Game Engine nền tảng

Xây dựng một Game Engine có thể tái sử dụng cho nhiều chế độ chơi.

Các trạng thái ô:

- Chưa mở.
- Đã mở.
- Đánh dấu cờ.
- Đánh dấu nghi vấn nếu được bật.
- Chứa mìn.
- Ô mìn đã kích hoạt.

Các trạng thái ván chơi:

- READY.
- GENERATING.
- PLAYING.
- PAUSED.
- WON.
- LOST.
- ABANDONED.

Chức năng bắt buộc:

- Sinh mìn ngẫu nhiên không trùng vị trí.
- Chỉ sinh mìn khi bắt đầu lượt mở đầu tiên đối với chế độ bàn chơi ngẫu nhiên.
- Bảo đảm lượt mở đầu tiên không chứa mìn.
- Ưu tiên vùng mở đầu 3×3 an toàn nếu mật độ mìn cho phép.
- Tính số mìn lân cận của từng ô.
- Sử dụng BFS hoặc Flood Fill dạng lặp để mở vùng trống.
- Mở ô bằng chuột trái.
- Đặt hoặc bỏ cờ bằng chuột phải.
- Hỗ trợ Chord: mở các ô lân cận khi số cờ phù hợp với ô số.
- Kiểm tra điều kiện thắng và thua.
- Bộ đếm thời gian.
- Bộ đếm mìn còn lại theo số cờ.
- Tính phần trăm tiến độ.
- Chơi lại với bàn mới.
- Chơi lại cùng bàn mìn.
- Lưu trạng thái ván chơi.
- Hỗ trợ seed.
- Hỗ trợ phím tắt và thao tác bàn phím.

Điều kiện thắng Classic là mở toàn bộ các ô không chứa mìn, không bắt buộc phải đặt cờ trên toàn bộ ô mìn.

Không cho phép mở ô đã được đánh dấu cờ bằng thao tác mở ô thông thường.

Phải kiểm tra các trường hợp bàn chơi có mật độ mìn cao, tọa độ ngoài phạm vi, thao tác lặp, góc bàn và cạnh bàn.

## 9. Hệ thống chế độ chơi

Triển khai đầy đủ 7 chế độ:

### 9.1. Classic Mode

Chế độ Dò mìn truyền thống.

Cấp độ mặc định:

- Beginner: 9 hàng × 9 cột, 10 mìn.
- Intermediate: 16 hàng × 16 cột, 40 mìn.
- Expert: 16 hàng × 30 cột, 99 mìn.
- Master: 24 hàng × 30 cột, 180 mìn.

Có hệ thống kỷ lục và bảng xếp hạng riêng.

### 9.2. Custom Mode

Cho phép thiết lập:

- Số hàng.
- Số cột.
- Số mìn.
- Seed tùy chọn.
- Vùng an toàn lượt đầu.
- Các chức năng hỗ trợ.

Thiết lập giới hạn kích thước và mật độ mìn hợp lý.

Không cho phép cấu hình không thể sinh bàn chơi.

Hỗ trợ cuộn, thu phóng hoặc điều chỉnh kích thước ô để chơi bàn lớn.

Không tham gia bảng xếp hạng Classic.

### 9.3. No Guess Mode

Sinh các bàn chơi có thể giải hoàn toàn bằng suy luận của bộ Solver đã triển khai, không bắt buộc người chơi chọn ngẫu nhiên.

Quy trình:

1. Sinh bàn mìn ứng viên.
2. Mở ô bắt đầu an toàn.
3. Chạy Solver trên trạng thái quan sát được.
4. Mô phỏng các bước suy luận hợp lệ.
5. Kiểm tra khả năng mở toàn bộ ô an toàn.
6. Chấp nhận hoặc loại bỏ bàn chơi.
7. Sinh lại nếu không đạt điều kiện.

Giới hạn số lần thử và thời gian tính toán.

Hiển thị trạng thái đang tạo bàn và cho phép hủy.

Không được gọi một bàn chơi là No Guess nếu chưa được kiểm chứng.

### 9.4. Time Attack

Chế độ chơi giới hạn thời gian.

- Có bộ đếm ngược.
- Có nhiều mức độ khó.
- Thua khi hết thời gian.
- Có cảnh báo khi thời gian sắp hết.
- Có bảng xếp hạng riêng.
- Không sử dụng Undo, Solver hoặc vật phẩm.
- Không cho phép tạm dừng để kéo dài thời gian thi đấu.

### 9.5. Daily Challenge

Thử thách Dò mìn hằng ngày.

- Sinh seed từ ngày, cấu hình và phiên bản thuật toán.
- Cố định vị trí bắt đầu.
- Những tài khoản cùng ngày phải nhận được cùng bàn chơi.
- Lưu lịch sử thử thách.
- Theo dõi chuỗi ngày hoàn thành.
- Có bảng xếp hạng theo ngày.
- Có phân tích, giải một bước và tự động giải các nước chắc chắn. Sử dụng trợ giúp chuyển kết quả sang nhóm luyện, kể cả khi đó là lần mở bàn đầu tiên.
- Mở Tự giải tốn 100 Gold một lần mỗi ván và cần xác nhận. Ván đã mở Tự giải thắng nhận 10% Gold/XP nếu còn hạn mức thưởng luyện ngày đó. Ván luyện thắng chưa mở Tự giải nhận 50%. Các mức làm tròn xuống và dùng chung biên nhận thưởng luyện theo ngày.
- Nhiệm vụ Thử thách hôm nay ghi nhận thắng bàn Daily hôm nay kể cả khi dùng trợ giúp. Lượt chính thức đủ điều kiện tính chuỗi và được ưu tiên trên bảng.

Sử dụng múi giờ thống nhất, mặc định Asia/Ho_Chi_Minh.

Daily Challenge hoạt động offline và sử dụng thời gian hệ thống, vì vậy không tuyên bố có khả năng chống chỉnh sửa đồng hồ tuyệt đối.

### 9.6. Training Mode

Chế độ luyện tập dành cho người mới.

- Hướng dẫn tương tác.
- Giải thích ý nghĩa các con số.
- Hướng dẫn đặt cờ.
- Hướng dẫn Chord.
- Hướng dẫn nhận diện mẫu Dò mìn.
- Gợi ý nước đi.
- Giải thích từng bước suy luận.
- Tự động giải.
- Undo/Redo.
- Hiển thị xác suất chứa mìn khi có thể tính toán.

Không ảnh hưởng đến bảng xếp hạng chính thức.

### 9.7. Adventure Mode

Gộp Adventure Mode và Campaign Mode thành một chế độ phiêu lưu có tiến trình gồm 30 màn chơi.

Đây là chế độ trọng tâm của sản phẩm.

## 10. Adventure Mode – Gameplay phiêu lưu 2D

Xây dựng bản đồ dạng Tile-based 2D, góc nhìn từ trên xuống, phong cách Pixel Art.

Không chỉ xây dựng màn hình chọn level rồi chuyển sang bàn Dò mìn cổ điển.

Phải có nhân vật, bản đồ, điều khiển di chuyển, vật cản, mìn, kho báu, nhiệm vụ, vật phẩm và cửa thoát hiểm thực sự.

Sử dụng JPanel và Graphics2D để vẽ bản đồ.

Sử dụng Key Bindings để điều khiển bằng WASD hoặc phím mũi tên.

Gameplay diễn ra theo từng ô và theo lượt, không sử dụng hệ thống vật lý thời gian thực phức tạp.

### 10.1. Hệ thống thế giới

Tổng cộng 5 chương, mỗi chương 6 màn:

Chương 1 – Rừng khởi đầu:

- Màn 1 đến 6.
- Hướng dẫn cơ chế phiêu lưu.
- Mìn mật độ thấp.
- Tìm đường đến đích.
- Thu thập kho báu cơ bản.

Chương 2 – Mỏ khoáng sản:

- Màn 7 đến 12.
- Đá chắn.
- Hành lang hẹp.
- Chìa khóa.
- Kho báu.

Chương 3 – Sa mạc cổ đại:

- Màn 13 đến 18.
- Cửa khóa.
- Nhiều mục tiêu.
- Giới hạn lượt di chuyển.

Chương 4 – Vùng đất băng giá:

- Màn 19 đến 24.
- Tầm nhìn giới hạn.
- Cơ chế khám phá.
- Tăng nhu cầu sử dụng vật phẩm.

Chương 5 – Thành trì dung nham:

- Màn 25 đến 30.
- Mật độ mìn cao.
- Bản đồ phức tạp.
- Kết hợp các cơ chế đã học.

Các màn cuối phải khó hơn một cách có chủ đích, không đơn thuần tăng số lượng mìn ngẫu nhiên.

### 10.2. Các loại Tile và thực thể

- Ground: mặt đất.
- Hidden: ô chưa khám phá.
- Revealed: ô đã khám phá.
- Mine: ô chứa mìn.
- Flag: ô được đánh dấu.
- Wall: tường hoặc vật cản.
- Player Spawn: vị trí bắt đầu.
- Treasure: kho báu.
- Key: chìa khóa.
- Locked Door: cửa khóa.
- Exit: cửa thoát hiểm.
- Item Pickup: vật phẩm có thể thu thập.
- Hazard: địa hình nguy hiểm nếu phù hợp.

### 10.3. Cơ chế nhân vật

- Nhân vật có mặc định 3 HP.
- Di chuyển theo bốn hướng.
- Có trạng thái hoạt động và nhận sát thương.
- Không di chuyển xuyên tường hoặc ra ngoài bản đồ.
- Có hiệu ứng di chuyển đơn giản.
- Có thể thay đổi trang phục.
- Có khả năng đánh dấu ô nghi ngờ chứa mìn.
- Có thể sử dụng vật phẩm từ túi đồ.

Cho phép người chơi dò các ô lân cận theo quy tắc nhất quán.

Ô an toàn hiển thị số mìn xung quanh tương tự Minesweeper.

Di chuyển vào mìn gây mất HP hoặc kích hoạt khiên bảo vệ. Mìn đã kích hoạt không được gây sát thương lặp vô hạn.

Khi HP bằng 0, người chơi thua.

### 10.4. Điều kiện hoàn thành màn

Tùy từng màn:

- Thu thập đủ chìa khóa.
- Thu thập đủ vật phẩm nhiệm vụ.
- Mở cửa khóa.
- Đến cửa thoát hiểm.
- Hoàn thành trong thời gian hoặc số lượt quy định.

Không bắt buộc mở toàn bộ bàn như Classic Mode.

### 10.5. Hệ thống sao

Mỗi màn có tối đa 3 sao.

Các tiêu chí có thể bao gồm:

- Hoàn thành màn.
- Đạt mục tiêu phụ.
- Không mất HP hoặc đạt giới hạn thời gian/lượt đi.

Lưu kết quả sao tốt nhất, số lần chơi, thời gian tốt nhất và trạng thái mở khóa.

Hoàn thành màn hiện tại để mở màn tiếp theo.

### 10.6. Quản lý dữ liệu màn chơi

Lưu cấu hình màn chơi dưới dạng JSON hoặc SQLite.

Không tạo 30 class Java riêng cho 30 màn.

Mỗi màn cần có:

- ID.
- Tên.
- Chương.
- Kích thước bản đồ.
- Bản đồ Tile.
- Vị trí nhân vật.
- Vị trí mìn.
- Vị trí kho báu.
- Vị trí chìa khóa.
- Vị trí cửa thoát hiểm.
- Mục tiêu.
- Giới hạn thời gian hoặc lượt đi.
- Điều kiện sao.
- Phần thưởng.
- Phiên bản màn chơi.

Xây dựng Level Validator để kiểm tra dữ liệu, tọa độ, số lượng thực thể và khả năng hoàn thành màn.

Sử dụng BFS hoặc A\* để kiểm tra khả năng tiếp cận mục tiêu; đối với màn có chìa khóa và cửa khóa, cần xét trạng thái đã thu thập chìa khóa.

Phân biệt kiểm tra có đường đi vật lý với kiểm tra người chơi có thể suy luận được đường an toàn.

Toàn bộ 30 màn phải được kiểm tra khả năng hoàn thành. Nếu màn được thiết kế là không cần đoán, phải kiểm chứng thêm khả năng suy luận.

Không tạo những màn chỉ tồn tại trong danh sách nhưng không thể chơi.

## 11. Bộ giải thông minh

Xây dựng Solver độc lập với giao diện.

Solver chỉ được sử dụng trạng thái bàn chơi mà người chơi có thể quan sát.

Không truy cập trực tiếp vị trí mìn ẩn để đưa ra kết luận suy luận.

Các thuật toán:

### Basic Deduction

- Nếu số mìn còn lại bằng 0, các ô chưa mở lân cận được xác định là an toàn.
- Nếu số mìn còn lại bằng số ô chưa mở, các ô đó được xác định là mìn.

### Subset Reasoning

So sánh các tập ô chưa biết và các ràng buộc liên quan để xác định ô an toàn hoặc ô mìn mới.

### Constraint Satisfaction Problem

- Mô hình hóa các ô chưa mở dưới dạng biến nhị phân.
- Xây dựng hệ ràng buộc từ các ô số.
- Phân nhóm các vùng ràng buộc liên thông.
- Duyệt các tổ hợp hợp lệ trong giới hạn tính toán.
- Xác định ô chắc chắn an toàn hoặc chắc chắn chứa mìn.

### Probability Analysis

- Tính xác suất chứa mìn dựa trên các nghiệm hợp lệ.
- Xét số mìn còn lại trên toàn bàn khi cần thiết.
- Đề xuất nước đi có rủi ro thấp.
- Ghi rõ khi xác suất chỉ là ước lượng.
- Không gọi một ô là chắc chắn an toàn nếu xác suất chưa được chứng minh bằng 0.

### Auto Solver

- Thực hiện từng bước giải.
- Có thể tạm dừng và hủy.
- Hiển thị giải thích.
- Điều chỉnh tốc độ giải.
- Chỉ cho phép đoán khi người chơi lựa chọn chế độ luyện tập phù hợp.

Phân biệt cờ người chơi tự đặt và ô mìn đã được chứng minh bởi Solver.

Phát hiện trạng thái ràng buộc mâu thuẫn, cảnh báo người chơi có thể đã đặt cờ sai.

Mọi gợi ý phải có lời giải thích dễ hiểu bằng tiếng Việt.

Các tác vụ tính toán nặng phải xử lý ngoài Swing Event Dispatch Thread bằng SwingWorker hoặc ExecutorService phù hợp.

## 12. Lưu ván chơi, Replay và Undo/Redo

Xây dựng hệ thống quản lý trạng thái và lịch sử hành động thống nhất.

### Save/Load

Lưu những dữ liệu cần thiết:

- ID người chơi.
- Chế độ chơi.
- Kích thước bàn.
- Seed.
- Phiên bản luật chơi và phiên bản sinh bàn.
- Bố trí mìn thực tế.
- Trạng thái từng ô.
- Thời gian đã chơi.
- Trạng thái ván chơi.
- HP.
- Vị trí nhân vật.
- Kho báu và chìa khóa đã thu thập.
- Trạng thái nhiệm vụ.
- Lịch sử hành động.
- Trạng thái sử dụng vật phẩm.
- Điều kiện hợp lệ để xếp hạng.

Hỗ trợ lưu thủ công, tự động lưu trong chế độ phù hợp và tiếp tục ván chơi sau khi đóng ứng dụng.

Time Attack và Daily Challenge đang thi đấu không được phép lưu rồi tải lại theo cách làm khôi phục hoặc kéo dài thời gian thi đấu.

### Replay

- Lưu trạng thái ban đầu và danh sách hành động.
- Ghi thời gian tương đối của từng hành động.
- Ghi vị trí thao tác.
- Ghi thao tác mở ô, đặt cờ, di chuyển, gợi ý và sử dụng vật phẩm.
- Phát lại từ đầu.
- Tạm dừng.
- Tiến/lùi từng bước.
- Tua đến vị trí bất kỳ.
- Điều chỉnh tốc độ 0.5x, 1x, 2x và 4x.
- Hiển thị thông tin người chơi, chế độ và kết quả.

Replay không được trao lại phần thưởng hoặc thay đổi dữ liệu ván chơi gốc.

### Undo/Redo

Áp dụng Command Pattern và Memento Pattern khi phù hợp.

- Hoàn tác hành động.
- Thực hiện lại hành động.
- Xóa nhánh Redo khi có hành động mới.
- Giới hạn bộ nhớ lịch sử hợp lý.
- Khôi phục trạng thái chính xác.

Undo/Redo miễn phí trong Custom và Training.

Adventure sử dụng vật phẩm hoàn tác, nhưng không hoàn tác giao dịch mua hàng, việc tiêu hao vật phẩm hoặc những phần thưởng đã được ghi nhận.

Không cho phép nhân bản Gold, vật phẩm, XP hoặc phần thưởng bằng Save/Load, Replay hay Undo/Redo.

## 13. Cửa hàng và túi đồ

Sử dụng tiền tệ nội bộ Gold.

Không có giao dịch tiền thật hoặc hệ thống thanh toán trực tuyến.

Xây dựng:

- Danh mục vật phẩm.
- Cửa hàng.
- Tìm kiếm và lọc vật phẩm.
- Xem chi tiết.
- Mua vật phẩm.
- Kiểm tra số dư.
- Túi đồ Inventory.
- Sử dụng vật phẩm.
- Trang bị và tháo trang bị.
- Lịch sử giao dịch.
- Lịch sử sử dụng.

Các vật phẩm ban đầu:

1. Khiên bảo vệ: 150 Gold, chặn một lần sát thương.
2. Bình hồi phục: 100 Gold, hồi 1 HP.
3. Máy dò mìn: 200 Gold, phát hiện một ô mìn trong phạm vi.
4. Đèn soi đường: 120 Gold, mở một ô an toàn gần nhân vật.
5. Đồng hồ thời gian: 180 Gold, cộng 30 giây trong màn Adventure có giới hạn thời gian.
6. Thẻ hoàn tác: 250 Gold, hoàn tác một hành động được phép.
7. Trang phục nhân vật: từ 500 Gold.
8. Chủ đề giao diện: từ 750 Gold.

Vật phẩm trực tiếp phát hiện mìn là công cụ hỗ trợ gameplay của Adventure, không được sử dụng như một phần của Solver suy luận logic.

Vật phẩm có hiệu ứng gameplay chỉ được sử dụng trong Adventure.

Vật phẩm trang trí có thể sử dụng ở các chế độ phù hợp.

Thao tác trừ Gold, cập nhật túi đồ và ghi giao dịch phải nằm trong một transaction.

Không cho phép Gold âm hoặc số lượng vật phẩm âm.

Các mức giá và thông số phải được lưu trong cấu hình hoặc CSDL để quản trị viên có thể điều chỉnh.

## 14. Gold, XP và cấp độ

Xây dựng hệ thống phát triển người chơi:

- Gold.
- XP.
- Level từ 1 đến 50.
- Danh hiệu.
- Thanh tiến trình kinh nghiệm.

Gold và XP nhận được từ:

- Hoàn thành ván chơi hợp lệ.
- Hoàn thành màn Adventure.
- Đạt mục tiêu phụ.
- Hoàn thành nhiệm vụ.
- Mở khóa thành tích.
- Daily Challenge.

Thiết kế công thức tăng cấp với lượng XP yêu cầu tăng dần.

Phân biệt phần thưởng hoàn thành lần đầu và phần thưởng chơi lại.

Classic và No Guess thắng với trợ giúp nhận 50% Gold và XP. Daily áp dụng mức 50% cho lần thắng thuộc nhóm luyện đầu tiên trong ngày. Với Custom và Training, ván thắng có trợ giúp nhận 30 Gold và 30 XP một lần mỗi chế độ mỗi ngày, ngoại trừ bàn đã biết hoặc ván đã Undo/Redo.

Không cấp phần thưởng vô hạn thông qua thao tác tạo và thoát ván.

Không cấp phần thưởng hai lần cho cùng một sự kiện.

Lưu lịch sử nhận thưởng và sử dụng transaction khi cập nhật nhiều bảng.

## 15. Thành tích và nhiệm vụ

### Thành tích

Thiết kế tối thiểu 30 thành tích thực tế.

Các nhóm:

- Số ván thắng.
- Kỷ lục thời gian.
- Chuỗi thắng.
- No Guess.
- Adventure.
- Số sao.
- Thu thập kho báu.
- Gold.
- Vật phẩm.
- Daily Challenge.

Mỗi thành tích phải có:

- Tên.
- Mô tả.
- Biểu tượng.
- Điều kiện mở khóa.
- Tiến trình.
- Phần thưởng.
- Thời điểm đạt được.

Không tạo thành tích mà không có điều kiện kiểm tra thực tế.

### Nhiệm vụ

Xây dựng nhiệm vụ ngày và tuần.

Ví dụ:

- Thắng 3 ván Classic.
- Thắng 1 ván No Guess.
- Thắng 2 ván Time Attack.
- Hoàn thành 2 màn Adventure.
- Đạt 3 sao ở 5 màn.
- Hoàn thành 15 ván hợp lệ trong tuần.

Có trạng thái chưa hoàn thành, hoàn thành và đã nhận thưởng.

Theo dõi tiến trình từ sự kiện gameplay thực tế.

Không nhận thưởng trùng lặp.

Phân biệt Daily Challenge với Daily Mission.

## 16. Lịch sử, thống kê và bảng xếp hạng

### Lịch sử chơi

- Hiển thị danh sách ván chơi.
- Tìm kiếm và lọc.
- Lọc theo chế độ.
- Lọc theo độ khó.
- Lọc theo kết quả.
- Lọc theo khoảng thời gian.
- Xem chi tiết ván chơi.
- Mở Replay.
- Phân trang khi có nhiều dữ liệu.

### Thống kê

Tính toán trực tiếp từ SQLite:

- Tổng số ván chơi.
- Số ván thắng, thua và bỏ cuộc.
- Tỷ lệ thắng.
- Thời gian trung bình.
- Kỷ lục tốt nhất.
- Chuỗi thắng hiện tại.
- Chuỗi thắng dài nhất.
- Chế độ chơi phổ biến.
- Tiến trình Adventure.
- Tổng số sao.
- Số nhiệm vụ hoàn thành.
- Gold và XP đã nhận.
- Biểu đồ theo ngày, tuần và tháng.

Sử dụng JFreeChart hoặc giải pháp Swing tương đương.

Không sử dụng dữ liệu ngẫu nhiên hoặc dữ liệu viết cứng làm kết quả thống kê thực tế.

Xử lý trường hợp chưa có dữ liệu và trường hợp chia cho 0.

### Bảng xếp hạng

- Classic theo độ khó.
- No Guess theo cấu hình hợp lệ.
- Time Attack theo cấp độ.
- Daily Challenge theo ngày.
- Adventure theo tiến trình, sao và tiêu chí phù hợp.
- Kỷ lục cá nhân.

Các ván đủ điều kiện đứng trước nhóm ván thắng có trợ giúp, bàn đã biết và luyện Daily. Trong mỗi nhóm xếp theo thời gian. Mỗi người có một dòng đại diện ứng với kết quả ưu tiên nhất trong bộ lọc.

Kết quả có Solver hoặc gợi ý được ghi rõ là ngoài hạng chính thức. Ván bị loại theo luật hoặc kiểm duyệt không đưa lên bảng thành tích công khai.

Các ván chơi lại cùng bàn đã biết không được ghi nhận thành kỷ lục Classic thông thường.

Bảng **Chuyên gia dò mìn (Bảng xếp hạng)** so sánh các tài khoản dùng chung catalog MySQL của bản triển khai. Với MySQL trên cùng máy, game hoạt động offline. Kỷ lục cá nhân có thể hiển thị thêm các nhóm thắng ngoài xếp hạng, có ghi lý do và phân biệt với ván đủ điều kiện.

## 17. Hệ thống quản trị

Xây dựng giao diện Admin riêng bằng Java Swing.

Các chức năng:

- Dashboard tổng quan.
- Quản lý người chơi. Danh sách và CSV của tab Người chơi chỉ gồm tài khoản PLAYER.
- Tìm kiếm và lọc người chơi theo trạng thái.
- Khóa và mở khóa tài khoản.
- Xem tiến trình và lịch sử chơi.
- Quản lý thế giới Adventure.
- Quản lý màn chơi.
- Thêm, sửa, sao chép và bật/tắt màn chơi.
- Xem trước bản đồ.
- Kiểm tra tính hợp lệ của màn chơi.
- Quản lý vật phẩm.
- Quản lý giá bán.
- Quản lý nhiệm vụ.
- Quản lý thành tích.
- Xem lịch sử giao dịch.
- Xem lịch sử sử dụng vật phẩm.
- Quản lý kết quả xếp hạng.
- Loại bỏ kết quả không hợp lệ có ghi lý do.
- Thống kê hệ thống.
- Xuất dữ liệu thống kê CSV.
- Nhật ký quản trị.
- Sao lưu và khôi phục cơ sở dữ liệu.

Ưu tiên vô hiệu hóa dữ liệu thay vì xóa cứng khi dữ liệu đã được tham chiếu bởi lịch sử.

Mọi thao tác quản trị quan trọng phải được ghi nhật ký.

Không hiển thị mật khẩu gốc hoặc mã băm mật khẩu trên giao diện.

Việc khôi phục cơ sở dữ liệu phải có xác nhận, tạo bản sao lưu trước khi ghi đè và đóng các kết nối SQLite liên quan.

## 18. Thiết kế cơ sở dữ liệu

Sử dụng SQLite thông qua JDBC.

Tự động khởi tạo cơ sở dữ liệu trong lần chạy đầu tiên.

Không yêu cầu người dùng cài MySQL, SQL Server hoặc XAMPP.

Các bảng dự kiến:

1. users.
2. user_profiles.
3. user_settings.
4. game_modes.
5. difficulty_levels.
6. game_sessions.
7. game_moves.
8. saved_games.
9. adventure_worlds.
10. adventure_levels.
11. user_level_progress.
12. items.
13. user_inventory.
14. shop_items.
15. transactions.
16. item_usage_logs.
17. achievements.
18. user_achievements.
19. missions.
20. user_missions.
21. daily_challenges.
22. reward_claims.
23. admin_logs.

Có thể bổ sung hoặc gộp bảng nếu cần thiết và có giải thích.

Yêu cầu thiết kế:

- Primary Key.
- Foreign Key.
- Unique Constraint.
- Check Constraint.
- Not Null.
- Default Value.
- Index cho truy vấn phổ biến.
- Transaction.
- Migration có đánh số phiên bản.
- Seed data cho dữ liệu cấu hình.
- Bật Foreign Keys trên từng kết nối SQLite.
- Xử lý lỗi kết nối và truy cập đồng thời phù hợp.

Không tự động xóa database để xử lý lỗi migration.

Tài khoản, tiến trình, lịch sử chơi, vật phẩm và phần thưởng phải được giữ nguyên khi nâng cấp phiên bản.

Không lưu dữ liệu trùng lặp không cần thiết.

Thiết kế ERD đầy đủ và Data Dictionary cho từng bảng, từng cột.

Giải thích lý do sử dụng mỗi bảng, quan hệ giữa các bảng và phân hệ nào sử dụng chúng.

## 19. Thiết kế giao diện UI/UX

Giao diện phải có chất lượng của một game desktop hiện đại, không giống bài tập Java Swing sử dụng giao diện mặc định.

Phong cách:

- Modern Gaming UI cho các màn hình hệ thống.
- Pixel Art 2D cho Adventure.
- Dark Mode và Light Mode.
- Tông màu đồng nhất.
- Thành phần giao diện bo góc.
- Khoảng cách và căn chỉnh hợp lý.
- Icon thống nhất.
- Font chữ rõ ràng, hỗ trợ tiếng Việt.
- Hiệu ứng hover, focus và pressed.
- Animation nhẹ nhàng.
- Có hình ảnh, sprite, tileset và tài nguyên đồ họa phù hợp.

Sử dụng FlatLaf kết hợp các thành phần Swing tùy chỉnh.

Ưu tiên một MainFrame và CardLayout để điều hướng.

Chỉ sử dụng JDialog hoặc cửa sổ phụ khi thực sự cần thiết.

Thiết kế cho màn hình phổ biến như 1366×768 và 1920×1080, đồng thời hỗ trợ thay đổi kích thước cửa sổ.

Không lạm dụng null layout hoặc setBounds với tọa độ cố định.

Các màn hình cần xây dựng:

- Splash Screen.
- Đăng nhập.
- Đăng ký.
- Trang chủ.
- Chọn chế độ chơi.
- Chọn độ khó.
- Custom Configuration.
- Màn chơi Dò mìn.
- Bản đồ Adventure.
- Chọn màn chơi.
- Màn hình Adventure Gameplay.
- Kết quả thắng/thua.
- Ván chơi đã lưu.
- Lịch sử chơi.
- Replay.
- Hồ sơ người chơi.
- Thống kê.
- Bảng xếp hạng.
- Thành tích.
- Nhiệm vụ.
- Cửa hàng.
- Túi đồ.
- Cài đặt.
- Hướng dẫn chơi.
- Các màn hình quản trị.

Mọi nút bấm, điều hướng, biểu mẫu, hộp thoại và chức năng tìm kiếm phải hoạt động đúng.

Hiển thị thông báo phù hợp khi thiếu dữ liệu, thao tác thành công hoặc xảy ra lỗi.

Không hiển thị stack trace thô cho người chơi.

## 20. Hình ảnh, âm thanh và tài nguyên

Tham khảo tài nguyên tại:

- https://kenney.nl/assets
- https://opengameart.org/
- https://itch.io/game-assets/free
- https://lucide.dev/

Chỉ sử dụng tài nguyên có giấy phép phù hợp.

Ghi lại nguồn và giấy phép của từng bộ tài nguyên.

Ưu tiên tài nguyên CC0 hoặc các giấy phép cho phép phân phối theo điều kiện phù hợp.

Không lấy trực tiếp sprite, âm thanh, logo hoặc hình ảnh có bản quyền từ Microsoft Minesweeper.

Nếu chưa tìm được bộ tài nguyên phù hợp, có thể tự tạo đồ họa bằng Java 2D hoặc công cụ tạo tài nguyên hợp lệ, nhưng phải đảm bảo chất lượng nhất quán.

Xây dựng AudioManager hỗ trợ:

- Nhạc nền.
- Âm thanh mở ô.
- Đặt cờ.
- Kích hoạt mìn.
- Nhận sát thương.
- Chiến thắng.
- Thất bại.
- Thu thập vật phẩm.
- Mua hàng.
- Mở khóa thành tích.
- Điều chỉnh âm lượng nhạc nền và hiệu ứng riêng biệt.
- Bật/tắt âm thanh.

Tải tài nguyên thông qua classpath, không sử dụng đường dẫn tuyệt đối phụ thuộc vào máy lập trình.

Xử lý trường hợp thiết bị không hỗ trợ phát âm thanh mà không làm ứng dụng bị crash.

## 21. Cài đặt và đa ngôn ngữ

Các cài đặt:

- Light/Dark Mode.
- Âm lượng nhạc nền.
- Âm lượng hiệu ứng.
- Ngôn ngữ tiếng Việt hoặc tiếng Anh.
- Kích thước ô.
- Tốc độ animation.
- Cách điều khiển.
- Phím tắt.
- Bật/tắt dấu nghi vấn.
- Bật/tắt hiệu ứng.

Lưu cài đặt riêng theo người chơi.

Sử dụng ResourceBundle hoặc cơ chế i18n phù hợp.

Không viết cứng toàn bộ nội dung giao diện trong các class Swing.

## 22. Yêu cầu README.md – Đặc biệt quan trọng

README.md phải được viết bằng tiếng Việt, sử dụng thuật ngữ chuyên ngành chính xác, văn phong rõ ràng và có tính học thuật.

README không được chỉ chứa tên dự án, mô tả ngắn và hướng dẫn chạy.

Đây phải là tài liệu kỹ thuật giúp cả hai thành viên hiểu sâu về toàn bộ dự án, kể cả người không trực tiếp viết một phân hệ.

README.md bắt buộc bao gồm các nội dung sau:

### Phần 1. Tổng quan đề tài

- Lý do chọn đề tài.
- Mục tiêu.
- Phạm vi.
- Đối tượng sử dụng.
- Điểm khác biệt so với game Dò mìn thông thường.
- Những giải thuật và công nghệ được áp dụng.

### Phần 2. Hướng dẫn cài đặt

- Cài JDK 17.
- Kiểm tra JAVA_HOME.
- Kiểm tra java -version.
- Cài Eclipse IDE.
- Cài hoặc sử dụng Maven.
- Import Existing Maven Projects.
- Cấu hình JDK trong Eclipse.
- Update Maven Project.
- Hướng dẫn Run As Java Application.
- Hướng dẫn Debug As Java Application.
- Cách refresh Eclipse khi file được tạo hoặc chỉnh sửa bên ngoài IDE.
- Cách clone dự án từ GitHub.
- Hướng dẫn chạy bằng Command Prompt hoặc PowerShell.
- Hướng dẫn build JAR.
- Hướng dẫn đóng gói và chạy bản phát hành.
- Hướng dẫn xử lý các lỗi môi trường phổ biến.

Các lệnh và đường dẫn phải khớp với cấu trúc dự án thực tế.

### Phần 3. Cấu trúc toàn bộ thư mục

Tạo cây thư mục đầy đủ của các file mã nguồn, tài nguyên, cấu hình, tài liệu và kiểm thử được quản lý trong dự án.

Không chỉ ghi tên các package chính.

Với mỗi thư mục phải giải thích:

- Chứa thành phần gì.
- Mục đích.
- Được phân hệ nào sử dụng.
- Mối liên hệ với các thư mục khác.

### Phần 4. Giải thích tất cả file

Đây là yêu cầu bắt buộc.

Phải lập danh mục toàn bộ file do nhóm phát triển hoặc quản lý.

Bao gồm:

- File Java.
- File SQL.
- File JSON.
- File XML.
- File properties.
- File cấu hình.
- File script.
- File kiểm thử.
- Tài nguyên hình ảnh và âm thanh.
- Các file tài liệu.
- pom.xml.
- .gitignore.
- AGENTS.md.

Đối với mỗi file Java phải giải thích:

1. Đường dẫn đầy đủ.
2. Package.
3. Tên class, interface hoặc enum.
4. Vai trò trong hệ thống.
5. Tại sao cần file này.
6. Các thuộc tính quan trọng.
7. Constructor.
8. Các phương thức quan trọng.
9. Tham số đầu vào.
10. Kiểu dữ liệu trả về.
11. Logic xử lý bên trong.
12. Class nào gọi đến file này.
13. File này gọi đến class hoặc service nào.
14. Tác động đến giao diện.
15. Tác động đến cơ sở dữ liệu.
16. Cách xử lý lỗi.
17. Cách kiểm thử.
18. Những lưu ý khi chỉnh sửa.
19. Ví dụ về luồng hoạt động thực tế.

Không giải thích chung chung kiểu:

"GameEngine.java: xử lý game."

Phải giải thích đủ để thành viên đọc tài liệu có thể biết chính xác file này hoạt động như thế nào, được sử dụng ở đâu và sửa nó sẽ ảnh hưởng đến phần nào.

README.md phải có bảng tra cứu từng file, đường dẫn và mô tả cụ thể.

Đối với những class phức tạp, viết thêm phần phân tích chi tiết trong docs/source-code-guide.md, liên kết trực tiếp từ README.md.

Không được dùng tài liệu tách riêng như một lý do để bỏ qua danh mục file trong README.

Mọi file mã nguồn do nhóm phát triển phải được ghi nhận. Các file Maven tải về, file .class, thư mục target và các sản phẩm build tự sinh có thể giải thích theo nhóm thay vì liệt kê từng file nhị phân.

### Phần 5. Giải thích từng thuật toán

Giải thích:

- Thuật toán sinh mìn.
- Sinh mìn với seed.
- Tính số mìn lân cận.
- BFS.
- Flood Fill.
- Chord.
- Kiểm tra thắng thua.
- Basic Deduction.
- Subset Reasoning.
- CSP.
- Probability Analysis.
- No Guess Generation.
- Kiểm tra đường đi Adventure.
- Level Validator.
- Replay.
- Undo/Redo.
- Hệ thống tính XP.
- Hệ thống tính sao.
- Tính toán thống kê và xếp hạng.

Mỗi thuật toán cần có:

- Mục đích.
- Dữ liệu đầu vào.
- Dữ liệu đầu ra.
- Nguyên lý hoạt động.
- Các bước xử lý.
- Pseudocode.
- Ví dụ minh họa.
- Cấu trúc dữ liệu sử dụng.
- Độ phức tạp thời gian và bộ nhớ khi có thể xác định.
- Class và phương thức triển khai thực tế.
- Các trường hợp ngoại lệ.
- Kết quả kiểm thử.

### Phần 6. Luồng hoạt động toàn bộ chương trình

Mô tả chi tiết từ thời điểm chạy Main.java:

- Khởi tạo cấu hình.
- Khởi tạo SQLite.
- Kiểm tra và chạy migration.
- Nạp dữ liệu mặc định.
- Khởi tạo giao diện.
- Đăng nhập.
- Điều hướng đến trang chủ.
- Chọn chế độ chơi.
- Khởi tạo Game Engine.
- Xử lý thao tác người dùng.
- Cập nhật trạng thái.
- Cập nhật giao diện.
- Kiểm tra thắng thua.
- Ghi lịch sử.
- Trao phần thưởng.
- Cập nhật thành tích.
- Cập nhật nhiệm vụ.
- Cập nhật thống kê.
- Quay về trang chủ.

Mỗi bước cần chỉ rõ file, class và phương thức thực sự được gọi.

### Phần 7. Quy trình nghiệp vụ

Giải thích riêng từng quy trình:

- Đăng ký.
- Đăng nhập.
- Đổi mật khẩu.
- Bắt đầu ván Classic.
- Mở ô.
- Đặt cờ.
- Chord.
- Thắng và thua.
- Lưu và tải ván chơi.
- Sinh bàn No Guess.
- Gợi ý Solver.
- Chạy Auto Solver.
- Daily Challenge.
- Time Attack.
- Training.
- Adventure.
- Di chuyển nhân vật.
- Kích hoạt mìn.
- Thu thập kho báu.
- Thu thập chìa khóa.
- Hoàn thành màn.
- Mở khóa màn.
- Tính sao.
- Mua vật phẩm.
- Sử dụng vật phẩm.
- Nhận Gold và XP.
- Tăng cấp.
- Mở khóa thành tích.
- Hoàn thành nhiệm vụ.
- Nhận thưởng.
- Replay.
- Undo/Redo.
- Tính bảng xếp hạng.
- Quản lý người chơi.
- Quản lý dữ liệu game.
- Sao lưu và khôi phục CSDL.

Sử dụng sơ đồ Mermaid, Flowchart và Sequence Diagram khi phù hợp.

Với mỗi quy trình phải mô tả sự tương tác giữa View, Controller, Service, Engine, DAO và SQLite.

### Phần 8. Phân tích cơ sở dữ liệu

- ERD.
- Danh sách bảng.
- Ý nghĩa từng bảng.
- Ý nghĩa từng cột.
- Kiểu dữ liệu.
- Khóa chính.
- Khóa ngoại.
- Ràng buộc.
- Quan hệ.
- Truy vấn quan trọng.
- Transaction.
- Migration.
- Seed data.
- Những class DAO tương ứng.
- Những chức năng sử dụng từng bảng.

### Phần 9. Hướng dẫn phát triển và chỉnh sửa

Giải thích cụ thể:

- Muốn thay đổi kích thước bàn chơi thì sửa file nào.
- Muốn thêm độ khó thì sửa file nào.
- Muốn thêm chế độ chơi thì làm như thế nào.
- Muốn sửa luật Dò mìn thì sửa ở đâu.
- Muốn sửa thuật toán Solver thì sửa ở đâu.
- Muốn thêm màn Adventure thì cần làm gì.
- Muốn thêm Tile mới thì sửa những thành phần nào.
- Muốn thay sprite nhân vật thì thay tài nguyên nào.
- Muốn thêm vật phẩm thì sửa SQL, dữ liệu và class nào.
- Muốn sửa giá bán thì thực hiện như thế nào.
- Muốn thêm thành tích hoặc nhiệm vụ thì làm ở đâu.
- Muốn sửa công thức Gold và XP thì sửa ở đâu.
- Muốn sửa giao diện thì sửa class nào.
- Muốn thêm ngôn ngữ thì chỉnh file nào.
- Muốn thêm bảng CSDL thì tạo migration như thế nào.
- Muốn thêm chức năng Admin thì đi qua những tầng nào.

Không chỉ hướng dẫn lý thuyết; phải sử dụng đường dẫn và class có thật trong dự án.

### Phần 10. Kiểm thử

- Hướng dẫn chạy JUnit.
- Danh sách test.
- Chức năng được kiểm thử.
- Dữ liệu đầu vào.
- Kết quả mong đợi.
- Kết quả thực tế.
- Các lỗi đã phát hiện.
- Cách khắc phục.
- Những nội dung chưa kiểm thử được.

### Phần 11. Hướng dẫn sử dụng phần mềm

Mô tả cách sử dụng từng màn hình và chế độ chơi.

Bổ sung ảnh chụp thực tế nếu môi trường cho phép.

Không sử dụng ảnh minh họa giả rồi mô tả là ảnh chụp phần mềm thực tế.

### Phần 12. Tài liệu tham khảo

- Repository tham khảo.
- Ứng dụng được khảo sát.
- Tài liệu Java.
- Tài liệu Java Swing.
- Tài liệu SQLite.
- Tài liệu thuật toán.
- Thư viện.
- Tài nguyên đồ họa.
- Giấy phép.

### Quy tắc cập nhật tài liệu

Mỗi khi tạo file mới, thay đổi class, sửa phương thức, thay đổi quy trình hoặc thêm tính năng phải cập nhật README.md và các tài liệu liên quan.

Không viết tài liệu mô tả những file chưa tồn tại như thể đã triển khai.

Phân biệt rõ chức năng dự kiến, đang phát triển, đã triển khai và đã kiểm thử.

Tạo công cụ hoặc test kiểm tra danh mục file trong docs/file-index.md để phát hiện file mã nguồn mới chưa được tài liệu hóa.

Mục tiêu cuối cùng là một thành viên mới có thể đọc README và tài liệu, tự cài đặt, chạy, hiểu mã nguồn, sửa chức năng và giải thích hệ thống mà không cần hỏi lại người viết code.

## 23. Quy định viết mã nguồn và comment

- Tên class, biến, phương thức sử dụng tiếng Anh rõ nghĩa.
- Tuân thủ Java Naming Convention.
- Mã nguồn lưu dưới dạng UTF-8.
- Không đặt tên biến chung chung gây khó hiểu.
- Không viết toàn bộ ứng dụng trong một class lớn.
- Không trộn SQL, xử lý nghiệp vụ và giao diện trong cùng một phương thức.
- Sử dụng SOLID và nguyên tắc giảm phụ thuộc khi phù hợp.
- Hạn chế code trùng lặp.
- Xử lý exception rõ ràng.
- Ghi log lỗi có thông tin cần thiết.
- Không ghi mật khẩu hoặc thông tin xác thực vào log.

Sử dụng Javadoc để giải thích:

- Mục đích của class.
- Trách nhiệm.
- Phương thức công khai quan trọng.
- Tham số.
- Giá trị trả về.
- Exception.
- Điều kiện trước và sau khi thực hiện nếu cần.

Comment bằng tiếng Việt tại các đoạn thuật toán hoặc nghiệp vụ phức tạp.

Không comment từng dòng code một cách máy móc. Tập trung giải thích nguyên nhân, nguyên lý và quyết định kỹ thuật.

## 24. Kiểm thử bắt buộc

Xây dựng Unit Test và Integration Test bằng JUnit 5.

Kiểm thử Game Engine:

- Số lượng mìn chính xác.
- Không trùng vị trí mìn.
- Lượt đầu an toàn.
- Tính số mìn lân cận.
- BFS mở đúng vùng.
- Đặt và bỏ cờ.
- Chord.
- Điều kiện thắng.
- Điều kiện thua.
- Các trường hợp biên.
- Cấu hình Custom không hợp lệ.

Kiểm thử Solver:

- Basic Deduction.
- Subset Reasoning.
- CSP.
- Phát hiện mâu thuẫn.
- Xác suất.
- Giới hạn xử lý.
- Solver không truy cập mìn ẩn.
- No Guess thực sự giải được bằng suy luận.

Kiểm thử Adventure:

- Di chuyển.
- Va chạm.
- Mất HP.
- Khiên bảo vệ.
- Thu thập vật phẩm.
- Chìa khóa.
- Cửa khóa.
- Điều kiện chiến thắng.
- Tính sao.
- Mở khóa màn.
- Tính hợp lệ của toàn bộ 30 màn.

Kiểm thử CSDL:

- Đăng ký trùng tài khoản.
- Xác thực mật khẩu.
- Phân quyền.
- Tài khoản bị khóa.
- Giao dịch mua hàng.
- Gold không âm.
- Inventory không âm.
- Transaction rollback.
- Không nhận thưởng trùng.
- Lưu và tải ván chơi.
- Migration không làm mất dữ liệu.

Kiểm thử hệ thống:

- Replay tái tạo đúng trạng thái.
- Undo/Redo.
- Khởi động lại ứng dụng.
- Thay đổi giao diện.
- Đổi ngôn ngữ.
- Lỗi thiếu tài nguyên.
- Lỗi kết nối database.
- Giao diện không bị treo khi Solver hoạt động.
- Tích hợp giữa các phân hệ.

Sử dụng database tạm riêng cho kiểm thử, không ghi đè dữ liệu người chơi thật.

Chạy mvn clean test và mvn clean package sau các giai đoạn tích hợp.

Thực hiện kiểm thử giao diện thủ công nếu môi trường có khả năng hiển thị GUI.

Nếu không thể chạy GUI, phải ghi rõ chưa xác minh phần tương tác trực quan.

## 25. Yêu cầu hiệu năng và độ ổn định

- Không chạy thuật toán nặng trên EDT.
- Không chạy truy vấn CSDL dài trên EDT.
- Sử dụng SwingWorker hoặc ExecutorService phù hợp.
- Cập nhật thành phần Swing trên EDT.
- Giải phóng timer, listener, audio clip và thread khi rời màn hình.
- Đóng Connection, PreparedStatement và ResultSet đúng cách.
- Không tạo bộ đếm thời gian trùng lặp.
- Không để No Guess chạy vô hạn.
- Không rò rỉ bộ nhớ khi chuyển màn hình.
- Cache tài nguyên đồ họa phù hợp.
- Không tải lại ảnh trong mỗi lần paintComponent.
- Hạn chế thao tác ghi SQLite không cần thiết.
- Kiểm tra khả năng phục hồi khi ứng dụng bị đóng đột ngột.
- Hỗ trợ ghi log để truy tìm lỗi.

## 26. Quy tắc công bằng và bảo toàn dữ liệu

Classic và No Guess chỉ được tính hạng chính thức nếu không sử dụng trợ giúp trái với điều kiện thi.

Custom và Training không tham gia bảng xếp hạng chính thức.

Time Attack và Daily Challenge không hỗ trợ gian lận thông qua Undo, vật phẩm hoặc khôi phục thời gian.

Adventure có cơ chế phần thưởng và xếp hạng riêng.

Khi một ván bị đánh dấu không hợp lệ để xếp hạng, không được khôi phục tính hợp lệ bằng cách tải lại hoặc hoàn tác.

Mọi sự kiện trao thưởng phải có định danh duy nhất và được kiểm soát trong CSDL.

Không tuyên bố có cơ chế chống gian lận tuyệt đối vì SQLite được lưu cục bộ trên máy người dùng.

## 27. Đóng gói và triển khai

Cung cấp:

- Mã nguồn đầy đủ.
- pom.xml hoàn chỉnh.
- Cơ sở dữ liệu được khởi tạo tự động.
- File JAR có khả năng chạy với đầy đủ thư viện cần thiết.
- Script build và chạy ứng dụng trên Windows.
- Hướng dẫn đóng gói bằng jpackage.
- Bộ cài hoặc app-image Windows nếu môi trường cho phép thực sự tạo và kiểm thử.
- README.md.
- Tài liệu phân tích và hướng dẫn mã nguồn.
- Tài liệu kiểm thử.
- CHANGELOG.md.
- THIRD_PARTY_NOTICES.md.

Không sử dụng đường dẫn tuyệt đối như D:\MinefieldAdventure trong logic chương trình.

Thiết lập thư mục dữ liệu có quyền ghi phù hợp trên Windows.

Không ghi database vào bên trong file JAR hoặc thư mục cài đặt không có quyền ghi.

Cấu hình .gitignore để loại bỏ:

- target/.
- File .class.
- Log runtime.
- Database người chơi thật.
- File backup.
- File cấu hình chứa thông tin xác thực.
- Cache.
- File IDE mang tính cá nhân.
- Sản phẩm build lớn.

Giữ lại schema, migration, seed data, tài nguyên hợp lệ và toàn bộ mã nguồn cần thiết để thành viên khác clone và chạy được.

## 28. Phân chia giai đoạn triển khai

### Giai đoạn 1 – Khảo sát và thiết kế

- Nghiên cứu repository.
- Khảo sát sản phẩm hiện có.
- Phân tích yêu cầu.
- Xây dựng Use Case.
- Thiết kế kiến trúc.
- Thiết kế cơ sở dữ liệu.
- Thiết kế gameplay.
- Lập kế hoạch kiểm thử.
- Tạo AGENTS.md.
- Tạo PROJECT_STATUS.md.

### Giai đoạn 2 – Khởi tạo dự án

- Maven.
- JDK 17.
- Java Swing.
- FlatLaf.
- SQLite JDBC.
- Migration.
- Cấu trúc thư mục.
- Main.java.
- Kiểm tra khả năng import Eclipse.

### Giai đoạn 3 – Game Engine

- Board Model.
- Sinh mìn.
- BFS.
- Chord.
- Luật chơi.
- Classic.
- Custom.
- Unit Test.

### Giai đoạn 4 – Giao diện và tài khoản

- MainFrame.
- CardLayout.
- Trang chủ.
- Đăng ký.
- Đăng nhập.
- Hồ sơ.
- Phân quyền.
- Giao diện chơi game.

### Giai đoạn 5 – Quản lý ván chơi

- Save/Load.
- Lịch sử.
- Replay.
- Undo/Redo.
- Quản lý thời gian.

### Giai đoạn 6 – Giải thuật và chế độ nâng cao

- Solver.
- CSP.
- Probability Analysis.
- No Guess.
- Time Attack.
- Daily Challenge.
- Training.

### Giai đoạn 7 – Adventure

- Adventure Engine.
- Tile Map.
- Nhân vật.
- Điều khiển.
- HP.
- Kho báu.
- Chìa khóa.
- Cửa khóa.
- Cửa thoát hiểm.
- Level Validator.
- 5 chương và 30 màn chơi.

### Giai đoạn 8 – Hệ thống phát triển người chơi

- Cửa hàng.
- Inventory.
- Gold.
- XP.
- 50 cấp độ.
- 30 thành tích.
- Nhiệm vụ.
- Phần thưởng.
- Transaction.

### Giai đoạn 9 – Thống kê và quản trị

- Bảng xếp hạng.
- Biểu đồ thống kê.
- Dashboard Admin.
- Quản lý người chơi.
- Quản lý màn chơi.
- Quản lý vật phẩm.
- Quản lý nhiệm vụ.
- Quản lý thành tích.
- Nhật ký.
- Sao lưu và khôi phục.

### Giai đoạn 10 – Hoàn thiện

- Đồ họa.
- Animation.
- Âm thanh.
- Đa ngôn ngữ.
- Kiểm thử tích hợp.
- Sửa lỗi.
- Tối ưu.
- Đóng gói.
- Hoàn thiện README.
- Kiểm tra tất cả tài liệu khớp với mã nguồn thực tế.

Phạm vi ưu tiên:

P0: Game Engine, Classic, Custom, tài khoản, SQLite, giao diện, lưu ván, lịch sử, thống kê và xếp hạng.

P1: Adventure, Solver, No Guess, Replay, Undo/Redo, cửa hàng và túi đồ.

P2: Hoàn thiện 30 màn, Daily Challenge, Time Attack, Training, cấp độ, thành tích, nhiệm vụ, quản trị, âm thanh và đa ngôn ngữ.

P0, P1 và P2 đều là phạm vi sản phẩm cuối cùng. Việc phân mức chỉ nhằm xác định thứ tự triển khai, không phải tự ý loại bỏ tính năng.

#### Đối chiếu tài liệu 10B.3

Đặc tả trên giữ vai trò tiêu chí. Tuyến ứng dụng hiện tại dùng MySQL theo 11A. SQLite được giữ cho tương thích, migration và kiểm thử cục bộ. [Ma trận 38 yêu cầu](docs/final-audit-requirements-matrix.md) ghi bằng chứng, giới hạn Undo/Redo terminal (R16) và mặc định dấu hỏi (R32). [Hồ sơ bàn giao 10B.4](docs/handoff-10b3-to-10b4.md) giữ D-02 chờ Windows sạch và âm thanh thực tế. RC4 là ứng viên, phiên bản 1.0.0 chưa phát hành.

10B.4 đã dựng ứng viên 1.0.0 trong thư mục riêng. Tiêu chí nghiệm thu §30 giữ nguyên. D-02 chờ Windows sạch và kiểm nghe với ứng viên 1.0.0. [Hồ sơ phiên bản](docs/release-1.0.0.md)

## 29. Báo cáo sau mỗi giai đoạn

Sau mỗi giai đoạn, cung cấp báo cáo gồm:

- Mục tiêu giai đoạn.
- Chức năng đã triển khai.
- Danh sách file được tạo.
- Danh sách file được chỉnh sửa.
- Mục đích của từng file.
- Những thay đổi về kiến trúc.
- Những thay đổi về CSDL.
- Các lệnh đã chạy.
- Kết quả build.
- Kết quả kiểm thử.
- Lỗi đã phát hiện.
- Lỗi đã sửa.
- Phần còn thiếu.
- Những nội dung chưa xác minh.
- Hướng dẫn chạy thử trên Eclipse.
- Hướng dẫn sử dụng chức năng vừa triển khai.
- Công việc của giai đoạn tiếp theo.

Cập nhật PROJECT_STATUS.md và CHANGELOG.md.

Trạng thái dự án phải dựa trên chức năng và kết quả kiểm thử thực tế, không tự gán phần trăm tiến độ thiếu căn cứ.

## 30. Tiêu chí nghiệm thu cuối cùng

Dự án chỉ được xem là hoàn thành khi đáp ứng các tiêu chí:

- Import được vào Eclipse.
- Biên dịch thành công với Java 17.
- Maven build thành công.
- Chạy được ứng dụng desktop.
- SQLite tự khởi tạo.
- Các chức năng tài khoản hoạt động.
- Có đầy đủ 7 chế độ chơi.
- Adventure có đủ 30 màn chơi hợp lệ.
- Có Solver và No Guess hoạt động thực tế.
- Có hệ thống lưu và tải ván chơi.
- Replay tái tạo đúng trạng thái.
- Undo/Redo đúng quy tắc.
- Cửa hàng và Inventory hoạt động.
- Vật phẩm có hiệu ứng thực tế.
- Gold và XP được cập nhật chính xác.
- Có 50 cấp độ người chơi.
- Có tối thiểu 30 thành tích có thể mở khóa.
- Nhiệm vụ cập nhật đúng tiến trình.
- Thống kê sử dụng dữ liệu thực tế.
- Bảng xếp hạng tuân thủ điều kiện hợp lệ.
- Admin có đầy đủ quyền quản trị đã thống nhất.
- Giao diện và âm thanh hoạt động.
- Không có nút bấm giả hoặc chức năng chỉ tồn tại trên giao diện.
- Không có lỗi nghiêm trọng làm mất dữ liệu.
- Kiểm thử tự động đạt yêu cầu.
- README mô tả toàn bộ file và logic thực tế.
- Có tài liệu đủ để hai thành viên hiểu và bảo vệ đồ án.
- Có hướng dẫn đóng gói và phân phối ứng dụng.
- Tuân thủ giấy phép mã nguồn và tài nguyên bên thứ ba.

## 31. Bắt đầu thực hiện

Bắt đầu bằng cách kiểm tra workspace, môi trường phát triển và các file hiện có.

Thực hiện khảo sát mã nguồn mở và ứng dụng tham khảo trước khi quyết định kiến trúc cuối cùng.

Tạo bộ tài liệu phân tích, thiết kế, AGENTS.md và PROJECT_STATUS.md.

Sau đó bắt đầu khởi tạo dự án Maven tương thích với Eclipse và triển khai lần lượt các giai đoạn.

Không chỉ dừng lại ở việc phân tích hoặc đưa ra kế hoạch. Sau khi hoàn thành thiết kế, phải trực tiếp tạo mã nguồn, xây dựng chức năng và kiểm thử trong workspace.

Nếu giới hạn phiên làm việc không cho phép hoàn thành toàn bộ dự án, hãy hoàn thành một phần có thể chạy và kiểm thử được, ghi lại chính xác điểm dừng trong PROJECT_STATUS.md để tiếp tục ở phiên sau.

Không đánh dấu các chức năng chưa triển khai là hoàn thành.

Mọi quyết định kỹ thuật quan trọng phải được ghi lại trong tài liệu để cả hai thành viên có thể hiểu, duy trì và giải thích trước giảng viên.
