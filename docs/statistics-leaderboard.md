# Thống kê, kỷ lục và xếp hạng cục bộ · 9A

## Tuyến MySQL V001

Statistics và Leaderboard dùng `analytics_sessions` với chính sách 9A. Mốc lọc ngày Việt Nam là khoảng nửa mở UTC. CTE báo cáo dùng một tập metadata cho các nhóm. Công thức, đồng hạng, mã loại và Replay giữ quy tắc bên dưới. [SQL và EXPLAIN](mysql-analytics-administration.md).

Trong 0.6.0, `StatisticsDao.stages` giữ kỷ lục sao theo màn logic và tra riêng thời gian/lượt trên layout active. Ba UUID dùng Replay vẫn độc lập. Leaderboard Adventure tính tổng sao và số màn đã thắng. Admin xuất danh sách kết quả với cùng bộ lọc mode, độ khó, ngày, trạng thái kiểm duyệt và tìm kiếm bằng `AdminCsvService`. [Chính sách phiên bản](level-design.md#quản-trị-phiên-bản-060).

## Nguồn và đơn vị

`game_sessions.id` là khóa duy nhất đại diện cho một ván. Kết thúc, lưu lại và khôi phục cập nhật cùng UUID. Replay chỉ đọc archive, vì vậy không tăng số ván. `analytics_sessions` là view V006 áp dụng chung cho lịch sử, thống kê, kỷ lục và bảng hạng. View dùng thời điểm kết thúc UTC cho ván đã kết thúc, thời điểm bắt đầu cho ván đang mở. `game_moves` chỉ được đọc khi người chơi mở Replay, qua luồng hiện có.

`StatisticsService.dashboard` nhận `Analytics.Filter` theo chủ tài khoản, chế độ, độ khó, kết quả, ngày đầu/cuối, điều kiện xếp hạng và độ hạt thời gian. Mỗi báo cáo lấy dữ liệu nhất quán từ một giao dịch đọc. Điểm đầu tính từ 00:00 ngày đầu, điểm cuối loại trừ 00:00 của ngày sau ngày cuối, cả hai đổi từ `Asia/Ho_Chi_Minh` sang UTC. Hôm nay giữ một ngày, bảy và ba mươi ngày tính cả hôm nay, tháng hiện tại bắt đầu ngày 1. Ngày thực tế của dữ liệu phát hành ở UTC+07. Truy vấn gom tuần từ thứ Hai, tháng từ ngày 1.

## Công thức báo cáo

| Chỉ số | Cách tính |
|---|---|
| Tổng ván | COUNT của UUID sau lọc, gồm ván đã kết thúc và đang mở. |
| Thắng, thua, bỏ cuộc, chưa kết thúc | Đếm theo trạng thái lưu. Ván chưa kết thúc có ended_at rỗng và trạng thái đang mở hoặc tạm dừng. |
| Tỷ lệ thắng | `100 × thắng / (thắng + thua)`. Bỏ cuộc và chưa kết thúc nằm ngoài mẫu số. Mẫu số bằng 0 hiển thị dấu gạch. |
| Tổng thời gian chơi | Tổng elapsed_ms của các ván khớp, gồm thời lượng đã ghi W/L, bỏ cuộc và đang mở. |
| Thời gian trung bình | AVG elapsed_ms cho mọi ván trong mẫu. Trung bình thắng chỉ dùng WON. Ví dụ 1 ván thắng 10 giây, 1 thua 20 giây và 1 bỏ cuộc 30 giây cho tỷ lệ thắng 50%, trung bình chung 20 giây, trung bình thắng 10 giây. |
| Chế độ thường chơi | Nhóm theo mode, cộng theo độ khó và tìm giá trị lớn nhất. Các mode đồng hạng cùng xuất hiện. |
| Chuỗi thắng | Lấy các ván bàn có kết quả hợp lệ theo thứ tự `stamp, sequence`. Tổng tiền tố số ván thua đổi nhóm khi có kết quả LOST đủ luật. Dùng nhóm cuối cho chuỗi hiện tại và MAX độ dài nhóm cho kỷ lục chuỗi. |
| Chuỗi Daily | Với mỗi ngày chính thức thắng, lấy `julianday(daily_day) − row_number()`. Các ngày liền nhau có cùng hiệu. Nhóm gần nhất kết thúc hôm nay hoặc hôm qua mới là chuỗi đang giữ. |
| Gold/XP và tiến trình | Số dư và XP từ user_profiles. Gold đã kiếm và XP theo kỳ từ reward_claims. Gold đã chi là tổng quantity × unit_price trong transactions. Thành tích, nhiệm vụ và vật phẩm từ các bảng theo chủ. Sao/Campaign cá nhân đọc user_level_progress của màn chính thức. |

Các chỉ số gameplay và biểu đồ hoạt động theo bộ lọc. Tổng tài khoản, chuỗi và Campaign biểu thị tiến trình toàn thời gian. Biểu đồ XP và Gold có bộ lọc ngày, dùng trực tiếp ledger bởi phần thưởng nhiệm vụ/thành tích không luôn gắn được với một mode. Các biểu đồ ván hiển thị những kỳ có dữ liệu; kỳ trống không sinh điểm. Biểu đồ kỷ lục tích lũy qua `min(min(elapsed_ms)) over(order by period)` trong một mode và preset cụ thể, hiển thị khi có ít nhất hai kỳ. View dùng dữ liệu điểm trung bình hay tỷ lệ của từng kỳ, có khoảng đứt khi mẫu số hoặc thời gian thắng chưa có.

## Chính sách hợp lệ

`analytics_sessions.restriction` ghi lý do về luật và trạng thái cờ gốc. `rejection` bổ sung trạng thái cuối và yêu cầu chứng nhận. Chỉ `rejection IS NULL` biểu thị một chiến thắng xếp hạng được. Hỗ trợ Solver và gợi ý dùng `HELP`, trở lại bàn biết trước dùng `KNOWN_BOARD`, và Custom/Training dùng `PRACTICE`. Dấu loại trước đó, Undo hoặc lượt Daily luyện lại giữ nguyên. Thua, bỏ cuộc, chưa xong và hết hạn thi xuất hiện trong thống kê cá nhân theo bộ lọc. Quyền Replay chỉ áp dụng theo chủ tài khoản. Các phiên thi giữ quy tắc không phục hồi đồng hồ của GameService.

Kỷ lục cá nhân mặc định hiển thị các ván thắng ngoài hạng, có cột ghi lý do. `StatisticsDao.personal` gom theo độ khó, ngày Daily và lý do loại để giữ riêng từng nhóm. Ván nhanh nhất của từng nhóm giữ UUID để mở lại. Trong Thống kê, thời gian tốt nhất là thời gian thấp nhất trong các ván thắng đã kết thúc theo bộ lọc.

Tab **Chuyên gia dò mìn (Bảng xếp hạng)** ưu tiên thắng chính thức. Nếu một người chưa có thắng chính thức theo bộ lọc, bảng lấy chiến thắng nhanh nhất trong nhóm `HELP`, `KNOWN_BOARD` hoặc `DAILY_PRACTICE`. Nhóm luyện đứng sau cả khi có thời gian nhanh hơn. Dữ liệu bị kiểm duyệt vẫn ẩn. Màn **Bảng công bố** và CSV của Admin chỉ dùng nhóm chính thức. Khi MySQL chạy trên máy cài game, ứng dụng dùng kết nối nội bộ và không cần Internet. Mỗi catalog độc lập có bảng riêng.

| Nhóm | Phạm vi và tiêu chí |
|---|---|
| Classic | Preset chuẩn Beginner, Intermediate, Expert hay Master cùng phiên bản luật/sinh bàn. Mỗi preset lấy thời gian thắng ít nhất. |
| No Guess | Cùng preset chuẩn và game có dấu solver xác nhận đúng seed và ô mở. `StatisticsService.verifyNoGuess` nạp tối đa 32 cấu hình mỗi lô và chạy lại `Challenges.verify` ngoài khóa ghi, tối đa ba giây mỗi cấu hình. Lưu kết luận 0/1 khi đã xác định được. Nếu hết ngân sách, ván tiếp tục chờ và có thể kiểm lại khi làm mới. Lịch sử ghi lý do riêng cho bàn chưa có chứng nhận. |
| Time Attack | Preset và hạn thi v1 90, 240, 420, 600 giây tương ứng. Mở tại tâm, thắng trước hạn, dùng thời gian hoàn thành. |
| Daily Challenge | Đúng ngày, lượt chính thức, seed, kích thước, cờ luật, ô mở và phiên bản của daily_challenges. Thời gian nhỏ nhất đứng trước. |
| Adventure | Chỉ kết quả Campaign chính thức có số sao và biên nhận thực. Vật phẩm hợp lệ giữ nguyên chính sách 8A. Mỗi slot lấy sao cao nhất để tính tổng; đứng trước theo tổng sao cao hơn rồi số màn đã hoàn thành. Kỷ lục cá nhân tính riêng số sao cao nhất, thời gian nhỏ nhất và số lượt nhỏ nhất, mỗi mục giữ UUID của chính kết quả. |

Truy vấn xếp hạng bàn và Adventure chỉ lấy tài khoản PLAYER, kể cả khi dữ liệu từ phiên bản cũ còn kết quả của ADMIN. Bản ghi cũ vẫn có thể được xem qua nghiệp vụ lịch sử và kiểm duyệt của Admin.

View so khớp kích thước, mìn, vùng an toàn, tùy chọn dấu hỏi và phiên bản với preset/danh mục thử thách, qua đó kết quả dùng luật khác không gộp vào thời gian chuẩn. Seed và ô mở của các bàn thông thường có thể thay đổi trong một preset. `game_sessions.rank_exclusion` dành cho một quyết định loại kết quả có lý do ở tầng dữ liệu. Nếu có giá trị thì kết quả rời bảng hạng và kỷ lục. Trigger ngăn xóa dấu loại, và migration bảo toàn cờ eligibility gốc. Tiến trình Campaign và lịch sử cá nhân vẫn đọc được ở phạm vi tương ứng. SQLite cục bộ chịu giới hạn về tính toàn vẹn khi người dùng tự sửa file hoặc thay đồng hồ hệ thống.

## Thứ tự, đồng hạng và phân trang

```text
lọc kết quả theo nhóm thi, quyền và điều kiện
nếu là bàn: chọn ROW_NUMBER = 1 theo (thời gian, lúc lập, UUID) của từng tài khoản
nếu là Adventure: nhóm slot theo tài khoản, cộng MAX(sao) và đếm số slot
gán RANK theo thời gian hoặc (sao giảm, số màn giảm)
lấy thứ hạng hiện tại từ tập đã xếp
tìm tên hiển thị, sắp ổn định theo hạng/lúc lập/user_id, lấy 21 dòng
hiển thị 20 dòng và dùng dòng 21 để biết có trang kế
```

Đồng hạng thời gian 1, 1, 3 giữ nguyên khi lọc tên. Tên tiếng Việt tìm theo chữ hoa/thường qua hàm JDBC `display_contains`, với tìm kiếm chuỗi con và dấu tiếng Việt giữ nguyên. Hàng của người chơi hiện tại in đậm, vị trí vẫn hiện nếu ở ngoài trang. Bảng chỉ công bố tên hiển thị, avatar, cấp và chỉ số cho nhóm thi. Tài khoản đang khóa bị loại ở SQL. Mọi API đọc hoặc kiểm chứng đều xác nhận phiên và quyền.

## Dòng dữ liệu và lỗi

```mermaid
sequenceDiagram
  participant F as GameFrame / AnalyticsPanel
  participant W as GameService Writer
  participant S as StatisticsService hoặc LeaderboardService
  participant D as SQLite
  F->>W: Lưu Archive sau kết thúc
  W->>D: Ghi kết quả, journal và thưởng cùng giao dịch hiện có
  F->>S: SwingWorker chụp bộ lọc
  S->>D: Kiểm quyền, xác thực No Guess khi cần, đọc view và gom nhóm
  D-->>S: Tổng, kỷ lục hoặc trang xếp hạng
  S-->>F: Record bất biến, render khi worker còn hiện hành
  F->>W: Mở Replay đúng UUID của kỷ lục đã chọn
  W->>D: Đọc phiên theo chủ và đọc journal
```

`GameFrame.openAnalytics` đợi hàng đợi lưu hiện hành trước khi mở card. `AnalyticsPanel` dừng worker cũ khi đổi lọc, trì hoãn ngắn khi gõ tên hoặc đổi combo và chỉ nhận callback của worker đang hoạt động. Worker lọc dữ liệu ngoài EDT và ngừng khi rời card. `StatisticsChart` nhận dữ liệu đã tổng hợp, dùng màu chữ/nền Look and Feel, cuộn ngang và khai báo trạng thái rỗng. Ngày không hợp lệ hiện hướng dẫn định dạng, SQLException được ghi log có ngữ cảnh và trả thông báo SQLite. `LibraryPanel.description` hiển thị lý do của view; khi mở Playback, bảng bàn đi qua LibraryPanel và Adventure dùng AdventurePanel.

## Bảo trì

- Thêm chỉ số tích lũy bằng một trường trong `Analytics`, truy vấn tổng hợp trong `StatisticsDao` và nhãn tiếng Việt/Anh trong card. Kiểm cả mẫu rỗng và bộ lọc ngày tại biên.
- Thêm biểu đồ qua `StatisticsChart.Data` và danh sách tab của `AnalyticsPanel`. Giá trị thiếu giữ null, các nhãn và đơn vị phải phù hợp trục.
- Đổi điều kiện xếp hạng qua migration mới của view. Giữ luật cũ có phiên bản riêng nếu cần công nhận nhóm trước. Đổi thứ tự phụ hoặc tiêu chí đồng hạng trong LeaderboardDao và kiểm lại tìm kiếm, vị trí bản thân cùng phân trang.
- Thêm bộ lọc tại `Analytics.Filter`, `StatisticsDao.where` và phần điều khiển Swing. Bind tham số từ người dùng và kiểm khi đổi bộ lọc nhanh.

[Tra API theo file](source-code-guide.md#thống-kê-và-xếp-hạng-9a) · [Kế hoạch kiểm thử](test-plan.md#nghiệm-thu-9a).

V007 bổ sung quyết định quản trị `admin_exclusion_id`. Bảng công bố và phần kỷ lục đủ điều kiện dùng `rejection IS NULL`. `gameplay_rejection` giữ nguyên điều kiện gốc, nên khôi phục chỉ gỡ quyết định còn hiệu lực của Admin. Dấu loại cũ V006 tiếp tục áp dụng. [Quy trình quản trị và audit](admin-system.md#người-chơi-kết-quả-và-replay).
