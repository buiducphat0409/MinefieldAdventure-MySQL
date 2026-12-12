# Thiết kế gameplay

## Hoàn thành ván trên MySQL

Luồng 11A.3b giữ quy tắc Gold theo chế độ và XP từ progression/xp.properties. Campaign giữ sao theo mã logic và kỷ lục theo phiên bản. [Triển khai](mysql-adventure-economy-progression.md).

## Hiển thị từ 10A.1

Mặt ô Dò mìn có icon cờ, mìn, đánh dấu sai, viền hover/focus và hai bảng màu clue 1–8. Adventure dùng lớp nền theo chương, lớp vật thể, lớp người chơi và clue. Bản đồ Campaign kết nối trực tiếp với tuyến chính thức 30 màn. Trang phục kiểm lâm và chủ đề hoàng hôn đọc trạng thái sở hữu/trang bị của Shop. [Design System](ui-design-system.md) · [Quy tắc tài nguyên](assets-guide.md).

0.6.0 giữ bảy chế độ, danh mục gốc và tuyến Adventure 30 màn. Mỗi lần mua dùng báo giá hiện hành ở lúc xác nhận. Việc ngừng bán giữ khả năng dùng/trang bị đồ sở hữu. Bản phát hành Adventure mới được thử ba sao trước khi áp dụng. Các quyền thưởng đang có giữ theo ảnh đã ghi, còn mục tiêu của instance mới dùng cấu hình hiện hành. [Quản trị 0.6.0](admin-system.md#quản-trị-nội-dung-và-dữ-liệu--060).

| Chế độ | Thiết lập, vòng chơi và kết quả | Hỗ trợ và điều kiện cạnh tranh |
|---|---|---|
| Classic | Beginner 9×9/10, Intermediate 16×16/40, Expert 16×30/99, Master 24×30/180 (hàng × cột/mìn). Thắng khi mở hết ô an toàn, thua khi mở mìn. | Xếp hạng theo preset và thời gian, chỉ người chơi tài khoản. Hint/solver/undo hoặc chơi bàn đã biết làm mất quyền hạng. |
| Custom | Kích thước 2–60 mỗi chiều, 1 đến diện tích trừ 1 mìn, seed long tùy chọn, ưu tiên vùng 3×3 hoặc chỉ ô đầu, tùy chọn nghi vấn và hỗ trợ. Bàn lớn cuộn được. | Undo/redo miễn phí; không lên hạng chính. |
| No Guess | Sinh sau khi biết ô đầu, worker kiểm nghiệm đến khi tất cả ô an toàn đã mở; hiển thị GENERATING, hủy được. | Bản 0.2.0 giới hạn 100 ứng viên và 3 giây mỗi yêu cầu. Hết hạn báo chưa tìm được. |
| Time Attack | Chọn độ khó; đồng hồ đếm ngược, cảnh báo gần 0, hết giờ thua. | Cấm tạm dừng, undo, solver, item và khôi phục thời gian. Hạng riêng theo độ khó. |
| Daily | Lấy ngày tại Asia/Ho_Chi_Minh, cấu hình và phiên bản sinh bàn tạo seed ổn định bằng SHA-256; lưu ô đầu cố định. | Lượt thi đầu tiên được chiếm ngay khi bắt đầu; các lần sau luyện tập. Streak tính trên ngày liền kề đã hoàn thành, thưởng duy nhất theo ngày. |
| Training | Tình huống tương tác số–cờ–chord–mẫu, gợi ý có giải thích, hiển thị xác suất, solver từng bước/chạy tự động chỉnh tốc độ. | Khách vào được, undo/redo miễn phí; chỉ đoán nếu người chơi chủ động bật. |
| Adventure | 5 thế giới × 6 màn theo lượt. Di chuyển WASD/mũi tên, dò ô kề/cờ, 3 HP. Tile gồm ground, hidden/revealed, mine/flag, wall, spawn, treasure, key, locked door, exit, pickup và hazard tùy màn. | Vật phẩm gameplay chỉ dùng ở đây, hạng theo tiến trình/sao. Mỗi mìn chỉ gây sát thương một lần, khiên chặn một lần. |

## Thiết kế màn Adventure

| Chương | Màn | Đường tăng độ khó và mục tiêu |
|---|---|---|
| Rừng khởi đầu | 1–6 | Dạy từng bước di chuyển, số lân cận, cờ, né mìn, nhánh kho báu rồi phối hợp trên đường ra. |
| Mỏ khoáng sản | 7–12 | Tường đá, hành lang một ô, chìa nằm ở nhánh phụ, quyết định đi vòng để lấy kho báu. |
| Sa mạc cổ đại | 13–18 | Cụm cửa khóa, thứ tự lấy chìa, mục tiêu kép với ngân sách lượt. |
| Vùng đất băng giá | 19–24 | Tầm nhìn giới hạn, vòng quay lại mốc đã mở, lựa chọn dùng đèn hoặc dò kề. |
| Thành trì dung nham | 25–30 | Kết hợp cửa, sương, ngã rẽ, mục tiêu phụ và đường dài có ngân sách máu/lượt. |

Mỗi phiên bản level quy định tile map, kích thước, tọa độ, spawn/exit, mục tiêu/chìa cần có, giới hạn lượt/giây, thưởng và điều kiện sao. Sao 1 cho tới exit đủ điều kiện, sao 2 nếu đạt mục tiêu phụ, sao 3 nếu đồng thời đạt ngưỡng HP/lượt/giờ của màn. Cập nhật bestStars=max, bestTime=min khi thắng; tăng số lần và mở màn tiếp theo trong giao dịch. Validator tìm trạng thái (vị trí, khóa đã nhặt, cửa đã mở, mục tiêu, lượt, HP, mìn đã nổ) với ngân sách phù hợp. Đường đi vật lý và chứng nhận có thể suy luận là hai phép thử riêng.

## Kinh tế và tiến trình đích

Khiên 150 Gold, bình hồi 1 HP 100, máy dò mìn 200, đèn mở ô an toàn kề 120, cộng 30 giây 180, thẻ undo 250, trang phục từ 500, theme từ 750. Không tiêu bình khi HP đã đầy hoặc đồng hồ khi màn vô thời hạn. Giá tại thời điểm mua lưu trong giao dịch. Trang phục/theme trang bị theo slot. Giá và thông số quản trị được.

Đề xuất ngưỡng tăng từ cấp L sang L+1 là 100L XP (tổng tới cấp L là 50L(L−1), chặn cấp 50). Cộng XP theo event hoàn thành; thưởng lần đầu và thưởng chơi lại là hai quy tắc riêng. 30 thành tích thiết kế theo 10 nhóm × 3 ngưỡng: thắng 1/10/50 ván, Beginner ≤180/120/60 giây, chuỗi thắng 3/5/10, No Guess 1/5/20, hoàn thành màn 1/12/30, sao 3/30/90, kho báu 1/20/100, tổng Gold kiếm 100/1000/5000, dùng item 1/10/50 và Daily 1/7/30. Từng định nghĩa cần tên, icon, điều kiện, thưởng; cập nhật từ sự kiện thật. Nhiệm vụ ngày/tuần có kỳ riêng, ví dụ thắng 3 Classic/ngày hoặc hoàn thành 15 ván hợp lệ/tuần; ngày Daily Challenge không thay thế kỳ nhiệm vụ.

## Điều khiển và phản hồi

Revealing ô số khi số cờ kề bằng gợi ý sẽ chord; cờ sai có thể nổ. Ô nghi vấn có thể mở trực tiếp. Đồng hồ bắt đầu khi mở lần đầu; số mìn hiển thị bằng số mìn trừ số cờ, có thể âm khi người chơi đặt dư. Sau khi thua, phân biệt ô nổ với các mìn khác. Người chơi có thể bắt đầu lại bằng seed mới hoặc bố trí cũ; lượt đầu của bàn cũ được giữ để tái lập đúng mìn.

## Quy tắc lưu và lịch sử đã tích hợp

Classic và Custom của tài khoản tự lưu sau lệnh. Về trang chủ giữ ván, Bỏ cuộc đóng ván. Bản đã kết thúc vẫn có replay. Custom dùng tối đa 80 memento, chơi lại bố trí cũ mất quyền hạng.

## Luật đang áp dụng ở phiên bản 0.2.0

| Chế độ | Ai chơi | Lưu/tiếp tục | Hỗ trợ và điều kiện xếp hạng |
|---|---|---|---|
| Classic | Tài khoản, khách | Tài khoản có slot | Phân tích làm mất hạng vĩnh viễn. |
| Custom | Tài khoản, khách | Tài khoản có slot | Undo/Redo, gợi ý. Thuộc nhóm luyện tập. |
| Training | Tài khoản, khách | Tài khoản có slot | Bài hướng dẫn 3×4 hoặc luyện tự do trên preset. Có gợi ý, lớp xác suất, giải từng bước, tự động, hoàn tác, chơi lại. |
| No Guess | Tài khoản | Có slot | Chọn hàng/cột mở đầu và mức khó. Chơi bình thường sau khi chứng nhận. Phân tích hoặc chơi lại bàn đã biết loại khỏi hạng. |
| Time Attack | Tài khoản | Chỉ lịch sử và Replay | Beginner 90 giây, Intermediate 240, Expert 420, Master 600. Tự mở tâm. 10 giây cuối có cảnh báo. |
| Daily | Tài khoản | Chỉ lịch sử và Replay | Intermediate, một bàn chung/ngày và một lượt chính thức/tài khoản/ngày. Về trang chủ giữa ván tính bỏ cuộc. Lần sau luyện lại. |

Bàn mới có UUID mới. Dùng lại layout đã biết đánh dấu KNOWN_BOARD. Lịch sử lưu cả lượt chưa kết thúc và kết quả cuối. Việc xem Replay không sinh lượt chơi. Gold và túi đồ hoạt động từ 8A.1, hiệu ứng vật phẩm từ 8A.2 và XP từ 8B. Ứng dụng offline sử dụng đồng hồ ngày của Windows. Thay đồng hồ hệ thống có thể thay ngày thử thách, nên Daily chỉ bảo đảm nhất quán theo ngày mà máy ghi nhận.

## Luật sử dụng trong năm màn 7A

Mỗi bước hợp lệ qua một cạnh tiêu hao một lượt. Di chuyển vào mìn đã nổ có thể đi tiếp và clue vẫn tính mìn đó. Một chìa mở được một cửa bất kỳ, tiêu hao ngay khi bước qua lần đầu. Cờ/pause/resume không tốn lượt. Đến exit cần đồng thời thỏa tất cả mục tiêu bắt buộc, ưu tiên thắng ở bước cuối còn cho phép. Bước vào số 0 mở thông tin bốn ô kề trong tầm nhìn. Rừng tập đọc số và thu báu. Mỏ tập chìa và hành lang. Sa mạc cần hai chìa, hai cửa, hai báu trong 18 bước. Băng cho tầm nhìn 2 ô. Dung nham có 38 bước, 180 giây, sát thương 2 và mục tiêu phụ lấy hai báu. [Luật chi tiết, cách xử lý thời gian và sao](adventure-engine.md).

## Tuyến thử lịch sử 7B.1

Tuyến thử chỉ chứa các màn 1, 7, 13, 19, 25 (vị trí đầu từng chương). Chiến thắng mở đúng phần tử kế của manifest. Các vị trí còn thiếu được ghi “Chưa có nội dung”. Khi có đủ dữ liệu, manifest 1 đến 30 sẽ dùng cùng luật kế tiếp, gồm ranh giới 6→7, 12→13, 18→19 và 24→25. Tài khoản được chơi lại mọi màn đã mở. Một lần bắt đầu mới tăng attempts, load không tăng. Chiến thắng được 1 sao, đạt toàn bộ optional thêm 1, đồng thời đạt toàn bộ stars thêm 1. Kỷ lục thời gian và lượt lấy riêng từng giá trị nhỏ nhất trong các lần thắng. Sa mạc và Dung nham vẫn INCONCLUSIVE ở cấp suy luận.

## Campaign 0.4.0

Năm chương, mỗi chương sáu màn theo thứ tự 1–30. Chiến thắng ở 6, 12, 18, 24 mở chương tiếp. Màn 30 hoàn thành chiến dịch, người chơi có thể quay lại cải thiện sao hoặc hai kỷ lục riêng. Mỗi màn có 1★ khi thắng, 2★ khi đạt hết mục tiêu phụ, 3★ khi đạt thêm điều kiện hiệu suất. Dữ liệu cân bằng lấy từ các đường có thể chơi thật. [Tên, bản đồ, ngưỡng, ý đồ và kết quả của 30 màn](level-design.md).

## Gold và cửa hàng 8A.1

| Kết quả mới được ghi | Gold | Khóa trong reward_claims |
|---|---:|---|
| Classic hợp lệ | 60 | `win:CLASSIC:<UUID>` |
| No Guess hoặc Time Attack hợp lệ | 80 | `win:<mode>:<UUID>` |
| Daily chính thức thắng | 120 | `daily:<ngày Việt Nam>` |
| Adventure chính thức | 80 cho lần thắng đầu + 20 mỗi sao tăng so với kỷ lục | `adventure:<số màn>:<UUID>` |

Ví dụ lần đầu đạt ba sao cho 140 Gold, đủ mua một bình hồi phục và còn 40 Gold. Lần đầu nhận một sao cho 100 Gold. Cải thiện từ một lên ba sao ở ván mới nhận thêm 40 Gold. Chơi lại cùng số sao hoặc thấp hơn cho 0. Với bàn dò mìn, điều kiện hợp lệ dùng dấu rank_eligible đã ghi trong SQLite. Khách, luyện tập, kết quả dùng hỗ trợ, bàn đã biết, lượt Daily luyện tập, thua và bỏ cuộc không có sự kiện Gold. Hệ thống chỉ xét các phiên mới kể từ V004. Mở snapshot của phiên đủ điều kiện tiếp tục cùng UUID, Gold chỉ đến khi thắng. 

V004 nạp sáu vật phẩm tiêu hao và hai vật phẩm trang trí. Mỗi giao dịch mua 1–99 vật phẩm tiêu hao, một bản cho mỗi loại trang trí cụ thể. SQLite giữ giá từng đơn vị tại lúc xác nhận và lượng sở hữu thực. Ở 8A.2a, Shop và Inventory mô tả cách sử dụng Bình hồi phục. Các vật phẩm còn lại hiển thị hiệu ứng dự kiến. [Thao tác cửa hàng](user-guide.md#cửa-hàng-túi-đồ-và-lịch-sử-gold).

## Bình hồi phục 8A.2a

Giá danh mục 100 Gold. Một bình hồi đúng 1 HP khi ván Adventure đang chạy, thời gian còn hiệu lực và HP thấp hơn tối đa. Ván tạm dừng cần tiếp tục trước khi dùng. Dùng bình không tốn lượt di chuyển. Các mục tiêu HP tiếp tục xét số HP còn lại tại thời điểm thắng. Result.assists ghi số lượt dùng vật phẩm, tách khỏi số lượt di chuyển. Vật phẩm vẫn có thể dùng sau khi ngừng bán nếu người chơi đã sở hữu.

## Luật vật phẩm 0.5.0

| Vật phẩm | Điều kiện và hiệu ứng |
|---|---|
| Khiên bảo vệ · 150 Gold | Tiêu hao ngay khi bật trong ván đang chạy. Giữ một khiên tối đa, chặn toàn bộ sát thương của lần nổ tiếp theo rồi hết hiệu lực. Mìn vẫn được đánh dấu đã kích hoạt. |
| Bình hồi phục · 100 Gold | Hồi 1 HP khi HP dưới tối đa và còn thời gian. |
| Máy dò mìn · 200 Gold | Xác nhận một mìn chưa nổ và chưa xác nhận, ở ô kề trực giao trong tầm nhìn. Ô đã xác nhận có dấu đỏ và được ghi nhớ. |
| Đèn soi đường · 120 Gold | Mở một ô an toàn kề trực giao, chưa khám phá, trong tầm nhìn, không có cờ, tường hoặc cửa. Phải bước tới kho báu/chìa khóa để thu thập. |
| Đồng hồ thời gian · 180 Gold | Cộng 30 giây vào hạn của Adventure có đồng hồ, trước thời điểm hết giờ. |
| Thẻ hoàn tác · 250 Gold | Khôi phục bàn sau khi đảo lần di chuyển hoặc đặt/bỏ cờ ngay trước, khi ván đang chạy. Giữ thời gian đã chơi, khiên đã mất và tất cả giao dịch. |
| Trang phục kiểm lâm · 500 Gold | Chọn Trang bị trong Túi đồ. Nhân vật có áo choàng và màu kiểm lâm trong Adventure. Chọn Tháo trang bị để về ngoại hình mặc định. |
| Chủ đề hoàng hôn · 750 Gold | Đổi bảng màu Adventure và màu nhấn Gold ở trang chủ và Cửa hàng. Giữ Look and Feel hiện hành. |

Mọi hiệu ứng gameplay chỉ được dùng trong Adventure PLAYING, khi thời gian còn hiệu lực. Nhiều ứng viên dò/soi được chọn theo thứ tự bắc, đông, nam, tây. Nếu không có ô phù hợp, số lượng giữ nguyên. Các phép dò và soi đọc AdventureMap qua Engine để thực hiện vật phẩm, độc lập với thuật toán No Guess và Solver.

Sao tiếp tục dựa trên điều kiện HP, lượt, thời gian và mục tiêu của từng màn. Vật phẩm có thể giúp đạt ngưỡng. Kỷ lục Adventure và luật Gold của Campaign dùng cùng kết quả đã commit. Result.itemsUsed lưu số lần theo Item để thống kê và tách nhóm có hỗ trợ về sau, Result.assists giữ tổng. Kết quả kết thúc không hoàn tác được. Nhật ký kho báu có thể chứa nhiều lần đi vào cùng ô sau hoàn tác, còn tổng kho báu và phần thưởng kết quả lấy từ trạng thái vật thể cuối.

## Luật tiến trình 8B

Bản 0.5.1-SNAPSHOT dùng XP tích lũy theo độ khó và mốc Adventure, cấp 1–50 với ngưỡng 50L(L−1), 55 thành tích và 13 mẫu nhiệm vụ. Thành tích bổ sung các mốc Classic, Time Attack, 1 HP, sưu tập đủ tám món và đạt cấp 50 bên cạnh các nhóm đã thiết kế. Thành tích đã mở và nhiệm vụ hoàn thành được nhận thủ công. Thắng cùng số sao Adventure có thể tiến triển nhiệm vụ theo kỳ, XP tự động chỉ đến từ thắng đầu, cải thiện sao, chương và Campaign. [Bảng XP, danh mục và chu kỳ](progression-system.md).

## Kỷ lục và xếp hạng cục bộ 9A

Classic, No Guess và Time Attack xếp theo preset chuẩn, Daily theo ngày của lượt chính thức. Thời gian thắng nhỏ hơn đứng trước; Adventure dùng sao tốt nhất mỗi màn rồi số màn đã hoàn thành. Vật phẩm Adventure hợp lệ theo 8A được tính. Custom và Training có thống kê cá nhân. Tỷ lệ thắng dùng ván thắng và thua. Hồ sơ vẫn có tiến trình cá nhân độc lập với kết quả đủ điều kiện xếp hạng. [Công thức, điều kiện và đồng hạng](statistics-leaderboard.md).
