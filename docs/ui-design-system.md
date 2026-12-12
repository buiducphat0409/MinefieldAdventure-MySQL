# Design System 10A.1

## Hành vi hiện tại sau 10B.2

Splash đợi kiểm READY ngoài EDT rồi bàn giao cho GameFrame. Thay locale dựng lại Home và các card mở sau đó dùng cùng bundle. `ControlSettings` lưu theo tài khoản, kiểm phím xung đột và đưa zoom/điều hướng vào canvas. Giảm chuyển động bỏ hiệu ứng nội suy, Engine vẫn cập nhật theo lượt. Worker audio giữ track Menu/Adventure và đóng line khi đổi scene hoặc thoát. [Lớp tích hợp](source-code-guide.md#bản-đồ-đọc-rc4-sau-10b2) · [Kiểm nghe](windows-clean-test-guide.md)

## Tùy chọn và thông báo 10A.2b

Hộp thoại Âm thanh dùng checkbox Swing cho hệ thống tiếng và nhạc nền, ba trường phần trăm giới hạn 0–100, hỗ trợ Việt/Anh và theme hiện hành. Gain hiệu dụng bằng tổng nhân mức kênh. Mute dừng các line. Dải thông báo nằm trên CardLayout, ngoài vùng lưới và đồng hồ. Dữ liệu đến từ biên nhận đã ghi và có thể xem đủ nội dung bằng tooltip. Reduced Motion dùng viền tĩnh. Tắt animation giữ dòng chữ thông báo.

## Animation gameplay 10A.2a

`MotionEffects` thuộc lớp View và chạy trên EDT. Mỗi mặt chơi có một Swing Timer dùng chung. **Bật** dùng nhịp 16 ms trong lúc có cue hoặc bước chân. **Giảm chuyển động** dùng viền tĩnh 160 ms và đặt lịch một lần đến hạn gần nhất. **Tắt** dọn hiệu ứng. Pause, seek/rewind, chuyển card và đóng cửa sổ giải phóng trạng thái tương ứng. Đồng hồ gameplay và đồng hồ Replay tiếp tục chạy theo quy tắc của từng chế độ.

Cue chia theo loại và danh sách ô trong BitSet. Một lần flood fill dùng một nhóm. Lượt mới thay dấu hiệu cũ trên ô vừa tác động. Viền nổ mở rộng trong ô và mờ dần ở chế độ Bật. Giảm chuyển động dùng sprite đứng tại vị trí Engine và viền với độ mờ cố định. Icon, clue, HP, đồng hồ và thông báo kết quả luôn do lớp hiển thị thông thường vẽ.

Worker ghi khóa `motion` cho tài khoản trong JSON hiện có. Guest đổi tức thì trong phiên. Đổi lựa chọn giữa ván dọn trạng thái trình bày và làm mới giao diện. [Cách dùng](user-guide.md#hiệu-ứng-chuyển-động-10a2a).

## Kiểm tra đầu kỳ

| Khu vực | Hiện trạng 0.6.0 đã xác minh trong mã Swing |
|---|---|
| Đăng nhập, đăng ký, hồ sơ | `AccountPanel` dùng BoxLayout và tiêu đề văn bản lớn, avatar hồ sơ là ký tự. Form profile dài cần vùng cuộn khi chiều cao giảm. |
| Trang chủ, chọn chế độ và độ khó | `GameFrame.home` xếp thông tin, trường chọn chế độ và các nút trong một cột giữa. Hàng Shop/Inventory/Tiến trình/Thống kê/BXH dùng FlowLayout có chiều rộng phụ thuộc nội dung. |
| Classic, Custom, No Guess, Time Attack, Daily, Training | Dùng chung `BoardCanvas` với bảng màu tối cố định. Toolbar và bộ đếm có sẵn. Trạng thái focus còn phụ thuộc viền của ô. |
| Adventure, Campaign và kết quả | `AdventurePanel` vẽ người chơi bằng oval và hình chữ nhật. Sáu số liệu HUD cùng nằm trong một JLabel. `CampaignPanel` có năm chương và chọn từng nhóm sáu màn, với ký hiệu Java 2D trừu tượng. |
| Lịch sử, Replay, Save/Load | `LibraryPanel` dùng JTable, JScrollPane, và dùng lại hai mặt vẽ gameplay. Thiết kế phải giữ trạng thái từng bước khi dùng icon mới. |
| Shop và Inventory | `ShopPanel` có trạng thái tải, rỗng và xác nhận mua. Ba icon cũ đại diện loại vật phẩm chung, nên sáu vật phẩm tiêu hao dùng một hình. |
| Thành tích, nhiệm vụ và bảng xếp hạng | `ProgressionPanel` dùng thanh tiến trình và cột trạng thái. Thành tích dùng ký tự từ dữ liệu. `AnalyticsPanel` đã tách tóm tắt, kỷ lục và BXH. |
| Admin, Level Editor, nhật ký và backup/restore | `AdminPanel` có tám tab cuộn, bảng/worker và xác nhận có sẵn. Giai đoạn này tập trung nhận diện tab, khoảng cách hàng và đồng bộ theme. |
| Cài đặt | `Main` luôn cài FlatDarkLaf, test riêng kích hoạt FlatLightLaf. Shop ghi trạng thái trang bị hoàng hôn nhưng bản 0.6.0 mới đổi một số điểm nhấn và nền Adventure. |

Các nhận định trên là kết quả đọc entry point Swing trước thay đổi. Xem [biên bản nghiệm thu](test-results.md) để biết phạm vi kiểm trực quan và độ phân giải được chạy.

## Bảng màu và chữ

`GameStyle` đặt token lên FlatLaf. Java/FlatLaf dùng font hệ thống, mặc định mục tiêu 14 px. Tiêu đề màn hình 19–32 px đậm. Nhãn điều khiển và trạng thái phụ đọc hai ResourceBundle. Giao diện dùng khoảng cách 6, 12 và 20 px, viền tròn 10–12 px của FlatLaf và tiêu đề cùng icon khi phù hợp. Menu giữ các nút và phím tắt cũ. ScrollPane bảo vệ biểu mẫu và nội dung dài khi thu nhỏ cửa sổ.

| Token | Tối | Sáng | Hoàng hôn tối / sáng |
|---|---|---|---|
| Nền | `#111b2b` | `#f0f4f8` | `#211b2c` / `#f9efec` |
| Surface | `#1a293d` | `#ffffff` | `#30243c` / `#fff9f5` |
| Nội dung | `#ecf3fa` | `#162a40` | `#ffece4` / `#412733` |
| Viền | `#40546d` | `#b7c6d6` | `#65516d` / `#d7bdb9` |
| Nhấn/focus/XP | `#79e2c9` | `#14685f` | `#fcb586` / `#983d3b` |
| Gold | `#ffd68c` | `#814b0b` | Theo Sáng/Tối |
| Lỗi/HP thấp | `#ffa4ac` | `#a51d3e` | Theo Sáng/Tối |
| Chữ phụ | `#a9bacf` | `#4d6074` | Theo Sáng/Tối |

Nút tắt, form, hộp thoại và tiêu đề bảng kế thừa trạng thái tương tác FlatLaf. Cảnh báo HUD có chữ và ký hiệu, lượt chơi dùng số và icon. Campaign hiển thị khóa, cờ hoặc sao cùng trạng thái dạng chữ trong danh sách. Thống kê giữ dữ liệu từ Service, dùng dải biểu đồ sáng/tối và gắn sao vào ba hạng đầu. Hàng của người đăng nhập đọc `Rank.self` kể cả khi đồng hạng.

## Lưu và áp dụng giao diện

Nút **Giao diện sáng/tối** nằm trong hồ sơ. `AccountService.lightMode` kiểm quyền phiên và gọi `AccountDao.lightMode` trong giao dịch. DAO giữ `user_settings.options_json.appearance` cùng các tùy chọn JSON khác. Hồ sơ thiếu thiết lập dùng Tối. Khi đăng nhập hoặc lưu, `AccountPanel` trả thiết lập và trạng thái trang bị từ Service đến `GameFrame`. Frame cập nhật cây Swing hiện có trên EDT. Shop áp dụng hoàng hôn khi nhận Overview mới. Hồ sơ chưa sở hữu hoàng hôn dùng lựa chọn Sáng/Tối miễn phí. V010 và luồng SQLite Backup/Restore tiếp tục quản lý dữ liệu cài đặt qua bảng hiện có.

`BoardCanvas` dùng bảng màu riêng cho số 1–8, vùng chỉ chuột, focus, đánh dấu đặc biệt và phân tích Solver. `AdventurePanel` chia đầu màn thành tên chương/màn, sinh lực, mục tiêu và giới hạn. Sprite nằm dưới lớp số clue. [Quy tắc tài nguyên](assets-guide.md).
