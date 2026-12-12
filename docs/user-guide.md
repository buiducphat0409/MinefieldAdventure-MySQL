# Chơi bản hiện tại

## Bắt đầu với RC4

Mở JAR/EXE hoặc Eclipse với fixture MySQL đã READY. Tài khoản mới đăng ký là PLAYER. Khách dùng Classic, Custom và Training, không có lưu lâu dài, thưởng hay xếp hạng. Từ hồ sơ, đặt ngôn ngữ Việt/Anh, theme, giảm chuyển động và **Ô và điều khiển**. Zoom, phím và điều hướng đi theo tài khoản. Tùy chọn dấu hỏi là mặc định cho bàn Custom và Training tự do mới, cấu hình của các preset chính thức và ván đã lưu tiếp tục được sử dụng. Trong **Âm thanh**, chỉnh riêng tổng, hiệu ứng và nhạc nền. Classic dùng cue, Menu và Adventure có nhạc riêng. [Cài đặt](eclipse-guide.md) · [Kiểm âm thanh](windows-clean-test-guide.md)

Trong ván Custom hoặc Training có tài khoản, Undo/Redo miễn phí trước khi kết thúc. WON, LOST hoặc ABANDONED chốt kết quả, lịch sử và thưởng nên không mở lại nhánh lưu bằng Undo. Khách vẫn có thể Undo sau thắng/thua trong RAM. Đây là giới hạn hiện hành so với đặc tả ban đầu. Load và Replay đọc journal cũ theo hợp đồng tương thích. [R16](final-audit-requirements-matrix.md)

History có lọc từ ngày đến ngày theo giờ Việt Nam, mode, preset, kết quả và ô tìm kiếm. Replay bàn và Adventure có lùi, tua và phát ở 0,5×, 1×, 2×, 4×. Archive Adventure v4 lưu thông số đã dùng của vật phẩm theo phiên bản. RC4 đọc v1–v4, codec 0.8.0 chỉ đọc v1–v3. Giữ backup cũ nếu cần quay về 0.8.0. [Backup và Restore](mysql-backup-restore.md)

## Khởi động tuyến MySQL phát hành

Provision MySQL, đặt hai hồ sơ cục bộ và mở JAR/app-image theo [hướng dẫn 11A.6](mysql-release-0.8.0.md). Người vận hành tạo Admin đầu tiên bằng [lệnh triển khai riêng](mysql-release-0.8.0.md#khởi-tạo-quản-trị-viên-đầu-tiên).

## Tự khôi phục mật khẩu người chơi

Trong bản chạy từ Eclipse, hồ sơ tài khoản xếp hai nút cùng kích thước mỗi hàng. Tài khoản PLAYER có **Chọn chế độ chơi**, **Thống kê**, **Kỷ lục cá nhân** và **Mã khôi phục**. Tài khoản ADMIN mở bảng điều khiển qua nút **Quản trị**.

Khi còn đăng nhập được, mở **Hồ sơ → Mã khôi phục**, nhập mật khẩu hiện tại và bấm **Tạo mã mới**. Chép mã đang hiển thị và cất ở nơi riêng. Mã mới thay mã trước đó. Nên tạo mã mới sau mỗi lần đổi hoặc đặt lại mật khẩu.

Khi quên mật khẩu, vào **Quên mật khẩu** tại màn đăng nhập. Nhập tên tài khoản, mã đã cất và mật khẩu mới hai lần. Hệ thống chấp nhận mã đúng một lần và thu hồi các phiên cũ. Tài khoản bị khóa hoặc người chơi đã mất cả mật khẩu lẫn mã cần Admin xử lý.

## Mở bản kiểm chứng runtime MySQL

Khi fixture đã provision, chạy JAR với `--mysql-runtime-test` theo cấu hình cục bộ đã cấp. Đăng nhập trong game dùng tài khoản PLAYER hoặc ADMIN của fixture. [Cấu hình và hướng dẫn xử lý lỗi](mysql-deployment-accounts.md#cấu-hình-tls-và-launcher).

## Sao lưu MySQL qua Admin

Trong launcher recovery, mở Quản trị → Sao lưu và khôi phục. Chọn thư mục local, đọc trạng thái và SHA-256 sau xác minh, chọn archive `.mfmysql` để khôi phục rồi xác nhận và nhập lý do. [Hướng dẫn recovery](mysql-backup-restore.md).

## Mở phiên Swing kiểm chứng MySQL

Sau khi schema test READY, chạy JAR với `--mysql-test` và đăng nhập tài khoản demo. Hồ sơ mở thống kê và kỷ lục; trang chủ có hạng và lịch sử. Admin mở Dashboard, các tab quản lý và xuất CSV. Backup/Restore MySQL thuộc 11A.5. [Thao tác demo](demo-guide.md).

## Kiểm Adventure và cửa hàng trên MySQL 11A.3b

Harness MySQL xác minh Save/Load, Replay, mua và dùng vật phẩm, nhận thưởng. Hướng dẫn hiện tại cho launcher 0.7.0 tiếp tục ở các mục dưới. [Chạy smoke](demo-guide.md).

## Kiểm chức năng MySQL ở 11A.3a

Profile MySQL xác minh đăng nhập, ngôn ngữ vi/en, Light/Dark, reduced motion và cấu hình audio. Bản Swing đầy đủ dùng quy trình 0.7.0 đang có. [Hướng dẫn smoke](demo-guide.md).

## Âm thanh và thông báo 0.7.0

Mở **Âm thanh**, chọn bật tiếng và nhạc nền rồi chỉnh **Âm lượng tổng**, **Âm lượng hiệu ứng** và **Âm lượng nhạc nền**. Mức 0 tắt kênh tương ứng. Hồ sơ lưu lựa chọn. Khách giữ lựa chọn trong phiên. Có thể chỉnh khi ván đang chơi.

Dải trên cửa sổ hiển thị tăng cấp, thành tích, nhiệm vụ, Gold/XP, nhận thưởng, kỷ lục cá nhân Adventure và hoàn thành chương hoặc chiến dịch khi có biên nhận tương ứng. Chọn Giảm chuyển động để dùng viền tĩnh.

## Hiệu ứng chuyển động 10A.2a

Chọn **Hiệu ứng chuyển động** trên trang chủ, trong hồ sơ, trên thanh công cụ ván chơi hoặc ở Replay.

- **Bật animation** hiển thị bước chân và phản hồi ngắn cho thao tác trên lưới.
- **Giảm chuyển động** hiện nhân vật ngay tại ô hiện tại và dùng viền đánh dấu tĩnh ngắn.
- **Tắt animation** bỏ viền chuyển tiếp và bước chân. Số, biểu tượng, thông báo HP và kết quả vẫn cập nhật theo ván.

Lựa chọn của tài khoản được khôi phục khi đăng nhập. Khách giữ lựa chọn trong cửa sổ hiện tại cho đến khi chuyển sang tài khoản.

## Giao diện 10A.1

- Đăng nhập rồi mở **Tài khoản → Giao diện sáng/tối**. Lựa chọn được khôi phục khi đăng nhập lại. Nếu đã mua chủ đề hoàng hôn, vào **Túi đồ**, chọn chủ đề và nhấn **Trang bị** hoặc **Tháo trang bị**.
- Trang chủ có bảy chế độ cho tài khoản, tiến trình thật, các nhóm điều hướng và nút **Tiếp tục ván gần nhất** khi có dữ liệu lưu hợp lệ.
- Campaign hiển thị tiến trình toàn tuyến, tiến trình theo chương, khóa/cờ/sao và số sao từng màn. Chọn chương/màn bằng hình trên bản đồ hoặc danh sách hỗ trợ bàn phím.
- Adventure hiển thị HP, chìa khóa, kho báu, đồng hồ và điều kiện từng mức sao. Cờ, cửa, mìn và vật phẩm dùng biểu tượng riêng. Mặc trang phục kiểm lâm trong Túi đồ để đổi sprite bốn hướng.
- Cửa hàng hiển thị danh mục bên trái và chi tiết cùng thao tác bên phải. Tab Admin Adventure xem ảnh lưới cùng JSON và kết quả Validator. [Ảnh giao diện](screens-10a1/README.md).

## Quản trị 0.6.0

Trong hồ sơ Admin chọn **Quản trị**. Mở **Adventure** để chọn chương, tìm màn và xem hoặc biên tập bản đồ. Lưu bản nháp, chọn **Kiểm chứng màn**, xem kết quả rồi xác nhận phát hành khi đủ điều kiện. Mở **Nội dung** và chọn danh mục phù hợp để sửa giá, trạng thái bán, thành tích hoặc mẫu nhiệm vụ. Chọn **Lịch sử** để đổi giữa Giao dịch Gold, Sử dụng vật phẩm và Nhận thưởng. Dùng **Xuất CSV** trên bảng đang đọc.

Trong **Sao lưu và khôi phục**, chọn thư mục để tạo bản sao, hoặc chọn tệp để kiểm tra và xem SHA-256. Sau khi xác nhận khôi phục và nhập lý do, ứng dụng giữ bản bảo vệ. Mở lại ứng dụng và đăng nhập sau khi thao tác thành công. Thử luồng này trên thư mục demo riêng. [Trình tự demo](demo-guide.md) · [Hướng dẫn sao lưu](backup-restore.md).

1. Khởi động ứng dụng. Ở màn tài khoản chọn đăng nhập, đăng ký người chơi hoặc chơi khách. Tên đăng nhập từ 3 đến 32 chữ Latin, số, dấu chấm, gạch nối hoặc gạch dưới. Mật khẩu mới 10–128 ký tự và cần nhập xác nhận. Sau khi tạo, đăng nhập bằng tài khoản vừa chọn.
2. Hồ sơ hiển thị tên, vai trò, Gold, XP và cấp. Đổi tên hiển thị, chọn avatar, bấm Lưu hồ sơ; đổi mật khẩu cần mật khẩu cũ. Chọn chế độ chơi để vào bàn, hoặc đăng xuất để về form đăng nhập. Dữ liệu tài khoản tồn tại sau khi đóng chương trình.
3. Classic có bốn độ khó. Custom cho chọn 2–60 hàng/cột, tối thiểu một ô an toàn, seed nguyên 64 bit hoặc để trống, vùng an toàn ưu tiên 3×3 và đánh dấu nghi vấn. Bấm Bắt đầu ván.
4. Nhấn trái mở ô, phải đặt/bỏ cờ. Bật nghi vấn thì lần bấm phải thứ hai chuyển cờ thành dấu hỏi, lần thứ ba trở lại ô ẩn. Trái trên ô số đã mở, nút giữa hoặc Enter thực hiện chord khi số cờ kề khớp. Cờ sai vẫn có thể gây thua. Mũi tên chọn ô, Space mở và F đánh dấu khi bàn có focus. Nhấn Tab để tới các điều khiển khác.
5. Ô đầu luôn an toàn. Số là lượng mìn kề ngang, dọc và chéo. Ô trống mở rộng tự động. Mở hết ô an toàn để thắng. Thanh trạng thái hiển thị mìn còn lại theo cờ, số giây, tiến độ và seed. Có thể đổi cỡ ô, cuộn, tạm dừng và tiếp tục.
6. Chơi lại cùng bàn khởi động lại với cùng seed và ô đầu; Bàn mới chọn seed khác. Trang chủ rời ván hiện hành. Với tài khoản, về Trang chủ giữ bản lưu. Chọn Bỏ cuộc để kết thúc và giữ lịch sử.
7. Mặc định tiếng Việt. Chạy java -Dminefield.language=en -jar target/minefield-adventure.jar để thử giao diện tiếng Anh. Giao diện cài đặt theo từng người chơi và âm thanh thuộc phạm vi cuối.

![Cửa sổ thật khi đang chơi Custom, giao diện tiếng Việt, seed 42](gameplay.png)

## Bản lưu và phát lại

Đăng nhập → chọn bàn → mở ô/đặt cờ → Lưu ván hoặc đóng cửa sổ. Sau khi đăng nhập lại, vào Ván đã lưu, chọn dòng và Tiếp tục. Mỗi thao tác đổi bàn cũng tự lưu. Lịch sử có bộ lọc, chi tiết, phân trang và Replay với thanh tua, tiến/lùi, phát và tạm dừng. Dùng Xóa bản lưu nếu muốn kết thúc ván còn dang dở. Trong Custom có Hoàn tác và Làm lại. Khách không có danh sách ván lưu trên đĩa.

## Chơi bảy chế độ

- **Classic.** Chọn preset, mở ô an toàn đầu tiên, đánh dấu mìn và mở hết ô an toàn. Lịch sử giữ kết quả và lý do mất hạng theo nghiệp vụ.
- **Custom.** Chọn số hàng/cột, số mìn và tùy chọn của bàn. Ván Custom không vào bảng xếp hạng. Dùng Undo/Redo theo giới hạn ở trên.
- **Adventure.** Vào Campaign theo chương hoặc chọn màn độc lập đã phát hành. Di chuyển, quản lý HP, nhặt kho báu/chìa khóa và đến cửa thoát khi đủ mục tiêu. [Quy tắc Campaign](#campaign-040)

- **No Guess.** Đăng nhập, chọn No Guess, độ khó và tọa độ hàng/cột bắt đầu (đếm từ 1). Nhấn Bắt đầu và theo dõi số ứng viên. Có thể Hủy. Khi không tìm được ứng viên trong hạn, chọn lại vị trí, mức khó hoặc thử lại. Ván xuất hiện đã mở đúng ô được kiểm chứng.
- **Đấu thời gian.** Chọn độ khó rồi Bắt đầu. Đồng hồ chạy ngay sau khi mở tâm; 10 giây cuối hiện cảnh báo. Thoát giữa chừng ghi bỏ cuộc. Xem kết quả tại Lịch sử.
- **Thử thách ngày.** Đăng nhập, chọn Thử thách ngày và Bắt đầu. **Phân tích / gợi ý** và **Giải một bước** dùng miễn phí. Mở **Tự giải / tiếp tục** cần xác nhận 100 Gold một lần cho ván đó. Auto Solver chạy các bước chắc chắn và dừng nếu cần đoán. Ván đã mở Tự giải nhận 10% Gold/XP khi thắng nếu còn lượt thưởng luyện trong ngày. Ván luyện thắng bằng thao tác tay, phân tích hoặc giải từng bước nhận 50% nếu còn lượt. Nhiệm vụ **Thử thách hôm nay** lên 1/1 khi thắng bàn hôm nay kể cả bằng Tự giải. Chuỗi ngày tính theo lượt đầu đủ luật.
- **Luyện tập.** Chọn bài hướng dẫn hoặc luyện tự do. Trong bài hướng dẫn, mở ô (1,3), đánh cờ (1,1) rồi chord ô số được nhắc. **Phân tích / gợi ý** đánh dấu ô đề xuất và vẽ xác suất. Đọc lời giải bên dưới bàn để xem ô số nào cung cấp bằng chứng. Thử **Giải một bước**, **Tự động giải**, **Tạm dừng**, đổi độ trễ rồi tiếp tục. Chỉ bật cho phép đoán nếu chấp nhận khả năng thua. Hoàn tác hoặc chơi lại cùng bàn để thử cách khác.
- **Danh sách và Replay.** Vào Lịch sử, nhập một phần UUID/ngày/mã độ khó hoặc chọn bộ lọc rồi áp dụng. Mỗi trang tối đa 20 ván. Chọn dòng, bấm Chi tiết hoặc Replay. Trong Replay, dùng Về đầu, nút bước, thanh tua hoặc Phát/Tạm dừng. Có bốn tốc độ từ 0,5× tới 4×. Quay lại để chọn lượt khác.

Ba ảnh sau được chụp từ cửa sổ Swing tiếng Việt khi thao tác trên tài khoản thử hoặc bài tập thật.

![Phân tích bàn hướng dẫn và giải thích ô an toàn](training-analysis.png)

![Bốn lượt chơi thực tế trong lịch sử tài khoản thử](session-history.png)

![Replay tại bước mở đầu của ván đã chọn](session-replay.png)

## Thám hiểm một chương

1. Đăng nhập → Chơi → Phiêu lưu → Bắt đầu. Chọn chương và một màn đã mở, bấm Bắt đầu ván. Màn hình hiển thị HP, giờ, lượt, chìa đang giữ, báu và mục tiêu. Khi đang chơi màn có hạn giờ, đồng hồ ghi thời gian còn lại. Lúc kết thúc, nó hiện thời gian đã chơi.
2. Đi từng ô bằng WASD hoặc mũi tên. Số trắng trên ô là số mìn xung quanh theo tám hướng. Giữ Shift + hướng hoặc bấm chuột phải vào ô đất ẩn sát nhân vật để bật/tắt cờ. Đi qua K nhận chìa, qua D dùng chìa, T là báu và X là lối ra. Tại vùng sương chỉ thấy khu vực gần hoặc các ô đã khám phá.
3. Dùng Tạm dừng/Tiếp tục để ngắt đồng hồ. Lưu ván ghi trạng thái và hiện xác nhận. Trở về Trang chủ hoặc đóng cửa sổ cũng lưu. Chọn Bản lưu, chọn đúng ván rồi Tiếp tục. Chọn Chơi lại màn để bắt đầu một phiên chính thức mới tại màn đang chơi.
4. Thắng hoặc thua hiện ngay trên màn cùng lý do và các chỉ số. Ở Lịch sử chọn ván Adventure → Replay, dùng Kế tiếp/Phát/Tạm dừng hoặc về đầu. Công cụ xem không tác động tới bản lưu và vật phẩm.

![Nhân vật đứng tại đèo sương trắng, các ô số và vùng nhìn hai bước](adventure.png)

## Campaign 0.4.0

Đăng nhập → Chơi → Phiêu lưu → Bắt đầu. Chọn biểu tượng chương hoặc danh sách chương, rồi chọn một trong sáu màn. Đọc mục tiêu, tầm nhìn, trần lượt và ngưỡng sao trước khi bấm Bắt đầu ván. Dòng kỷ lục hiển thị thời gian và lượt tốt nhất riêng biệt. Tiếp tục phiêu lưu ưu tiên một bản lưu chính thức, sau đó tới màn mở chưa thắng. Bản đồ cho biết màn kế và tổng sao trên 90.

![Bản đồ năm chương, sáu màn trong chương đang chọn và tổng tiến trình tài khoản thử](campaign.png)

Khi thiếu chìa, thử đi vào cửa sẽ hiện thông báo. Cờ chặn bước đi cho đến khi gỡ. Ở chương băng và màn cuối, vùng tối nằm ngoài tầm nhìn, clue đã khám phá vẫn đọc được. Đồng hồ dừng khi tạm dừng. Khi còn tối đa năm lượt hoặc mười lăm giây, thanh trạng thái cảnh báo. Sau khi thắng và lưu thành công, xem sao và kỷ lục, chọn Chơi lại màn, Bản đồ thế giới hoặc Màn kế tiếp. Thắng màn 30 xuất hiện lời chúc mừng. Xem lại ván qua Lịch sử.

![Tâm thành dung nham lúc bắt đầu, HP, mục tiêu, đồng hồ và vùng nhìn quanh nhân vật](caldera.png)

Khi nâng cấp từ 7B.1, bắt đầu tuyến chính thức tại màn 1. Ván thử vẫn nằm trong Lịch sử. Muốn tiếp tục bản lưu thử, mở màn tương ứng trên tuyến mới trước. [Mục tiêu và tiêu chí sao từng màn](level-design.md).

## Cửa hàng, túi đồ và lịch sử Gold

1. Đăng nhập và chơi một ván đủ điều kiện để kiếm Gold. Sau khi trở về trang chủ, số dư và XP được đọc từ MySQL trong cùng ảnh dữ liệu. [Cách tính thưởng](mysql-adventure-economy-progression.md)
2. Chọn **Cửa hàng**, dùng ô tìm kiếm theo tên/mô tả hoặc lọc loại. Chọn một hàng để đọc mô tả dự kiến, số đang sở hữu và giá. Chọn số lượng, bấm **Mua vật phẩm**, kiểm tổng tiền rồi xác nhận. Khi mua thành công số dư và sở hữu cập nhật cùng nhau.
3. Chọn **Túi đồ** để lọc và đọc chi tiết các vật phẩm đã sở hữu. Dùng Bình hồi phục từ ván Adventure ở 8A.2a. Các thao tác trang bị còn thuộc 8A.2b.
4. Chọn **Lịch sử Gold** để xem tiền vào/ra, thời gian UTC và mã giao dịch. Dùng nút Trang trước/Kế tiếp để xem các trang. Hồ sơ hiển thị cùng số dư với trang chủ.
5. Dùng phiên thử 0.4.1-SNAPSHOT trên Java 17 với thư mục dữ liệu thử riêng. File DB đang dùng ở 0.4.0 có thể sao chép sang thư mục thử trước khi nâng lên V004. [Cách chạy JAR](../README.md#2-cài-đặt-khởi-động-và-đóng-gói).

## Dùng Bình hồi phục trong Adventure

Mua bình trong Cửa hàng, vào Adventure và xem HP cùng số bình ở thanh điều khiển. Khi nhân vật còn sống và mất HP, bấm **Dùng bình hồi phục** để hồi 1 HP và giảm kho một bình. Nút tắt khi đầy HP, hết bình, tạm dừng hoặc kết thúc. Sau thông báo hồi phục, có thể lưu hoặc chơi tiếp. Tải lại bản lưu hiển thị HP đã hồi và kho hiện tại. Trong Lịch sử → Replay, bước tới lệnh dùng bình để xem lại HP tăng lần đó.

## Sử dụng vật phẩm và trang bị 0.5.0

Mua vật phẩm trong Cửa hàng. Trong Adventure, thanh bên hiển thị số lượng còn lại. Di chuột qua nhãn của nút bị khóa để xem điều kiện. Khi dò/soi thành công, thông báo cho biết hàng và cột. Đợi thông báo trước khi chuyển màn. Trang bị và tháo trang bị nằm trong Túi đồ.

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

Ván lưu có dùng vật phẩm cần chạy bằng bản đọc được định dạng của nó. Bản 0.5.0 đọc cả v1, v2 và v3.

## Xem tiến trình và nhận thưởng

1. Đăng nhập. Hồ sơ hiện tên, avatar, Gold, cấp, danh hiệu và thanh XP. Chọn **Chơi** để xem nhiệm vụ đang làm, sao Adventure và các thành tích gần đây ở trang chủ.
2. Chọn **Tiến trình**. Tab **Thành tích** cho phép tìm theo tên hoặc mô tả và lọc theo nhóm cùng tình trạng mở khóa. Chọn một dòng có trạng thái **Có thể nhận thưởng**, rồi bấm **Nhận thưởng**.
3. Kiểm tra **Nhiệm vụ ngày** và **Nhiệm vụ tuần** để biết mục tiêu, XP/Gold, tiến độ và hạn kết thúc theo giờ Việt Nam. Hạn ngày là 00:00 hôm sau, hạn tuần là 00:00 thứ Hai. Có thể xem cả hai mốc của kỳ bằng cách di chuột lên ô thời hạn.
4. Mở **Lịch sử nhiệm vụ** để nhận nhiệm vụ đã hoàn thành ở kỳ trước. Tiếp tục dùng **Lịch sử nhận thưởng** để xem Gold và XP nhận qua gameplay hoặc nút nhận. Ván có kết quả hiển thị phần thưởng và các mục tiêu vừa cập nhật sau khi lưu thành công. XP theo cấp và tổng XP đều xuất hiện trong hồ sơ.

`Main` hỗ trợ đổi ngôn ngữ như trước. Chạy với `-Dminefield.language=en` để dùng English hoặc `-Dminefield.language=vi` để dùng tiếng Việt. [Luật đủ điều kiện](progression-system.md).

## Thống kê, kỷ lục và xếp hạng 9A

1. Đăng nhập và chọn **Thống kê** từ trang chủ hoặc hồ sơ. Dùng chế độ, độ khó, kết quả, tính hợp lệ và khoảng thời gian để lọc. Nếu chọn khoảng tùy chọn, nhập ngày theo `YYYY-MM-DD` rồi bấm **Làm mới** hoặc Enter.
2. Chọn tab nhỏ để xem chỉ số, hoạt động, phân bố, tỷ lệ thắng, thời gian thắng, Gold, XP hoặc Campaign. Chọn ngày/tuần/tháng để đổi độ hạt. Di chuột vào biểu đồ để đọc số liệu.
3. Chọn **Kỷ lục cá nhân** từ hồ sơ hoặc card. Mặc định màn này hiện thành tích tốt nhất của từng nhóm thắng đủ điều kiện và thắng ngoài xếp hạng. Cột **Xếp hạng** ghi lý do của ván thắng ngoài hạng. Chọn **Thử thách ngày** để xem ngày của bàn và lúc hoàn thành. Nếu kết thúc đúng ngày của bàn, cột hoàn thành chỉ hiện giờ Việt Nam. Nếu qua ngày, cột này hiện cả ngày và giờ. Chọn một ván để xem chi tiết hoặc Replay. Với Phiêu lưu, chọn sao, thời gian hoặc lượt. Ván thua và bỏ cuộc có thể xem trong **Lịch sử**.
4. Chọn **Chuyên gia dò mìn (Bảng xếp hạng)** rồi chọn chế độ, độ khó hoặc ngày Daily. Bảng đưa ván thắng chính thức lên trước, rồi các ván có trợ giúp, bàn đã biết và lượt luyện Daily. Cột **Loại kết quả** ghi nhóm của mỗi dòng. Trong **Thống kê**, thời gian tốt nhất lấy ván thắng nhanh nhất theo bộ lọc. [Luật xếp hạng](statistics-leaderboard.md#chính-sách-hợp-lệ).

Ván Classic và No Guess có trợ giúp nhận nửa Gold/XP nếu thắng. Với Custom và Training, một ván thắng có trợ giúp mỗi chế độ mỗi ngày được 30 Gold/30 XP khi dùng tài khoản và bàn mới. Điều kiện khoản này yêu cầu ván không dùng Undo/Redo.

## Quản trị 9B.1

1. Nếu CSDL mới, người vận hành dùng [lệnh khởi tạo Admin](mysql-release-0.8.0.md#khởi-tạo-quản-trị-viên-đầu-tiên). Admin đăng nhập cùng màn hình với người chơi, rồi chọn **Quản trị** trong hồ sơ.
2. Trong **Tổng quan hệ thống**, chọn nhóm ngày hoặc khoảng tự nhập dạng YYYY-MM-DD. Bấm Làm mới hoặc Enter để áp dụng ngày. Di chuột trên biểu đồ để xem giá trị.
3. Trong **Người chơi**, tìm tên, chọn vai trò, trạng thái hoặc thứ tự. Chọn Chi tiết để mở hồ sơ, kho, thành tích, nhiệm vụ, lịch sử, kỷ lục và Campaign. Khóa hoặc mở khóa dùng lý do và hộp xác nhận.
4. Trong **Kết quả xếp hạng**, lọc mode, độ khó, ngày, tên và tính hợp lệ. Xem Bảng công bố để so sánh với bảng hạng người chơi. Chọn phiên để xem lý do, mở Replay, vô hiệu hóa hoặc khôi phục quyết định được phép.
5. Trong **Nhật ký quản trị**, tìm mục tiêu, chọn Admin, hành động và ngày. Chi tiết hiển thị trạng thái trước/sau. Quay lại hoặc Đăng xuất từ thanh trên. [Chính sách dữ liệu](admin-system.md).

