# Hệ thống quản trị · 9B.1 và 9B.2

## Tài khoản SQL của Admin trong 11A.5c

Admin trong trò chơi tiếp tục được phân quyền ở Service. JDBC dùng `minefield_app` để truy vấn, ghi audit nối thêm và tạo archive. Tùy chọn launcher recovery rõ ràng cho phép nạp candidate bằng account riêng. [Quyền và phạm vi](mysql-deployment-accounts.md).

## Sao lưu và phục hồi MySQL

MySqlRecoveryService kiểm ADMIN trên mỗi nghiệp vụ và kiểm lại ngay sau khi lấy maintenance. Catalog cũ giữ nhật ký SQL, route và file event giữ kết quả đổi đích. [Phân quyền và audit](mysql-backup-restore.md).

## Tuyến quản trị MySQL 11A.3c

Launcher `--mysql-test` mở Dashboard, người chơi, kết quả, Adventure, nội dung, lịch sử và audit. InnoDB bảo vệ trạng thái và audit. Hộp thoại bảng hạng công bố hỗ trợ xuất CSV. Tab Sao lưu và khôi phục báo mốc 11A.5 khi chạy MySQL. [Khóa, audit và cấu hình thưởng](mysql-analytics-administration.md).

## Quản trị nội dung và dữ liệu · 0.6.0

Các tab Adventure, Nội dung, Lịch sử và Sao lưu dùng cùng `AdminPanel.Tab` với Dashboard, Người chơi, Kết quả và Nhật ký. Bộ lọc, phân trang và truy vấn dùng `SwingWorker`. Các thao tác ghi quan trọng có xác nhận. `AccountService.adminTransaction` kiểm phiên, vai trò, khóa tài khoản và thế hệ SQLite trước khi gọi DAO. Dữ liệu ghi và audit của cùng nghiệp vụ dùng một transaction.

### Adventure và Validator

1. Chọn màn đang phát hành rồi **Chỉnh bản nháp**. Biểu mẫu hiển thị JSON cấu hình và preview Tile Map có chú thích. Sửa tên, kích thước, ô, HP, mục tiêu, giới hạn và yêu cầu sao. Khi lưu, `AdventureAdminService.save` kiểm cấu trúc bằng `AdventureLevel.decode`. Chương, ID logic và thông số thưởng tiếp tục do Campaign quản lý.
2. Chọn trạng thái **Bản nháp**, rồi **Kiểm chứng màn**. `validate` chạy cấp 2 tiếp cận vật lý, tìm đường an toàn ba sao ở cấp 3, chạy lại bằng Engine với 1 giây/lượt và kiểm suy luận cấp 4 qua góc nhìn người chơi. Mỗi tìm kiếm dùng tối đa 100.000 trạng thái và 3 giây. Hủy kiểm chứng dừng worker và quá trình tìm. Inference `INCONCLUSIVE` chỉ được chấp nhận với màn không gắn nhãn No Guess.
3. Chọn **Phát hành màn** sau khi đủ chứng cứ. `publish` đối chiếu phiên bản, nội dung và cờ No Guess với ảnh đã kiểm, ghi lý do và audit rồi chuyển cờ active. Chỉnh bản nháp sẽ bỏ chứng cứ cũ. Một bản nháp tồn tại cho mỗi ID logic. Lọc **Mọi phiên bản** để mở preview phiên bản trước.

Tên chương Việt/Anh, mô tả và chủ đề có thể cập nhật. Tuyến phát hành luôn có năm chương, sáu vị trí mỗi chương. [Phiên bản và bảo toàn dữ liệu](level-design.md#quản-trị-phiên-bản-060).

### Shop, thành tích và nhiệm vụ

Chỉnh tên/mô tả hai ngôn ngữ, giá Gold và cờ bán của tám vật phẩm. `ContentAdminService.editShop` kiểm tổng giá theo số lượng mua tối đa và cập nhật `items` cùng `shop_items`. Khi thanh toán, `ShopService.buy` tra lại giá và cờ bán trong transaction. Shop làm mới khi báo giá hết hiệu lực. Trang **Lịch sử thay đổi giá và bán** lấy audit theo mã vật phẩm.

Thành tích dùng các điều kiện do Achievement Engine hỗ trợ. Các mốc LEVEL và GOLD gốc giữ giới hạn thưởng hiện hành. Khi mở khóa, `ProgressionDao.saveAchievement` ghi ảnh điều kiện và thưởng. Quyền nhận vẫn hiện sau khi tắt thành tích. Mẫu ngày/tuần dùng các chỉ số thắng ván hoặc Adventure có trong `missionMetrics`, giới hạn Daily một lượt/ngày hoặc bảy lượt/tuần. Mỗi chu kỳ giữ ít nhất ba mẫu hoạt động. Instance đã giao dùng ảnh tên, điều kiện và thưởng tại lúc giao. [Chính sách tiến trình](progression-system.md#quản-trị-danh-mục-060).

### Lịch sử, báo cáo và nhật ký

Tab Lịch sử đọc giao dịch mua, hiệu ứng sử dụng và sổ thưởng. Tìm người chơi, lọc loại, mã liên quan, ngày Việt Nam, rồi chọn thứ tự. Chi tiết sử dụng lấy chính bản ghi đã lưu. Nếu có journal đã kết thúc, nút Replay gọi `AdminService.replay`. Tất cả giá trị tiền là Gold trong game.

Nút **Xuất CSV** dùng bộ lọc hiện tại. Chọn trang hoặc toàn bộ đối với bảng có phân trang, sau đó chọn tên file mới. File UTF-8 có BOM, header ổn định, CRLF, trường trống cho null và dấu nháy theo quy tắc CSV. Tế bào văn bản có tiền tố công thức được bảo vệ. DAO chỉ đọc các cột báo cáo đã định nghĩa. File đích dùng tên mới. Audit ghi tên loại báo cáo, phạm vi và số dòng. Cửa sổ kết quả và nhật ký sử dụng cùng bộ lọc DAO khi xuất.

Nhật ký hiển thị các kết quả `COMMITTED`, `DENIED`, `FAILED` khi hoạt động tương ứng có bản ghi. Một lỗi ghi hoặc audit trong cùng transaction sẽ rollback nghiệp vụ. Các lỗi khôi phục/sao lưu được ghi ở nhật ký bảo trì ngoài SQLite, để dấu vết còn sau khi đưa DB về mốc cũ. [Sao lưu và khôi phục](backup-restore.md).

## Vào khu vực quản trị

Tạo Admin đầu tiên từ nút khởi tạo trên màn đăng nhập khi CSDL chưa có tài khoản vai trò ADMIN. Người vận hành tự đặt tên và mật khẩu theo luật hiện có. Đăng nhập rồi bấm **Quản trị** trong hồ sơ. Dòng đầu hiển thị tên hiển thị và tên đăng nhập của Admin. Bốn tab lần lượt là Tổng quan hệ thống, Người chơi, Kết quả xếp hạng và Nhật ký quản trị. Có thể quay về hồ sơ hoặc đăng xuất. [Thao tác chi tiết](user-guide.md#quản-trị-9b1).

## Kiểm quyền và thu hồi phiên

`AccountService.adminTransaction` nhận Session do đúng AccountService cấp. Trong transaction SQLite, `requireActive` đọc user/profile, kiểm trạng thái khóa và mốc khóa, sau đó kiểm role ADMIN. ID actor lấy từ Session đã kiểm. ID mục tiêu từ giao diện phải tìm lại trong SQLite. Cả API xem và API ghi của AdminService đều đi theo luồng này. Nút chỉ hiện cho Admin trên hồ sơ để điều hướng thuận tiện.

Mỗi lần khóa thành công ghi audit `USER_LOCK` với mục tiêu `USER:<id>`. Phiên lưu ID lần khóa gần nhất lúc đăng nhập. Mỗi lần xác thực sau đó dùng cùng khóa tra ID lớn nhất của audit. Phiên 9B.1 trước khi khóa bị thu hồi kể cả khi tài khoản được mở khóa trước lần gọi kế tiếp hoặc đăng nhập trên tiến trình 9B.1 khác dùng chung SQLite. Người chơi đăng nhập lại sau khi mở khóa. Trạng thái khóa ngăn đăng nhập, ghi ván, yêu cầu kho, claim và các nghiệp vụ có xác thực. Dữ liệu đã commit và bản lưu tiếp tục thuộc người chơi. Ván còn trong RAM không ghi được bước mới sau khi phiên bị thu hồi. GameFrame đưa người chơi về đăng nhập khi nhận lỗi phiên trong giao dịch nền. Các snapshot Replay đã đọc chỉ là dữ liệu hiển thị trong bộ nhớ.

Admin không tự khóa chính mình. `AdminDao.activeAdmins` đếm ADMIN mở khóa có hồ sơ dưới khóa ghi để bảo đảm luôn còn quyền quản trị. Hai Admin thao tác đồng thời được SQLite tuần tự hóa. Lần thay đổi sau đọc lại quyền và trạng thái. Tệp SQLite, các bản sao và quyền truy cập hệ điều hành vẫn thuộc phạm vi vận hành của phần mềm offline. Người có quyền sửa tệp trực tiếp có thể sửa cả dữ liệu và schema.

## Dashboard và công thức

- Tài khoản người chơi, hoạt động và bị khóa đếm các user vai trò PLAYER ở trạng thái hiện tại. Biểu đồ đăng ký cũng dùng vai trò PLAYER và `users.created_at`.
- Ván từ cả PLAYER và ADMIN lưu trong `analytics_sessions`. COUNT theo UUID, COUNT FILTER cho thắng, thua và bỏ cuộc. Tỷ lệ thắng bằng `100 × W / (W + L)`, hiển thị dấu gạch nếu mẫu số bằng 0. Biểu đồ tỷ trọng thắng/thua/bỏ cuộc chia theo `W + L + A`.
- Xếp hạng hiện hành yêu cầu `rejection IS NULL` và tài khoản mở khóa. Tổng ngoài hạng bằng tổng ván trừ thắng đủ điều kiện công bố. Các bàn No Guess chưa có dấu xác nhận nằm ngoài hạng cho tới khi được kiểm chứng bằng luồng 9A.
- Gold phát hành lấy Gold trong `reward_claims`, Gold lưu hành lấy tổng số dư hiện tại ở `user_profiles`, Gold chi tiêu tính `quantity × unit_price` ở `transactions`. Lượt mua và lượt dùng lấy số dòng của `transactions` và `item_usage_logs`. Gold là tài sản trong trò chơi.
- Thành tích mở đọc `user_achievements.unlocked_at`. Nhiệm vụ hoàn thành đếm COMPLETE và CLAIMED hiện có. Schema lưu kỳ nhiệm vụ, vì vậy Dashboard không suy diễn ngày hoàn thành nhiệm vụ. Campaign hiện tại đọc sao và số slot đã thắng trên các mức chính thức đang hoạt động. Người hoàn thành Campaign có đủ 30 slot. Những chỉ số dạng ảnh hiện tại được chú thích ở giao diện.
- Bộ lọc ngày, 7 ngày, 30 ngày, tháng, toàn bộ hoặc khoảng tùy chọn áp dụng cho sự kiện có mốc được lưu. Khoảng là `[00:00 ngày đầu, 00:00 ngày sau ngày cuối)` ở `Asia/Ho_Chi_Minh`. Biểu đồ gom theo ngày, tuần hoặc tháng bằng logic 9A. Các nhóm rỗng không sinh điểm giả.

`AdminDao.dashboard` chạy nhiều phép tổng hợp trên một giao dịch đọc. Nó dùng lại công thức và trình đọc Totals, nhóm thời gian và phép tính Campaign của StatisticsDao. Biểu đồ Swing dùng `StatisticsChart`. Các bảng Dashboard không đọc game_moves hay giải mã Snapshot.

## Người chơi, kết quả và Replay

`AdminService.users` tìm tên đăng nhập hoặc tên hiển thị, lọc ACTIVE/LOCKED và PLAYER/ADMIN. Thứ tự tên, lần chơi gần nhất, XP hoặc ngày đăng ký dùng lựa chọn SQL cố định. Hàm tìm Unicode dùng cùng logic LeaderboardDao. Mỗi trang lấy 21 dòng để hiển thị tối đa 20 và xác định có trang kế. Hồ sơ có Gold/XP, kho đã sở hữu, thành tích, nhiệm vụ, lịch sử, kỷ lục và Campaign. Lịch sử, nhiệm vụ và kỷ lục Daily phân trang. Chỉ số ngoài hạng và lịch sử cũ vẫn xem được.

`AdminUsersPanel` gửi form qua SwingWorker hiện có của `AdminPanel.Tab`. `AdminService` tạo PLAYER qua luồng đăng ký chung, kiểm lại ADMIN trong giao dịch và ghi audit. Sửa hồ sơ đối chiếu tên hiển thị và ảnh đại diện trong form với bản hiện hành. Điều chỉnh Gold/XP và túi đồ áp dụng delta lên số mới nhất dưới khóa người chơi, kiểm âm và tràn, rồi ghi giá trị trước/sau vào audit cùng giao dịch. Dashboard phản ánh số dư lưu hành hiện tại, còn thống kê phát hành từ `reward_claims` tiếp tục đo khoản thưởng. Thay mật khẩu tạo digest mới khiến dấu xác thực trong phiên cũ mất hiệu lực. Nhật ký chỉ ghi sự kiện đặt lại, không chứa mật khẩu hoặc digest. [Cách thao tác và chép file từ Eclipse](admin-guide.md#tạo-và-chỉnh-sửa-người-chơi-trong-bản-chạy-từ-eclipse)

`AdminService.results` lọc năm mode có bảng hạng, độ khó, thời gian, tên và trạng thái. Khi chọn No Guess, `StatisticsService.verifyNoGuessAsAdmin` chạy kiểm chứng dưới quyền Admin theo từng lô. Phân hệ quản lý đọc toàn bộ phiên phù hợp, và nút **Bảng công bố** dùng chính `LeaderboardService.adminList` để xem cách xếp hạng 9A. Bảng công bố Daily nhận ngày thi riêng. Các nhóm khác dùng khoảng toàn thời gian của xếp hạng công bố.

V006 giữ trường `rank_exclusion` và trigger không gỡ dấu cũ. V007 thêm `admin_exclusion_id` trỏ đến audit quyết định mới. View có `gameplay_rejection` độc lập với cả hai dấu và `rejection` hiệu lực cho 9A. Chỉ một chiến thắng đủ luật và chưa có dấu mới được vô hiệu hóa qua Admin. Khi khôi phục, Service so ID quyết định đang có với quyết định đã chọn. Luật gốc, cờ gốc và dấu V006 giữ nguyên. Ví dụ một ván bị đánh dấu HELP sau khi bị loại vẫn ngoài hạng sau khi khôi phục quyết định Admin. Mỗi nhóm tự xác định kỷ lục còn lại từ view, nên Adventure có thể quay về số sao cao nhất trong các kết quả còn hợp lệ. `user_level_progress`, Gold, XP, vật phẩm và biên nhận thưởng luôn giữ giá trị đã đạt qua gameplay.

Replay chỉ mở một UUID có trạng thái kết thúc và journal. AdminService lấy chủ từ SQLite, đọc archive bằng GameDao hoặc AdventureDao và kiểm tái tạo được. GameFrame hiển thị bằng LibraryPanel hoặc AdventurePanel hiện có. Có thể quay lại tab Admin đang dùng. Replay không tạo Writer, kết quả, phần thưởng hoặc quyền chơi thay người khác.

## Nhật ký và giao dịch

```mermaid
sequenceDiagram
    participant V as AdminUsersPanel hoặc AdminResultsPanel
    participant S as AdminService
    participant A as AccountService
    participant D as AdminDao / SQLite
    V->>V: Nhập lý do và xác nhận mục tiêu
    V->>S: Gửi request trên worker
    S->>A: adminTransaction với BEGIN IMMEDIATE
    A->>D: Kiểm session hiện hành, role và mốc khóa
    S->>D: Đọc lại mục tiêu, điều kiện và ID quyết định
    S->>D: Cập nhật trạng thái và chèn admin_logs
    alt cả hai bước ghi thành công
        A->>D: COMMIT
        S-->>V: Đọc lại bảng từ SQLite
    else lỗi trạng thái, SQL hoặc audit
        A->>D: ROLLBACK
        S-->>V: Trả lỗi nghiệp vụ hoặc lỗi SQLite
    end
```

Quy trình khóa dùng `setLocked`, quy trình xếp hạng dùng `exclude/restore`. Lý do bắt buộc, một dòng, 1–300 ký tự và bỏ khoảng trắng thừa. `AdminDao.audit` ghi actor, action, target/subject, lý do, JSON trước/sau, UTC và COMMITTED. Quyết định loại chèn audit trước để lấy ID, còn cập nhật khóa và gỡ quyết định chèn audit sau. Thứ tự nằm trong cùng transaction. Trigger bảo vệ nhật ký khỏi sửa/xóa. UI lọc Admin, loại hành động, ngày, đối tượng và nội dung lý do. Chỉ thao tác thành công xuất hiện trong nhật ký thay đổi. Trường xác thực không nằm trong kết quả, Before/After hay SQL truy vấn quản trị.

`AdminPanel.Tab` giữ một SwingWorker hiện hành. Tìm kiếm và đổi nhóm được debounce. Hủy worker đọc hoặc bỏ callback đến muộn khi đổi tab/rời card. Một lệnh ghi đã xác nhận có thể hoàn tất dưới quyền đã kiểm dù giao diện chuyển tab. Sau đó tab mở lại sẽ đọc trạng thái thực. Biểu đồ/scroll, table model và thông báo được cập nhật trên EDT.

## Mở rộng và kiểm thử

- Thêm thao tác quản trị qua AdminService, dùng cùng `adminTransaction` và audit dạng record. Chọn mã hành động và kiểu chính xác cho JSON trước/sau. Audit lỗi phải rollback cùng thay đổi.
- Đọc danh sách lớn theo tham số, kiểm owner/role trong kết nối dùng nghiệp vụ và bind mọi input. Với truy vấn phân trang, dùng thứ tự ổn định và kiểm trang cuối.
- Đổi luật xếp hạng qua migration mới của view. Chính sách phục hồi phải chỉ sửa marker quản trị thích hợp. Kiểm cả loại/khôi phục khi cờ gameplay đã đổi.
- Kiểm bằng AdminServiceTest, DesktopTest, fixture V006, hai Session đồng thời và trigger báo lỗi từ SQLite. Các phân hệ quản lý nội dung, CSV và sao lưu/khôi phục CSDL là điểm tiếp tục 9B.2.

[Kiến trúc mã nguồn](source-code-guide.md#quản-trị-9b1) · [Kế hoạch nghiệm thu](test-plan.md#nghiệm-thu-9b1).
