# Nguồn và cách kiểm chứng

Ngày khảo sát 25/11/2026. Sáu nguồn khởi đầu, hai bộ mã so sánh, giấy phép quan sát được và commit bất biến nằm trong [bảng khảo sát](research.md). Bốn sản phẩm và trang nhà phát hành nằm trong [đối chiếu gameplay](competitive-analysis.md). API GitHub repos, commits và trees đệ quy được dùng để phân biệt lời mô tả với nội dung thật của cây file.

| Nguồn bổ sung đã đọc README và cây file tại commit | Quan sát và quyết định thiết kế |
|---|---|
| [MiguelToller/My2DGame](https://github.com/MiguelToller/My2DGame/tree/c3d0d6ec0e70621c73bea2c99d3b08e1646b33ec) | Có GamePanel, TileManager, res, save.dat và metadata Eclipse. Tách tile cố định khỏi entity di động, cache đồ họa trước khi vẽ. Chưa thấy LICENSE ở gốc. |
| [RyiSnow, hướng dẫn Inventory](https://www.youtube.com/watch?v=s3qS3oZrIqk) và [trang tác giả](https://ryisnow.itch.io/blue-boy-adventure) | Tham khảo bố trí lưới túi đồ, chọn ô, đọc mô tả; game của nhóm dùng giao dịch mua/tiêu hao riêng. URL GitHub RyiSnow/BlueBoyAdventure trả 404 khi kiểm tra; không dùng code hay sprite từ video. |
| [MultiplayerGame](https://github.com/aryanrangra100/MultiplayerGame/tree/088c728c75c485d5a3affd5533b7ade9ac576081) | Java/Swing, điểm người chơi lưu SQLite; repo có sẵn quizgame.db và client/server. Đồ án tạo DB từ migration tại lần chạy đầu, mỗi máy một file. Chưa thấy LICENSE ở gốc. |
| [bradwyatt/Chess](https://github.com/bradwyatt/Chess/tree/22e9a58f8276ac50a5562dd8cb68301f673dce30) | Python/pygame có PGN, bước tiến/lùi và replayed_objects.py. Ý tưởng áp dụng là phát lại chuỗi lệnh chuẩn trên trạng thái đầu. Chưa thấy LICENSE ở gốc. |

## Công nghệ và thuật toán

- [Swing EDT](https://docs.oracle.com/javase/tutorial/uiswing/concurrency/dispatch.html), [custom painting](https://docs.oracle.com/javase/tutorial/uiswing/painting/), [Java 17 jpackage](https://docs.oracle.com/en/java/javase/17/jpackage/).
- [SQLite khóa ngoại](https://sqlite.org/foreignkeys.html), [giao dịch](https://sqlite.org/lang_transaction.html), [phiên bản ứng dụng trong PRAGMA](https://sqlite.org/pragma.html#pragma_user_version).
- [FlatLaf, Java 8+](https://www.formdev.com/flatlaf/), [POM 3.5.4](https://repo.maven.apache.org/maven2/com/formdev/flatlaf/3.5.4/flatlaf-3.5.4.pom), [SQLite JDBC 3.46.1.0, bản cơ sở release 8](https://repo.maven.apache.org/maven2/org/xerial/sqlite-jdbc/3.46.1.0/sqlite-jdbc-3.46.1.0.pom), [JUnit 5.11](https://junit.org/junit5/docs/5.11.0/user-guide/).
- [Gson](https://github.com/google/gson) cho snapshot JSON và [JFreeChart](https://github.com/jfree/jfreechart) cho biểu đồ trong các giai đoạn sử dụng. [Maven](https://maven.apache.org/) và [Eclipse m2e](https://eclipse.dev/m2e/) cho build/import.
- [Nghiên cứu Minesweeper theo ràng buộc](https://fileadmin.cs.lth.se/ai/Proceedings/aaai06/20/AAAI06-344.pdf) và các repo Solver trong research.md. Các số liệu hiệu năng phải đo trên cài đặt của nhóm.
- Nguồn ứng viên cho đồ họa là [Kenney](https://kenney.nl/assets), [OpenGameArt](https://opengameart.org/), [itch.io](https://itch.io/game-assets/free) và [Lucide](https://lucide.dev/). Chưa nhập asset từ các nguồn này.
