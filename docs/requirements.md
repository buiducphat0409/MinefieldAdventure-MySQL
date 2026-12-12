# Phạm vi và tiêu chí chấp nhận

Đối với bản MySQL hiện hành, dùng [ma trận 38 yêu cầu sau kiểm toán](final-audit-requirements-matrix.md). Các bảng nền dưới đây giữ bối cảnh SQLite. R16 và R32 ghi giới hạn hành vi hiện tại, D-02 giữ bằng chứng Windows sạch chờ bổ sung.

Đặc tả chuẩn là MASTER_PROMPT.md §§1–31. Bảng truy vết này giữ nguyên phạm vi cuối cùng; trạng thái thực tế nằm ở PROJECT_STATUS.md. Máy đích Windows, offline, hai thành viên, import Maven trên Eclipse. Tác nhân gồm khách, PLAYER, ADMIN và tác vụ nội bộ (timer, migration, worker sinh bàn). Thứ tự P0/P1/P2 áp dụng theo §28, có thể có phụ thuộc chéo giữa các giai đoạn.

| ID / mục | Yêu cầu có thể nghiệm thu | Giai đoạn / kiểm tra |
|---|---|---|
| R01 §§2–6 | Nghiên cứu có phiên bản và quyền, Java 17 Maven, Swing/2D, FlatLaf, JDBC, SQLite offline, engine độc lập, import Eclipse, docs đồng bộ | 1–3, 10 / T01 |
| R02 §7 | Bootstrap admin một lần, đăng ký/đăng nhập/đăng xuất, khách, khóa phiên tại Service, sửa tên/avatar/mật khẩu, xem tiến trình và lịch sử; mật khẩu có salt | 4, 8–9 / T02 |
| R03 §§8–9.2 | 4 preset chuẩn, Custom kích thước/seed/safe zone/hỗ trợ, tọa độ biên, lượt đầu an toàn, BFS, cờ/nghi vấn/chord, thắng khi mở hết ô an toàn, đồng hồ, bàn mới/cùng bàn, chuột và phím | 3–5 / T03 |
| R04 §§9.3,11 | Basic, subset, CSP từng vùng, xác suất toàn cục hoặc ghi ước lượng, cờ tự đặt và cờ chứng minh tách biệt, phát hiện mâu thuẫn; No Guess có chứng cứ toàn bàn; worker hủy được | 6 / T04 |
| R05 §§9.4–9.6 | Time Attack đếm ngược và cảnh báo, cấm pause/undo/solver/item; Daily cùng ngày/cấu hình/phiên bản/ô đầu, một lần xếp hạng, chuỗi ngày; Training tương tác, mẫu, gợi ý, giải thích, auto solver có tốc độ, undo/redo | 6 / T05 |
| R06 §§9.7–10 | 5 chương × 6 màn dữ liệu; nhân vật 4 hướng, HP/khiên, va chạm, kho báu/chìa khóa/cửa, vật phẩm, mục tiêu, giới hạn, sao và mở khóa; validator tìm đường có trạng thái | 7 / T06 |
| R07 §§12,26 | Save tay/auto đúng mode; lưu bố trí, state, thời gian, version, hành động, HP, item, tính hợp lệ; Replay tiến/lùi/seek/đổi tốc độ; Undo/Redo có giới hạn, không cấp lại thưởng | 5–8 / T07 |
| R08 §§13–15 | Shop tìm/lọc/trang bị, 8 loại hàng đúng giá khởi tạo, kho/lịch sử tiêu dùng; XP/Gold, danh hiệu, 50 cấp, tối thiểu 30 thành tích, nhiệm vụ ngày/tuần có trạng thái nhận | 8 / T08 |
| R09 §16 | Lịch sử có lọc/phân trang/chi tiết, thống kê thắng/thua/bỏ cuộc, chuỗi, thời gian, sao, Gold/XP, nhiệm vụ và biểu đồ ngày/tuần/tháng; BXH từng mode, từng ngày và cá nhân | 5, 9 / T09 |
| R10 §§17–18 | Admin khóa/mở, xem lịch sử, CRUD/bật tắt/sao chép/preview/validate nội dung, giá, nhiệm vụ/thành tích, giao dịch, xét hạng có lý do, audit/CSV, backup trước restore có xác nhận | 2, 9 / T10 |
| R11 §§19–21,25 | Đủ các màn §19, một frame, theme sáng/tối, focus/hover, VI/EN, phím, zoom, sprite, âm thanh/SFX/nhạc riêng, animation; co giãn 1366×768 và 1920×1080, worker ngoài EDT, dọn tài nguyên | 4, 7, 10 / T11 |
| R12 §§22–24,27–31 | Danh mục từng file, test index, hướng dẫn mã/thuật toán/12 phần README, JavaDoc, test tạm, build JAR đủ thư viện, script Windows, jpackage đã thử mới phát hành | mọi giai đoạn / T12 |

Thông tin cạnh tranh chỉ dùng cục bộ. Mọi kết quả offline phụ thuộc tính toàn vẹn của đồng hồ hệ thống và file SQLite. Không ghi danh tính tài khoản, phần thưởng hay tiến trình lâu dài cho khách.

## Đối chiếu bản 0.2.0

R04 và R05 đã có luồng chơi và kiểm thử tương ứng T04/T05. Phần lưu/lịch sử/replay của R07 có thể nghiệm thu qua T07; mỗi cửa sổ dùng cùng luật GameRun và GameService. Cấu hình, tài khoản và Classic/Custom tiếp tục qua T01–T03. Chi tiết test thực chạy ở [kết quả kiểm chứng](test-results.md). Dữ liệu game_sessions/daily_challenges phục vụ các nghiệp vụ thành tích và xếp hạng ở giai đoạn 8–9.
