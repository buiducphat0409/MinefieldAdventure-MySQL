# Bàn giao Minefield Adventure

## Trình chỉnh sửa màn Adventure · 08/12/2026

- Admin có biểu mẫu thêm/chỉnh màn Adventure với bản đồ trực quan, giới hạn và mục tiêu. ID mặc định được chọn theo danh sách hiện có. Thông báo cấu hình và lỗi ghi hiện trong biểu mẫu để sửa tiếp.
- Lưu xong tự chọn bản nháp để kiểm chứng. Service tiếp tục giữ phân quyền, audit và phiên bản Campaign. [Thao tác trong Eclipse](docs/admin-guide.md#quản-lý-màn-độc-lập-và-hiệu-ứng-từ-10b26)
- Ca tập trung đạt 4/4, MySQL fixture đạt 1/1 và JAR báo READY từ thư mục khác. Đã xác minh bản kê phát hành và V001. Trong Eclipse, làm mới project và chạy lại `com.minefield.Main`. [Biên bản](docs/test-results.md#trình-chỉnh-sửa-màn-adventure)
- Maven `clean test package` bằng Java 17 đạt 241/241. JAR hồi quy ở `target/adventure-editor-final/minefield-adventure.jar`. Danh mục khớp 324 file và 1.014 liên kết nội bộ.

## Hồ sơ hai cột và quyền Admin · 08/12/2026

- Hồ sơ xếp hai nút cùng kích thước mỗi hàng. ADMIN mở **Quản trị** từ hồ sơ, dùng thiết lập cá nhân và quản lý các tài khoản PLAYER. Service chỉ cấp quyền bắt đầu, lưu và dùng chức năng của người chơi cho PLAYER. Chế độ khách vẫn theo quyền cũ.
- Tab **Người chơi** và CSV dùng chung bộ lọc PLAYER. Truy vấn xếp hạng loại tài khoản ADMIN khỏi bảng bàn và Adventure. Các tài khoản và kết quả lịch sử được giữ để tra cứu quản trị.
- Ca MySQL 33531 kiểm quyền quản trị và từ chối nghiệp vụ người chơi đạt 1/1. Đối chiếu SHA-256 khớp 434 file 0.8.0, 185 file RC4, 185 file ứng viên 1.0.0 và bốn tài nguyên MySQL V001. [Biên bản](docs/test-results.md#hồ-sơ-hai-cột-và-quyền-admin)
- Ba ca Swing tập trung đạt, trong đó hồ sơ ở cửa sổ 960 × 700 hiển thị nút bằng nhau trên cùng hàng và vừa vùng xem. JAR kiểm chứng báo MySQL V001 READY từ thư mục chạy khác. Trong Eclipse, làm mới project và chạy lại `com.minefield.Main` để thấy thay đổi.
- Maven Java 17 `clean test package` cuối đạt 240/240, gồm 29 ca Swing. JAR hồi quy nằm ở `target/admin-profile-role-final/minefield-adventure.jar`. Danh mục khớp 323 file và kiểm 1.011 liên kết nội bộ.

## Phí Tự giải và hoàn thành Daily · 04/12/2026

- Thắng bàn Daily hôm nay cập nhật nhiệm vụ **Thử thách hôm nay** kể cả khi luyện lại hoặc dùng trợ giúp. Trang chủ giữ nhiệm vụ đã giao với số 1/1. Tự giải trừ 100 Gold một lần mỗi ván dưới khóa owner và thưởng ván thắng 10% nếu còn lượt thưởng luyện.
- Kỷ lục hiện ngày bàn ở chế độ Daily, dùng giờ địa phương ở cột hoàn thành và chỉ thêm ngày hoàn thành nếu khác ngày của bàn. MySQL fixture 33531 đạt 1/1. Sau khi sửa đồng bộ dọn fixture Windows, nhóm Swing chạy lại đạt 4/4. JAR kiểm chứng báo READY, danh mục 323 file và 1.009 liên kết hợp lệ. [Biên bản](docs/test-results.md#phí-tự-giải-và-hoàn-thành-daily)

## Xếp hạng ưu tiên và trợ giúp Daily · 04/12/2026

- Bảng người chơi ưu tiên ván thắng chính thức, có nhóm luyện với lý do và thời gian. Thống kê trả thời gian nhỏ nhất của ván thắng theo bộ lọc. Daily dùng chung Solver cho các nước chắc chắn.
- Classic áp dụng 50% hiện có. No Guess và Daily thắng có trợ giúp có nửa thưởng. Custom và Training có 30 Gold/30 XP tối đa một lần mỗi chế độ mỗi ngày, với journal trợ giúp và không dùng Undo/Redo. MySQL fixture 33531 kiểm qua tài khoản runtime đạt. [Luật xếp hạng](docs/statistics-leaderboard.md#chính-sách-hợp-lệ)
- Java 17 và Maven đạt 237/237, gồm 29 Swing. JAR kiểm chứng báo V001 READY. Fixture MySQL 1/1 và ChallengesTest 4/4. Danh mục 323 file và các gói gốc khớp kiểm tra. [Biên bản](docs/test-results.md#xếp-hạng-ưu-tiên-và-trợ-giúp-daily)

## Phản hồi demo Eclipse · 04/12/2026

- Kỷ lục cá nhân hiển thị ván thắng ngoài hạng kèm lý do, bảng **Chuyên gia dò mìn (Bảng xếp hạng)** áp dụng bộ lọc và luật xếp hạng hiện có. Nhãn timestamp ghi giờ Việt Nam. [Chính sách](docs/statistics-leaderboard.md#chính-sách-hợp-lệ)
- Classic thắng có trợ giúp và ván luyện Daily thắng đầu tiên mỗi ngày được 50% Gold/XP. Hai lượt luyện Daily trong ngày không cộng thưởng hai lần. Mã khôi phục của PLAYER được tạo trong hồ sơ, dùng một lần và thu hồi phiên cũ.
- Maven 233/233, Swing tập trung 3/3 và MySQL fixture 33531 1/1. JAR kiểm chứng riêng báo V001 READY. Danh mục 323 tệp và 1.005 liên kết hợp lệ. [Biên bản](docs/test-results.md#phản-hồi-demo-eclipse)

## Bổ sung cho bản chạy Eclipse · 03/12/2026

- Admin có thể tạo PLAYER, sửa tên hiển thị và ảnh đại diện, đặt lại mật khẩu, điều chỉnh Gold/XP và túi đồ. Mỗi thao tác ghi audit cùng giao dịch. Kiểm thử quyền runtime MySQL đạt trên fixture 33531.
- Các màn hiện ngày theo `dd/MM/yyyy`, thời điểm theo giờ Việt Nam và thời lượng theo giây. Chức năng dùng V001 và grant hiện có. [Các file để chép vào Eclipse](docs/admin-guide.md#tạo-và-chỉnh-sửa-người-chơi-trong-bản-chạy-từ-eclipse)
- Java 17 và Maven `clean test package` đạt 231/231. Kiểm danh mục 323 file và 999 liên kết nội bộ đạt. JAR kiểm chứng ở `target/admin-demo-final-verification/` báo MySQL V001 READY trên fixture. SHA-256 các gói 0.8.0, RC4 và ứng viên 1.0.0 khớp các manifest đã lưu. [Biên bản](docs/test-results.md#bổ-sung-quản-trị-người-chơi-và-định-dạng-swing)

## 10B.4 · Ứng viên 1.0.0 · 03/12/2026

- Ứng viên JAR và EXE ở `target/release-1.0.0`. POM, JAR, EXE và manifest backup đồng bộ 1.0.0. Backup vẫn đọc 0.7.0/0.8.0 cùng định dạng, Adventure đọc v1–v4. V001 và checksum giữ nguyên, SHA-256 185 file RC4 và 434 file 0.8.0 khớp baseline.
- Maven 230/230 đạt, một ca đọc archive MySQL đạt, 6/6 ca bootstrap/ACL/Swing/Restore bằng JAR đóng gói đạt. JAR/EXE mở từ CWD khác, xác nhận TLS đúng, từ chối CA sai hoặc thiếu profile, không tạo SQLite. Eclipse/m2e đạt 0 lỗi, 14 cảnh báo từ bản sao nguồn. [Biên bản](docs/test-results.md#10b4--nghiệm-thu-ứng-viên-100)
- Đã đối chiếu 38 yêu cầu, 26 phát hiện và danh mục 322 file. Dừng sau 10B.4 với ứng viên chờ nghiệm thu. D-02 là phát hiện Medium còn mở, cần biên bản JAR/EXE và âm thanh trên Windows sạch trước công bố chính thức. [Hồ sơ 1.0.0](docs/release-1.0.0.md) · [Tự import Eclipse](docs/eclipse-guide.md)

## 10B.3 · Tài liệu cuối · 03/12/2026

- Đã cập nhật bản đồ mã, kiến trúc và mô hình dữ liệu theo RC4. Bằng chứng kiểm thử giữ theo 10B.2.8. D-02 chờ Windows sạch và âm thanh thực tế.
- Đã cập nhật quy trình chuyển máy và import Eclipse, fixture MySQL, sử dụng, quản trị, debug và kịch bản bảo vệ đồ án. Ghi rõ khác biệt Undo/Redo terminal và định dạng Adventure Archive v4.
- Đã đối chiếu 26 phát hiện và 38 yêu cầu, kiểm 12 mục README, danh mục 321 file và liên kết nội bộ. SHA-256 RC4 (185 file), 0.8.0 (434 file) và mã chính/POM khớp baseline. Dừng sau 10B.3. Điểm tiếp tục 10B.4 là nhận biên bản trên Windows sạch, xử lý D-02 rồi kiểm điều kiện phát hành khi được giao. [Bàn giao](docs/handoff-10b3-to-10b4.md)

## 10B.2.8 · Nghiệm thu ứng viên · 03/12/2026

- Đã chuẩn bị `target/10b2.8-rc4-windows-test/10b2.8-rc4-windows-test.zip` và `SHA256SUMS.txt` cùng thư mục để gửi cho thành viên nhóm. ZIP có 253.101.276 byte, gồm bản sao RC4, JDK chính thức, sáu script fixture và checklist tiếng Việt. Danh mục 320 file. D-02 chờ kết quả JAR/EXE và nghe âm thanh trên máy thứ hai hoặc VM Windows sạch. [Hướng dẫn người thử](docs/windows-clean-test-guide.md).

- Đóng D-01 và A-10, tổng **25/26**. D-02 đã sửa và còn mở ở mức Medium đến khi có biên bản Windows sạch và nghe âm thanh thật. Đối chiếu cả 38 mã yêu cầu, giữ chênh lệch R16 và R32.
- RC4 tại `target/10b2.8-rc4` mang Temurin 17.0.21.1+2 Windows x64 từ Adoptium, module `java.naming` cho Connector/J và đủ giấy phép trong cả hai bố cục. JAR và EXE qua readiness trên fixture và từ chối CA sai, đều đã tạo GameFrame trên máy kiểm. EXE được xác nhận qua JVM đóng kèm. Windows sạch và thiết bị âm thanh thuộc nghiệm thu người vận hành.
- Cho phép chuẩn bị thư mục bảo vệ archive **rỗng** trước khởi tạo route. Archive, journal và dấu trên catalog vẫn chặn fallback. Ca 33531 xác nhận archive hỏng giữ dữ liệu, archive tốt chuyển generation và giữ Save/Load, Replay, revision, Gold và receipt v4. Ứng viên đọc v1–v3. Codec gói 0.8.0 từ chối v4.
- Maven clean test 230/230 và clean package đạt. MySQL profile 107 đạt, 6 bỏ qua theo điều kiện ở lần chạy đó. Các ca bổ sung 2 import, 5 bootstrap/ACL và 1 Swing/cutover đều đạt. Đã bổ sung bằng chứng **3/3 ca legacy 11A.5b/c** trong datadir mới, loopback 33532. Eclipse/m2e đạt, 14 cảnh báo và 0 lỗi. [Biên bản](docs/test-results.md).
- Probe chạy `AudioManager` từ JAR RC4 với tập module app-image xác nhận Menu và Adventure lặp trên mixer Windows, bàn thường ngừng nhạc Menu, chỉnh gain và tắt từng kênh có hiệu lực, đóng manager giải phóng line. Còn chờ bước nghe và thao tác thật ở cả JAR/EXE trên Windows sạch để đóng D-02.
- Đã chuẩn bị nguồn Connector/J và Temurin cùng giấy phép tại `target/10b2.8-corresponding-source`. SHA-256 của RC4, 434 file 0.8.0 và sáu đầu vào V001/POM khớp baseline. Danh mục 319 file. Tiếp tục từ checklist người vận hành ở 10B.2.8, rồi mới xem xét bắt đầu 10B.3. [Hồ sơ bàn giao](docs/handoff-10b2-to-10b3.md) · [Hồ sơ nguồn](docs/rc4-source-distribution.md).

## 10B.2.7 · Giao diện, Replay và tùy chọn · 03/12/2026

- A-04 · Đóng sau kiểm đổi Việt ↔ Anh, xác nhận nhãn ở hồ sơ, Home và Shop, đăng nhập lại giữ locale đã lưu.
- A-05 · Đóng sau kiểm lùi, tua hai chiều qua lượt dùng đồ và phát ở bốn tốc độ. HP và hiệu ứng tái hiện đúng, kho và số biên nhận giữ nguyên.
- A-06 · Đóng sau kiểm biên ngày Việt Nam, mode/độ khó/kết quả, phân trang và cách ly owner trên MySQL. Swing xác nhận báo ngày sai.
- A-07 · Đóng sau kiểm Swing có phản hồi trong khi chờ, đóng Splash khi GameFrame sẵn sàng và khi hiển thị lỗi. Smoke JAR/EXE phát hành trên Windows sạch thuộc 10B.2.8.
- A-09 · Đóng sau kiểm lưu tùy chọn hai tài khoản MySQL, chặn phím xung đột và Swing áp dụng kích cỡ ô, binding mới, đổi zoom trong form rồi đăng nhập lại. Khách trở về mặc định sau đăng xuất. Dấu hỏi áp dụng lúc tạo Custom và Training tự do.
- 7 ca tập trung đạt trên Java 17. Đối chiếu đủ 434 file phát hành, V001 và checksum, danh mục 314 file. Còn 3 phát hiện Medium. Dừng tại 10B.2.7. Tiếp theo 10B.2.8 cho D-01, D-02, A-10 và nghiệm thu ứng viên. [Biên bản](docs/test-results.md) · [Bàn giao](docs/handoff-10b1-to-10b2.md).
- Đưa kiểm tương thích Archive v4 vào cổng nghiệm thu 10B.2.8. Bản có codec 10B.2.6 đọc archive cũ v1–v3 và v4, artifact 0.8.0 giữ bộ đọc cũ.

## 10B.2.6 · Adventure và vật phẩm · 02/12/2026

- A-03 · Đóng sau đối chiếu sáu mã, seed V001 và atlas icon. Sáu ca MySQL tiêu hao xác nhận kho và journal dùng đúng mã.
- A-08 · Đóng sau kiểm phối hợp sáu hiệu ứng và MySQL trước/sau chỉnh HEAL/EXTRA_TIME. `effect_json` lưu revision, journal/biên nhận giữ thông số thực đã dùng. Đọc archive v1–v3 theo thông số gốc và v4 theo thông số đã chốt. UUID gửi lại giữ nguyên biên nhận.
- C-04 · Đóng sau kiểm tạo/sao chép, Validator, phát hành, tắt/bật và rollback MySQL. Ván đang lưu tiếp tục theo đúng layout và version, màn đã tắt chặn mở ván mới. Swing kiểm Admin tạo/phát hành và người chơi mở màn độc lập. Campaign thực tế đạt 30 màn và 90 sao, giữ tiến trình, quyền mở khóa và kỷ lục theo phiên bản.
- 22/22 ca tập trung đạt trên Java 17 với MySQL, SQLite, Engine và Swing. Giữ V001, checksum và 434 file artifact 0.8.0, danh mục khớp 313 file. Còn 8 phát hiện gồm 6 Medium và 2 Low. Dừng tại 10B.2.6. Điểm tiếp theo 10B.2.7 cho A-04, A-05, A-06, A-07 và A-09. [Biên bản](docs/test-results.md) · [Bàn giao](docs/handoff-10b1-to-10b2.md).

## 10B.2.5 · Điều hướng và vòng đời · 02/12/2026

- D-03 · Đã sửa và đóng sau 1/1 ca Swing trên MySQL thử nghiệm. Tiếp tục Adventure từ Home trước và sau khi mở thư viện, từ chính thư viện, rồi thử đổi card và đăng xuất khi JDBC còn chờ. Callback chỉ mở ván từ đúng card, yêu cầu và phiên còn hiệu lực.
- D-04 · Đóng sau phép thử 121 lệnh dưới khóa hàng MySQL. Giữ một ảnh đang gửi và một yêu cầu chờ chưa chụp journal. Sau nhả khóa, kết quả WON, revision 3, journal và phần thưởng đúng. Adventure kiểm thứ tự lưu thủ công, item receipt và đóng cửa sổ. Ca unit kiểm worker tiếp tục lấy ảnh mới nhất sau lỗi ghi.
- A-02 · Đóng sau hồi quy Swing. Khởi tạo mode đã chuyển sang `GameController`, lưu nền sang `GameStorage`. Ca MySQL xác nhận lỗi lưu khi chuyển/đóng giữ bàn trên màn hình, thử lại rồi mở được slot. Các mode nâng cao và Replay chạy qua điểm vào thật.
- A-01 · Đóng sau khi `jdeps` xác nhận các phụ thuộc kiểu trong phát hiện đã chuyển sang `model` và `i18n`. Ca lọc/xuất lịch sử SQLite và MySQL cùng ca đổi ngôn ngữ Swing đạt.
- 12/12 ca tập trung đạt trên Java 17. Đối chiếu SHA-256 434 file của gói 0.8.0 với manifest 10B.2.4, POM và 5 đầu vào V001 với snapshot. Danh mục khớp 313 file và README có đủ 12 mục chính. Còn 11 phát hiện gồm 8 Medium và 3 Low. Dừng tại 10B.2.5. Checkpoint tiếp theo 10B.2.6 xử lý A-03, A-08 và C-04. [Biên bản](docs/test-results.md) · [Bàn giao](docs/handoff-10b1-to-10b2.md).

## 10B.2.4 · No Guess, Daily và bảng hạng · 02/12/2026

- C-01 · Giới hạn ngân sách giữ hàng `NULL` để thử lại. Ca MySQL dùng lại oracle trễ 450 ms, xác nhận bảng trống lúc chờ và hiển thị ván sau khi proof thành công.
- C-03 · Chọn chính sách chuỗi thắng Daily còn hợp lệ sau kiểm duyệt. Dùng một truy vấn cho Daily và thống kê. Regression MySQL loại và khôi phục ngày giữa, cho chuỗi 3 → 1 → 3 ở cả hai luồng.
- C-05 · Lấy lý do xếp hạng trong giao dịch ghi kết quả terminal. Swing dùng chung cách hiển thị với Lịch sử. MySQL kiểm WON, LOST, HELP và lượt Daily chính thức/luyện lại. Swing thật kiểm nhãn thua Việt/Anh và khách.
- Đóng C-01, C-03, C-05. Còn 15 phát hiện gồm 11 Medium và 4 Low. 22/22 ca tập trung đạt, gồm 19 ca chính và 3 ca hồi quy liên quan. V001 và checksum đối chiếu với snapshot, JAR/EXE 0.8.0 khớp SHA-256, danh mục khớp 308 file. Ma trận R16 tiếp tục ghi giới hạn Undo/Redo so với đặc tả. Dừng sau 10B.2.4. Điểm tiếp theo là 10B.2.5 cho D-03, D-04, A-02 và A-01. [Biên bản](docs/test-results.md) · [Bàn giao](docs/handoff-10b1-to-10b2.md).

## 10B.2.2 · Nghiệm thu B-02 trên fixture release · 02/12/2026

- Đã dựng MySQL 33531 với hai catalog V001 READY và CA fixture có SAN `127.0.0.1`. Launcher ứng viên báo READY qua `VERIFY_IDENTITY`, từ chối CA độc lập, từ chối grant runtime thiếu và grant recovery thừa. Grant đã được khôi phục sau mỗi phép kiểm, launcher cuối báo READY.
- Đóng B-02 sau 8/8 ca JUnit tập trung bằng tài khoản Windows vận hành. MySQL trả đúng 54/29 dòng grant, hai JVM chỉ tạo một Admin đầy đủ, procedure đăng ký chỉ tạo PLAYER và quyền nhạy cảm bị từ chối theo thiết kế. ACL archive đạt kiểm DACL thư mục, tệp tạm và atomic move. Còn 18 phát hiện gồm 12 Medium và 6 Low. Tiếp tục 10B.2.4. [Biên bản](docs/test-results.md).

## 10B.2.3 · Undo, Home và import · 02/12/2026

- C-02 · Chạy lại phép đối chứng bằng JAR 0.8.0 trên fixture 11A.5c. Custom/Training đều đổi RAM sang READY trong khi MySQL giữ WON revision 2. Mã mới khóa Undo/Redo sau kết quả cho ván tài khoản, giữ luyện tập khách trong RAM và đọc journal v1 cũ. Regression WON/LOST trên MySQL kiểm hai writer, Replay, revision, slot, điều kiện xếp hạng và sổ thưởng.
- B-04 · Home đọc Gold, XP, trang bị, tiến trình và slot trên cùng transaction REPEATABLE READ. Đã thêm oracle so cách đọc cũ và mới khi có commit xen giữa.
- A-12 · Kiểm import lần đầu trên instance 33318 với seed nguyên vẹn, lỗi ghi, dừng JVM trước COMMIT và mất ACK mô phỏng sau COMMIT. Ca riêng trên staging 3306 bắt buộc MATCHED. Hai ca xác nhận digest, UUID/revision và khôi phục qua Service.
- Đóng C-02, B-04 và A-12. Còn 19 phát hiện gồm 13 Medium và 6 Low. Maven `clean package` chạy 12/12 ca tập trung với MySQL, Engine và Swing. JAR ứng viên báo READY trên fixture 11A.5c. POM, V001, checksum và 434 file artifact 0.8.0 khớp baseline. Hai bảng danh mục khớp 306 file, README đủ 12 mục. [Biên bản](docs/test-results.md) · [Sổ phát hiện](docs/final-audit-findings.md).
- B-02 vẫn mở và là cổng trước phát hành. Người vận hành dùng đúng tài khoản Windows chạy game để chuẩn bị đích archive mới hoặc rỗng với ACL chỉ chủ sở hữu. Trên fixture tương đương release 33531, cần xác nhận grant hiệu dụng 54/29, bootstrap hai JVM và kết nối `VERIFY_IDENTITY`. Dừng tại 10B.2.3. Checkpoint tiếp theo là 10B.2.4 cho C-01, C-03 và C-05. [Lệnh vận hành](docs/admin-guide.md) · [Bàn giao](docs/handoff-10b1-to-10b2.md).

## 10B.2.2 · Danh tính, grant và bootstrap · 02/12/2026

- B-01 · Phiên gắn dấu của bản ghi mật khẩu, đọc lại trong transaction. Đổi thành công buộc đăng nhập lại, kể cả phiên vừa đổi. Đã thêm oracle SQLite và hai JVM trên MySQL.
- B-02/A-11 · Launcher release đối chiếu đủ 54/29 dòng của danh mục quyền, kiểm danh tính và role. Test bootstrap dùng profile chỉ định trực tiếp, không đổi System property; khóa trước kết nối vào cổng fixture 33531. Đang chạy ca tập trung.
- Đã kiểm 22/22 ca tập trung, gồm 21 ca khi clean package và 1 ca khóa/mở khóa hai JVM. JAR ứng viên READY trên fixture 11A.5c. Đóng B-01 và A-11. B-02 còn mở vì 33531 chưa chạy, chưa xác nhận grant release hiệu dụng, bootstrap mới và VERIFY_IDENTITY. Còn 22 phát hiện mở gồm 15 Medium và 7 Low. POM, V001 và 434 file artifact 0.8.0 khớp baseline. Danh mục 305/305. Dừng tại 10B.2.2, bàn giao 10B.2.3 cho C-02/B-04/A-12. [Kết quả](docs/test-results.md) · [Lệnh vận hành](docs/admin-guide.md).

## 10B.2.1 · Recovery MySQL · 02/12/2026

- B-03 · Đã thêm kiểm ACL owner-only cho đích sản xuất và tệp tạm trước khi ghi archive. Script vận hành chỉ tạo hoặc bảo vệ thư mục mới/rỗng. Kiểm trên fixture Windows riêng, giữ nguyên ACL AppData.
- B-03 · Đóng ở mã nguồn sau kiểm DACL Windows trên thư mục, file rỗng và file sau atomic move. Quy trình chuẩn bị đích bằng tài khoản vận hành đã ghi trong hướng dẫn Admin. Archive cũ và ACL AppData giữ nguyên.

- Đã viết [hướng dẫn Admin](docs/admin-guide.md) từ console bootstrap, launcher và các tab hiện hành. Đã thêm mục tra cứu ở README và danh mục. Tiếp tục B-05 tại biên startup của route.
- B-05 đã sửa biên khởi tạo route, kiểm generation và đối chiếu journal dưới cổng liên JVM. Thiếu route gặp dấu phục hồi cục bộ hoặc audit/ứng viên đã có dữ liệu sẽ dừng. Đã bổ sung ca lỗi tệp, cửa sổ crash và kết nối MySQL thật. Đang kiểm trên fixture 11A.5c.
- B-05 đóng cho mã nguồn sau 8/8 ca đạt, gồm 3 ca fixture MySQL. Clean package riêng và JAR readiness smoke đạt. V001, POM và SHA-256 cây phát hành 434 file khớp baseline. Danh mục 298/298. Còn 25 phát hiện mở gồm 17 Medium và 8 Low. B-03 còn mở trong 10B.2.1. 10B.2.2 tiếp theo là danh tính, grant và bootstrap. [Biên bản kiểm thử](docs/test-results.md) · [Bàn giao](docs/handoff-10b1-to-10b2.md).

## 10B.1d · Kiểm toán triển khai và tổng hợp · 02/12/2026

- D1 · Đã đối chiếu classpath tám lib, 55 tài nguyên, EXE x64, tệp ngoài gói và giấy phép. Đã lưu D-01 về BSD Protobuf và D-02 về runtime Java cũ. Tiếp theo đo CLI và kiểm vòng đời Swing.
- D2 · Đã đối chiếu microbenchmark SQL lịch sử, EDT, cache, audio và giới hạn Solver. D-04 ghi rủi ro queue autosave qua mã. Đang chốt phép thử startup CLI và callback Adventure.
- D2 · Phép startup CLI fixture đạt 5/5, trung vị 8.498 ms. Đã tái hiện D-03 trên GameFrame với slot Adventure riêng. D2 hoàn tất, tiếp theo tổng hợp A–D.
- D3 · Chốt 26 mục mở qua A–D, giữ ID cũ, kiểm trùng nguyên nhân. Ma trận 38 yêu cầu đã ghi cập nhật R12/R37/R38 và bảng bao phủ mới. Tiếp theo lập các nhóm 10B.2.
- D4 · Đã lập bàn giao gồm tám checkpoint cho toàn bộ 26 ID, ưu tiên B-05, bảo mật và tính nhất quán. Nguồn 180/180 và 434 file release khớp SHA-256. Tiếp theo kiểm danh mục và tham chiếu.
- D4 · Đã hoàn tất 10B.1. Kiểm danh mục 296/296, 12 phần README, 38 yêu cầu, 26 ID và đủ ánh xạ qua tám checkpoint. Tích lũy 0 Critical, 1 High, 17 Medium, 8 Low. Baseline 0.8.0 khớp. Điểm vào 10B.2.1 là B-05 ở MySqlRecoveryRoute cùng phép kiểm AuditMySqlFixture. [Bàn giao](docs/handoff-10b1-to-10b2.md).

## 10B.1c · Kiểm toán gameplay và nghiệp vụ · 02/12/2026

- C1 · Đã lần Board.observe, Solver.analyze, Challenges.verify và đường lưu proof. C-01 ghi việc thiếu phân biệt hết ngân sách cục bộ với kết quả âm. [Bằng chứng C1–C6](docs/final-audit-gameplay.md).
- C2 · Đã kiểm đủ bảy mode, snapshot/journal, trợ giúp, History và Replay. C-02 là xung đột giữa Undo cuối ván ở UI và dữ liệu terminal bất biến. Dành phép kiểm tập trung cho C6.
- C3 · Đã lần Campaign 30 màn, proof vật lý/suy luận, sao và version, sáu vật phẩm dùng trong ván cùng hai trang trí. Tái dùng kết quả 30 màn/90 sao, giữ A-05 và A-08 theo ID gốc.
- C4 · Đã truy vết mã và ngưỡng cho 55 thành tích, 13 mẫu nhiệm vụ; ghi công thức, cửa sổ kỳ và điều kiện claim. Bổ sung kiểm chứng riêng theo ID ở C6 cho R22.
- C4 · R22 có bằng chứng mới: 30 ID mở qua Service sau 13 ván Classic, 18 màn/54 sao và mua/dùng đồ; đăng nhập lại để đọc kết quả trên SQLite riêng. C-02 đồng thời tái hiện ở hai mode qua Engine/DAO trên MySQL thật; rollback đã kiểm.
- C5 · Đã đối chiếu nguồn số liệu, bảng hạng và quản trị nội dung. Lưu C-03 về chuỗi Daily sau kiểm duyệt và C-04 về phạm vi thêm/sao chép/bật tắt màn. Tiếp tục với trạng thái kết quả Swing.
- C5 · C-05 đã tái hiện qua GameFrame thật: ván Classic thua vẫn hiện nhãn đủ điều kiện xếp hạng, trong khi cùng UUID có lý do LOST ở lịch sử. Phép thử chạy qua đăng nhập, Home, Load và ô mìn trên SQLite riêng.
- C6 · C-02 đã có oracle cho cả Custom và Training trên MySQL 3306, gồm kiểm rollback theo UUID. C-01 đã tái hiện false khi hết ngân sách cục bộ, thử lại cùng seed đạt. Swing ui-library xác nhận A-05/A-06, giữ nguyên ID. Đã lưu lệnh, fixture và kết quả từng phép đo. Tiếp tục chốt ma trận, danh mục và digest.
- C6 · Hoàn tất 10B.1c. Có 3 Medium, 2 Low mới. Tích lũy 0 Critical, 1 High, 13 Medium, 8 Low. Đã cập nhật sổ phát hiện, ma trận 38 yêu cầu, độ bao phủ, README và biên bản. Danh mục 294/294, nguồn và 434 file release khớp SHA-256 baseline. Dừng tại 10B.1c. Điểm vào 10B.1d là scripts/package-windows.ps1 → app-image và thư viện → giấy phép, startup/EDT, vòng đời và kiểm máy Windows thứ hai. [Kết luận](docs/final-audit-10b1.md).

## 10B.1b · Kiểm toán bảo mật và toàn vẹn MySQL · 01/12/2026

- B1 đã lần bootstrap, đăng ký, role, hash, session và thu hồi. B-01 ghi rõ ranh giới đổi mật khẩu so với khóa tài khoản. [Hồ sơ B1–B5](docs/final-audit-security-mysql.md). Điểm tiếp theo là grant hiệu dụng và readiness.
- B2 đã đối chiếu năm danh tính SQL, routine/trigger, truy vấn, TLS và ACL metadata. B-02 và B-03 đã lưu. JAR nguyên bản báo READY trên fixture 11A.5c thật. Tiếp tục B3 tại transaction owner và mất ACK.
- B3 đã đối chiếu 29 nhóm giao dịch, tám sửa lỗi 11A.4, lưu B-04 về snapshot trang chủ. Tiếp theo là migration, archive và khởi động lại route sau cutover.
- B4 đã lưu đường migration/import, giới hạn archive, maintenance và ba điểm commit. B-05 mức High qua mã khi thiếu route sau cutover. B5 sẽ đo catalog thật mà connection kế tiếp chọn trên fixture riêng.
- B5 đã tái hiện B-05 bằng JAR 0.8.0 và SELECT DATABASE() trên MySQL thật. Cả hai catalog 26 DONE. Đã lưu oracle, danh tính, TLS, file diễn tập và giới hạn E2E. Chốt ma trận, danh mục và digest trước khi bàn giao.
- B5 hoàn tất 02/12/2026. Kiểm danh mục đạt 292/292 ở cả hai bảng; 179 file src + POM và toàn cây 434 file của artifact khớp A1. Mở mới 1 High, 4 Medium; tích lũy 0 Critical, 1 High, 10 Medium, 6 Low. Đã cập nhật đủ hồ sơ, README và danh mục. Dừng tại 10B.1b. Điểm bàn giao 10B.1c là Board.observe → Solver.analyze → Challenges.verify, đối chiếu GameRun.execute/restore. [Kết luận](docs/final-audit-10b1.md).

## 10B.1a · Kiểm toán độc lập · 01/12/2026

- A1 đã lưu số đo nguồn, digest 434 file, hai executable và phân loại bằng chứng lịch sử. Xem [biên bản](docs/final-audit-10b1.md). Mốc kế tiếp A2 kiểm quan hệ phụ thuộc và entry point.
- A2 đã lưu đồ thị package, phân tích GameFrame/DAO, rà mã lặp, CLI và các tuyến SQLite. A-01 đến A-03 trong [sổ phát hiện](docs/final-audit-findings.md). Mốc kế tiếp A3 truy vết theo đặc tả.
- A3 (đối chiếu chức năng) đã lưu A-04–A-09 về ngôn ngữ, Replay Adventure, lọc lịch sử, Splash, cấu hình hiệu ứng và tùy chọn điều khiển. Các kết luận trên xác nhận từ đường gọi mã nguồn. Tiếp tục ghi ma trận từng nhóm và bằng chứng.
- A3 hoàn tất 38 hàng đối chiếu đặc tả, có hành vi, nguồn và bằng chứng cho bảy mode cùng các phân hệ phát hành. Xem [ma trận](docs/final-audit-requirements-matrix.md). Tiếp tục A4 kiểm oracle, cách đếm và ánh xạ SQLite.
- A4 (số ca và assertion) đã lưu [bảng từng suite](docs/final-audit-test-coverage.md), kiểm ba method dựa vào helper, 213 hồi quy, 94 MySQL tích lũy, 1 bootstrap và lượt chọn lại 12. Tiếp tục ánh xạ 118 ca, fixture và bằng chứng GUI.
- A4 hoàn tất đối chiếu 118 ca nguồn, từng loại oracle, vai trò SQL, fixture, Swing thật/offscreen và giới hạn. A-10–A-12 đã ghi ở sổ phát hiện. Tiếp tục A5 chốt rủi ro và kiểm danh mục.
- A5 đã lưu mức độ, loại bằng chứng và bản đồ đường gọi 10B.1b–d. Điểm vào 1b là AdminBootstrap và AccountService.registerPlayer cùng procedure/DEFINER. Đang chốt danh mục và kiểm tính toàn vẹn tài liệu.
- A5 hoàn tất. Danh mục đạt 290/290 trong cả hai file, bảng số liệu và liên kết đã đối chiếu. Digest toàn cây 434 file vẫn khớp A1. Build/test/GUI dùng bằng chứng lưu trữ; phiên này chỉ chạy kiểm tra đọc và danh mục. Hồ sơ sẵn sàng cho 10B.1b, chưa bắt đầu 1b hay sửa lỗi.

## 11A.6 · Phát hành MySQL 0.8.0 · 01/12/2026

**11A.6 đã nghiệm thu trên MySQL 8.0.46 tại `127.0.0.1:3306`.** Catalog ban đầu `minefield_adventure` và candidate đều giữ 26 checkpoint V001 `DONE` đúng checksum. Kiểm chỉ đọc đối chiếu toàn bộ thân, ba tham số IN, DEFINER và chế độ quyền của `register_release_player` với script. Workbench xác nhận 54 grant runtime và 29 grant recovery. Launcher cuối kiểm từ tài khoản runtime rằng hai bảng `users` chỉ có SELECT và UPDATE hai cột cho phép, có EXECUTE procedure đăng ký và không có grant rộng hoặc role ngoài chính sách. Các ca ghi từ chối và tranh bootstrap đã đạt ở fixture cô lập. Không tạo dữ liệu thử trên catalog phát hành.

Người vận hành xác nhận ACL tường minh của cả hai hồ sơ AppData, mỗi file có ba mục cho tài khoản Windows vận hành, SYSTEM và Administrators. JAR và EXE báo READY, mở GameFrame từ working directory khác và không tạo SQLite. Đã đối chiếu SHA-256 với log vận hành, ba bản JAR và snapshot 179 file nguồn/test cùng POM. Giữ nguyên artifact tại `target/release-0.8.0-bootstrap`. Log `.cache/11a6-bootstrap-final-3306.log` và `.cache/11a6-bootstrap-operator.log`. [Biên bản và SHA-256](docs/test-results.md#chốt-phát-hành-mysql-080).

Baseline gồm 94 ca MySQL riêng biệt trên 3306, thêm 1 ca bootstrap hai JVM trên fixture 33531, 12/12 tập trung, 213/213 hồi quy và Eclipse/m2e 0 lỗi, 14 cảnh báo đã biết. Giới hạn còn lại gồm kiểm kết nối thành công với `VERIFY_IDENTITY`, một lần đổi sang candidate trên mỗi cặp và chưa chạy trên máy Windows thứ hai.

**Điểm dừng là 10B.1 – Independent Final Audit.** Hồ sơ cho New Chat đã hoàn thành, danh mục có 286 file. [Hồ sơ bàn giao](docs/handoff-11a6-to-10b1.md).

## 11A.6 · Mốc E3 · Tách bootstrap Admin · 01/12/2026

Đã bỏ nút tạo Admin khỏi màn đăng nhập. Player và Admin vẫn đăng nhập chung, quyền quản trị lấy từ vai trò trong DB. Đăng ký PLAYER và đổi mật khẩu dùng “Mật khẩu mới” hoặc “New password”. Giới hạn 10–128, lỗi bản địa hóa, xác nhận và PBKDF2 giữ nguyên. Lệnh console `AdminBootstrap` xác thực tài khoản vận hành MySQL, kiểm V001, xác minh `CURRENT_USER()`, giữ khóa theo schema và tạo Admin cùng hồ sơ/tùy chọn trong một transaction.

Quyền mức bảng của runtime trên `users` được thay bằng SELECT, UPDATE hai cột cần thiết và EXECUTE một procedure chỉ tạo PLAYER trên hai catalog cố định. Không sửa V001. Lệnh đăng ký dùng cùng transaction cho procedure, hồ sơ và tùy chọn. Runtime kiểm bộ grant trước khi mở launcher. Sau khi cài script, runtime dự kiến 54 dòng grant và recovery vẫn 29. [Hướng dẫn triển khai](docs/mysql-release-0.8.0.md).

MySQL 8.0.46 cô lập cổng 33531 đạt 1/1 `AdminBootstrapIT`. Hai JVM chỉ tạo một Admin, từ chối runtime/recovery và lần bootstrap sau, từ chối INSERT/UPDATE vai trò qua SQL runtime, kiểm đăng nhập Admin/Player, đổi mật khẩu và khóa người chơi. Script thu hẹp quyền được thử trên grant cũ rồi chạy lại lần hai. Đã đếm đúng 54 grant runtime và 29 recovery trên instance cô lập. Hồi quy tập trung đạt 12/12. Log `.cache/11a6-bootstrap-mysql-it.log` và `.cache/11a6-bootstrap-focused-retry.log`.

Maven `clean test` đạt 213/213, `clean package -DskipTests` và jpackage tạo `target/release-0.8.0-bootstrap`. Eclipse/m2e 0 lỗi, 14 cảnh báo JDT đã biết. Đã đối chiếu 179 file nguồn/test, 398 lớp/tài nguyên, 8 thư viện, 434 file và 6.212 entry ZIP, đo SHA-256 JAR và EXE riêng cho gói mới. JAR và EXE mở GameFrame từ working directory khác trên fixture 33531, đóng bình thường và không tạo SQLite. CLI từ chối môi trường thiếu console tương tác. [Bản đồ bằng chứng](docs/test-results.md#11a6--runtime-phát-hành).

Mốc E3 bàn giao [script thu hẹp quyền phát hành](scripts/install-11a6-admin-bootstrap.sql) và smoke cho người vận hành. Hai bước đã hoàn tất tại mốc phát hành ở trên.

## 11A.6 · Mốc E2 · Nhãn đăng ký và ACL triển khai · 01/12/2026

Đã tách khóa bản địa hóa `passwordRegistration` cho biểu mẫu đăng ký, với nhãn “Mật khẩu mới” và “New password”. Biểu mẫu tạo Admin đầu tiên và đổi mật khẩu vẫn dùng khóa `passwordNew`. Validation độ dài 10–128, xác nhận mật khẩu và PBKDF2 giữ nguyên. Ca hồi quy đăng ký được tham số hóa vi/en, gồm xác nhận lệch, giới hạn 9/129, đăng ký mật khẩu 10 ký tự và đăng nhập lại.

Người vận hành báo đã áp dụng ACL tường minh cho ADMIN, SYSTEM và Administrators trên cả hai hồ sơ. Sandbox nhận `Access is denied` khi chạy `Get-Acl` và `icacls` chỉ đọc. Xác minh ACL và mở artifact bằng profile thật cần tài khoản Windows vận hành. Đang build bản có nhãn mới vào thư mục riêng để lưu lại gói đã kiểm ở mốc E1.

Hồi quy tập trung đạt 9/9, gồm hai ca Swing vi/en và bảy ca `AccountServiceTest`. Đã sửa bộ kiểm nhãn dùng chức năng tìm theo chuỗi con bằng assertion so nguyên văn. Không đổi logic sản phẩm sau lần sửa test này. Eclipse/m2e với snapshot bản cuối có 0 lỗi và 14 cảnh báo đã biết. Log `.cache/11a6-label-final-focused-retry.log` và `.cache/11a6-label-release-m2e.log`.

Maven `clean test` bản cuối đạt 213/213, tăng một biến thể ngôn ngữ, rồi `clean package -DskipTests` và `jpackage` đạt. Gói mới ở `target/release-0.8.0-final`. Kiểm provenance đối chiếu 176 file nguồn, 397 entry build, 8 thư viện và 3 bản JAR. Rà 434 file, 19 JAR và 6.210 entry ZIP. Phần khác trong hai bản JAR chỉ gồm `AccountPanel.class` và hai bundle vi/en. Nội dung ngoài hai bản JAR giống từng byte với gói đã rà trước, gồm EXE được jpackage dựng lại. Hai mẫu hồ sơ có mật khẩu trống. Hai ảnh SQLite, hai manifest và các artifact cũ đã đối chiếu SHA-256.

Ứng viên E2 chạy từ working directory khác trong sandbox với thư mục cấu hình thử trống. Cả JAR và EXE dừng mã 1 và không tạo SQLite. Mốc E3 thay thế gói E2. Bằng chứng vận hành và hồ sơ bàn giao cuối nằm ở mốc phát hành. [Kết quả, log và SHA-256](docs/test-results.md#11a6--runtime-phát-hành).

## 11A.6 · Mốc E1 · Đối chiếu ứng viên 0.8.0 · 01/12/2026

Đã giữ nguyên artifact. POM và 176 file nguồn, tài nguyên, kiểm thử khớp snapshot Eclipse dùng ở mốc build. Đối chiếu 397 entry lớp/tài nguyên với thư mục Maven, ba bản JAR cùng SHA-256 và tám thư viện giống nhau giữa Maven, gói JAR và app-image. Version manifest là 0.8.0, Main class là `com.minefield.Main`. SHA-256 của JAR và EXE trùng checkpoint đóng gói. Maven `clean test` đạt 212/212 sau khi chuyển Temp vào workspace. `clean package -DskipTests` chạy sau hồi quy, cùng mã nguồn. Eclipse/m2e 0 lỗi và 14 cảnh báo đã biết.

Đã tạo ứng viên trong `target/release-0.8.0`. Rà 434 file, 19 JAR và 6.210 entry ZIP, không phát hiện hai mật khẩu SQL đã đối chiếu, đường dẫn cấu hình cục bộ hoặc file bị loại trừ. Archive tạo từ JAR 0.8.0 và ảnh archive 0.7.0 có cùng SHA-256 payload. JAR và EXE đều đạt readiness, mở đúng GameFrame từ working directory khác và đóng bình thường. Phép kiểm EXE dùng Win32 để xác nhận cửa sổ Swing thật và theo dõi đường dẫn canh SQLite. Hai lượt thử trước chỉ nhận được kết quả readiness vì cách dò cửa sổ chưa xác nhận được GameFrame. Log `.cache/11a6-080-artifact-windows.log` và `.cache/11a6-080-native-window.log`.

Ở mốc E1, kiểm chỉ đọc còn thấy quyền đọc kế thừa cho `CodexSandboxUsers` trên hai file AppData. Người vận hành đã xử lý từng file theo [hướng dẫn ACL](docs/mysql-release-0.8.0.md#tệp-cấu-hình-và-launcher) và xác nhận lại ở mốc phát hành.

## 11A.6 · Mốc C1 · Launcher và recovery trên 3306 · 01/12/2026

Launcher mặc định không tham số mở GameFrame từ working directory khác bằng profile phát hành. Đã kiểm trực tiếp trên Windows các ván guest Classic, Custom và Training ở tiếng Việt và tiếng Anh, hai kích cỡ cửa sổ và việc ẩn Shop với guest. DAO đọc đủ 7 chế độ và preset từ MySQL. Catalog còn ở trạng thái bootstrap, không tạo tài khoản hay dữ liệu fixture trong cặp phát hành. Log `.cache/11a6-release-default-guest-{vi,en}.log`.

Đã dùng runtime tạo và kiểm archive seed thật, gồm 130 dòng trên 23 bảng và SHA-256 payload. Recovery đối chiếu archive với candidate đã khớp dữ liệu, từ chối file hỏng, và chạy nhánh restore idempotent không nạp thêm dòng. Probe dùng route tạm để giữ maintenance, chặn JVM thứ hai và đổi đích. JVM mới mở đúng candidate ở thế hệ 1, đọc đủ chế độ và từ chối cấp writer cho catalog cũ. Digest hai catalog và route phát hành AppData không đổi. Log `.cache/11a6-release-seed-recovery.log`.

Luồng GameFrame PLAYER/ADMIN và Restore đã kiểm lại với mã 11A.6 trên fixture hạn quyền 11A.5c ở 3306. Đã tạo backup, kiểm SHA-256, hủy rồi xác nhận Restore, mở đúng candidate và đăng nhập lại. Archive fixture đối chiếu 358 dòng trên 23 bảng. Bằng chứng thu hồi phiên và nghiệp vụ đã có từ hồ sơ 11A.5. Hai catalog phát hành tiếp tục giữ seed. Đã mở mốc đóng gói ứng viên sau khi kiểm launcher thật, đối chiếu quyền, backup/recovery seed và luồng xác nhận trên fixture đại diện. ACL AppData còn một quyền đọc nhóm cần người vận hành xử lý trước khi nghiệm thu phát hành. [Bảng đối chiếu](docs/test-results.md#11a6--runtime-phát-hành).

## 11A.6 · Mốc D1 · Build ứng viên 0.8.0 · 01/12/2026

Đã nâng version trong POM và manifest archive MySQL lên 0.8.0. Mã đọc tiếp tục nhận archive MySQL 0.7.0 cùng định dạng và vẫn kiểm checksum, V001 và phạm vi catalog. Eclipse/m2e import và full build bản 0.8.0 đạt 0 lỗi, 14 cảnh báo JDT đã biết. Log `.cache/11a6-080-m2e.log`.

Lượt Maven đầu gặp `AccessDeniedException` khi test dùng Temp của Windows. Đã dừng lượt đó và chạy lại với `java.io.tmpdir`, `TEMP` và `TMP` đặt trong workspace, giữ nguyên assertion và timeout. Build dùng Java 17 và thư mục version riêng. Ứng viên cần kiểm JAR, EXE/app-image và nội dung gói trước khi công bố.

## 11A.6 · Mốc A3 · V001 READY trên candidate · 01/12/2026

Sau khi người vận hành chạy script grant, `MySqlFoundation stage-migrate minefield_adventure_restore_release_candidate` bằng runner 11A.5c đã tiếp tục bước trigger và báo V001 READY trên 3306. Cả hai catalog có 26 `DONE`. Kiểm V001 bằng profile phát hành đối chiếu đầy đủ nội dung, timing, event, bảng và `DEFINER=minefield_dev@127.0.0.1` của tám trigger. Hai `analytics_sessions` giữ `SQL SECURITY INVOKER`. Log `.cache/11a6-release-candidate-ready.log` và `.cache/11a6-release-effective-grants.log`.

Quyền theo từng đối tượng và cột khớp script, 53 dòng runtime và 29 recovery. Cả hai dùng TLS 1.3, role `NONE`. Hai view metadata báo đúng 29 đối tượng và 4 trigger mỗi catalog cho cả hai profile. Hai hàm JSON khớp thân SQL, không tham số, `SQL SECURITY DEFINER`, `READS SQL DATA` và giới hạn trong cặp release. Gọi trực tiếp hàm, đọc view fixture, truy cập ngoài phạm vi, DDL thử, thay đổi audit và ghi phiên bằng recovery đều bị từ chối. Log `.cache/11a6-release-effective-grants.log` và `.cache/11a6-release-metadata-routines.log`.

`com.minefield.Main --mysql-release-check` từ working directory khác dùng hai hồ sơ thật, báo `MySQL release V001 READY minefield_adventure` và không tạo SQLite. Tiếp tục kiểm GameFrame, Backup/Restore và recovery giữ nguyên dữ liệu phát hành.

ACL kiểm lại vẫn cho `CodexSandboxUsers` quyền đọc kế thừa trên cả hai hồ sơ AppData. Giữ nguyên ACL theo yêu cầu. Hướng dẫn hạn chế quyền trên hồ sơ sẽ đi cùng biên bản nghiệm thu. [Trình tự triển khai](docs/mysql-release-0.8.0.md).

## 11A.6 · Mốc A2 · Provision và ACL · 01/12/2026

Người vận hành đã chạy script provision. Kiểm JDBC bằng runner trên MySQL 8.0.46 cổng 3306 xác nhận đã truy cập được candidate. Catalog phát hành ban đầu vẫn V001 READY với 26 `DONE`, 0 người dùng, 0 ván và 0 audit. Hai hồ sơ phát hành đã có ngoài repo, kích thước runtime 451 byte và recovery 395 byte.

ACL thực tế trên cả hai file có quyền `ReadAndExecute, Synchronize` kế thừa cho `CodexSandboxUsers`. Quyền này cho nhóm đọc được hồ sơ chứa bí mật triển khai, rộng hơn phạm vi chỉ tài khoản Windows được phép chạy ứng dụng và các chủ thể quản trị. Cả hai file thuộc ADMIN và còn kế thừa quyền từ thư mục. ACL được kiểm chỉ đọc. [Hướng dẫn triển khai](docs/mysql-release-0.8.0.md).

Đã chạy JDBC không chọn schema bằng hai hồ sơ cục bộ. Cả `minefield_release_app` và `minefield_release_recover` xác thực thành công trên 3306 qua TLS 1.3 ở chế độ `REQUIRED`, không có role hoạt động. Mỗi tài khoản hiện chỉ có `USAGE`. Khi chọn catalog được thiết kế cho từng tài khoản, máy chủ trả 1044 trước lượt cài grant. Log `.cache/11a6-release-jdbc-auth.log`.

Lệnh `MySqlFoundation stage-migrate minefield_adventure_restore_release_candidate` bằng runner 11A.5c gặp 1419 ở bước trigger. Candidate hiện có 25 `DONE`, bước 26 `triggers` ở `STARTED`, và cả 26 dòng journal mang checksum V001 gốc. Catalog ban đầu vẫn có 26 `DONE`, 24 bảng, 1 view và 4 trigger. Candidate có 24 bảng, 1 view, 0 trigger. Đã kiểm 25 đối tượng đích của grant trên từng catalog và hai bảng gắn trigger `game_sessions`, `admin_logs` trên candidate. Log `.cache/11a6-release-candidate-baseline.log` và `.cache/11a6-release-candidate-objects.log`.

**Điểm dừng quản trị.** Trên Workbench kết nối `127.0.0.1:3306` bằng tài khoản quản trị, chạy toàn bộ [script trigger, metadata và grant](scripts/install-11a6-release-grants.sql). Phần bốn trigger trong script khớp đầu ra `stage-trigger-sql` của runner. Kết quả cuối script dự kiến có 4 trigger và 29 đối tượng mỗi catalog, 53 dòng grant cho runtime và 29 cho recovery. Sau lượt Workbench, tiếp tục runner từ bước 26, kiểm metadata và quyền trực tiếp rồi mới nghiệm thu ứng dụng và artifact. [Bằng chứng và kết quả còn thiếu](docs/test-results.md#11a6--runtime-phát-hành).

## 11A.6 · Mốc B · 01/12/2026

Launcher mặc định mở tuyến release MySQL. Hai file local và route nằm ngoài artifact, độc lập với working directory. `--mysql-release-check` kiểm cùng đường READY của launcher. `MySqlConfig`, `MySqlConnectionFactory`, `MySqlMigration` và `MySqlRecoveryRoute` tách release khỏi fixture 11A.5c. Restore phát hành tải vào candidate riêng, giới hạn nguồn archive trong cặp được cấp phép và giữ catalog ban đầu sau lần cutover. SQLite dùng cho lệnh chẩn đoán, migration và hồi quy. [Thiết kế và phương thức](docs/mysql-release-0.8.0.md).

Ba ca Maven tập trung đã đạt. Hai ca mới kiểm ranh giới account/catalog và trạng thái route sau cutover. Ca Swing SQLite qua hai JVM vẫn xác minh save/replay. Chạy launcher không tham số từ thư mục khác đã kiểm năm tình huống dừng an toàn, gồm xác thực bị từ chối và truststore không tin chứng chỉ trên 3306. Cả năm lần đều không tạo SQLite. Swing trên fixture 11A.5c với mã mới kiểm quyền PLAYER/ADMIN, bộ lọc archive, SHA-256, từ chối archive lỗi và hủy Restore trước khi đổi đích. [Bằng chứng 11A.6](docs/test-results.md#11a6--runtime-phát-hành).

Maven `clean test` với Java 17 đạt 212/212 trong `.cache/11a6-regression`. Eclipse/m2e import và full build có 0 lỗi, 14 cảnh báo JDT đã biết. Danh mục khớp 281 file. SHA-256 của hai ảnh SQLite, hai manifest và JAR 11A.5c khớp mốc cũ. Runner đọc lại trên 3306 và xác nhận digest `main`, `test`, `stage`, `stage_fixture` không đổi. Hồ sơ demo cục bộ còn được Git ignore. Kết quả đăng nhập hai vai trò demo từ 11A.5c chỉ áp dụng cho môi trường kiểm thử.

Trước thao tác provision ở mốc A2, runner nhận 1044 khi chọn candidate và hai hồ sơ ngoài repo chưa hiện diện. Đường build/Windows đã tách theo version. POM vẫn ở 0.7.0, `clean package` và `jpackage` 0.8.0 chờ các cổng launcher, nghiệp vụ và Swing. Hồ sơ 10B.1 sẽ được lập sau khi bản phát hành đạt nghiệm thu.

## 11A.6 · Mốc A · 01/12/2026

Chọn `minefield_adventure` làm catalog phát hành. Đã kiểm chỉ đọc trên MySQL 8.0.46 cổng 3306, có 26 checkpoint V001 `DONE`, 0 người dùng, 0 ván và 0 audit. Trước provision, candidate riêng `minefield_adventure_restore_release_candidate` trả 1044 với runner. Quyền dự kiến dùng `minefield_release_app` cho hai catalog phát hành và `minefield_release_recover` chỉ cho candidate. Không nạp dữ liệu fixture hoặc nguồn SQLite vào catalog phát hành.

Người vận hành chạy [provision tài khoản và candidate](scripts/provision-11a6-release-accounts.sql). Tiếp tục runner đến khi candidate có đủ bảng rồi áp dụng [trigger, metadata và grant](scripts/install-11a6-release-grants.sql). Bằng chứng nền vẫn là 94 ca MySQL, 210/210 hồi quy, và Eclipse/m2e 0 lỗi, 14 cảnh báo. Phát hành 0.8.0 chờ nghiệm thu launcher, nghiệp vụ, Swing và artifact.

## Nghiệm thu tổng hợp 11A.5 · 01/12/2026

**11A.5a, 11A.5b và 11A.5c đã nghiệm thu trên MySQL 8.0.46 tại `127.0.0.1:3306`.** Hai fixture least privilege có 26 checkpoint `DONE` và cùng checksum V001 với sáu schema trước đó. Hai hàm trong `minefield_adventure_deploy` khớp định nghĩa `READS SQL DATA`, `SQL SECURITY DEFINER` và chỉ đọc metadata của cặp fixture. `minefield_app` và `minefield_recover` đọc đủ 29 đối tượng cùng 4 trigger mỗi fixture qua view. Gọi trực tiếp hàm bị từ chối với mã 1370.

Đã đối chiếu 53 grant của `minefield_app` và 55 grant của `minefield_recover`, cả hai dùng TLS 1.3. Ca nghiệp vụ và ca từ chối vượt quyền đạt. `minefield_app` tạo bản sao, `minefield_recover` nạp 351 dòng trên 23 bảng, đổi đích và thu hồi phiên cũ. Catalog cũ giữ tài khoản và audit thử. Maintenance giữa hai JVM, luồng xác nhận trong GameFrame và mở lại route ở JVM mới đều đạt. [Biên bản và lệnh kiểm thử](docs/test-results.md#11a5c--deployment-accounts).

Tổng tích lũy 94 ca JUnit MySQL riêng biệt. Dùng lại hồi quy 210/210 và Eclipse/m2e 0 lỗi, 14 cảnh báo đã biết từ artifact cùng SHA-256. Hai ảnh SQLite, hai manifest và digest bốn schema 11A.5a khớp. JAR kiểm chứng ở `target/11a5c/minefield-adventure.jar`, danh mục khớp 275 file. [Ma trận quyền, hướng dẫn Eclipse và phạm vi triển khai](docs/mysql-deployment-accounts.md).

**Điểm dừng bàn giao là 11A.6 – MySQL Runtime Integration và Release 0.8.0.** Phạm vi 11A.5c dùng hai fixture local. Triển khai chính thức cần cấu hình runtime cho catalog phát hành và xác minh hostname/chứng chỉ với `VERIFY_IDENTITY` ở môi trường có CA phù hợp.

## 11A.5c · V001 READY và kiểm metadata · 01/12/2026

Hai fixture `minefield_adventure_restore_lp_test` và `minefield_adventure_restore_lp_candidate` đã READY với 26 `DONE`. Tám trigger khớp bảng, event, timing, body và `DEFINER=minefield_dev@127.0.0.1`. Đã đối chiếu đầy đủ nội dung 53 grant runtime, 55 grant recovery, TLS 1.3 và `analytics_sessions` với `SQL SECURITY INVOKER` trên cả hai schema.

Ca từ chối vượt quyền trên 3306 đạt, nâng tổng tích lũy lên 93 ca JUnit MySQL riêng biệt. `minefield_recover` đọc có khóa đủ 23 bảng ở mỗi fixture. Đã đối chiếu lại checksum nguồn, digest bốn schema 11A.5a và artifact. Danh mục khớp 275 file. JAR giữ nguyên SHA-256 của bản Maven 210/210 và Eclipse/m2e 0 lỗi. [Biên bản](docs/test-results.md#11a5c--deployment-accounts).

Hai view từ lượt provision đầu, khi gọi bằng app/recovery, chỉ trả 25 đối tượng mỗi fixture và lọc mất trigger. Launcher dừng ở kiểm READY. [Script sửa metadata](scripts/install-11a5c-readiness-metadata.sql) dùng hai hàm đọc dưới DEFINER và giữ nguyên giao diện SELECT của view. Sau khi thử trên MySQL 8.0.46 cô lập, script được áp dụng trong Workbench trên 3306 và đã kiểm thành công ở mốc nghiệm thu tổng hợp. [Bằng chứng](docs/test-results.md#11a5c--deployment-accounts).

## 11A.5c · Mốc C · 01/12/2026

Workbench đã tạo `minefield_app@127.0.0.1`, `minefield_recover@127.0.0.1` và ba schema mới. JDBC từ hai file local xác thực được trên MySQL 8.0.46 cổng 3306 qua TLS 1.3. Tại checkpoint này, hai tài khoản chỉ có `USAGE`. Mở catalog fixture trực tiếp trả 1044 như dự kiến trước grant theo bảng.

`stage-probe` xác nhận `minefield_dev` có quyền cần thiết trên cả hai fixture mới. `stage-migrate` chạy độc lập trên `minefield_adventure_restore_lp_test` và `minefield_adventure_restore_lp_candidate`, cùng dừng ở MySQL 1419. Mỗi schema có 24 bảng, 1 view, 0 trigger, 25 checkpoint `DONE` và bước 26 `triggers` ở `STARTED`. Đã đối chiếu trực tiếp đủ 25 đối tượng được script cấp quyền tham chiếu trên từng schema. `minefield_adventure_deploy` dành cho hai view metadata điều hành. [Đối chiếu quyền và checkpoint](docs/test-results.md#11a5c--deployment-accounts).

Người vận hành đã chạy [script cài trigger và cấp quyền](scripts/install-11a5c-deployment-grants.sql). Trạng thái sau đó nằm ở phần trên. [Quy trình Eclipse và kiểm thử](docs/mysql-deployment-accounts.md).

Đã xác minh lại demo PLAYER/ADMIN MySQL trên schema test. Ca JVM con từng timeout đạt thêm hai lượt liên tiếp với assertion giữ nguyên. Checksum SQLite, cấu hình cục bộ, artifact và danh mục 274 file đã kiểm. [Biên bản](docs/test-results.md#11a5c--deployment-accounts).

## 11A.5c · Mốc A/B · 30/11/2026

Đã đối chiếu SQL của các nhóm nghiệp vụ với kiểm toán 11A.4, tách quyền `minefield_app` và `minefield_recover`, giữ `minefield_dev` cho migration và DEFINER. Runtime kiểm READY chỉ đọc, backup dùng runtime và chỉ bước nạp candidate dùng profile recovery. `Main`, `MySqlConfig`, `MySqlConnectionFactory`, `MySqlMigration`, `MySqlRecoveryRoute` và `MySqlRecoveryService` được cập nhật cùng bundle thông báo. Bổ sung ca tích hợp opt-in và hai mẫu cấu hình cục bộ. [Ma trận quyền và quy trình Eclipse](docs/mysql-deployment-accounts.md).

Ở lượt chuẩn bị, `stage-probe` trên 3306 từng trả 1044 cho cả hai fixture mới. Trạng thái thực tế sau bước provision ở mốc C nằm ở trên. [Bảng đối chiếu kiểm thử](docs/test-results.md#11a5c--deployment-accounts).

`mvn clean package` trên mã cuối đạt 210/210. Lượt `clean test` ban đầu có một ca JVM con quá hạn, sau đó đạt khi chạy riêng và trong lượt package. Eclipse/m2e có 0 lỗi và 14 cảnh báo đã biết. Ba ca Foundation chỉ đọc đạt trên 3306. Danh mục khớp 274 file. JAR kiểm chứng ở `target/11a5c/minefield-adventure.jar`. Baseline 92 ca MySQL đã đạt được dùng lại, chưa cộng ca runtime mới.

## 11A.5b · Mốc E · 30/11/2026

Maven clean test rồi clean package đều đạt 210/210. Eclipse/m2e FULL_BUILD đạt, 14 cảnh báo JDT đã biết. JAR `target/11a5b/minefield-adventure.jar` chạy `--check` với SQLite thử và đọc lại archive 351 dòng qua `archive-inspect fixture` trên 3306. Danh mục khớp 268 file. PLAYER và ADMIN demo của hai schema stage/test đăng nhập được.

**11A.5b đã nghiệm thu trên MySQL 8.0.46 tại `127.0.0.1:3306`.** Sau khi người vận hành cài trigger bằng Workbench, đã đối chiếu định nghĩa và `DEFINER` của cả tám trigger. `stage-migrate` tiếp tục từ 25 `DONE` và 1 `STARTED`. Cả `minefield_adventure_restore_test` và `minefield_adventure_restore_candidate` đều V001 READY với 26 `DONE`, 24 bảng, 1 view và 4 trigger.

Đã đổi đích vào candidate và đối chiếu 351 dòng trên 23 bảng. Kiểm đạt dừng JVM ở bốn biên, khóa liên JVM, bảo toàn dữ liệu cũ, thu hồi phiên, audit ADMIN và nghiệp vụ sau restore. GameFrame từ JAR cuối đã chạy backup, kiểm checksum, từ chối archive hỏng, hủy rồi xác nhận restore, đóng cửa sổ cũ và đăng nhập lại vào đích mới. `AdminBackupPanel` và hai bundle sửa thông báo archive hỏng theo backend. [Quy trình Eclipse và recovery](docs/mysql-backup-restore.md).

Tổng tích lũy 92 ca JUnit MySQL riêng biệt đạt trên cổng 3306. `mvn clean test` và `mvn clean package` đều 210/210. Eclipse/m2e FULL_BUILD đạt với 0 lỗi và 14 cảnh báo đã biết. Danh mục khớp 268 file. Cả hai ảnh SQLite, hai manifest và digest bốn schema 11A.5a khớp mốc nghiệm thu. [Lệnh, JAR và bảng đối chiếu](docs/test-results.md#11a5b--mysql-backuprestore).

**Điểm bàn giao là 11A.5c – Deployment Accounts, Least Privilege và MySQL Migration Acceptance.** Bắt đầu từ phân tách quyền tài khoản runtime, migration, test, backup và restore. Kết quả 11A.5b dùng quyền theo hai schema recovery và launcher `--mysql-recovery`.

## 11A.5b · Mốc C/D · 30/11/2026

Đã thử restore candidate, snapshot khi hai bảng đang ghi, dừng JVM ở hai phía COMMIT và đổi route, bảo vệ dữ liệu cũ, kiểm quyền và thu hồi phiên trên MySQL 8.0.46 riêng ở cổng 33317. MySqlBackupArchiveIT đạt 2/2. Component Swing recovery đọc trạng thái qua worker và hiển thị checksum sau verify. Đọc lại cổng 3306 xác nhận digest của bốn schema 11A.5a giữ nguyên.

Ở mốc C/D, runner từng trả 1044 vì hai catalog recovery của cổng 3306 chưa được cấp quyền. Trạng thái sau provision ở mốc E nằm ở trên. [Quy trình](docs/mysql-backup-restore.md) · [Biên bản](docs/test-results.md#11a5b--mysql-backuprestore).

## 11A.5b · Mốc A/B · 30/11/2026

MySQL client và mysqldump đều có bản 8.0.46 tại máy. Đã chọn backup dữ liệu có kiểu bằng JDBC, dùng snapshot InnoDB, giữ journal V001 trong manifest và chỉ nạp dữ liệu bằng câu lệnh bind tham số. Lượt chạy CLI đầu tiên đã ghi và đọc lại archive 351 dòng trên 23 bảng từ fixture 11A.5a qua cổng 3306. Payload 79.091 byte có SHA-256 `c11fc0fbde3964b3e699f3a01f0c8a80875b5888904abad501239f2f5c17cee3`. Build test-compile Java 17/Maven đã đạt.

Hai catalog recovery riêng là `minefield_adventure_restore_test` và `minefield_adventure_restore_candidate`. Lượt thử runner đầu trả 1044 cho cả hai. Đã chuẩn bị script provision để người vận hành chạy trong Workbench. Tiếp tục kiểm âm tính archive và hồi quy độc lập với quyền restore. Bốn schema nghiệm thu 11A.5a giữ nguyên vai trò.

## 11A.5a · Hoàn thành trên cổng 3306 · 30/11/2026

MySQL Community 8.0.46 tại `127.0.0.1:3306` đã nghiệm thu cả hai schema staging. Bốn trigger fixture khớp định nghĩa và dùng `minefield_dev@127.0.0.1` làm DEFINER. Runner tiếp tục từ 25 DONE và 1 STARTED, đưa cả bốn schema về V001 READY với 26 DONE, 24 bảng, 4 trigger và 1 view mỗi schema.

Ảnh 11A.1 có 113 hàng nguồn, validate trả MATCHED trên 23 bảng với 148 hàng đích gồm seed bổ sung. Nhập lại trả MATCHED. Fixture có 351 hàng khớp trên 23 bảng. Ca Maven tích hợp đạt 1/1, gồm rollback, dừng JVM trước và sau COMMIT, hai lượt nhập lại đồng thời và kiểm nghiệp vụ. PLAYER và ADMIN demo đăng nhập được trên stage và test. SHA-256 của hai ảnh SQLite, hai manifest và JAR khớp lần trước. Digest main/test khớp trước và sau. Hai danh mục khớp 261 file. Các lượt đã tích lũy đủ 90 ca MySQL riêng biệt trên cổng 3306. Kết quả build, 210 ca hồi quy, Swing và Eclipse/m2e dùng lại từ JAR đã kiểm. [Biên bản và lệnh kiểm](docs/test-results.md#xác-nhận-11a5a-trên-cổng-3306--30112026).

**Điểm bàn giao là 11A.5b – MySQL Backup/Restore, Recovery và Admin Integration.** Hai schema staging giữ dữ liệu 11A.5a đã đối soát tại điểm bàn giao. [Quy trình và bảng số dòng](docs/mysql-data-migration.md).

## 11A.5a · Mốc E · 30/11/2026

Maven clean test và clean package lần lượt đạt 210/210. Profile MySQL có 90 ca duy nhất đạt, gồm 86 hồi quy và 4 ca migration chạy qua các lượt trên endpoint dự án và instance cô lập. Eclipse/m2e FULL_BUILD có 0 lỗi và 14 cảnh báo cũ. JAR tại `target/11a5a` mở Swing bằng `--mysql-test`, smoke demo test đạt. Hai danh mục khớp 261 file. Ảnh 11A.1 và manifest giữ đúng checksum. MySQL main/test READY. [Kết quả, lệnh và đối chiếu ca nguồn](docs/test-results.md#11a5a--sqlite-data-migration--30112026).

Tại checkpoint E, endpoint cấu hình còn chờ provision và trigger staging. Các bước tiếp theo đã được xác nhận tại mốc hoàn thành ở trên.

## 11A.5a · Mốc C/D · 30/11/2026

Đã nhập trên MySQL 8.0.46 thật tại instance kiểm thử tách riêng trong workspace. Với ảnh 11A.1, 18 hàng được chèn, 95 seed nguồn khớp sẵn và validate trả MATCHED cho cả 23 bảng. Cả PLAYER và ADMIN được chuyển đều đăng nhập bằng credential demo SQLite hiện có. Fixture Engine/Service có 351 hàng, cả 23 bảng có dữ liệu. Đã kiểm rollback sau khi ghi game_moves, dừng JVM trước và sau COMMIT, chạy lại và so từng cột, kiểm Save/Load, Replay, Analytics, version Adventure và chặn claim lặp.

Ở mốc C/D, `minefield_adventure_stage` chờ cài trigger và fixture từng trả 1044. Người vận hành đã hoàn tất provision và cài trigger trong các lượt nghiệm thu sau.

## 11A.5a · Mốc B · 30/11/2026

`data-inspect` đã khảo sát 23 bảng và 113 dòng của ảnh 11A.1. `data-dry-run` đã đọc metadata V001 trên MySQL 8.0.46. Main có seed nguyên thủy và test chứa dữ liệu riêng nên công cụ chỉ so sánh; test được báo xung đột. `minefield_adventure_stage` đã được cấp quyền và V001 tạm dừng ở trigger do MySQL 1419. Bước tiếp theo là xác nhận script trigger do người vận hành chạy, kiểm staging READY rồi chốt lần nhập và validate. [Quy trình và số dòng](docs/mysql-data-migration.md).

## 11A.5a · Mốc A · 30/11/2026

Đã xác minh workspace và tìm đúng cặp ảnh SQLite/manifest 11A.1 tại `D:\MinefieldAdventure-SQLite-0.7.0-11A1\minefield-20261126-174139-803-b3e86f1f.db`. SHA-256 ảnh khớp `5584da0939f77e9a14e803318e193fc84e205533a936f486de38cd3ea175bc8d`. SQLite V010, 23 bảng, `integrity_check=ok`, `foreign_key_check` rỗng. Ảnh thuộc dữ liệu demo 0.7.0 và chưa khởi tạo Campaign. JDBC MySQL 8.0.46 báo TLS 1.3 và chỉ có quyền trên main/test. Đang chờ provision schema riêng và tiếp tục mapping, Dry Run và fixture nghiệp vụ.

## Điểm vào cho phiên Codex mới

11A.4 đã nghiệm thu. Hồ sơ bàn giao tập hợp baseline 86/86 MySQL và 202/202 hồi quy, ma trận giao dịch, tám bản sửa, 53 ca chờ đối chiếu và tiêu chí 11A.5–11A.6. Danh mục sau bàn giao gồm 250 file. Bắt đầu 11A.5 khi có yêu cầu ở phiên mới, trong workspace `D:\MinefieldAdventure-MySQL`. Điểm vào là khảo sát bản sao SQLite, lập dry run và xác nhận schema staging cùng quyền tối thiểu. [Hồ sơ bàn giao](docs/handoff-11a4-to-11a5.md).

## 11A.4 · Hoàn thành ngày 30/11/2026

Đã nghiệm thu 29 nhóm giao dịch, rà 13 DAO và 12 Service. Tám phát hiện đã xử lý gồm 4 High và 4 Medium. Bốn lỗi High liên quan kết quả COMMIT chưa rõ, xóa CSV sau khi audit đã commit, ghi đè chương từ biểu mẫu cũ và ghi archive mâu thuẫn lên slot hợp lệ. Không còn phát hiện Critical hoặc High đang mở trong phạm vi kiểm toán. [Ma trận, phát hiện và rủi ro còn lại](docs/mysql-consistency-audit.md).

MySQL thật **86/86**, hồi quy **202/202**, Maven package thành công, Eclipse/m2e FULL_BUILD đạt với 0 lỗi và 14 cảnh báo đã biết. JAR kiểm chứng tại `target/11a4/minefield-adventure.jar` mở GameFrame trên MySQL. PLAYER và ADMIN demo đăng nhập được. Cả hai schema READY trên V001, mỗi schema 26 DONE và 4 trigger. 249 file trong README và docs/file-index khớp kiểm kê Git. Đã phân loại đủ 64 ca nguồn còn lại, tổng cộng 65/118 ca có đối chiếu nghiệp vụ. [Kết quả, lệnh và hash JAR](docs/test-results.md#nghiệm-thu-11a4--30112026).

**Điểm bàn giao là 11A.5 – SQLite Data Migration, MySQL Backup/Restore và Deployment Accounts.** Các checkpoint E1–E3 bên dưới khép lại công việc 11A.4. Phạm vi tiếp theo và ràng buộc giữ ID, receipt, lịch sử và phiên bản ở [lộ trình MySQL](docs/mysql-migration-plan.md).

### Checkpoint E3 · Hồ sơ nghiệm thu

Đã cập nhật README, CHANGELOG, hướng dẫn đọc mã, thiết kế dữ liệu, kiến trúc, kế hoạch, kết quả test và tài liệu MySQL 11A.3a–c. Hai file mới là docs/mysql-consistency-audit.md và MySqlCommitProbe.java trong suite tích hợp. Ma trận có 29 nhóm, danh sách có 8 phát hiện, bảng phân loại có 64 ca. Điểm dừng của phiên là bàn giao 11A.5.

## 11A.4 · Checkpoint E2 · 30/11/2026

Maven clean package trên mã cuối thành công. So từng byte, JAR khớp cả 369 mục của output hồi quy, gồm 314 class và 55 tài nguyên. Tám bản sửa A4-01–A4-08 đã có trong artifact. Mở GameFrame bằng --mysql-test, kiểm cả hai schema READY và đăng nhập PLAYER/ADMIN demo đạt. Khi cổng MySQL của tiến trình thử không phục vụ, launcher trả mã 1, thư mục SQLite chỉ định vẫn vắng mặt. Đã kiểm launcher SQLite mặc định qua --check trong thư mục tạm. Điểm tiếp tục là chốt tài liệu, đối chiếu danh mục và ký nhận E3.

## 11A.4 · Checkpoint E1 · 30/11/2026

Đã xác minh 164 file nguồn, tài nguyên, test và pom.xml khớp bản sao m2e của lượt nghiệm thu cuối. Hai log cuối ghi MySQL 86/86 và hồi quy mặc định 202/202, không bỏ qua. Tám phát hiện A4-01 đến A4-08 đã có kết quả sau sửa. JAR cục bộ hiện có được tạo trước bản sửa archive, vì vậy checkpoint kế tiếp là package mã đã kiểm, chạy smoke JAR rồi chốt tài liệu và danh mục.

## 11A.4 · Mốc E, MySQL đã đạt

Lượt nghiệm thu cuối target/11a4-acceptance-final.log ghi 86/86 ca MySQL đạt, không bỏ qua. Kiểm V001 bằng kết nối chỉ đọc ở target/11a4-schemas.log khớp cấu trúc, trigger và từng dòng seed trên hai schema. Danh mục 249 file đạt, m2e FULL_BUILD đạt với 14 cảnh báo cũ và 0 lỗi. Chờ lượt hồi quy mặc định và smoke JAR cuối để chốt.

## 11A.4 · Mốc D, xác nhận sửa archive

Maven trên mã mới đã chạy xong 27/27 ca MySqlAdventureEconomyIT. Hai ca từng đỏ đã chứng minh snapshot/turn khác thời điểm bị từ chối và slot trước vẫn mở được. Hai biến thể ép lỗi khi cập nhật nhiệm vụ và chèn receipt XP đã rollback toàn bộ rồi thử lại thành công. Đã cập nhật ánh xạ lên 65/118. Eclipse/m2e FULL_BUILD trên bản sao mã mới đã tạo Main.class. Chờ kết quả tổng, hồi quy cuối, JAR và kiểm hai schema.

## 11A.4 · Kiểm tra toàn vẹn archive sau lượt 82/82

82/82 ca MySQL, 202/202 hồi quy, package và m2e đã đạt trước phép thử bổ sung với dữ liệu journal và snapshot lấy ở hai thời điểm. Hai ca trong target/11a4-archive-before.log cho thấy writer có thể nhận archive mà Load sẽ từ chối. Đã sửa hai đường save để xác thực bằng Engine trước khóa và trước ghi slot. Lượt nghiệm thu cuối cần bao gồm phép thử này, hai điểm rollback tiến trình và hai ván cùng cải thiện sao.

## 11A.4 · Mốc D, kiểm liên phân hệ

Lượt 76/76 đạt sau bổ sung cạnh tranh tại màn 30 và thử hai trạng thái CSV/JDBC. Đã ghi ma trận 29 nhóm trong docs/mysql-consistency-audit.md. Test trên hai Admin sau đó tái hiện ghi đè chương bằng dữ liệu đã cũ (target/11a4-chapter-red.log). Biểu mẫu nay truyền chương đã đọc, Service so lại sau khóa. Trang hồ sơ dùng một transaction cho Gold/XP, trang bị và tùy chọn. Đã bổ sung kiểm socket timeout trên kết nối fixture và kiểm ID audit vắng mặt sau khóa actor. Chờ nghiệm thu toàn bộ mã này.

## 11A.4 · Mốc D, tiếp tục sau lượt 74/74

Log target/11a4-mysql-it.log xác nhận 74 ca đạt, gồm deadlock 1213, timeout 1205, quan sát kết quả terminal trên EDT và đọc kỷ lục của đúng phiên bản Campaign. Sau lượt này đã bổ sung phép kiểm CSV mất kết nối đối soát, lỗi đóng socket sau commit và cạnh tranh ở màn 30. Chờ nghiệm thu trên mã cuối, hồi quy và kiểm kê hai schema.

## 11A.4 · Mốc C, kiểm chứng bước đầu

Ba ca tập trung đạt sau sửa ranh giới COMMIT, receipt đơn mua và CSV. Lượt đỏ đơn mua đã lặp lại với đủ Gold, thực sự tới COMMIT. Chi tiết trong target/11a4-red-order.log và target/11a4-green.log. Đang mở rộng sang khóa thật, snapshot, Engine và các giao thoa liên phân hệ.

## 11A.4 · Mốc B, tái hiện lỗi phản hồi commit

Lượt đỏ ghi trong target/11a4-red.log. JDBC trả 08S01 trong khi kết quả commit có thể đã bền vững. Export bằng kết nối thật đã commit audit nhưng Service báo lỗi. Fixture mua đầu tiên thiếu Gold trước khi đi tới commit, cần cấp đủ bằng các chiến thắng rồi chạy lại.

## 11A.4 · Mốc A, đang kiểm toán

Đã kiểm kê lại 13 DAO và 12 Service. AccountService lấy khóa users trước callback ghi, Admin khóa actor và target theo ID tăng dần. Các callback truyền Connection xuống DAO. Hai đường cần tái hiện trước nghiệm thu là mất phản hồi commit ở inTransaction và dọn tệp CSV đã di chuyển khi kết quả commit chưa rõ. Kiểm thử lỗi chỉ chạy trên minefield_adventure_test.

## 11A.3c · Hoàn thành ngày 29/11/2026

Analytics và Administration chạy trên MySQL V001. StatisticsDao và LeaderboardDao dùng analytics_sessions cho bảy chế độ, ngày Việt Nam, kỷ lục, xếp hạng, tiến trình Campaign và lịch sử. AdminDao, AdventureAdminDao, ContentAdminDao và AdminHistoryDao hỗ trợ Dashboard, khóa/thu hồi phiên, kiểm duyệt, phát hành sau Validator, chỉnh Shop và danh mục thưởng, lịch sử, audit và CSV. Ghi nghiệp vụ và audit dùng chung giao dịch. Đã kiểm hai JVM, mua đồng thời với đổi giá/ngừng bán, một lần phát hành trên hai kết nối và rollback vì lỗi audit.

MySQL 8.0.46 thật đạt 62/62, gồm 15 ca mới và 3 ca Swing toàn profile. Maven mặc định đạt 202/202, Maven package thành công. Eclipse/m2e import và FULL_BUILD đạt với 14 cảnh báo JDT đã có. GameFrame kiểm chứng dùng `--mysql-test`, mở thực tế từ JAR tại `target/11a3c`. PLAYER/ADMIN demo đều đăng nhập, hai schema READY với 26 checkpoint DONE, 4 trigger và 8 nhóm seed khớp. Danh mục 247 file đạt. Đối chiếu 20 ca gốc trong mốc này, cộng dồn 54/118. [Kết quả và lệnh](docs/test-results.md#nghiệm-thu-11a3c--29112026) · [Kiến trúc, file và ánh xạ ca](docs/mysql-analytics-administration.md).

**Điểm tiếp tục là 11A.4 – Transaction, Concurrency và Data Consistency Audit.** Bắt đầu xác minh thứ tự khóa giữa các luồng Admin và gameplay, tiếp theo là lost update, deadlock, timeout, mất kết nối trước/sau commit và idempotency trên nhiều kết nối/JVM. Launcher mặc định vẫn dùng SQLite. Backup/Restore và import dữ liệu đầy đủ thuộc 11A.5, tích hợp launcher chính thức và đóng gói thuộc 11A.6.

## 11A.3b · Hoàn thành ngày 27/11/2026

AdventureDao, CampaignDao, EconomyDao và ProgressionDao có tuyến MySQL V001. GameService và ShopService cùng dùng giao dịch của AccountService để lưu kết quả, journal, snapshot, kho, Gold, XP, sao, mở khóa, thành tích và nhiệm vụ. Harness đi đủ 30 màn với 90 sao. Phiên bản cũ vẫn mở qua Save/Load và Replay, còn kỷ lục theo level_id. Đã kiểm sáu vật phẩm tiêu hao, hai trang trí, tranh số dư, bình cuối, thắng đầu và claim, cũng như rollback lỗi snapshot, XP tràn và ngắt JVM.

MySQL 8.0.46 đạt 47/47 gồm 21 ca mới. Hồi quy mặc định đạt 202/202 gồm 84 ca độc lập và 118 ca thuộc suite SQLite. Eclipse/m2e import và build đạt, 14 cảnh báo JDT đã có. Hai tài khoản smoke MySQL xác minh từ JAR và giữ AVAILABLE. Hai schema V001 báo READY với 26 checkpoint DONE và bốn trigger. [Biên bản](docs/test-results.md) · [Kiến trúc và file sửa](docs/mysql-adventure-economy-progression.md).

**Điểm tiếp tục là 11A.3c – Analytics và Administration.** Bắt đầu từ StatisticsDao, LeaderboardDao, AdminDao, truy vấn phân trang và lớp Service tương ứng. Launcher Swing đầy đủ 0.7.0 dùng SQLite cho đến khi các phụ thuộc của tuyến MySQL được tích hợp. Backup/Restore và nhập dữ liệu thuộc 11A.5.

## 11A.3a · Hoàn thành phạm vi chuyển đổi ngày 27/11/2026

AccountDao, DifficultyDao, GameDao, AccountService và GameService có tuyến MySQL V001 cho tài khoản, hồ sơ, cài đặt, danh mục, save, snapshot, revision, Replay và Daily. MySQL thật đạt 26/26 gồm 11 ca nền, 14 ca persistence và 1 ca Swing. Bộ mặc định đạt 202/202 gồm 84 ca độc lập, 118 ca thuộc suite SQLite và 21 ca Swing trong tổng số đó. Eclipse/m2e import và FULL_BUILD đạt với 14 cảnh báo phân tích tài nguyên đã có. JAR đã xác minh đăng nhập smoke PLAYER/ADMIN trong schema test. Cả hai schema vẫn có 26 checkpoint DONE và bốn trigger. [Biên bản](docs/test-results.md) · [Hợp đồng, file sửa và ánh xạ ca](docs/mysql-account-gameplay.md).

**Điểm tiếp tục là 11A.3b – Adventure, Economy và Progression.** Mở lại đường WON/LOST của GameService khi có thể commit kết quả, phần thưởng và tiến trình cùng nhau. Tích hợp kho, trang bị, skin/theme và Adventure. Analytics, chứng nhận No Guess phục vụ xếp hạng và quản trị tiếp tục theo 11A.3c. Launcher 0.7.0 vẫn dùng cấu hình SQLite, còn MySQL dùng API khởi tạo tường minh và harness.

## 11A.2 · Hoàn thành ngày 27/11/2026

Cả hai schema minefield_adventure và minefield_adventure_test báo READY sau khi chạy lại migrate trên MySQL 8.0.46 tại 127.0.0.1:3306. Mỗi schema có 23 bảng nghiệp vụ và schema_history, 168 cột bảng, 63 index, view analytics_sessions, bốn trigger và 26 checkpoint DONE cùng checksum V001. Nội dung, DEFINER, timing, event và bảng đích của trigger khớp giữa hai schema. Tám nhóm seed khớp từng hàng và từng cột, gồm dữ liệu tiếng Việt. Script Workbench đã giải quyết lỗi 1419, sau đó runner kiểm cấu trúc trước khi hoàn tất checkpoint.

Sử dụng kết quả 11/11 ca tích hợp MySQL từ lượt trước trên cùng server và schema test, 0 lỗi và 0 bỏ qua. Lượt chốt chạy hai lệnh migrate và đối chiếu chỉ đọc bằng JAR hiện có. [Lệnh, checksum và bằng chứng](docs/test-results.md#nghiệm-thu-11a2--27112026) · [Cài trên máy thành viên](docs/mysql-setup-guide.md).

**Điểm tiếp tục là 11A.3a – Account và Gameplay Persistence.** Bắt đầu với AccountDao, GameDao, DifficultyDao cùng AccountService và GameService, rồi kiểm phân quyền, Daily, revision, Save/Load và Replay trên MySQL. [Lộ trình](docs/mysql-migration-plan.md).

## Bàn giao 11A.1 · 27/11/2026

Giảng viên yêu cầu bản demo và bản nộp cuối dùng MySQL. Workspace này bắt đầu từ SQLite 0.7.0 đã hoàn thành 10A. Thực hiện 11A trước 10B, bảo toàn toàn bộ gameplay và nghiệp vụ. Mã chạy hiện tại vẫn là nền SQLite; các mục SQLite bên dưới ghi lịch sử thiết kế. Yêu cầu lưu trữ, migration và trình tự mới ở 11A ưu tiên hơn các điều khoản SQLite cũ. Đã hoàn tất phân tích và sao lưu ngoài target, kiểm 219 file, 23 bảng, 153 cột và bản phát hành 493 file. Máy chủ gửi phiên bản 8.0.46. Tài khoản runtime và JDBC/TLS là phép kiểm đầu 11A.2. [Kế hoạch và bằng chứng](docs/mysql-migration-plan.md) · [Chuẩn bị tài khoản](docs/mysql-setup-guide.md).

## 10A.2b · Audio và phát hành 0.7.0

Java Sound và 19 WAV gốc đã được nối vào menu, bàn Dò mìn, Adventure và Replay Adventure. Worker âm thanh quản lý một track và tối đa bốn cue đồng thời. Tùy chọn lưu trong khóa `audio` của V010. Dải thông báo lấy số liệu từ biên nhận tiến trình, giao dịch và kỷ lục Adventure.

[File mới và mục đích](docs/file-index.md#audio-và-thông-báo-10a2b) · [API và file sửa](docs/source-code-guide.md#âm-thanh-và-thông-báo-10a2b).

| Mốc | Bằng chứng |
|---|---|
| 1 · Kết thúc 10A.2a | 196/196 ở hai lệnh Maven tuần tự, 80 vòng cold start sau sửa, bốn cặp JVM và probe animation JAR đạt. |
| 2–5 · WAV, sự kiện, cài đặt và thông báo | Sinh 17 cue và hai vòng nhạc. Java Sound, cài đặt hồ sơ, biên nhận tiến trình và Reduced Motion được tích hợp. |
| 6 · Kiểm thử | 36 ca tập trung. Maven sạch cuối đạt 202/202 ở cả hai lệnh, mỗi lượt 21 ca desktop, 0 lỗi, 0 bỏ qua. Eclipse/m2e import và FULL_BUILD đạt. |
| 7 · Tài liệu | Danh mục 219 file ở README và docs/file-index. Hướng dẫn code, nguồn WAV, demo, SQLite và cách xác minh đã cập nhật. |
| 8 · Phát hành | `target/release-0.7.0` chứa JAR, lib, giấy phép và Windows app-image. Cả JAR và EXE đã chạy Swing, đăng nhập hai vai trò demo, kiểm Classic, Adventure, Reduced Motion, cài âm lượng và mở Clip. |

Mã sửa trong phiên này gồm `database/Database.java`, `DatabaseGate.java`, `engine/GameRun.java`, `service/AccountService.java`, `view/GameFrame.java`, `AccountPanel.java`, `AdventurePanel.java`, `LibraryPanel.java`, `ProgressionPanel.java`, `ShopPanel.java`, `pom.xml` và hai bundle. Test hiện có được bổ sung ở `DatabaseTest`, `AccountServiceTest` và `DesktopTest`. Tài liệu sửa gồm README, PROJECT_STATUS, CHANGELOG, THIRD_PARTY_NOTICES, file-index, source-code-guide, database-design, ui-design-system, assets-guide, user-guide, demo-guide, test-plan và test-results.

**10A đã hoàn thành.** Mốc tiếp theo là **10B.1**, rà soát độc lập yêu cầu, kiến trúc, thuật toán, bảo mật, phân quyền, SQLite, transaction, dữ liệu, gameplay, tài nguyên, hiệu năng và chất lượng mã nguồn trước nghiệm thu cuối. Chất lượng phối âm và âm lượng cảm nhận còn cần nghe trực tiếp. [Bằng chứng và hạn chế](docs/test-results.md#nghiệm-thu-070).

## 10A.2a · Animation gameplay

| Mốc | Kết quả |
|---|---|
| 1 · Nền tảng | `MotionEffects` quản lý hiệu ứng lưới và pose hiển thị bằng đồng hồ riêng. |
| 2 · Sprite | Dùng lại 24 frame Explorer và kiểm lâm. Nội suy một bước trong 120 ms sau khi Engine xác nhận. |
| 3 · Dò mìn | So mặt ô công khai sau lệnh để phát cue. Flood fill gom thành một nhóm và kết quả dùng viền riêng. |
| 4 · Adventure | Cue đọc từ `Turn.effects`. Vật phẩm phát từ ảnh Service trả về sau commit. Replay đọc lượt đã lưu. |
| 5 · Giảm chuyển động | Bật, Giảm, Tắt qua hộp thoại Việt/Anh. Lưu trong `user_settings.options_json.motion` và áp dụng ngay. Khách dùng lựa chọn trong bộ nhớ. |
| 6 · Kiểm tập trung | Lượt đầu 20/20. Lượt tích hợp 86/86 gồm 3 ca Swing. Kiểm rollback, lưu và phát lại, 24 frame, hai tài khoản, lifecycle và bảo toàn ảnh gameplay. |
| 7 · Bàn giao | Tuần tự hóa startup trước khi JDBC mở file. Hai lượt Maven sạch tuần tự đạt 196/196. JAR kiểm tra ở `target/10a2a/verified`. [Lệnh build, smoke và bằng chứng](docs/test-results.md#kiểm-chứng-10a2a). |

Thêm `view/MotionEffects.java` và `view/MotionEffectsTest.java` trong cây test. Sửa `BoardCanvas`, `AdventurePanel`, `GameArt`, `LibraryPanel`, `GameFrame`, `AccountPanel`, `AccountDao`, `AccountService`, hai bundle, `DesktopTest`, `GameArtTest` và `AccountServiceTest`. [Danh mục từng file](docs/file-index.md) · [API và trách nhiệm](docs/source-code-guide.md#hiệu-ứng-chuyển-động-10a2a).

SQLite tiếp tục ở V010, 23 bảng. Hai atlas của 10A.1 cung cấp frame hiện tại. Trong Eclipse dùng JavaSE-17, Maven Update Project và chạy `com.minefield.Main` với `-Dminefield.data=<thư mục thử>`.

## 10A.1 · 0.6.1-SNAPSHOT

| Mốc | Kết quả và phạm vi |
|---|---|
| A · Kiểm tra và chuẩn bị | Đối chiếu entry point Swing và fixture cũ; DB demo riêng xác minh đăng nhập hai vai trò bằng AccountService. Tệp nội bộ và DB nằm trong các đường dẫn đã Git ignore. [Đối chiếu hiện trạng](docs/ui-design-system.md#kiểm-tra-đầu-kỳ) · [Demo](docs/demo-guide.md). |
| B · Design System | Token màu, font và khoảng cách trên FlatLaf. Cache atlas classpath, fallback Java 2D và icon có nhãn. [Design System](docs/ui-design-system.md) · [Tài nguyên](docs/assets-guide.md). |
| C · Gameplay | Sáu chế độ dùng BoardCanvas mới. Adventure dùng sprite Explorer/Kiểm lâm, 24 frame, năm tileset, HUD, sương và bản đồ Campaign gắn tiến trình thật. |
| D · Màn hình nghiệp vụ | Trang chủ hai cột, hồ sơ, Shop và Túi đồ có icon riêng, thẻ chi tiết, chỉ số tiến trình, bảng hạng và các tab Admin. Level Editor xem preview Pixel Art trong hộp thoại JSON. |
| E · Tích hợp | Hồ sơ lưu Sáng/Tối vào user_settings, hoàng hôn đọc trang bị hợp lệ. Lượt hồi quy đầu đạt 187 ca, gồm 20 ca Swing. Ảnh Swing phát hiện khoảng trống ở trang chủ và thanh vật phẩm; đã rút gọn bố cục và đưa danh mục/chi tiết vào khung chia. |
| F · Nghiệm thu | Hai lượt Maven sạch đạt 188/188, gồm 20 ca Swing mỗi lượt. Eclipse/m2e import và FULL_BUILD đạt. JAR thử và DB demo xác minh hai vai trò. [Kết quả 10A.1](docs/test-results.md#kiểm-chứng-10a1). |

V010 vẫn có 23 bảng. Cài đặt mới ghi khóa `appearance` trong JSON của bảng hiện có. Ảnh xem ở [danh mục ảnh](docs/screens-10a1/README.md). [Bảng tra file](docs/file-index.md#tài-nguyên-và-design-system-10a1) · [API theo lớp](docs/source-code-guide.md#đồ-họa-và-giao-diện-10a1).

### File 10A.1

- Mới trong mã và công cụ gồm `view/GameArt.java`, `view/GameStyle.java`, `view/GameArtTest.java` trong cây test, `scripts/GeneratePixelArt.java` và `scripts/CreateDemoAccounts.java`.
- Mới trong tài nguyên và tài liệu gồm 16 tệp trong `src/main/resources/assets`, `docs/assets-guide.md`, `docs/ui-design-system.md` và 21 ảnh với danh mục trong `docs/screens-10a1`. [Từng đường dẫn và mục đích](docs/file-index.md#tài-nguyên-và-design-system-10a1).
- Mới cục bộ gồm `DEMO_ACCOUNTS.local.md`, SQLite demo riêng trong `data` và artifact kiểm chứng trong `target/10a1`.
- Sửa mã khởi động và tài khoản gồm `Main.java`, `dao/AccountDao.java` và `service/AccountService.java`. Sửa hiển thị gồm `adventure/AdventureEngine.java` với accessor hướng và các lớp `AccountPanel`, `GameFrame`, `BoardCanvas`, `AdventurePanel`, `CampaignPanel`, `ShopPanel`, `ProgressionPanel`, `AnalyticsPanel`, `StatisticsChart`, `AdminPanel`, `AdminAdventurePanel` trong package view.
- Sửa hai bundle i18n, `pom.xml`, `.gitignore`, `scripts/package-windows.ps1`, `DesktopTest.java` và `AccountServiceTest.java`.
- Sửa README, PROJECT_STATUS, CHANGELOG, THIRD_PARTY_NOTICES và các tài liệu `adventure-engine`, `architecture`, `database-design`, `demo-guide`, `development-guide`, `file-index`, `game-design`, `source-code-guide`, `test-plan`, `test-results`, `user-guide` trong `docs`. [Mã nguồn và luồng thay đổi](docs/source-code-guide.md#đồ-họa-và-giao-diện-10a1).

Eclipse sử dụng JavaSE-17 và Existing Maven Projects, rồi Maven → Update Project. Chạy `com.minefield.Main` với VM argument `-Dminefield.data=<thư mục demo>`. Bản Windows 0.6.0 tiếp tục ở `target/release-0.6.0`. [Thiết lập Eclipse](docs/eclipse-guide.md).

**Bàn giao 10A.1.** JAR thử ở `target/10a1/minefield-adventure.jar`. Phạm vi GUI gồm Windows hiện tại và bốn viewport Swing. Các mức Windows scaling khác còn cần thử khi phân phối. Bước tiếp theo là **10A.2**, dùng các frame di chuyển từ hàng 1 và 2 của hai sprite sheet để triển khai animation, sau đó tích hợp âm thanh và tùy chọn Reduced Motion.

## 9B.2 · 0.6.0 · Hoàn thành ngày 26/11/2026

Toàn bộ giai đoạn 1–9 đã hoàn thành. 0.6.0 bổ sung Adventure Admin với preview, bản nháp, Validator và phát hành theo phiên bản, quản trị nội dung, ba sổ lịch sử, CSV và sao lưu/khôi phục. Giữ đủ bảy chế độ, 5 chương/30 màn, 8 vật phẩm, 50 cấp, 55 thành tích và 13 mẫu nhiệm vụ mặc định. V008–V010 nâng từ V007, giữ 23 bảng.

- Mốc E nghiệm thu danh mục 146 file, Eclipse/m2e và Swing Việt/Anh. Maven sạch đạt **183/183** ở cả `clean test` và `clean package`. Chi tiết lỗi đã sửa, lệnh, giới hạn và checksum có trong [biên bản](docs/test-results.md#nghiệm-thu-9b2--060--26112026).
- Mốc F phát hành `target/release-0.6.0/minefield-adventure.jar` cùng `lib`, `licenses` và `THIRD_PARTY_NOTICES.md`. App-image Windows ở `target/release-0.6.0/app-image/MinefieldAdventure`, mở `MinefieldAdventure.exe` trong đó. Kiểm đăng nhập Player/Admin từ cả hai bản, runtime 17.0.5+8 và V007 → V010 với dữ liệu thử. Bản 0.5.0 và JAR 9B.1 còn nguyên.
- File mới gồm 3 migration, 14 lớp Java quản trị/DAO/SQLite/Swing, 5 lớp test và 2 tài liệu. [Bảng tra 146 file](docs/file-index.md) · [Class, phương thức và transaction mới hoặc sửa](docs/source-code-guide.md#quản-trị-9b2).
- Import Existing Maven Projects bằng Java 17, Maven Update Project rồi chạy `com.minefield.Main`. [Thiết lập Eclipse](docs/eclipse-guide.md) · [Demo 10–15 phút](docs/demo-guide.md) · [Sao lưu và khôi phục](docs/backup-restore.md).

Điểm tiếp tục là **10A.1** với UI/UX, Pixel Art, sprite, tileset năm chương, biểu tượng, bản đồ thế giới, chủ đề giao diện và tài nguyên animation.

## 9B.2 · Mốc E · 26/11/2026

Đã tích hợp các tab quản trị vào MainFrame. Lượt Maven tập trung `DesktopTest#adminContentPreviewHistoryCsvAndBackupUseTheSameFrame,AdventureAdminServiceTest,CampaignTest,AnalyticsServiceTest` đạt 21 ca, 0 lỗi, 0 bỏ qua. Swing thật đã thao tác preview, lọc lịch sử, chọn tệp CSV, sao lưu, xác nhận khôi phục rồi đóng ứng dụng ở cửa sổ Anh/Light và Việt/Dark. Đã kiểm thêm layout 1366×768 và 1920×1080, gồm ảnh render Swing 1920×1080 do vùng làm việc Windows thử giới hạn cửa sổ tiếng Việt ở 1554×882.

## 9B.2 · Mốc D · 26/11/2026

V010 vẫn có 23 bảng. Sao lưu dùng `VACUUM INTO`. Khôi phục dùng Online Backup API qua SQLite JDBC, khóa bảo trì, sao lưu bảo vệ và thu hồi phiên theo thế hệ database. Lệnh Maven offline với `-Dtest=DatabaseArchiveTest,BackupRestoreServiceTest,DatabaseTest test` đạt 9 ca, 0 lỗi, 0 bỏ qua. Các ca gồm SQLite WAL, V007, checksum sai, file hỏng, phục hồi sau lỗi và tiến trình Java thứ hai. Mốc E tiếp tục ở giao diện hai kích thước, tích hợp Maven, Eclipse và danh mục.

## 9B.2 · Mốc C · 26/11/2026

Đã tích hợp ba sổ lịch sử toàn hệ thống, chi tiết và liên kết Replay, cùng CSV theo bộ lọc hoặc trang. Lệnh Maven offline với `-Dtest=AdminCsvServiceTest,AdminServiceTest,DesktopTest test` đạt 30 ca, 0 lỗi, 0 bỏ qua, gồm 17 ca Swing. Đã sửa nhập kiểu Event trùng AWT và ép kiểu số đếm hiển thị cấp chương. Tiếp tục mốc D với sao lưu và khôi phục.

## 9B.2 · Mốc B · 26/11/2026

V009 giữ 23 bảng. Đã nối quản trị Shop, 55 thành tích, 13 mẫu nhiệm vụ, audit, ảnh điều kiện và thưởng. Lệnh Maven offline với `-Dtest=ContentAdminServiceTest,ShopServiceTest,ProgressionServiceTest,DatabaseTest test` đạt 33 ca, 0 lỗi, 0 bỏ qua. Đã cập nhật fixture chèn vật phẩm dùng danh sách cột và ghép mô tả Việt của thành tích từ cột `description`. Tiếp tục mốc C ở lịch sử và CSV.

## 9B.2 · Mốc A · 26/11/2026

V008 giữ 23 bảng. Adventure Admin đã có quản lý chương, biên tập JSON có preview Tile Map, Validator và xuất bản theo phiên bản. Lệnh Maven offline với `-Dtest=AdventureAdminServiceTest,CampaignTest,AdminServiceTest,DatabaseTest,AnalyticsServiceTest test` đạt 34 ca, 0 lỗi, 0 bỏ qua. Đã sửa xung đột tên phương thức với Swing và dùng đúng giá trị trả về của Writer trong test. Bản Windows ổn định là 0.5.0. Tiếp tục mốc B ở Shop và cấu hình thưởng.

## 9B.1 · 0.5.3-SNAPSHOT · Hoàn thành ngày 26/11/2026

- Mốc A đã nối quyền Admin, V007 và audit bất biến. Chỉ phiên hợp lệ qua AccountService mới gọi được nghiệp vụ quản trị.
- Mốc B đã nối danh sách, chi tiết người chơi và khóa/mở khóa. Kiểm thu hồi phiên cũ và rollback audit.
- Mốc C đã nối dấu loại/khôi phục qua view xếp hạng 9A và Replay chỉ đọc. Nhóm AdminServiceTest, DatabaseTest, AccountServiceTest và AnalyticsServiceTest đạt 29/29.
- Mốc D đã nối Dashboard và bảy biểu đồ với phạm vi ngày Việt Nam. Lượt tập trung 13/13 gồm 11 ca nghiệp vụ và 2 luồng Swing Việt/Anh.
- Mốc E hoàn tất. Maven clean test và clean package đều đạt **169/169**, 0 lỗi, 0 bỏ qua. Eclipse/m2e import và FULL_BUILD đạt. JAR chạy Swing, kiểm tài khoản/phiên/audit và nâng V006 → V007 trên dữ liệu thử. Danh mục 122 file khớp. [Biên bản và lệnh](docs/test-results.md#nghiệm-thu-9b1).

JAR ở `target/admin-9b1/minefield-adventure.jar`, có `lib`, giấy phép, log và ảnh cửa sổ thật. Bản Windows 0.5.0 và JAR 8B/9A đã so SHA-256 trước/sau build. Trong Eclipse chọn JavaSE-17, Import Existing Maven Projects, Maven Update Project, chạy `com.minefield.Main` với `-Dminefield.data` trỏ thư mục thử. Đăng nhập Admin và chọn **Quản trị** trong hồ sơ. [Hướng dẫn và giới hạn](docs/admin-system.md).

Dấu loại có từ V006 giữ nguyên hiệu lực. Các quyết định của Admin 9B.1 có audit riêng và được phép gỡ khi đúng ID quyết định. Thu hồi phiên được kiểm trên hai AccountService 9B.1 dùng chung SQLite. Phạm vi nghiệm thu giao diện là Windows 11 ở 1366×768 và 1440×810, hai bundle và FlatLight/FlatDark.

**Điểm tiếp tục là 9B.2.** Quản lý màn Adventure và Level Validator, vật phẩm/giá bán, thành tích, nhiệm vụ, lịch sử giao dịch và sử dụng vật phẩm, CSV, sao lưu/khôi phục SQLite, kiểm tổng thể quản trị và đóng gói Windows 0.6.0.

### 11 file mới trong 9B.1

| File | Mục đích |
|---|---|
| `docs/admin-system.md` | Quyền, phiên, chỉ số Dashboard, khóa tài khoản, điều kiện khôi phục và hợp đồng audit. |
| `src/main/resources/database/V007__admin.sql` | Mở rộng audit bất biến và dùng ID quyết định riêng trong view 9A. |
| `src/main/java/com/minefield/service/Admin.java` | Các kiểu bất biến cho bộ lọc, thống kê, hồ sơ, kết quả, Replay và audit. |
| `src/main/java/com/minefield/service/AdminService.java` | Kiểm Admin ở SQLite, điều phối đọc, khóa, loại/khôi phục, Replay và transaction audit. |
| `src/main/java/com/minefield/dao/AdminDao.java` | Tổng hợp toàn hệ thống, phân trang người chơi và kết quả, cập nhật trạng thái và ghi nhật ký. |
| `src/main/java/com/minefield/view/AdminPanel.java` | Shell CardLayout và các thành phần worker, bộ lọc, phân trang, xác nhận dùng chung. |
| `src/main/java/com/minefield/view/AdminDashboardPanel.java` | Chỉ số Dashboard và bảy biểu đồ từ AdminService. |
| `src/main/java/com/minefield/view/AdminUsersPanel.java` | Danh sách người chơi, lọc/sắp xếp và chi tiết chỉ đọc cùng nút khóa/mở khóa. |
| `src/main/java/com/minefield/view/AdminResultsPanel.java` | Lọc phiên, xem công bố, Replay và thao tác vô hiệu hóa/khôi phục. |
| `src/main/java/com/minefield/view/AdminAuditPanel.java` | Lọc audit theo Admin, hành động, ngày và tìm kiếm, đọc trước/sau. |
| `src/test/java/com/minefield/service/AdminServiceTest.java` | Kiểm quyền gọi trực tiếp, giữ dữ liệu, nghiệp vụ đồng thời, rollback, V006 và audit. |

### 28 file sửa trong 9B.1

| File | Mục đích |
|---|---|
| `PROJECT_STATUS.md` | Bàn giao 9B.1, kết quả kiểm thử, JAR và điểm tiếp tục 9B.2. |
| `docs/architecture.md` | Ranh giới MVC/Service/DAO, SwingWorker và quyền/audit quản trị. |
| `docs/database-design.md` | 23 bảng, V007, audit bất biến và view xếp hạng. |
| `docs/file-index.md` | Danh mục 122 file và chức năng. |
| `docs/source-code-guide.md` | API theo file, trả quyền AccountService và luồng AdminService/DAO. |
| `docs/statistics-leaderboard.md` | Báo cáo và xếp hạng 9A, tương tác với dấu quản trị V007. |
| `docs/test-plan.md` | Ma trận dữ liệu, quyền Admin, rollback, migration và Swing. |
| `docs/test-results.md` | Bằng chứng JUnit, Eclipse, JAR và SQLite qua các giai đoạn. |
| `docs/user-guide.md` | Điều hướng chơi, hồ sơ, bảng hạng và quy trình quản trị. |
| `pom.xml` | Phiên bản 0.5.3-SNAPSHOT, JDK 17, JAR và lib. |
| `src/main/java/com/minefield/dao/AccountDao.java` | Đọc danh tính và hồ sơ, kiểm phiên bằng mốc audit lần khóa gần nhất. |
| `src/main/java/com/minefield/dao/GameDao.java` | Ghi archive và chia sẻ mapper Entry cho lịch sử cá nhân/quản trị. |
| `src/main/java/com/minefield/dao/LeaderboardDao.java` | Xếp hạng theo nhóm và chia sẻ hàm tìm tên Unicode với AdminDao. |
| `src/main/java/com/minefield/dao/StatisticsDao.java` | Tổng hợp SQL theo chủ và dùng chung phép tính Dashboard, Campaign và chứng nhận. |
| `src/main/java/com/minefield/database/Database.java` | Mở SQLite và thực hiện migration V001–V007 nguyên tử. |
| `src/main/java/com/minefield/service/AccountService.java` | Cấp phiên có mốc khóa, kiểm role và cấp AdminService dùng chung cơ sở dữ liệu. |
| `src/main/java/com/minefield/service/LeaderboardService.java` | Đọc cùng bảng công bố cho người chơi hoặc Admin đã xác thực. |
| `src/main/java/com/minefield/service/ProgressionService.java` | Điều phối XP/nhiệm vụ, trả trạng thái hết hạn dùng chung khi xem lịch sử quản trị. |
| `src/main/java/com/minefield/service/StatisticsService.java` | Đọc báo cáo và kiểm chứng No Guess theo phạm vi quyền của mỗi kết nối. |
| `src/main/java/com/minefield/view/AccountPanel.java` | Hồ sơ, lối vào Admin và đưa phiên hết quyền về đăng nhập. |
| `src/main/java/com/minefield/view/GameFrame.java` | Card quản trị, xử lý phiên thu hồi và phát Replay chỉ đọc. |
| `src/main/resources/i18n/messages.properties` | Nhãn Việt cho gameplay, tiến trình, báo cáo và Admin. |
| `src/main/resources/i18n/messages_en.properties` | Nhãn Anh cho gameplay, tiến trình, báo cáo và Admin. |
| `src/test/java/com/minefield/database/DatabaseTest.java` | Kiểm schema V007, 23 bảng và transaction migration. |
| `src/test/java/com/minefield/service/AnalyticsServiceTest.java` | Kiểm công thức, quyền xếp hạng, kỷ lục, mẫu lớn và dữ liệu cũ qua V007. |
| `src/test/java/com/minefield/view/DesktopTest.java` | Kiểm Swing, lịch sử, tiến trình, báo cáo và thao tác Admin Việt/Anh. |
| `CHANGELOG.md` | Lịch sử phiên bản và bằng chứng các mốc đã bàn giao. |
| `README.md` | Hướng dẫn chạy, điều hướng Admin và tra từng file. |

## 9A · 0.5.2-SNAPSHOT · Hoàn thành ngày 26/11/2026

- Mốc A đã có truy vấn thống kê tài khoản và V006 lưu chứng nhận No Guess cùng dấu loại kết quả. Lượt nền DatabaseTest, GameServiceTest và ProgressionServiceTest đạt 28/28.
- Mốc B đã nối kỷ lục và xếp hạng theo nhóm. AnalyticsServiceTest đạt 10/10. Lượt đo 20.000 ván cho 222 ms ở báo cáo và 48 ms ở bảng hạng.
- Mốc C đã nối card báo cáo, bộ lọc, biểu đồ, hồ sơ và Replay. Hai ca Swing Việt/Anh và Light/Dark đã qua. Kiểm ảnh phát hiện trục đếm có nấc lẻ khi mẫu nhỏ, đã chỉnh chia nấc và hiển thị thời gian tới mili giây.
- Mốc D đã chạy Maven clean test và clean package, mỗi lượt **156/156**. Eclipse/m2e import và FULL_BUILD đạt. JAR mở và đóng cửa sổ bình thường, đọc V006 và nâng V005 bằng dữ liệu thử. Kiểm danh mục 111 file.

JAR ở `target/analytics-9a/minefield-adventure.jar`, cùng `lib`, giấy phép, log và ảnh. Bản Windows 0.5.0 và JAR 8B được đối chiếu SHA-256 trước/sau build. Để thử trong Eclipse, chọn JavaSE-17, Import Existing Maven Projects, Maven Update Project, rồi chạy `com.minefield.Main` với `-Dminefield.data` trỏ đến thư mục thử. [Biên bản và lệnh](docs/test-results.md#nghiệm-thu-9a) · [Quy tắc và cách bảo trì](docs/statistics-leaderboard.md).

Cửa sổ Light được thử trực tiếp ở 1366×768. Desktop giới hạn cửa sổ Dark ở 1554×882, nên bố cục 1920×1080 được kiểm bằng kết xuất hai card Swing ngoài màn hình từ JAR. Bảng hạng dùng dữ liệu SQLite cục bộ. Chứng nhận No Guess có giới hạn thời gian mỗi bàn và giữ trạng thái chờ nếu hết ngân sách.

**Điểm tiếp tục là 9B.** Bắt đầu Dashboard Admin và quản lý người chơi, màn chơi, vật phẩm, nhiệm vụ, thành tích và kết quả xếp hạng. Sau đó nối nhật ký, thống kê hệ thống, xuất CSV và sao lưu/khôi phục SQLite.

### 10 file mới trong 9A

| File | Mục đích |
|---|---|
| `src/main/resources/database/V006__analytics.sql` | Thêm chứng nhận No Guess và dấu loại kết quả, chỉ mục truy vấn, view phân loại dùng chung. |
| `src/main/java/com/minefield/service/Analytics.java` | Ảnh bất biến của bộ lọc, chỉ số, biểu đồ, kỷ lục và trang xếp hạng. |
| `src/main/java/com/minefield/dao/StatisticsDao.java` | Tổng hợp SQL theo chủ và theo kỳ, chuỗi thắng, kinh tế và UUID của kỷ lục. |
| `src/main/java/com/minefield/dao/LeaderboardDao.java` | Lấy kết quả tốt nhất mỗi tài khoản, tính đồng hạng trước khi tìm tên và phân trang. |
| `src/main/java/com/minefield/service/StatisticsService.java` | Kiểm phiên, chuẩn hóa ngày Việt Nam, kiểm chứng No Guess và cấp báo cáo/kỷ lục. |
| `src/main/java/com/minefield/service/LeaderboardService.java` | Xác thực nhóm xếp hạng và lấy trang từ tài khoản đang hoạt động. |
| `src/main/java/com/minefield/view/StatisticsChart.java` | Vẽ biểu đồ Java2D với tooltip, trục, trạng thái rỗng, màu giao diện và cuộn ngang. |
| `src/main/java/com/minefield/view/AnalyticsPanel.java` | Card chỉ số, bộ lọc, kỷ lục, Replay và xếp hạng chạy qua SwingWorker. |
| `src/test/java/com/minefield/service/AnalyticsServiceTest.java` | Kiểm công thức, ngày/tuần, điều kiện, kỷ lục, phân trang, nâng cấp V005 và benchmark 20.000 ván. |
| `docs/statistics-leaderboard.md` | Công thức, chính sách hợp lệ, đồng hạng, dữ liệu biểu đồ và cách mở rộng 9A. |

### 24 file sửa trong 9A

| File | Mục đích |
|---|---|
| `PROJECT_STATUS.md` | Hiện trạng 9A, kiểm thử, JAR và điểm tiếp tục. |
| `docs/algorithms.md` | Luật bàn, Solver, Adventure, XP, gom nhóm và truy vấn xếp hạng. |
| `docs/architecture.md` | Ranh giới Swing/Engine, database, tiến trình và worker báo cáo. |
| `docs/database-design.md` | 23 bảng, V006, view phân loại và index báo cáo cùng dữ liệu V005. |
| `docs/file-index.md` | Danh mục 111 file và chức năng. |
| `docs/game-design.md` | Luật chơi, vật phẩm, tiến trình, kỷ lục và nhóm xếp hạng. |
| `docs/source-code-guide.md` | API theo file, hợp đồng dữ liệu, luồng phát lại và báo cáo. |
| `docs/test-plan.md` | Ma trận migration, điều kiện xếp hạng, benchmark và hồi quy Swing. |
| `docs/test-results.md` | Bằng chứng Maven, Eclipse, GUI và báo cáo SQLite theo giai đoạn. |
| `docs/user-guide.md` | Hướng dẫn chơi, vật phẩm, tiến trình, thống kê, kỷ lục và bảng hạng. |
| `pom.xml` | Phiên bản 0.5.2-SNAPSHOT, JDK 17 và đóng gói JAR cùng runtime lib. |
| `src/main/java/com/minefield/dao/GameDao.java` | Ghi archive theo revision và đọc danh sách/chi tiết với lý do xếp hạng từ view. |
| `src/main/java/com/minefield/database/Database.java` | Mở SQLite có khóa ngoại, khóa ghi và migration V001–V006 nguyên tử. |
| `src/main/java/com/minefield/service/AccountService.java` | Xác thực và kiểm lock, cấp Service dùng chung giao dịch, Clock và tài khoản. |
| `src/main/java/com/minefield/service/GameService.java` | Ghi journal và kết quả, điều phối phần thưởng và đọc chi tiết điều kiện xếp hạng. |
| `src/main/java/com/minefield/view/AccountPanel.java` | Biểu mẫu, hồ sơ có cấp/XP và lối vào thống kê, kỷ lục. |
| `src/main/java/com/minefield/view/GameFrame.java` | CardLayout, cùng hàng đợi lưu, mở báo cáo và chuyển Replay từ kỷ lục. |
| `src/main/java/com/minefield/view/LibraryPanel.java` | Lịch sử phân trang, chi tiết lý do xếp hạng và Replay giữ đường quay lại. |
| `src/main/resources/i18n/messages.properties` | Nhãn gameplay, tiến trình, biểu đồ, kỷ lục và lý do xếp hạng tiếng Việt. |
| `src/main/resources/i18n/messages_en.properties` | Nhãn gameplay, tiến trình, biểu đồ, kỷ lục và lý do xếp hạng tiếng Anh. |
| `src/test/java/com/minefield/database/DatabaseTest.java` | Kiểm schema V006, 23 bảng, migration đồng thời, rollback và ràng buộc. |
| `src/test/java/com/minefield/view/DesktopTest.java` | Kiểm Swing và Replay, vật phẩm, XP và báo cáo hai ngôn ngữ/chủ đề. |
| `CHANGELOG.md` | Lịch sử phiên bản và bằng chứng các mốc đã bàn giao. |
| `README.md` | Hướng dẫn chạy, quy trình phát triển và tra từng file. |

## 8B · 0.5.1-SNAPSHOT · Hoàn thành ngày 26/11/2026

- **A · XP và cấp.** XP tự động theo độ khó và mốc Adventure; cấp 1–50 dẫn xuất từ XP, có danh hiệu và phần trăm.
- **B · Thành tích.** 55 điều kiện từ kết quả, lịch sử, Campaign, kho và Gold tích lũy. Mở khóa và nhận thưởng có thời điểm riêng.
- **C · Nhiệm vụ.** 7 mẫu ngày, 6 mẫu tuần; mỗi kỳ chọn tối đa 3. Nhiệm vụ hoàn thành giữ quyền nhận và kỳ cũ giữ lịch sử.
- **D · Giao dịch.** V005 giữ 23 bảng, thêm mốc kết thúc theo UTC và chỉ mục. Kiểm rollback, tranh nhận, V004 và JVM dừng trước/sau COMMIT.
- **E · Swing.** Trang chủ, hồ sơ, bảng thành tích/nhiệm vụ, hai lịch sử và kết quả ván có XP. Hai luồng Việt/Anh đã kiểm bằng thao tác Swing.
- **F · Nghiệm thu.** Lượt tập trung 19/19. Maven clean test và clean package đều đạt 144/144, gồm 125 ca hồi quy và 19 ca mới. Eclipse/m2e FULL_BUILD, danh mục 101 file, JAR Swing và SQLite V003/V004 → V005 đều đạt. [Lệnh và biên bản](docs/test-results.md#nghiệm-thu-8b).

JAR thử tại `target/progression-8b/minefield-adventure.jar` cùng `lib`, giấy phép, log và ảnh Swing. JAR/EXE 0.5.0 tại `target/release-0.5.0` đã đối chiếu SHA-256 trước và sau build. Toàn bộ phép kiểm dùng dữ liệu tạm. Trong Eclipse chọn JavaSE-17, Import Existing Maven Projects, Maven Update Project rồi chạy `com.minefield.Main` với `-Dminefield.data` trỏ thư mục thử. [Luật, danh mục và luồng](docs/progression-system.md) · [Tra cứu mã nguồn](docs/source-code-guide.md#tiến-trình-8b).

Điểm tiếp tục là **9A**, bắt đầu bảng xếp hạng, kỷ lục cá nhân, thống kê, biểu đồ và lọc kết quả hợp lệ từ lịch sử. Phạm vi kiểm chứng 8B là Windows 11/JDK 17 hiện tại. Nhiệm vụ offline dùng đồng hồ hệ thống, như mô tả trong thiết kế chu kỳ.

### 8 file mới

| File | Mục đích |
|---|---|
| `docs/progression-system.md` | Mức XP, 55 thành tích, 13 mẫu nhiệm vụ, khóa sự kiện, chu kỳ và hướng dẫn điều chỉnh. |
| `src/main/java/com/minefield/dao/ProgressionDao.java` | Đọc danh mục và số liệu lịch sử, ghi mốc kết quả, điều kiện thành tích, kỳ nhiệm vụ và phân trang sổ thưởng. |
| `src/main/java/com/minefield/engine/PlayerLevel.java` | Tính cấp 1–50, ngưỡng XP, phần trăm tiến trình và khóa danh hiệu từ XP tích lũy. |
| `src/main/java/com/minefield/service/ProgressionService.java` | Điều phối XP, Clock, chọn nhiệm vụ, đánh giá thành tích, cập nhật tiến trình và nhận Gold/XP nguyên tử. |
| `src/main/java/com/minefield/view/ProgressionPanel.java` | Card thành tích và nhiệm vụ, bộ lọc, thanh tiến trình, form nhận thưởng và lịch sử có phân trang. |
| `src/main/resources/database/V005__progression.sql` | Thêm mốc kết quả cho nhiệm vụ và nạp 55 thành tích, 7 nhiệm vụ ngày, 6 nhiệm vụ tuần. |
| `src/main/resources/progression/xp.properties` | Mức XP theo độ khó cho bốn chế độ bàn và các mốc Adventure. |
| `src/test/java/com/minefield/service/ProgressionServiceTest.java` | Kiểm cấp, XP, Campaign, Daily, chuyển kỳ, lịch sử, tranh nhận thưởng, crash và nâng cấp V004. |

### 29 file sửa

| File | Mục đích |
|---|---|
| `pom.xml` | Phiên bản 0.5.1-SNAPSHOT, tạo JAR và thư viện runtime qua Maven. |
| `src/main/java/com/minefield/dao/EconomyDao.java` | Ghi kho và giao dịch, cộng Gold/XP có chặn tràn trong cùng biên nhận duy nhất. |
| `src/main/java/com/minefield/service/ShopService.java` | Mua, tính Gold theo kết quả, truy vấn kho, trang bị và báo thành tích sau giao dịch. |
| `src/main/java/com/minefield/view/ShopPanel.java` | Mua, xem kho, trang bị, hiển thị thành tích mới và phân loại nguồn thưởng trong sổ. |
| `src/main/java/com/minefield/view/AdventurePanel.java` | Bản đồ và sáu nút vật phẩm, số lượng kho, sao, XP và thông báo sau commit. |
| `src/main/java/com/minefield/dao/AccountDao.java` | Truy vấn danh tính và hồ sơ, dẫn xuất cấp qua PlayerLevel từ XP tích lũy. |
| `src/main/java/com/minefield/service/AccountService.java` | Xác thực và kiểm lock, cấp dịch vụ tiến trình dùng chung giao dịch tài khoản và Clock. |
| `src/main/java/com/minefield/service/GameService.java` | Ghi journal, Campaign và hiệu ứng vật phẩm, gọi Gold và tiến trình trong cùng giao dịch hợp lệ. |
| `src/main/java/com/minefield/view/AccountPanel.java` | Biểu mẫu và hồ sơ có XP, cấp, danh hiệu và tiến trình, tải qua SwingWorker. |
| `src/main/java/com/minefield/view/GameFrame.java` | Điều hướng CardLayout, nạp Gold/XP ở trang chủ, hiển thị biên nhận và quản lý bộ hẹn giờ. |
| `src/main/resources/i18n/messages.properties` | Nhãn, trạng thái và phản hồi của gameplay, vật phẩm và bảng tiến trình bằng tiếng Việt. |
| `src/main/resources/i18n/messages_en.properties` | Bản tiếng Anh của nhãn, điều kiện và phản hồi từ gameplay, vật phẩm và tiến trình. |
| `src/test/java/com/minefield/view/DesktopTest.java` | Kiểm Swing song ngữ, kết quả XP/nhận thưởng, sáu vật phẩm và lưu/phát lại nhiều JVM. |
| `src/test/java/com/minefield/service/ShopServiceTest.java` | Kiểm mua, tranh số dư, phân quyền, thưởng Gold/XP Adventure, Replay và nâng cấp V003. |
| `docs/file-index.md` | Danh mục 101 file và chức năng. |
| `docs/source-code-guide.md` | Hợp đồng lớp, giao dịch, API tiến trình và test theo package. |
| `docs/test-plan.md` | Ma trận vật phẩm và tiến trình, crash, rollback và hồi quy. |
| `docs/test-results.md` | Biên bản kiểm thử Maven, Eclipse, GUI và phân phối thử theo giai đoạn. |
| `docs/user-guide.md` | Các chế độ, vật phẩm, trang bị, thành tích, nhiệm vụ và lịch sử thưởng. |
| `CHANGELOG.md` | Lịch sử phiên bản và các mốc phát triển đã bàn giao. |
| `PROJECT_STATUS.md` | Hiện trạng 8B, kết quả kiểm thử, hiện vật và điểm tiếp tục. |
| `README.md` | Hướng dẫn chạy, quy trình phát triển và tra cứu đầy đủ từng file. |
| `docs/algorithms.md` | Thuật toán Engine, Solver, Adventure và XP/chuỗi thành tích. |
| `docs/architecture.md` | Luồng Swing, service/DAO, SQLite, tiến trình và Engine biệt lập. |
| `docs/database-design.md` | 23 bảng, V005, giao dịch Gold/XP và idempotency. |
| `docs/game-design.md` | Luật chơi, vật phẩm, Gold, XP, thành tích và nhiệm vụ. |
| `src/main/java/com/minefield/database/Database.java` | Đăng ký V005 trong bộ migration nguyên tử. |
| `src/test/java/com/minefield/database/DatabaseTest.java` | Kiểm user_version=5 cùng ràng buộc và 23 bảng. |
| `docs/use-cases.md` | Luồng cập nhật kết quả và nhận Gold/XP qua Service theo chủ. |

## Bàn giao 0.5.0 · Hoàn thành 8A.2a và 8A.2b

Sáu vật phẩm tiêu hao trong Adventure, trang phục kiểm lâm và bảng màu hoàng hôn đã hoạt động cùng Shop, Inventory và Gold. Thẻ hoàn tác áp dụng cho nước đi hoặc cờ ngay trước đó, giữ đồng hồ, kho và mọi giao dịch đã commit. SQLite V004 giữ 23 bảng, archive v3 thêm khiên, ô xác nhận và hạn mở rộng, đọc v1/v2. [Luật vật phẩm](docs/game-design.md#luật-vật-phẩm-050).

Maven clean test và clean package đều đạt 125/125, 0 lỗi, 0 bỏ qua. Eclipse/m2e full build đã tạo Main.class và AdventureEngine$Gameplay.class. Ca Swing, crash trước/sau COMMIT, rollback và replay đã qua. Đã chạy EXE 0.5.0, kiểm đăng nhập và Adventure, chạy ba ca Swing với runtime nhúng, đọc v2 được tạo bằng mã 8A.2a và đối chiếu SHA-256. [Biên bản chạy thực tế](docs/test-results.md).

Bản phát hành ở `target/release-0.5.0`. JAR có lib và giấy phép cạnh bên. App-image có `app-image/MinefieldAdventure/MinefieldAdventure.exe`. Bản 0.4.0 ở `target/app-image`. Trên Eclipse chọn Java 17, Import Existing Maven Projects, Maven Update Project, chạy com.minefield.Main. Dùng thư mục dữ liệu thử riêng trong README. Danh mục 93 file đã khớp.

**Điểm tiếp tục là 8B.** Bắt đầu XP, cấp 1–50, 30 thành tích, nhiệm vụ ngày/tuần và nhận thưởng duy nhất. Giữ kho và ledger dùng chung với GameService, lấy hiệu ứng đã commit từ journal và Result.itemsUsed.

### File mới so với 8A.1

- `src/test/java/com/minefield/service/AdventureItemTest.java` — Kiểm UUID, tranh kho, ảnh trước/sau commit, crash JVM, trang bị và cách ly tài khoản.

### 27 file đã sửa trong 8A.2

- `CHANGELOG.md` — Thay đổi vật phẩm, định dạng archive và phát hành 0.5.0.
- `docs/adventure-engine.md` — Điều kiện và thuật toán hiệu ứng, Snapshot và Replay.
- `docs/algorithms.md` — Memento một hành động và xác nhận ô kề theo Engine.
- `docs/architecture.md` — Luồng Swing đến I/O, SQLite và Engine biệt lập.
- `docs/database-design.md` — V004, transaction tiêu hao, kiểm UUID và slot trang bị.
- `docs/file-index.md` — Danh mục 93 file và chức năng.
- `docs/game-design.md` — Luật và ảnh hưởng của từng vật phẩm đến kết quả.
- `docs/source-code-guide.md` — API theo package, hợp đồng replay, lỗi và các test tích hợp.
- `docs/test-plan.md` — Ma trận vật phẩm, crash, rollback và hồi quy.
- `docs/test-results.md` — Bằng chứng 8A.2a/8A.2b, Maven, Eclipse, GUI và hiện vật.
- `docs/user-guide.md` — Cách dùng sáu vật phẩm và trang bị hai món trang trí.
- `pom.xml` — Phiên bản 0.5.0, JDK 17, JUnit, đóng gói JAR và lib.
- `PROJECT_STATUS.md` — Mốc 8A.2, kết quả kiểm thử, hiện vật và điểm tiếp tục 8B.
- `README.md` — Điểm vào bản 0.5.0 và danh mục các thành phần.
- `scripts/package-windows.ps1` — Tạo app-image Windows với phiên bản số từ pom.xml và đích tùy chọn.
- `src/main/java/com/minefield/adventure/AdventureEngine.java` — Áp dụng sáu hiệu ứng, theo dõi loại hỗ trợ, tách memento gameplay và đọc archive v1–v3.
- `src/main/java/com/minefield/dao/AdventureDao.java` — Đọc và ghi archive v1–v3, snapshot, journal và revision theo chủ.
- `src/main/java/com/minefield/dao/EconomyDao.java` — Trừ kho, ghi UUID sử dụng và cập nhật một slot trang bị mỗi loại theo tài khoản.
- `src/main/java/com/minefield/service/GameService.java` — Dùng ItemRequest, dựng Engine riêng từ SQLite, commit hiệu ứng cùng kho và nhật ký.
- `src/main/java/com/minefield/service/ShopService.java` — Mua, thưởng Gold, truy vấn kho và trang bị hoặc tháo trang trí theo quyền.
- `src/main/java/com/minefield/view/AdventurePanel.java` — Thanh sáu vật phẩm, ảnh kho, phản hồi sau commit và Java2D cho bản đồ, khiên, trang phục.
- `src/main/java/com/minefield/view/GameFrame.java` — Điều hướng, nạp trang phục/chủ đề sau đăng nhập và áp dụng màu theo nền hiện tại.
- `src/main/java/com/minefield/view/ShopPanel.java` — Mua và xem kho, điều kiện dùng, trang bị/tháo trang bị và hiển thị món đang chọn.
- `src/main/resources/i18n/messages_en.properties` — Bản tiếng Anh của điều kiện, trạng thái và phản hồi vật phẩm.
- `src/main/resources/i18n/messages.properties` — Nhãn, điều kiện, trạng thái và lỗi vật phẩm bằng tiếng Việt.
- `src/test/java/com/minefield/adventure/AdventureTest.java` — Kiểm luật từng hiệu ứng, tầm nhìn, deadline, hoàn tác và Replay.
- `src/test/java/com/minefield/view/DesktopTest.java` — Kiểm Swing, cả sáu nút, trang bị, lưu và phát lại qua nhiều JVM.


## 8A.2a · Nền tảng tiêu hao Adventure

Đã đối chiếu 92 file, V004 và API Adventure hiện tại. Tái sử dụng item_usage_logs, game_moves, saved_games và user_inventory. Engine v2 ghi UUID, hiệu ứng và số lượt hỗ trợ khi có vật phẩm. Archive chưa dùng vật phẩm vẫn dùng v1. Mốc Engine, giao dịch theo revision và Replay đạt 73/73 ca liên quan. Ca lỗi ghi Snapshot đã đối chiếu HP RAM, journal, số lượng và item_usage_logs sau rollback. Đã kiểm Swing, ván thua độc lập và hai phiên tranh bình cuối. Maven AdventureItemTest cùng ca DesktopTest mới đạt 6/6. Swing đã xác minh HP, số bình, Pause/Resume, Save/Load và Replay. Log phiên trước cho thấy clean test 113/113 và Eclipse/m2e thành công. Clean package dừng ở ca Robot mở lại Adventure, thông báo con bị lỗi giải mã trên Windows. Đã đặt UTF-8 cho JVM con và chờ hàng đợi AWT giữa các lần gửi phím. Bản sao 8A.2a sau sửa đạt 7/7 khi chạy AdventureItemTest, ca nút hồi phục và ca mở ván hai JVM. Đã sang 8A.2b, dùng chung transaction và chuyển archive sang v3 khi xuất hiện hiệu ứng mới.

### Mốc 8A.2b · Engine và trang bị

Đã nối sáu vật phẩm vào cùng quy trình tiêu hao. Snapshot v3 lưu khiên, ô xác nhận mìn và thời gian cộng. Hoàn tác khôi phục hành động di chuyển/cờ liền trước. Slot trang phục/chủ đề dùng bảng user_inventory và giao diện phản ánh lựa chọn theo tài khoản. Kiểm Engine, tiêu hao và trang bị đạt 70/70. Ca tranh bình cuối, dừng JVM ở hai phía COMMIT, sáu nút Swing và hai món trang trí đạt 13/13 trong lượt kiểm liên quan. Hồi quy và đóng gói được ghi ở mục bàn giao hiện hành.

## Bàn giao 8A.1 · 0.4.1-SNAPSHOT

Đã triển khai Gold từ kết quả hợp lệ, tám vật phẩm, mua theo UUID, kho và lịch sử riêng theo tài khoản. V004 giữ 23 bảng và dùng cờ phiên mới để xét thưởng. Lần thắng Adventure đầu với ba sao nhận 140 Gold. Thắng lại chỉ cộng cho số sao mới. [Luật kinh tế](docs/game-design.md#gold-và-cửa-hàng-8a1).

Hai lượt Maven clean test và clean package đạt 106/106, 0 lỗi, 0 bỏ qua. Eclipse/m2e import và full build tạo ShopPanel.class. Ca Swing dùng Gold từ ván Adventure, mua một bình giá 100, kiểm Gold còn 40 trong Shop và hồ sơ, kiểm kho/lịch sử, rồi xác nhận khách không thấy Shop. [Lệnh, lỗi và cách kiểm tra](docs/test-results.md).

Bản thử Java 17 tại `target/shop-8a1/minefield-adventure.jar`. Dùng lib cùng thư mục và dữ liệu thử riêng theo README. Trong Eclipse, chọn JavaSE-17, Import Existing Maven Projects, Maven Update Project rồi chạy com.minefield.Main. Bản Windows 0.4.0 tiếp tục dùng ở target/app-image. [Hướng dẫn chạy](README.md#2-cài-đặt-khởi-động-và-đóng-gói).

**Điểm tiếp tục 8A.2** là dùng vật phẩm và trang bị trong Adventure. Bắt đầu từ ItemRequest, effect_json, revision, trừ kho có điều kiện, item_usage_logs và snapshot trong cùng giao dịch. Kiểm replay/undo giữ trạng thái đã tiêu hao. Hiệu ứng, trang bị, XP và thành tích nằm ở những mốc kế tiếp. [Hợp đồng tiêu hao](docs/database-design.md#hợp-đồng-tiêu-hao-cho-8a2).

### 5 file mới

- `src/main/java/com/minefield/dao/EconomyDao.java` — Truy vấn số dư, danh mục và ledger theo chủ, thực thi debit, cập nhật kho và grant dưới cùng khóa ghi.
- `src/main/java/com/minefield/service/ShopService.java` — Kiểm quyền, báo giá, số lượng và UUID khi mua. Tính Gold từ ván thắng đủ điều kiện.
- `src/main/java/com/minefield/view/ShopPanel.java` — Card Swing song ngữ có icon, tìm kiếm, lọc, xem chi tiết, xác nhận, cập nhật kho và lịch sử.
- `src/main/resources/database/V004__shop.sql` — Nạp tám mã vật phẩm và giá, thêm cờ đủ điều kiện Gold theo phiên và chỉ mục lịch sử.
- `src/test/java/com/minefield/service/ShopServiceTest.java` — Kiểm giao dịch mua, retry, tranh số dư, phân quyền, thưởng, replay và nâng cấp V003 trên DB tạm.

### 24 file sửa

- `CHANGELOG.md` — Lịch sử phiên bản, V004 và phạm vi kinh tế 8A.1.
- `docs/adventure-engine.md` — Tài liệu kết quả Adventure và điểm tích hợp thưởng, tiêu hao, snapshot.
- `docs/architecture.md` — Ranh giới MVC, service/DAO, transaction mua và callback trên EDT.
- `docs/database-design.md` — Từ điển 23 bảng, V004, khóa sự kiện và hợp đồng tiêu hao nguyên tử.
- `docs/file-index.md` — Danh mục toàn bộ file thuộc workspace.
- `docs/game-design.md` — Nguồn Gold, mức thưởng, giá danh mục, điều kiện đủ và luật chơi lại.
- `docs/source-code-guide.md` — Package, chữ ký, trách nhiệm và sơ đồ tuần tự giao dịch Shop.
- `docs/test-plan.md` — Ma trận kiểm thử kinh tế và hồi quy.
- `docs/test-results.md` — Kết quả Gold, JUnit, Eclipse, Swing và bản thử JAR.
- `docs/user-guide.md` — Cách kiếm Gold, mua, kiểm kho, lịch sử và hồ sơ.
- `pom.xml` — Phiên thử 0.4.1-SNAPSHOT, Java 17, JUnit và classpath runtime trong JAR.
- `PROJECT_STATUS.md` — Mốc 8A.1, lệnh kiểm thử và điểm tiếp tục sang 8A.2.
- `README.md` — Hướng dẫn chạy bản thử 8A.1, luồng Gold và danh mục file có liên kết chuyên sâu.
- `src/main/java/com/minefield/dao/CampaignDao.java` — Đồng bộ catalog, ghi nhận chiến thắng một lần và đánh dấu phiên Adventure chính thức mới để xét Gold.
- `src/main/java/com/minefield/dao/GameDao.java` — Ánh xạ JDBC/JSON cho owner, revision, phân trang và đánh dấu phiên bàn mới đủ điều kiện xét Gold.
- `src/main/java/com/minefield/database/Database.java` — Khởi tạo kết nối có FK, khóa migration và áp dụng V001–V004 nguyên tử.
- `src/main/java/com/minefield/service/AccountService.java` — Cấp phiên, kiểm lock, bootstrap, xác thực và điều phối giao dịch chung của Shop và Game.
- `src/main/java/com/minefield/service/GameService.java` — Quản lý phiên và journal. Ghi thưởng Gold cùng kết quả và tiến trình, phục hồi archive theo chủ.
- `src/main/java/com/minefield/view/AccountPanel.java` — Biểu mẫu tài khoản và hồ sơ có Gold, tải lại profile bằng SwingWorker.
- `src/main/java/com/minefield/view/GameFrame.java` — Điều hướng CardLayout, đọc Gold, tích hợp Shop và chạy giao dịch ngoài EDT.
- `src/main/resources/i18n/messages_en.properties` — Nhãn tiếng Anh đồng bộ cho Adventure, Shop, Inventory và lịch sử Gold.
- `src/main/resources/i18n/messages.properties` — Nhãn tiếng Việt, briefing Adventure, tên vật phẩm, câu xác nhận mua và thông báo Gold.
- `src/test/java/com/minefield/database/DatabaseTest.java` — Kiểm schema V004, 23 bảng, migration đồng thời, rollback và ràng buộc SQLite.
- `src/test/java/com/minefield/view/DesktopTest.java` — Kiểm Swing, chuyển tiếp Adventure, hai JVM Save/Replay và luồng mua bằng Gold Adventure.


## 8A.1 · Gold và cửa hàng

Mốc dữ liệu đã đối chiếu 23 bảng V003. V004 nạp tám vật phẩm, tái sử dụng các bảng hiện có và đánh dấu phiên mới để xét Gold. Tiến trình cũ được giữ ở điều kiện thưởng trước nâng cấp. Đã chạy ShopServiceTest, DatabaseTest, CampaignTest và GameServiceTest trên DB tạm, đạt 26/26. Đã kiểm retry UUID, hai luồng mua, rollback, quyền tài khoản, nâng cấp V003 và thưởng Adventure/Daily. Mốc Swing đã kiểm cửa hàng dùng Gold Adventure thật, xác nhận mua, cập nhật túi đồ, ledger, hồ sơ và vào khách. Lần đầu test bắt nút Shop khi SwingWorker của hồ sơ còn chạy. Đợi card có nhãn chọn chế độ đã sửa điều kiện chờ. Bắt đầu mốc hồi quy toàn bộ và smoke JAR.

## Bàn giao bản Windows 0.4.0 · Hoàn thành 7B.2 · 0.4.0

Năm chương, 30 màn thật, 90 sao. Tất cả có đường thắng an toàn và đường ba sao được Engine chứng thực. Có 20 chứng cứ thắng bằng quan sát. Màn 13, 15, 17, 24–30 còn INCONCLUSIVE cấp 4. Cả hai màn thử 13/25 giữ nguyên layout v1. Bản đồ, Save/Load, Replay và SQLite V003 đã kiểm qua tài khoản và desktop. [30 tên, cân bằng và kết quả theo màn](docs/level-design.md).

**Mốc F.** Maven clean test và clean package đạt 96/96 ở mỗi lượt, 0 lỗi, 0 bỏ qua. Eclipse/m2e full build thành công. Runtime app-image và launcher thật đã kiểm. JAR ở `target/minefield-adventure.jar`, thư viện tại `target/lib`, EXE tại `target/app-image/MinefieldAdventure/MinefieldAdventure.exe`. Thư mục cùng cấp `MinefieldAdventure-0.3.0` giữ bản trước. Có 87 file khớp README và docs/file-index. [Lệnh, môi trường, lỗi công cụ và giới hạn phép thử](docs/test-results.md).

**Điểm tiếp tục là 8A.** Bắt đầu với Shop, Inventory, Gold và transaction tiêu hao/trang bị. Dùng kết quả phiên, khóa UUID, lần thắng đầu, sao tăng và hiệu ứng TREASURE đã ghi. Chỉ trả thưởng khi triển khai luật và kiểm soát tính duy nhất ở tầng Service. 0.4.0 chưa thực hiện nghiệp vụ kinh tế. Hướng dẫn cho thành viên dùng Eclipse nằm trong [hướng dẫn phát triển](docs/development-guide.md).

### File mới trong 7B.2

- `docs/level-design.md` — Tên VI/EN, sơ đồ cân bằng qua từng trường dữ liệu, lý do thiết kế và báo cáo Validator/Engine riêng cho từng màn.
- `docs/campaign.png` — Ảnh cửa sổ Swing thực của tài khoản kiểm thử sau khi hoàn thành cả 30 màn.
- `docs/caldera.png` — Ảnh Swing thực tại sân giữa của màn 30, trước khi di chuyển.
- `src/main/resources/database/V003__official_campaign.sql` — Tách khóa kỷ lục trial và thêm edition và JSON biên nhận vào phiên, giữ nguyên 23 bảng.

### File đã sửa trong 7B.2

- `CHANGELOG.md` — Lịch sử phát hành 0.4.0, chính sách giữ tiến trình thử và thay đổi giao diện.
- `PROJECT_STATUS.md` — Bàn giao mốc A–F, kết quả nghiệm thu, hiện vật và điểm tiếp tục của nhóm.
- `README.md` — Hướng dẫn chạy 0.4.0, mục lục kỹ thuật, cây thư mục và bảng tra các file được quản lý.
- `THIRD_PARTY_NOTICES.md` — Phạm vi giấy phép sáu JAR, runtime, 25 layout mới và ảnh chụp Swing của dự án.
- `docs/adventure-engine.md` — Luật Adventure v1, vòng đời giao dịch Campaign, biên nhận chiến thắng và journal.
- `docs/algorithms.md` — BFS mặt nạ nhiệm vụ, chứng cứ ba sao đồng thời và bộ chọn bước từ quan sát.
- `docs/architecture.md` — Ranh giới Swing/Engine/Service/DAO, hàng đợi I/O và giao diện sự kiện cho 8A.
- `docs/database-design.md` — Từ điển SQLite, migration V003, quyền với bản lưu cũ và khóa ghi nhận kết quả.
- `docs/development-guide.md` — Mười lăm bước tạo, sửa, version và kiểm thử layout, xác minh codec cũ trong Eclipse/Maven.
- `docs/file-index.md` — Danh mục nguồn, tài liệu, ảnh chụp và tài nguyên đối chiếu bằng Git.
- `docs/game-design.md` — Luật bảy chế độ, tiến trình năm chương và tiêu chí sao của chiến dịch chính thức.
- `docs/source-code-guide.md` — Chữ ký, trách nhiệm, đầu vào, đầu ra, lỗi và lớp gọi trong luồng Campaign.
- `docs/test-plan.md` — Ma trận kiểm chứng dữ liệu, quyền, migration, replay, Swing và phân phối.
- `docs/test-results.md` — Biên bản Maven/Eclipse/Swing, fixture các bản cũ và kiểm thử app-image.
- `docs/user-guide.md` — Điều khiển Adventure, đọc bản đồ/HP/mục tiêu, lưu ván và xem kỷ lục qua ảnh thật.
- `pom.xml` — Phiên bản Maven 0.4.0, Java 17, classpath và thư viện đi kèm JAR.
- `scripts/package-windows.ps1` — Dựng app-image Windows 0.4.0 từ JAR, lib, runtime và giấy phép, bảo vệ thư mục phát hành sẵn có.
- `src/main/java/com/minefield/adventure/Campaign.java` — Nạp manifest đủ 30, kiểm slot/chương/khóa, tính sao và định nghĩa Completion cho UUID phiên.
- `src/main/java/com/minefield/adventure/LevelValidator.java` — BFS vật lý/nhiệm vụ, threeStars cho cùng đường thắng, kiểm chứng bước quan sát có hủy và ngân sách.
- `src/main/java/com/minefield/dao/AdventureDao.java` — Đọc edition và liên kết màn kèm archive, ghi snapshot và journal với revision theo tài khoản.
- `src/main/java/com/minefield/dao/CampaignDao.java` — Đồng bộ bản chiếu catalog, kiểm quyền và ghi kỷ lục, biên nhận, mở màn kế trong transaction của Service.
- `src/main/java/com/minefield/database/Database.java` — Khởi tạo kết nối có FK, khóa migration và áp dụng V001–V003 nguyên tử.
- `src/main/java/com/minefield/service/GameService.java` — start/load/replay theo chủ và quyền, writer trả biên nhận sau commit, đối chiếu journal.
- `src/main/java/com/minefield/view/AdventurePanel.java` — Nhận phím/cờ, hiển thị đồng hồ, lượt, cửa, kỷ lục cũ/mới và hành động sau khi thắng.
- `src/main/java/com/minefield/view/CampaignPanel.java` — Chọn năm chương × sáu màn, đọc mục tiêu, cơ chế, trạng thái và tiến trình từ Progress.
- `src/main/java/com/minefield/view/GameFrame.java` — Điều hướng CardLayout, validation worker, dùng I/O tuần tự khi chọn màn kế sau chiến thắng.
- `src/main/resources/adventure/campaign.json` — 30 cặp slot/key liên tiếp ánh xạ đúng một layout và thứ tự mở khóa.
- `src/main/resources/adventure/levels.json` — 30 layout ASCII v1 cùng spawn, mìn, cửa/chìa, mục tiêu, phần thưởng cấu hình, hạn và ngưỡng sao.
- `src/main/resources/i18n/messages.properties` — Nhãn và mô tả tiếng Việt cho 30 màn, tầm nhìn, độ khó, cảnh báo, kỷ lục và hoàn thành.
- `src/main/resources/i18n/messages_en.properties` — Bản tiếng Anh tương ứng cho map, briefing, gameplay và thông báo hoàn thành.
- `src/test/java/com/minefield/adventure/AdventureTest.java` — Kiểm bốn cấp, đường ba sao và replay an toàn cho đủ 30 màn, gồm ca hủy và sai cấu trúc.
- `src/test/java/com/minefield/database/DatabaseTest.java` — Kiểm schema V003, 23 bảng, migration đồng thời, lỗi giữa chừng và ràng buộc SQLite.
- `src/test/java/com/minefield/service/CampaignTest.java` — Kiểm 1–30, 90 sao, từng snapshot, V001/V002, rollback, cờ/mìn/sương/giờ và quyền hai tài khoản.
- `src/test/java/com/minefield/view/DesktopTest.java` — Đi qua 30 màn trong Swing, kiểm mở khóa, chuyển màn trực tiếp, tiếp tục trong JVM mới và ảnh thật.


## 7B.2 · Mốc A

Đã đối chiếu năm bản đồ, manifest, schema, báo cáo 68 JUnit và EXE 0.3.0. Giữ nguyên năm layout v1. Thiết kế sáu màn mỗi chương theo thứ tự học clue, cửa/chìa, ngân sách lượt, sương, rồi phối hợp ba cửa ở màn cuối. Tiến trình thử lưu riêng, ván cũ dùng layout nhúng. Tiêu chí kiểm là BFS an toàn, chuỗi thắng và ba sao bằng Engine cùng kiểm chứng quan sát độc lập. Build bằng Maven 3.9.9 và JDK 17.0.5 riêng tiến trình.

### Mốc B · Nội dung, 5 × 6

Đã bổ sung 25 layout, chạy Maven offline `-Dtest=AdventureTest test` đạt 45/45. Từng chương đã có đường thắng và đường ba sao phát lại thành công bằng Engine ở nhịp một giây mỗi bước. Đường tối thiểu màn cuối là 44 lượt, ba sao là 50 lượt. Màn 13 hết lượt khi adapter thăm ô gần nhất, màn 25 dừng tại clue đầu. Mốc tiếp theo tích hợp quyền và kiểm lại adapter mục tiêu.

### Mốc C và D · Campaign, SQLite và kiểm chứng

Đã chạy `-Dtest=AdventureTest,CampaignTest,GameServiceTest,DatabaseTest test` đạt 61/61. Tài khoản mới chơi qua 30 màn, lưu giữa đường và phát lại từng phiên, đạt 90 sao. V003 lưu riêng kết quả thử nghiệm và biên nhận UUID của chiến thắng chính thức. Adapter ưu tiên mục tiêu nhìn thấy đã chứng nhận thêm màn 14, 16 và 18. Màn 13 vẫn hết lượt theo chiến lược tham lam, màn 25 thiếu chứng cứ ngay từ đầu. Cả hai giữ nguyên layout v1. Tiếp theo kiểm giao diện thật, fixture V002 và gói Windows.

### Mốc E · Swing và tương thích

CampaignTest và hai ca GUI Adventure đạt 8/8 trên DB tạm. Test Swing đăng nhập, chọn màn trong năm chương, thực hiện chuỗi thắng cho cả 30 màn, kiểm thông báo cuối và tiến trình 30/30. Hai JVM riêng kiểm lưu/tải/phát lại. Fixture V002 được gây lỗi migration trước khi nâng cấp lại thành công, kiểm đủ 5 dòng kỷ lục cũ và quyền tải màn 7. Bắt đầu mốc F bằng clean test và clean package trong bản sao nguồn riêng, sau đó kiểm JAR/EXE, Eclipse và danh mục.

## Bàn giao lịch sử 7B.1 — Campaign, 0.3.1-SNAPSHOT

Đã hoàn tất bản đồ năm chương, tuyến thử 1–7–13–19–25, mở khóa/ba sao và kỷ lục riêng của người chơi. V002 giữ 23 bảng và đọc được ván Adventure 0.3.0. Tiếp theo là **7B.2**: bổ sung layout và manifest đủ 30 vị trí, cân bằng, kiểm chứng từng màn, hoàn thiện giao diện, hồi quy và đóng gói bản mới. Hai chương Sa mạc, Dung nham chưa có chứng cứ suy luận hoàn chỉnh.

**Sáu file mới**

- `src/main/java/com/minefield/adventure/Campaign.java`
- `src/main/java/com/minefield/dao/CampaignDao.java`
- `src/main/java/com/minefield/view/CampaignPanel.java`
- `src/main/resources/adventure/campaign.json`
- `src/main/resources/database/V002__campaign.sql`
- `src/test/java/com/minefield/service/CampaignTest.java`

**File sửa** gồm Database.java, GameService.java, AdventureDao.java, GameFrame.java, AdventurePanel.java, hai bundle messages, DatabaseTest.java, GameServiceTest.java, DesktopTest.java, pom.xml và scripts/package-windows.ps1. Tài liệu gồm README, PROJECT_STATUS, CHANGELOG, docs/file-index, source-code-guide, adventure-engine, architecture, database-design, game-design, user-guide, test-plan và test-results. [API và vai trò từng file](docs/source-code-guide.md#campaign-7b1).

Đã chạy mvn clean test và mvn clean package ở bản sao nguồn để giữ app-image ổn định. Cả hai đạt 68/68. JAR thử và lib tại target/campaign-7b1; chạy bằng Java 17 với thư mục dữ liệu riêng theo README. Eclipse/m2e full build trong workspace tạm đã tạo CampaignPanel.class. [Bằng chứng kiểm thử](docs/test-results.md).

## Bản 0.3.0 — giai đoạn 7A, ngày 25/11/2026

Mốc A chốt định dạng màn v1. Mốc B gồm nhân vật, bản đồ, mục tiêu và thời gian. Mốc C có validator cấp 1–4, giới hạn tài nguyên và tín hiệu hủy. Mốc D lưu/đọc journal dưới quyền tài khoản trên schema V001. Mốc E có năm màn chơi được bằng Swing song ngữ. Mốc F kiểm bằng JUnit, Maven, Eclipse và bản Windows. [Luật và chuỗi gọi](docs/adventure-engine.md) · [Biên bản kiểm chứng](docs/test-results.md).

**File mới (10)**

- `docs/adventure-engine.md`
- `docs/adventure.png`
- `src/main/java/com/minefield/adventure/AdventureLevel.java`
- `src/main/java/com/minefield/adventure/AdventureMap.java`
- `src/main/java/com/minefield/adventure/AdventureEngine.java`
- `src/main/java/com/minefield/adventure/LevelValidator.java`
- `src/main/java/com/minefield/dao/AdventureDao.java`
- `src/main/java/com/minefield/view/AdventurePanel.java`
- `src/main/resources/adventure/levels.json`
- `src/test/java/com/minefield/adventure/AdventureTest.java`

**File có sẵn được sửa**

- Tầng game và dữ liệu gồm `src/main/java/com/minefield/engine/GameMode.java`, `src/main/java/com/minefield/engine/GameRun.java`, `src/main/java/com/minefield/dao/GameDao.java` và `src/main/java/com/minefield/service/GameService.java`.
- Điều hướng, thư viện và ngôn ngữ gồm `src/main/java/com/minefield/view/GameFrame.java`, `src/main/java/com/minefield/view/LibraryPanel.java`, `src/main/resources/i18n/messages.properties` và `src/main/resources/i18n/messages_en.properties`.
- Tích hợp và đóng gói gồm `src/test/java/com/minefield/service/GameServiceTest.java`, `src/test/java/com/minefield/view/DesktopTest.java`, `pom.xml`, `scripts/package-windows.ps1` và `THIRD_PARTY_NOTICES.md`.
- Bàn giao và thiết kế gồm `README.md`, `PROJECT_STATUS.md`, `CHANGELOG.md`, `docs/file-index.md`, `docs/source-code-guide.md`, `docs/architecture.md`, `docs/game-design.md`, `docs/algorithms.md`, `docs/database-design.md`, `docs/user-guide.md`, `docs/development-guide.md`, `docs/test-plan.md` và `docs/test-results.md`.

Trong Eclipse, chọn Java 17 → Import → Existing Maven Projects → thư mục gốc → chạy com.minefield.Main. CLI dùng JAVA_HOME của Eclipse trong tiến trình và Maven 3.9.9 từ cache tạm. Bản chạy gồm `target/minefield-adventure.jar` cùng `target/lib`, hoặc cả thư mục `target/app-image/MinefieldAdventure`.

**Điểm tiếp tục** là 7B. Mở rộng catalog từ năm màn thử thành 30 màn (sáu màn/chương), xây bản đồ thế giới, trạng thái mở khóa và lưu bestStars. Chạy chứng cứ vật lý cho mỗi màn và chỉ công nhận No Guess khi cấp 4 thực sự tìm được lời giải quan sát. Sa mạc và Dung nham hiện còn INCONCLUSIVE ở cấp 4. Vật phẩm, Gold/XP và kinh tế thuộc giai đoạn 8.

## Giai đoạn 7A — mốc A

Đã đối chiếu 67 file, schema V001 và sáu chế độ của bản 0.2.0. Giai đoạn 7A dùng JSON classpath làm nguồn màn, layout nhúng trong nhật ký và snapshot. Dùng lại quyền tài khoản, giao dịch và thư viện ván. Mốc kế tiếp là luật di chuyển, vật thể và mục tiêu.

**Bàn giao lịch sử 0.2.0 ngày 25/11/2026. Giai đoạn 5 và 6 đã hoàn thành. Điểm tiếp tục là giai đoạn 7 — Adventure Mode, 5 chương × 6 màn.**

Khảo sát ban đầu ngày 25/11/2026. Đọc AGENTS.md và MASTER_PROMPT.md trước khi sửa. Workspace đầu phiên chỉ có MASTER_PROMPT.md, chưa có Git, Java mặc định 15.0.1, Git 2.54.0.windows.1. Eclipse 2022-12 có m2e 2.0.5 và bộ Java 17.0.5 gồm javac/jpackage. Maven 3.9.9 giải nén trong thư mục tạm, chạy riêng với JAVA_HOME của Java 17.

## Giai đoạn 1 — khảo sát và thiết kế

Đã kiểm tra 6 repository bắt buộc và các ví dụ bổ sung, đối chiếu 4 sản phẩm, thiết kế yêu cầu R01–R12, UC01–UC15, luật cho đủ 7 chế độ, 5 chương Adventure, ranh giới MVC, ERD và từ điển dữ liệu 23 bảng, kế hoạch T01–T12. Các quyết định về mật độ, ngân sách, XP và sao nằm trong game-design.md. Chưa chạy các game tham khảo. Danh mục file và chức năng từng tài liệu nằm trong README.md. Giai đoạn phân tích chưa có mã Java để biên dịch. Môi trường đã chạy java/javac/mvn/jpackage -version. Không có remote GitHub do người dùng cung cấp.

## Giai đoạn 2 — nền tảng đã chạy

Mục tiêu là build một dự án desktop Java 17 trên Eclipse và tạo dữ liệu khi chạy lần đầu. Đã khởi tạo repo Git nhánh main, pom.xml, Main, Database, DifficultyDao, migration V001, tài nguyên i18n, .gitignore và các script Windows. Migration tạo đủ 23 bảng, seed 7 mã mode và 4 preset, kiểm tra version dưới khóa ghi. Test kiểm DB tạm mới, mở lại giữ nguyên dữ liệu, trùng tên, FK, rollback khi đã tạo một phần schema, version tương lai và hai lần chạy đồng thời. Đã import bản sao nguồn bằng API m2e trên Eclipse 2022-12, full build tạo Main.class và có cả Maven nature lẫn Java nature.

## Giai đoạn 3 — luật Classic/Custom đã chạy

BoardConfig và Board thực hiện sinh bàn có seed, bảo vệ lượt đầu, tính clue, BFS, cờ/nghi vấn/chord, pause, thời gian, tiến độ, thắng/thua và tạo lại bàn. GameController nhận lệnh của view. BoardTest so luật với oracle độc lập trên 36 seed, bàn 2×2 dày mìn và 60×60 thưa mìn. Không đổi schema ở giai đoạn này. Tích hợp đầu tiên đạt 11 ca JUnit (7 engine, 4 DB), clean package thành công. Cơ chế lưu bàn bền, Undo của Custom và BXH Classic còn thuộc các giai đoạn sau.

## Giai đoạn 4 — mốc chạy được của phiên này

Một GameFrame dùng CardLayout, AccountPanel cho đăng ký/đăng nhập/bootstrap/guest/hồ sơ, BoardCanvas nhận chuột và phím, scroll/zoom, pause và hiển thị kết quả. AccountService, AccountDao và Passwords xác minh quyền khi thao tác với hồ sơ, khóa tài khoản/thu hồi session, băm PBKDF2 và cập nhật tên, avatar, mật khẩu. Có thể chọn tiếng Việt hoặc tiếng Anh khi khởi động. Tài khoản và hồ sơ đã dùng DB thật qua JDBC. Cả hai loại người chơi hiện chơi bàn trong RAM; giao diện quản trị nội dung chưa triển khai. Vai trò ADMIN hiện được tạo và xác thực, dashboard và các thao tác quản trị là giai đoạn 9.

### Kiểm chứng cuối phiên

| Việc đã chạy | Kết quả |
|---|---|
| mvn clean test và mvn clean package với Java 17.0.5, Maven 3.9.9 | 18 test đạt, 0 lỗi, 0 bỏ qua. Có 3 ca chạy cửa sổ Swing thật. |
| Eclipse m2e importProjects + Eclipse full build, workspace tạm | M2E_IMPORT_OK, một project và Main.class; lần cuối không còn problem marker được in. Không sửa workspace Eclipse cá nhân. |
| scripts/build.ps1, scripts/run.ps1 --check hai lần ngoài thư mục dự án | JAR và lib hoạt động; SQLite mở lại được, trả đúng bốn preset. |
| scripts/package-windows.ps1, EXE --check và mở/đóng cửa sổ thật | app-image dùng runtime 17.0.5+8, tạo DB riêng và mở được Minefield Adventure trên máy Windows 11 hiện tại. |
| scripts/check-file-index.ps1 | 49 file đối chiếu khớp cả README và docs/file-index. Kiểm thêm 23 bảng/131 khai báo cột hoặc ràng buộc, 62 khóa i18n và liên kết tài liệu nội bộ. |

Ảnh thật của Custom seed 42 ở docs/gameplay.png. Báo cáo lỗi và danh sách ca chi tiết ở docs/test-results.md. Hướng dẫn chạy thử Eclipse ở docs/eclipse-guide.md; quy trình tương tác từng màn ở docs/user-guide.md. Tệp nguồn ban đầu MASTER_PROMPT.md được giữ nguyên. Các file mới và mục đích từng file có trong bảng 49 dòng ở README (48 file mới, một đặc tả có sẵn). Các tài liệu dùng chung README, STATUS, CHANGELOG, nguồn tham khảo, thiết kế DB, hướng dẫn và kết quả test được cập nhật khi tích hợp. Không tạo remote, commit hay push.

### Môi trường để phiên sau chạy lại

Trên máy này java mặc định là 15; các phép thử dùng bộ JDK kèm Eclipse 2022-12 và Maven ở %TEMP%/minefield-tooling/apache-maven-3.9.9. Cache Maven của lần thử nằm ở %TEMP%/minefield-tooling/repository. JAVA_HOME/PATH của hệ thống không bị thay đổi. Git đã thêm **riêng thư mục dự án** vào safe.directory của tài khoản hiện tại vì .git được tạo dưới danh tính sandbox. Windows chặn script cục bộ theo mặc định; đã chạy bằng powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File với hiệu lực ở tiến trình con. Bản người dùng có thể chạy trực tiếp tại target/app-image/MinefieldAdventure/MinefieldAdventure.exe.

## Bàn giao lịch sử sau giai đoạn 4

1. Thêm biểu diễn command và snapshot version 1 cho Board. Lưu layout thực, ô mở/cờ, seed/ô đầu, elapsed, trạng thái và eligibility. Tạo fixture tiền nâng cấp và kiểm tra snapshot round-trip.
2. Dùng game_sessions, game_moves và saved_games qua Service/DAO. Bắt đầu với ván Classic của tài khoản, chơi vài nước rồi đóng ứng dụng, mở lại và đối chiếu trạng thái. Kiểm tra owner/lock ở cùng transaction. Khách vẫn chỉ lưu RAM.
3. Triển khai lịch sử, replay đọc riêng, undo/redo có giới hạn và các ràng buộc §12/26. Test branch redo, sticky eligibility, bàn đã biết, restore sau lỗi và replay không phát thưởng. Hoàn tất thống kê/hạng dựa dữ liệu thật ở giai đoạn 9.

| Giai đoạn còn lại | Phạm vi đã thiết kế, chưa bàn giao chức năng |
|---|---|
| 6 | Basic/subset/CSP/xác suất, sinh No Guess có kiểm chứng, Time Attack, Daily và Training. |
| 7 | Adventure Engine, vật thể/nhân vật, 5 chương, đủ 30 màn và validator xác minh từng màn. |
| 8 | Shop/Inventory, tiêu hao/trang bị, thưởng, Gold/XP, 50 cấp có tiến trình, 30 thành tích và nhiệm vụ ngày/tuần. Mới có schema và hiển thị số dư/cấp hiện tại. |
| 9 | Lịch sử lọc/phân trang, thống kê/biểu đồ, BXH, dashboard, audit, CSV, backup/restore và quản trị dữ liệu. |
| 10 | Hoàn thiện đồ họa, animation/âm thanh, settings/theme/i18n theo người dùng, kiểm thử toàn hệ thống và phân phối bản cuối. App-image hiện tại là bản dùng thử của mốc này. |

Chưa xác minh trải nghiệm chơi dài trên các máy Windows khác hoặc Windows sạch, cài đặt bằng MSI, toàn bộ độ phân giải và màn hình cho các chức năng tương lai. Chưa nghiệm thu sản phẩm cuối theo §30.

## Giai đoạn 5 — lưu trữ và lịch sử

GameFrame.begin gắn mỗi ván với một UUID và một GameService.Writer cho tài khoản. GameController.command gọi GameRun.execute. Sau lệnh có hiệu lực, changed chụp Archive, đưa persist vào hàng đợi SQLite tuần tự ngoài EDT. Cùng luồng đó phục vụ nút Lưu, về trang chủ và lưu trước đóng cửa sổ. Writer giữ revision cùng số lệnh đã commit. GameDao.write chỉ nối phần log mới, cập nhật metadata, eligibility và bản lưu trong cùng BEGIN IMMEDIATE. Hai cửa sổ cùng mở một ván sẽ phát hiện revision cũ. Khách dùng RAM, replay không gọi writer. Chưa triển khai trao thưởng.

Board.Snapshot v1 chứa cấu hình, seed, ô đầu, bitset layout mã Base64, mặt từng ô, flags, ô nổ, trạng thái và elapsedMs. Board.restore tính lại clue/bộ đếm và kiểm tra bất biến. Lần OPEN sinh layout lưu cả ảnh thật của lần mở đầu trong Move. GameRun.restore kiểm từng lệnh trên đồng hồ ảo, dựng lại hai stack và đối chiếu ảnh cuối trước khi tạo board sống. Khi thay đổi codec cần hỗ trợ đọc v1 và giữ layout thực tế. Schema vẫn user_version=1; cơ sở dữ liệu tài khoản hiện hữu không phải chuyển đổi.

GameFrame.library → LibraryPanel.fetch → GameService.list → GameDao.list lọc theo chủ tài khoản, mode, trạng thái và chuỗi tìm kiếm; mỗi trang 20 dòng. Chi tiết hiển thị kích thước, số mìn, thời gian, kết quả, mã ván và điều kiện hạng. Xóa bản lưu là một giao dịch kết thúc bỏ cuộc, vẫn giữ log và lịch sử. GameService.replay đọc Archive; LibraryPanel.playback dùng GameRun.Replay.seek, JSlider và Timer theo khoảng cách thời gian tương đối. Mở lại cùng bàn tạo UUID mới với lý do KNOWN_BOARD.

Mốc giai đoạn 5 đạt 25/25 JUnit gồm ca khởi động lại hai cửa sổ với cùng DB. Tại mốc này đã chuyển sang tích hợp Solver và bốn chế độ bên dưới.

## Bàn giao 0.2.0 — giai đoạn 6

Đã tích hợp Basic/Subset/CSP, xác suất, Auto Solver, No Guess có kiểm chứng, Time Attack, Daily và Training. Sáu chế độ truy cập qua GameFrame. Chi tiết API, lớp và các luồng gọi từ giao diện tới dữ liệu nằm trong [hướng dẫn mã nguồn](docs/source-code-guide.md) và [use case](docs/use-cases.md). Mẫu snapshot/command giữ version 1, schema vẫn là V001 với 23 bảng. Gson 2.11.0 và phụ thuộc annotation được đóng gói trong app/lib. Các giới hạn No Guess, ngân sách Solver, thời lượng thi và múi giờ Daily nằm trong [luật chơi](docs/game-design.md).

**File mới trong hai giai đoạn (18)**

- `docs/session-history.png`
- `docs/session-replay.png`
- `docs/training-analysis.png`
- `licenses/Apache-2.0.txt`
- `src/main/java/com/minefield/dao/GameDao.java`
- `src/main/java/com/minefield/engine/GameMode.java`
- `src/main/java/com/minefield/engine/GameRun.java`
- `src/main/java/com/minefield/engine/modes/Challenges.java`
- `src/main/java/com/minefield/engine/solver/ModelCounter.java`
- `src/main/java/com/minefield/engine/solver/Observation.java`
- `src/main/java/com/minefield/engine/solver/Solver.java`
- `src/main/java/com/minefield/service/GameService.java`
- `src/main/java/com/minefield/view/LibraryPanel.java`
- `src/main/java/com/minefield/view/SolverPanel.java`
- `src/test/java/com/minefield/engine/ChallengesTest.java`
- `src/test/java/com/minefield/engine/GameRunTest.java`
- `src/test/java/com/minefield/engine/solver/SolverTest.java`
- `src/test/java/com/minefield/service/GameServiceTest.java`

**File có sẵn được chỉnh sửa (27)**

- `README.md`
- `PROJECT_STATUS.md`
- `CHANGELOG.md`
- `THIRD_PARTY_NOTICES.md`
- `pom.xml`
- `scripts/package-windows.ps1`
- `docs/algorithms.md`
- `docs/architecture.md`
- `docs/database-design.md`
- `docs/development-guide.md`
- `docs/file-index.md`
- `docs/game-design.md`
- `docs/requirements.md`
- `docs/source-code-guide.md`
- `docs/test-plan.md`
- `docs/test-results.md`
- `docs/use-cases.md`
- `docs/user-guide.md`
- `src/main/java/com/minefield/controller/GameController.java`
- `src/main/java/com/minefield/engine/Board.java`
- `src/main/java/com/minefield/service/AccountService.java`
- `src/main/java/com/minefield/view/AccountPanel.java`
- `src/main/java/com/minefield/view/BoardCanvas.java`
- `src/main/java/com/minefield/view/GameFrame.java`
- `src/main/resources/i18n/messages.properties`
- `src/main/resources/i18n/messages_en.properties`
- `src/test/java/com/minefield/view/DesktopTest.java`

Mục đích của từng file ở [danh mục](docs/file-index.md). Kết quả JUnit qua các mốc là 18/18 → 25/25 → 40/40. Maven clean test và clean package tạo JAR, jpackage tạo app-image Windows. Eclipse 2022-12/m2e import và full build với Java 17.0.5. Sáu kịch bản desktop thực bao gồm tiếp tục ván trong hai JVM riêng. [Lệnh và kết quả theo môi trường](docs/test-results.md).

- Mở `D:\MinefieldAdventure\target\app-image\MinefieldAdventure\MinefieldAdventure.exe`. Khi sao chép mang theo cả thư mục MinefieldAdventure. JAR ở `D:\MinefieldAdventure\target\minefield-adventure.jar`, đi kèm lib.
- Eclipse chọn JDK 17, Import → Maven → Existing Maven Projects, chọn thư mục gốc, chạy com.minefield.Main. Máy hiện tại có Java 15 trên PATH mặc định; xem [thiết lập Eclipse](docs/eclipse-guide.md).
- Giới hạn kiểm chứng gồm một máy Windows, DB thử độc lập, seed và kích thước được lấy mẫu. Đồng hồ máy ảnh hưởng ngày Daily. Bản này chưa triển khai nội dung giai đoạn 7–10.
- **Phiên kế tiếp:** đọc §9.7 và §10 của đặc tả. Bắt đầu bằng định dạng dữ liệu màn, trạng thái nhân vật/chìa khóa/cửa/mục tiêu và validator tìm đường. Sau đó kiểm từng màn trong 5 chương, tổng cộng 30 màn, trước khi tích hợp tiến trình và thưởng.

### Mốc B và C — engine và validator

AdventureLevel, AdventureMap, AdventureEngine, LevelValidator, levels.json và AdventureTest đã chạy với Java 17. Lệnh Maven offline `-Dtest=AdventureTest test` đạt 20/20 sau khi mở thông hành lang dung nham bị tách khỏi chìa. BFS tìm được lời giải an toàn cho cả năm màn (6, 15, 14, 10, 14 bước). Chứng cứ quan sát đạt cho rừng, mỏ và băng. Điểm tích hợp kế tiếp là ghi journal vào V001 và đưa phiên vào CardLayout.

### Mốc D và E — tích hợp tài khoản và desktop

Đã nối AdventureDao vào GameService/LibraryPanel, thêm AdventurePanel và tích hợp chọn màn qua GameFrame. Test GameServiceTest đạt 7/7 trên schema V001, gồm hai ca mới về rollback, owner/lock, revision, replay và dữ liệu Classic. DesktopTest#adventureSurvivesClosingAndReplaysInFreshDesktop đã đạt trong hai JVM với bàn phím thật, SQLite tạm, tiếp tục và phát lại. Đã sửa xung đột import Action và điều kiện chờ màn chọn ở ca GUI. Mốc kế tiếp là hồi quy, kiểm tra Eclipse và đóng gói 0.3.0.

### Nghiệm thu mốc F — 0.3.0

`mvn clean test` và `mvn clean package` đều đạt 64/64 (0 lỗi, 0 bỏ qua). `scripts/package-windows.ps1` đã build lại EXE. Đã chạy cửa sổ của launcher, năm màn và hai JVM dùng bản đóng gói, đọc lại fixture 0.2.0 và so hash JAR/lib. Eclipse m2e import/full build sạch marker trên bản sao nguồn. `scripts/check-file-index.ps1` khớp 77 file. Chi tiết môi trường, giới hạn, sự cố dò PID và kết quả từng màn ở [báo cáo](docs/test-results.md). Mốc A–F của 7A đã bàn giao; tiếp tục từ 7B theo bảng đầu file.

## 7B.1 — mốc model và SQLite

Campaign.route đọc tuyến 1–7–13–19–25. V002 thêm kỷ lục, số lần thắng và khóa ghi nhận trên session. DatabaseTest và GameServiceTest đạt 11/11 trên JDK 17.0.5. Bước tích hợp kế tiếp là bản đồ Swing và kiểm tra luồng mở khóa nhiều chương.

Mốc giao diện đã tích hợp CampaignPanel với chọn chương/màn, mở ván lưu và trở lại bản đồ. Hai ca DesktopTest Adventure đã đạt, gồm chơi thắng cả năm chương theo thứ tự và mở lại qua hai JVM.
