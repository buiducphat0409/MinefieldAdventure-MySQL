# Use case và ranh giới giao dịch

Các luồng là thiết kế đích. “Người chơi” trong các nghiệp vụ lâu dài yêu cầu PLAYER/ADMIN đang hoạt động. Mỗi lệnh ghi xác minh lại vai trò, khóa và quyền sở hữu bên trong giao dịch.

| Mã, tác nhân / tiền điều kiện | Luồng thành công | Ngoại lệ và hậu điều kiện |
|---|---|---|
| UC01 Người vận hành, DB mới | Auth → Controller → Service nhập tên và mật khẩu admin → băm PBKDF2 với salt → DAO ghi admin đầu tiên + profile trong cùng transaction | Kiểm tra lại chưa có admin khi chiếm quyền ghi; hai cửa sổ chỉ một thành công. |
| UC02 Khách/PLAYER | Đăng ký và xác nhận mật khẩu → chuẩn hóa tên → thêm user/profile. Đăng nhập kiểm tra hash, lock → session; đăng xuất hủy session. Sửa tên/avatar hoặc đổi mật khẩu sau xác thực lại | Tên trùng bị UNIQUE chặn; khóa giữa phiên làm service từ chối. Khách dùng dữ liệu RAM. |
| UC03 Người chơi/khách chọn Classic hoặc Custom | Controller kiểm tra cấu hình → engine READY; mở đầu sinh board, BFS → cập nhật số/mìn/tiến độ; cờ, chord; kết thúc bởi ô nổ hoặc mở đủ | Cờ chặn mở, chord sai có thể thua; chơi lại cùng layout mất quyền kỷ lục; guest không ghi lịch sử. |
| UC04 PLAYER được phép lưu | Controller → service xác minh chủ/mode → DAO lưu snapshot version + cursor và log lệnh → tải lại sau restart | Dữ liệu sai version/không đầy đủ báo lỗi, giữ bản cũ; eligibility lấy cờ xấu đã lưu bền. |
| UC05 Người xem lịch sử | DAO đọc trạng thái đầu + moves; controller replay gọi engine cô lập, seek từ checkpoint, phát/tạm dừng/đổi tốc độ | Hết log dừng timer; không phát sự kiện thưởng hoặc sửa ván gốc. Undo/redo của ván sống xóa redo khi rẽ nhánh. |
| UC06 PLAYER yêu cầu No Guess | Worker lấy ứng viên, áp dụng chuỗi suy luận chắc chắn trên public board; thắng mô phỏng → giao layout; lưu dấu chứng minh | Hủy, kẹt, mâu thuẫn hay hết hạn → loại bàn. Không trả bàn ngẫu nhiên dưới nhãn đã duyệt. |
| UC07 PLAYER thi theo giờ/ngày | Time Attack xác lập deadline; Daily lấy bản ghi ngày, cấu hình và ô đầu → chiếm lượt thi → kết quả hợp lệ cập nhật hạng/thưởng | Hết giờ thua; thoát tính bỏ thi; luyện lại Daily không cấp thưởng ngày. |
| UC08 Người mới vào Training | View hướng dẫn tình huống → người chơi cờ/chord → solver cho lý do, xác suất và chạy từng bước, có thể pause/hủy | Không tìm thấy bằng chứng thì báo rủi ro; chỉ Training được bật tùy chọn đoán. |
| UC09 PLAYER đã mở màn Adventure | Service lấy level version → validator → engine 4 hướng; dò/cờ, va chạm, mở cửa nếu có chìa, thu kho báu/HP; tới exit đủ điều kiện → tính sao/mở màn kế | Mìn đã kích hoạt không trừ HP lần 2; HP=0 hoặc hết giới hạn thì thua; lưu max sao và min thời gian. |
| UC10 PLAYER đủ Gold | Shop tìm/lọc/xem chi tiết, service định giá từ DB → trừ Gold có điều kiện + tăng kho + ghi giao dịch; use/equip ghi log và trạng thái/snapshot cùng transaction | Thiếu Gold/kho, hiệu ứng vô ích hoặc mode không cho phép → rollback; replay/undo không hoàn tiêu hao. |
| UC11 Service nhận kết quả/PLAYER nhận thưởng | Xử lý sự kiện duy nhất → cộng Gold/XP, tính cấp, cập nhật progress thành tích/nhiệm vụ; claim theo kỳ → lưu sổ thưởng | Nhận lại/bấm đôi → không thay đổi số dư. Tạo rồi thoát không tạo nguồn thưởng. |
| UC12 PLAYER xem hồ sơ/hạng | Controller yêu cầu DAO lọc lịch sử theo mode/khó/ngày/kết quả, phân trang → mở replay; biểu đồ/truy vấn tổng hợp từ SQLite | Chưa có dữ liệu hiện trạng thái trống; loại ván cấm hỗ trợ, bàn đã biết; ties dùng thời gian rồi ID. |
| UC13 ADMIN | Service xác thực admin → tìm/khóa người chơi, xem lịch sử, phiên bản hóa level, validate trước bật, quản lý hàng/giá/nhiệm vụ/thành tích, loại hạng có lý do, xuất CSV | Vô hiệu hóa bản ghi còn được tham chiếu; ghi audit trong cùng transaction với mutation. |
| UC14 ADMIN khôi phục | Chọn bản sao → xác nhận → ngừng ghi/đóng kết nối → tạo backup hiện hành → kiểm tra integrity, foreign keys, version của bản tạm → thay thế nguyên tử và mở lại | Bản hỏng/hủy → giữ DB hiện hành; lỗi sau thay → phục hồi từ bản sao. |
| UC15 Người chơi cấu hình | Settings đọc/lưu cài đặt theo tài khoản; theme, ngôn ngữ, âm lượng riêng, hiệu ứng, shortcut và kích thước ô được áp dụng tại view | Dùng mặc định khi thiếu cấu hình; không có thiết bị âm thanh vẫn chơi được. |

```mermaid
sequenceDiagram
  actor P as Người chơi
  participant V as View
  participant C as Controller
  participant E as Engine
  participant S as SessionService
  participant D as DAO và SQLite
  P->>V: Mở ô
  V->>C: Hàng và cột
  C->>E: reveal
  E-->>C: Các ô thay đổi và trạng thái
  C-->>V: Vẽ lại
  opt Ván tài khoản kết thúc
    C->>S: Kết quả và mã sự kiện
    S->>D: Transaction lịch sử, thưởng, tiến trình
    D-->>S: Commit hoặc rollback toàn bộ
    S-->>V: Kết quả ghi nhận
  end
```

## UC04/UC05 đã nối với UI

GameFrame.persist → Writer.save → GameDao.write. LibraryPanel gọi GameService.load để trả board sống hoặc GameService.replay để tạo con trỏ chỉ đọc. GameRun.restore kiểm log từ đầu đến ảnh cuối.

## Luồng có thể thao tác trong bản 0.2.0

| Thao tác | Điểm gọi và dữ liệu trả về | Điều kiện kết thúc |
|---|---|---|
| Lưu thủ công | Nút Lưu → GameFrame.persist → GameRun.archive → GameService.Writer.save → GameDao.write. Sau commit, callback EDT hiện xác nhận cho đúng ván. | Cùng UUID, revision mới. |
| Tự lưu | BoardCanvas → GameController.act/command → GameRun.execute → GameFrame.changed → persist. begin, leaveGame và windowClosing cũng dùng writer. Executor một luồng giữ thứ tự. | Chỉ lệnh có hiệu lực nối game_moves. Khách giữ ván trong bộ nhớ của lượt chơi. |
| Tiếp tục | GameFrame.library(true) → LibraryPanel.fetch → GameService.list. Tiếp tục → GameService.load → GameDao.read → GameRun.restore → GameFrame.begin với Writer đã có revision. | Kiểm owner, phiên, version, thứ tự, slot khớp. Lỗi hiển thị trên UI, DB giữ nguyên. |
| Xóa bản lưu | LibraryPanel yêu cầu xác nhận → GameService.discard → đọc ván → ABANDON → GameDao.write. | Lịch sử còn, slot biến mất. |
| Ghi và xem lịch sử | GameDao.write cập nhật cùng game_sessions.id, kể cả WON/LOST/ABANDONED. GameFrame.library(false) → LibraryPanel.fetch → GameDao.list lọc theo chủ; lọc mode/trạng thái, chuỗi mã ván/mode/độ khó/ngày và phân trang 20 dòng. | Chọn Chi tiết để xem tên người chơi, mã ván, bàn, thời gian, kết quả và lý do mất hạng. |
| Replay | LibraryPanel → GameService.replay → GameDao.read → kiểm GameRun.restore → LibraryPanel.playback → GameRun.Replay.seek → BoardCanvas chỉ vẽ. | Thanh tua, về đầu, tiến/lùi, tạm dừng/tiếp tục và 4 tốc độ. Tua dài có worker hủy được. |
| Undo/Redo | GameFrame → GameController.command → GameRun.apply → Board.restore. Mỗi nhánh giữ tối đa 80 ảnh, nhánh redo bị xóa bởi nước bàn mới. | Phục hồi bàn và đồng hồ, lý do loại hạng nằm ngoài memento. |
| Gợi ý | SolverPanel.analyze(false) → HINT → Board.observe → worker Solver.analyze → Result.next → BoardCanvas.analysis và lời giải thích. | Ghi dùng trợ giúp vào journal. Cờ sai có cảnh báo. |
| Auto Solver | SolverPanel.analyze(true) → Solver.Result.next → Challenges.perform → GameRun.execute → GameFrame.changed. Timer hẹn lần kế ở tốc độ chọn. | Dừng khi thắng/thua, hết nước có chứng minh hoặc người chơi dừng. Chỉ Training được bật đoán. |
| No Guess | Chọn độ khó và ô đầu → GameFrame.generate → Challenges.generate/verify → Board.observe → Solver.analyze → mở/đánh dấu trong mô phỏng. | Chỉ khi WON mới gọi begin cho đúng ứng viên. Nút Hủy và trường hợp hết ngân sách đưa về trang chọn. |
| Time Attack | GameFrame.start → Challenges.timeLimit → GameRun OPEN ở tâm → GameFrame.refresh/execute kiểm hạn → EXPIRE hoặc kết quả từ Board. | GameDao lưu journal và kết quả riêng theo mode/độ khó, không tạo slot. |
| Daily | GameFrame.startDaily → GameService.daily → Challenges.daily → nhận cấu hình ngày/chiếm lượt dưới khóa → GameDao.write → GameFrame.begin. GameService.streak đếm ngày thắng. | Thi lại thành DAILY_PRACTICE; không khôi phục lượt thi sau khi thoát. |
| Training | GameFrame.start → Challenges.lesson hoặc Board(preset) → GameFrame.showGame → SolverPanel và BoardCanvas. GameFrame.refresh cập nhật hướng dẫn theo ô mở/cờ/chord. | Cùng bàn → tình huống ban đầu. Luyện tự do dùng cả bốn độ khó. |

```mermaid
sequenceDiagram
    participant V as GameFrame / SolverPanel (EDT)
    participant E as Board / GameRun
    participant W as SwingWorker
    participant S as Solver / ModelCounter
    V->>E: observe trước khi giải + ghi lệnh HINT
    V->>W: Observation, giới hạn và cờ hủy
    W->>S: analyze
    S-->>W: Result và Finding
    W-->>V: done, kiểm màn hình và revision
    V->>V: vẽ xác suất và giải thích
    opt Một bước hoặc tự động trong Training
        V->>E: Challenges.perform
        E-->>V: trạng thái mới
    end
```

## UC11 · Tiến trình và nhận thưởng 8B

Người chơi hoàn thành ván đủ điều kiện. Writer giữ khóa ghi, lưu kết quả và gọi ProgressionService để cộng XP, cập nhật mục tiêu trong kỳ, mở khóa thành tích và trả thông báo sau COMMIT. Người chơi mở Tiến trình, chọn mục tiêu đã hoàn thành và nhận Gold/XP. Service kiểm quyền, trạng thái, khóa sự kiện và số dư trong một giao dịch. Nhiệm vụ hết kỳ chỉ nhận được nếu đã hoàn thành trong kỳ. [Sequence diagram và các nhánh](progression-system.md#nghiệp-vụ-thứ-tự-cập-nhật-và-lỗi).
