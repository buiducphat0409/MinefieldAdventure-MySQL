# Đối chiếu trải nghiệm chơi

Khảo sát tính năng được công bố trên trang chính thức ngày 25/11/2026. Chưa chạy thử các bản thương mại. Nhà phát hành không công bố schema, kiến trúc lớp hay thuật toán nội bộ ở các trang này.

| Sản phẩm | Gameplay, chế độ, UX và tiến trình quan sát được | Áp dụng cho Minefield Adventure |
|---|---|---|
| [Microsoft Minesweeper trên Xbox](https://www.xbox.com/en-US/games/store/microsoft-minesweeper/9WZDNCRFHWCN/0010) | Classic, Adventure dẫn nhân vật qua mê cung, thu loot, Daily Challenges, XP, huy hiệu và lưu tiến trình theo tài khoản. | Màn bản đồ có mục tiêu rõ, HUD hiển thị HP/chìa khóa, Daily có kỳ nhận thưởng riêng. Đồ án lưu cục bộ và dùng đồ họa riêng. |
| [Minesweeper.Online](https://minesweeper.online/) | Có chế độ Standard và No Guess, cài đặt tài khoản, thống kê/xếp hạng, đổi theme và ngôn ngữ từ điều hướng. | Phân bảng theo chế độ, hiển thị điều kiện đủ hạng ngay khi bắt đầu. Nhóm dùng dữ liệu giữa các người chơi trên cùng máy. |
| [Minesweeper Classic: No Guess](https://itiel.me/minesweeper/get/?src=web_play_he_result) | Nhà phát triển mô tả kiểm tra bàn bằng solver, hint giải thích, Daily Board, Journey, zoom và chord. [Trang chơi đã đối chiếu](https://itiel.me/minesweeper/es/play/) hướng dẫn thao tác cờ bằng nhấn giữ/phải. | Chỉ giao bàn đã giải hết bằng chuỗi bước chắc chắn. Khi hết ngân sách, cho người chơi tạo lại hoặc quay về. Màn Training giải thích bằng tiếng Việt. |
| [DemonCrawl](https://demoncrawl.com/faq/) | Puzzle roguelite có hướng dẫn, hệ HP, vật phẩm và các mức khó. Casual công bố bàn giải được bằng logic. [Giới thiệu gameplay](https://demoncrawl.com/) mô tả cửa hàng và vật phẩm có thể phối hợp. | Giữ 3 HP cùng tập vật phẩm nhỏ có hiệu ứng dễ kiểm thử. Mua vật phẩm là giao dịch SQLite, kích hoạt hiệu ứng là lệnh Adventure có nhật ký. |

Tiêu chí đánh giá khi có bản tích hợp: người mới thực hiện được mở/cờ/chord sau Training; người chơi phân biệt mất HP và thua Classic; trước khi dùng hint có thể biết ảnh hưởng tới xếp hạng; Replay giải thích được vì sao một kết quả hợp lệ hoặc bị loại.
