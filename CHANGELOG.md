# Nhật ký thay đổi

## 08/12/2026 · Trình chỉnh sửa màn Adventure

- Thêm biểu mẫu Admin có bản đồ bấm để đặt ô, thiết lập và mục tiêu. JSON chuyển vào mục nâng cao.
- Lưu bản nháp trong một hộp thoại có lý do và thông báo lỗi. Sau khi lưu, giao diện chọn bản nháp vừa cập nhật để kiểm chứng. Khi mở sửa một màn đã có bản nháp, giao diện dùng bản nháp đó.

## 08/12/2026 · Hồ sơ hai cột và quyền Admin

- Xếp các nút hồ sơ thành hai cột cùng kích thước và đặt hình xem trước cạnh ô chọn avatar. Hồ sơ Admin ưu tiên **Quản trị**, giữ thao tác tài khoản và thiết lập, còn các chức năng gameplay yêu cầu PLAYER ở Service.
- Danh sách và CSV **Người chơi** chỉ gồm PLAYER. Bảng xếp hạng bỏ qua kết quả cũ của ADMIN, với hồ sơ lịch sử vẫn tra cứu được trong quản trị.

## 04/12/2026 · Phí Tự giải và hoàn thành Daily

Nhiệm vụ hôm nay tính ván thắng có trợ giúp và lượt luyện. Tự giải Daily thu 100 Gold một lần mỗi ván, với thưởng 10% nếu còn lượt thưởng luyện. Kỷ lục Daily tách ngày bàn khỏi giờ hoàn thành, chỉ lặp lại ngày hoàn thành khi khác ngày bàn.

## 04/12/2026 · Xếp hạng ưu tiên và trợ giúp Daily

Bảng người chơi thêm thành tích có trợ giúp, bàn đã biết và Daily luyện lại sau nhóm chính thức, kèm lý do. Thống kê lấy ván thắng nhanh nhất theo bộ lọc. Daily thêm gợi ý, giải một bước và tự động giải chắc chắn. Mở rộng thưởng có trợ giúp sang No Guess, Custom, Training và lượt đầu Daily. [Cách demo](docs/demo-guide.md)

## 04/12/2026 · Kỷ lục, thưởng luyện và khôi phục mật khẩu

Đổi tên tab thành **Chuyên gia dò mìn (Bảng xếp hạng)**, hiển thị nhóm ván thắng ngoài hạng trong kỷ lục cá nhân và sửa nhãn giờ Việt Nam. Áp dụng 50% Gold/XP cho Classic thắng có trợ giúp và một ván luyện Daily thắng mỗi ngày. Thêm mã khôi phục mật khẩu một lần cho PLAYER. [Hướng dẫn sử dụng](docs/user-guide.md)

## 03/12/2026 · Bổ sung Admin và định dạng cho bản chạy Eclipse

Thêm tạo và chỉnh sửa hồ sơ PLAYER, đặt lại mật khẩu, cộng/trừ Gold/XP và số lượng vật phẩm kèm audit. Chuẩn hóa ngày giờ Việt Nam và giây trên giao diện Swing. [Hướng dẫn](docs/admin-guide.md#tạo-và-chỉnh-sửa-người-chơi-trong-bản-chạy-từ-eclipse)

## 03/12/2026 · Ứng viên 1.0.0

Đồng bộ phiên bản POM, JAR, EXE và manifest backup MySQL. Giữ đọc archive 0.7.0/0.8.0 với schema V001, giữ Adventure codec v1–v4. Dựng và nghiệm thu trên máy kiểm trong thư mục mới. Công bố chính thức chờ D-02. [Hồ sơ ứng viên](docs/release-1.0.0.md)

## 03/12/2026 · 10B.3

Đồng bộ tài liệu kỹ thuật với RC4, hướng dẫn chuyển máy và Debug Eclipse/MySQL, kịch bản bảo vệ, giới hạn Undo/Redo và Archive v4. Tập hợp điều kiện tiếp tục, giữ D-02 chờ Windows sạch. [Bàn giao](docs/handoff-10b3-to-10b4.md)

## 03/12/2026 · 10B.2.8

Ứng viên RC4 ghim Eclipse Temurin 17.0.21.1+2, mang đủ giấy phép và module Connector/J cần. Launcher phân biệt thư mục archive bảo vệ rỗng đã được chuẩn bị với dấu phục hồi. Bổ sung đối chứng Swing với grant phát hành và kiểm tương thích archive. [Hồ sơ nghiệm thu](docs/handoff-10b2-to-10b3.md).

Nghiệm thu bổ sung 3/3 ca MySQL legacy trong datadir mới, chạy probe scene và âm lượng trên mixer Windows, chuẩn bị nguồn tương ứng của Connector/J và Temurin. Giữ RC4 và chờ biên bản Windows sạch để chốt D-02.

Chuẩn bị ZIP kiểm thử RC4 cho thành viên nhóm, gồm app-image, JAR, JDK, script fixture và checklist Windows bằng tiếng Việt. [Hướng dẫn](docs/windows-clean-test-guide.md)

## 03/12/2026 · 10B.2.7

Đồng bộ tiếng Việt và Anh giữa các card, thêm timeline Replay Adventure, lọc History theo ngày Việt Nam, Splash khi chờ kiểm READY và lưu cài đặt điều khiển theo người chơi. [Biên bản](docs/test-results.md).

## 02/12/2026 · 10B.2.6

Quản lý màn Adventure độc lập theo quy trình bản nháp, Validator, phát hành và bật/tắt. Dùng một mã cho mỗi vật phẩm và lưu thông số hiệu ứng theo lượt tiêu hao. Đọc archive cũ và giữ 30 màn Campaign. [Hướng dẫn Admin](docs/admin-guide.md) · [Biên bản](docs/test-results.md).

## 02/12/2026 · 10B.2.5

Sửa Resume Adventure từ Home và loại callback quá hạn. Gộp autosave, giữ thứ tự với lưu thủ công, vật phẩm và đóng cửa sổ. Tách phép tạo bàn khỏi GameFrame và chuyển contract hồ sơ, lịch sử, bundle sang gói dùng chung. [Biên bản](docs/test-results.md).

## 02/12/2026 · Nghiệm thu B-02 và 10B.2.4

Xác minh grant, bootstrap, TLS và ACL trên MySQL 33531 bằng tài khoản Windows vận hành. Giữ No Guess chờ thử lại khi hết ngân sách. Dùng cùng truy vấn kết quả hợp lệ cho chuỗi Daily và cùng lý do xếp hạng cho màn kết quả với Lịch sử. [Biên bản](docs/test-results.md).

## 02/12/2026 · 10B.2.3

Khóa Undo/Redo sau kết quả ở Custom/Training có tài khoản, giữ bài luyện khách và nhật ký v1. Home lấy Gold/XP, trang bị, nhiệm vụ và slot bằng cùng snapshot. Tách ca import nguyên seed khỏi ca nhập lại MATCHED. [Bằng chứng](docs/test-results.md).

## 02/12/2026 · 10B.2.1–10B.2.2

Archive trên launcher MySQL release yêu cầu ACL Windows riêng cho chủ sở hữu. Đổi mật khẩu buộc đăng nhập lại và thu hồi các phiên cũ. Readiness so manifest grant của hai danh tính release. AdminBootstrapIT đọc profile riêng mà không đổi cấu hình JVM. [Hướng dẫn vận hành](docs/admin-guide.md) · [Bằng chứng kiểm thử](docs/test-results.md).

## 02/12/2026 · 10B.2.1, hướng dẫn Admin và sửa B-05

Thêm hướng dẫn vận hành Admin MySQL bằng tiếng Việt. Khởi động recovery kiểm dấu phục hồi cục bộ và chỉ đọc hai chỉ dấu SQL trước việc tạo route mới. Đối chiếu generation và nhật ký, bổ sung lỗi startup riêng và regression MySQL qua JVM con. Giữ nguyên V001 và gói phát hành 0.8.0. [Hướng dẫn](docs/admin-guide.md) · [Runbook](docs/mysql-backup-restore.md).

## 02/12/2026 · Hoàn tất kiểm toán 10B.1 trên bản 0.8.0

Thêm D-01–D-04 về giấy phép, runtime, tiếp tục Adventure và queue autosave. Lưu số đo CLI và phép thử D-03, xác minh baseline 0.8.0, đối chiếu 26 phát hiện. Bàn giao tám checkpoint cho 10B.2. [Kiểm toán triển khai](docs/final-audit-deployment.md) · [Bàn giao](docs/handoff-10b1-to-10b2.md)

## 02/12/2026 · Kiểm toán 10B.1c trên bản 0.8.0

Hoàn tất C1–C6. Thêm C-01–C-05 và hồ sơ kiểm chứng bằng JAR nguyên bản. Đã quan sát kết quả hết ngân sách No Guess, xung đột Undo/MySQL và nhãn xếp hạng sau ván thua. Phép thử progression trên SQLite mở 30 mã. Phép kiểm UI bổ sung bằng chứng cho A-05/A-06. [Biên bản](docs/final-audit-gameplay.md)

## 02/12/2026 · Kiểm toán 10B.1b trên bản 0.8.0

Hoàn tất B1–B5, bổ sung 5 phát hiện, trong đó B-05 chọn nhầm catalog khi chỉ còn journal đã tái hiện ở fixture thật. Thêm hồ sơ bảo mật/MySQL và công cụ diễn tập độc lập ngoài src. Tập nguồn và artifact khớp snapshot phát hành. [Biên bản](docs/final-audit-10b1.md).

## 01/12/2026 · Kiểm toán 10B.1a trên bản 0.8.0

Bổ sung bốn hồ sơ kiểm toán và cập nhật các mục tra cứu. 38 hợp đồng được đối chiếu với đặc tả. Mở 6 phát hiện Medium và 6 Low cho 10B.2. Phiên 10B.1a chỉ phân tích mã, bytecode và hồ sơ kiểm thử đã lưu. [Biên bản và phạm vi tiếp theo](docs/final-audit-10b1.md)

## MySQL 0.8.0 · Phát hành 01/12/2026

Hoàn tất 11A.6 trên MySQL 8.0.46 cổng 3306. Đối chiếu procedure đăng ký PLAYER, grant hiệu dụng và 26 checkpoint V001 trên mỗi catalog. ACL AppData và hai launcher được xác nhận bằng tài khoản Windows vận hành. JAR và EXE tại `target/release-0.8.0-bootstrap` khớp SHA-256 nghiệm thu. Bàn giao 10B.1. [Biên bản](docs/test-results.md#chốt-phát-hành-mysql-080) · [Hồ sơ bàn giao](docs/handoff-11a6-to-10b1.md).

### Các checkpoint triển khai 11A.6

Đồng bộ nhãn mật khẩu vi/en và tách bootstrap Admin khỏi màn công khai. Lệnh console xác thực `minefield_dev`, giữ khóa theo schema và tạo Admin đầu tiên cùng hồ sơ trong một giao dịch. Đăng ký PLAYER của runtime đi qua procedure có phạm vi cố định. Script thu hẹp quyền ghi bảng `users` và giữ nguyên V001. [Triển khai](docs/mysql-release-0.8.0.md#khởi-tạo-quản-trị-viên-đầu-tiên) · [Kết quả](docs/test-results.md).

Biểu mẫu đăng ký hiển thị “Mật khẩu mới” và “New password”. Độ dài 10–128 vẫn được kiểm trong Service và hiển thị trong lỗi phù hợp. Bootstrap Admin, đổi mật khẩu, xác nhận mật khẩu và PBKDF2 giữ nguyên. Kiểm hồi quy biểu mẫu bằng cả hai ngôn ngữ. [Biên bản](docs/test-results.md#11a6--runtime-phát-hành).

Mốc E2 đóng gói tại `target/release-0.8.0-final`, đạt 213/213. Mốc E3 thay thế ứng viên đó bằng bộ đã tách bootstrap Admin và kiểm lại cả hai launcher. [Trạng thái](PROJECT_STATUS.md).

Chọn catalog phát hành và candidate riêng, thêm hai script Workbench cùng mẫu hồ sơ JDBC, chuyển launcher mặc định sang MySQL và bảo vệ catalog ban đầu sau cutover. Tách thư mục Maven/Windows theo version. [Thiết kế và trạng thái](docs/mysql-release-0.8.0.md).

Maven `clean test` đạt 212/212. Eclipse/m2e có 0 lỗi và 14 cảnh báo đã biết. Catalog ban đầu READY trên 3306. Candidate đang chờ provision và quyền thực của hai account phát hành. [Biên bản](docs/test-results.md).

Sau provision, hai tài khoản phát hành xác thực JDBC qua TLS 1.3. Candidate đạt 25 checkpoint V001 `DONE` và chờ trigger ở bước 26. Đã đối chiếu đích grant và bốn trigger trước khi bàn giao lượt Workbench. [Trạng thái](PROJECT_STATUS.md).

Sau lượt Workbench, candidate đã đạt 26 checkpoint `DONE`. Đã kiểm quyền thực, readiness, launcher mặc định trên Windows và recovery seed bằng cấu hình phát hành. Luồng PLAYER/ADMIN và Restore Swing được kiểm trên fixture 11A.5c. POM và archive MySQL dùng version 0.8.0, với hỗ trợ đọc archive 0.7.0 cùng định dạng. [Bằng chứng](docs/test-results.md).

Ứng viên 0.8.0 đã đóng gói, đối chiếu với mã nguồn và build đã kiểm thử, rà mật khẩu và file cục bộ, rồi xác nhận JAR và EXE/app-image đều mở được GameFrame trên Windows. Cổng công bố chờ xác nhận ACL của hai hồ sơ AppData. [Quy trình triển khai](docs/mysql-release-0.8.0.md).

## Nghiệm thu tổng hợp 11A.5 · 01/12/2026

Chốt triển khai least privilege trên 3306. Xác minh hai hàm metadata đúng phạm vi, đủ 29 đối tượng/4 trigger mỗi fixture, 53 grant runtime và 55 grant recovery. Tích hợp thật đạt nghiệp vụ, từ chối vượt quyền, archive 351 dòng, cutover, thu hồi phiên, khóa nhiều JVM và GameFrame. Bảo toàn ảnh SQLite, manifest và digest bốn schema 11A.5a. [Biên bản và điểm bàn giao](PROJECT_STATUS.md#nghiệm-thu-tổng-hợp-11a5--01122026).

## 11A.5c · Sửa metadata readiness · 01/12/2026

Hoàn tất hai journal V001, xác minh tám trigger, quyền theo bảng và view `analytics_sessions` trên 3306. Tách định nghĩa view metadata khỏi script grant, dùng hàm chỉ đọc có DEFINER để tránh việc MySQL lọc hàng trigger của phiên hạn quyền. Script đã chạy trên MySQL 8.0.46 cô lập trước khi áp dụng và nghiệm thu trên 3306. [Bằng chứng](docs/test-results.md#11a5c--deployment-accounts).

## 11A.5c · Provision · 01/12/2026

Xác thực hai account triển khai bằng JDBC qua TLS 1.3. Runner khởi tạo đủ bảng trên hai fixture cổng 3306, dừng ở bước cài trigger 1419. Xác minh toàn bộ đối tượng đích của grant. Chờ một lượt Workbench cài trigger, view metadata và cấp quyền theo bảng. [Biên bản](docs/test-results.md#11a5c--deployment-accounts).

## 11A.5c · Deployment Accounts · 30/11/2026

Thêm profile JDBC hạn quyền, kiểm READY qua hai view metadata, account riêng cho bước nạp candidate, mẫu cấu hình local và script cấp quyền theo bảng. Đã thử các nhánh lỗi khởi động của JAR. Nghiệm thu bằng account mới trên 3306 chờ provision. [Quyền, quy trình và kiểm thử](docs/mysql-deployment-accounts.md).

## 11A.5b · MySQL Backup/Restore · 30/11/2026

Thêm archive dữ liệu có kiểu, SHA-256, nạp candidate theo FK, lease nhiều JVM, route bền vững, Admin audit và tab Swing recovery. Đã kiểm backup trên cổng 3306 và diễn tập recovery trên MySQL 8.0.46 cô lập. Xác minh provision và áp dụng 25 checkpoint V001 trên cả hai catalog recovery cổng 3306. Bước trigger ở `STARTED` sau lỗi 1419 và chờ phiên Workbench quản trị. [Bằng chứng](docs/test-results.md#11a5b--mysql-backuprestore).

Chốt nghiệm thu trên 3306 sau khi cả hai catalog đạt 26 checkpoint `DONE`. Xác minh restore 351 dòng trên 23 bảng, đổi đích, recovery sau dừng JVM, maintenance nhiều JVM và toàn bộ luồng xác nhận GameFrame. Sửa nhãn báo archive hỏng của MySQL ở cả hai ngôn ngữ. Hai ảnh SQLite, hai manifest và digest bốn schema 11A.5a giữ nguyên. [Kết quả cuối](docs/test-results.md#11a5b--mysql-backuprestore).

## 11A.5a · Chuyển dữ liệu SQLite · 30/11/2026

Thêm CLI chuẩn bị/inspect ảnh nguồn, Dry Run chỉ đọc, import staging nguyên tử, đối soát trạng thái và validate toàn bộ hàng. Dùng metadata V001, token SHA-256 trước ghi và bảo vệ schema chính/test. [Thiết kế và kết quả](docs/mysql-data-migration.md).

Chốt nghiệm thu MySQL cổng 3306. Runner hoàn tất checkpoint trigger fixture và cả bốn schema đạt V001 READY. Ảnh 113 hàng và fixture 351 hàng đều đối soát đạt, kể cả nhập lại. Ca tích hợp cuối đạt 1/1, nâng bằng chứng lên 90 ca MySQL riêng biệt đã đạt trên cổng 3306 qua các lượt. Tái sử dụng kết quả 210/210 cho từng lượt clean test/package, m2e và smoke JAR. [Biên bản](docs/test-results.md#xác-nhận-11a5a-trên-cổng-3306--30112026).

## 11A.4 · Kiểm toán lưu trữ MySQL · 30/11/2026

Sửa phân loại commit chưa rõ, dọn CSV, xung đột chương, ghép kỷ lục phiên bản, đọc hồ sơ và thời điểm hiện kết quả terminal. Writer xác minh journal khớp snapshot trước khi thay slot. Nghiệm thu đạt 86/86 ca MySQL và 202/202 ca hồi quy trên V001. [Ma trận và bằng chứng](docs/mysql-consistency-audit.md).

## 11A.3c · 29/11/2026

- Chuyển Analytics, Leaderboard, History và Administration sang MySQL, giữ view V001 và các quy tắc 9A/9B.
- Ghi các thao tác tài khoản, kết quả, nội dung và audit trong cùng transaction. Thêm xuất CSV bảng hạng công bố.
- Thêm `--mysql-test` để kiểm chứng GameFrame, giữ lộ trình Backup/Restore ở 11A.5. [Kết quả](docs/test-results.md).

## 27/11/2026 · 11A.3b

Chuyển DAO Adventure, Campaign, Economy và Progression sang MySQL V001. Mở lại transaction hoàn thành ván bảng và Adventure, giữ nguyên codec và điều kiện phần thưởng. [Biên bản](docs/test-results.md).

## 27/11/2026 · Account và Gameplay Persistence

Bổ sung tuyến MySQL cho Account, cài đặt, danh mục, revision, Save/Load, Replay và Daily trong profile kiểm thử. Giữ làn launcher SQLite cho gameplay tích hợp. [Chi tiết](docs/mysql-account-gameplay.md).

## 27/11/2026 · Kiểm chứng V001 trên MySQL cổng 3306

Hoàn thành 11A.2 sau khi cả hai schema báo READY. Đối chiếu cấu trúc, seed, bốn trigger và 26 checkpoint DONE trên MySQL 8.0.46. Kết quả 11/11 ca tích hợp MySQL đã có từ lượt trước. Script cài trigger theo từng đích nằm trong scripts. [Bàn giao 11A.3a](PROJECT_STATUS.md).

## 27/11/2026 · MySQL Foundation

Bổ sung Connector/J 9.7.0, factory, migration V001, seed từ V010 và integration test thật. [Nền tảng MySQL](docs/mysql-foundation.md).

## 27/11/2026 · Chuẩn bị MySQL

Tạo workspace MySQL độc lập, đối chiếu SHA-256 và schema SQLite, lập kế hoạch trước mốc foundation. Phiên bản ứng dụng hiện tại 0.7.0. [Bàn giao](PROJECT_STATUS.md).

## 26/11/2026 · 0.7.0 · Hoàn thiện 10A

Thêm Java Sound, WAV gốc, nhạc nền menu/Adventure và ba mức âm lượng theo hồ sơ. Hiệu ứng gameplay dùng sự kiện Engine, vật phẩm dùng kết quả sau commit. Thông báo tiến trình, nhận thưởng, mốc chương và kỷ lục Adventure dùng delta thật. Tuần tự hóa SQLite startup trước JDBC open. [Kiểm chứng](docs/test-results.md).

Maven tuần tự đạt 202/202 ở cả hai lượt sạch. JAR và app-image Windows đã xác minh trên hai bản sao demo. SQLite V010, 23 bảng. Bản phát hành chốt phạm vi 10A và chuyển điểm tiếp tục sang 10B.1.

## 26/11/2026 · 10A.2a · Animation gameplay

Thêm hiệu ứng ô Dò mìn, bước chân Adventure bốn hướng, phản hồi HP, thu thập, cửa, vật phẩm và kết quả. Animation vật phẩm chạy sau commit. Replay phát từ lượt lịch sử. Bật/Giảm/Tắt lưu theo tài khoản và có hiệu lực trên ván hiện tại. [Biên bản](docs/test-results.md#kiểm-chứng-10a2a).

## 26/11/2026 · 0.6.1-SNAPSHOT · UI/UX và Pixel Art 10A.1

Thêm nhận diện Minefield Adventure, hai bộ sprite Explorer/Kiểm lâm, năm tileset, hình minh họa Campaign, icon cho tám vật phẩm, thành tích, danh hiệu và avatar. Cập nhật HUD, BoardCanvas, trang chủ, Shopping, Tiến trình, Analytics và các tab Admin. Trình xem JSON Admin dùng preview tileset theo từng chương.

Lưu Light/Dark theo tài khoản trong `user_settings`. Trang bị hoàng hôn cập nhật cửa sổ, biểu đồ và nền Adventure. Tạo dữ liệu demo riêng cho hai vai trò. [Biên bản build và kiểm thử](docs/test-results.md#kiểm-chứng-10a1) · [File giao diện và tài nguyên](docs/file-index.md#tài-nguyên-và-design-system-10a1).

Maven sạch đạt 188/188 ở cả test và package. Eclipse/m2e, tải ảnh từ JAR, đăng nhập Player/Admin và kiểm V010 trên DB demo đạt. JAR thử ở `target/10a1`, kèm thư viện và giấy phép.

## 26/11/2026 — 0.6.0 · Hoàn thiện quản trị 9B.2

Thêm chỉnh chương, preview Tile Map, bản nháp và phát hành Adventure qua Validator. Giữ layout của ván cũ và theo dõi kỷ lục thời gian/lượt theo phiên bản. Thêm quản trị Shop, thành tích, mẫu nhiệm vụ, các sổ lịch sử và CSV. Cấu hình thưởng giữ ảnh lúc mở khóa hoặc giao nhiệm vụ.

Thêm sao lưu SQLite nhất quán, đối chiếu SHA-256, khôi phục ngoại tuyến có bản bảo vệ, khóa tiến trình, thu hồi phiên và nhật ký bảo trì. V008–V010 giữ 23 bảng.

Maven clean test và clean package đạt 183/183 mỗi lượt. Eclipse/m2e và login Swing trong JAR và EXE đều qua. Bản phát hành ở `target/release-0.6.0`. [Biên bản](docs/test-results.md#nghiệm-thu-9b2--060--26112026) · [Demo](docs/demo-guide.md).

## 26/11/2026 — 0.5.3-SNAPSHOT · Quản trị 9B.1

Thêm kiểm quyền Admin, Dashboard với bảy biểu đồ, quản lý người chơi và phiên, phong tỏa và khôi phục kết quả xếp hạng có lý do, Replay chỉ đọc và nhật ký quản trị. V007 giữ 23 bảng. Khóa tài khoản thu hồi phiên cũ, khôi phục kết quả chỉ gỡ quyết định Admin tương ứng. [Quyền, điều kiện và audit](docs/admin-system.md).

Hai lượt Maven sạch đạt 169/169. Kiểm Swing Việt/Anh, Eclipse/m2e, V006 → V007 và JAR thử. JAR 9B.1 ở `target/admin-9b1`, kèm thư viện và giấy phép. [Biên bản](docs/test-results.md#nghiệm-thu-9b1).

## 26/11/2026 — 0.5.2-SNAPSHOT · Thống kê và xếp hạng 9A

Thêm thống kê cá nhân, bộ lọc ngày Việt Nam, chín biểu đồ, kỷ lục có Replay và bảng xếp hạng cục bộ cho năm nhóm. Daily dùng lượt chính thức theo ngày. Adventure xếp theo sao tốt nhất từng màn và số màn đã thắng. V006 giữ 23 bảng, bổ sung chứng nhận No Guess, dấu loại kết quả và view dùng chung. [Quy tắc và công thức](docs/statistics-leaderboard.md).

Hai lượt Maven sạch đạt 156/156. Kiểm Eclipse/m2e, Swing Việt/Anh, cửa sổ JAR, migration V005 → V006 và danh mục 111 file đều đạt. JAR thử ở `target/analytics-9a`. [Biên bản](docs/test-results.md#nghiệm-thu-9a).

## 26/11/2026 — 0.5.1-SNAPSHOT · Tiến trình 8B

Thêm XP theo độ khó và mốc Adventure, 50 cấp, sáu danh hiệu, 55 thành tích và 13 mẫu nhiệm vụ ngày/tuần. Thưởng gameplay cấp tự động. Mục tiêu đã đạt có thể nhận Gold/XP từ card Tiến trình. V005 giữ 23 bảng và thêm mốc kết quả để xác định nhiệm vụ đúng kỳ. Trang chủ, hồ sơ, kết quả ván và hai lịch sử cập nhật từ SQLite bằng tiếng Việt và Anh. [Công thức và quy tắc](docs/progression-system.md).

Maven clean test và clean package đạt 144/144. Eclipse/m2e, Swing hai ngôn ngữ và nâng cấp V003/V004 bằng JAR đã qua. JAR 8B ở `target/progression-8b`; bản Windows 0.5.0 tiếp tục ở `target/release-0.5.0`. [Biên bản](docs/test-results.md#nghiệm-thu-8b).

## 25/11/2026 — 0.5.0 · Hoàn thiện 8A.2

Adventure bổ sung Khiên bảo vệ, Máy dò mìn, Đèn soi đường, Đồng hồ thời gian và Thẻ hoàn tác trên cùng giao dịch với Bình hồi phục. Trang phục kiểm lâm và chủ đề hoàng hôn lưu theo tài khoản. Archive v3 giữ trạng thái hiệu ứng và tiếp tục đọc v1/v2. SQLite V004 giữ nguyên 23 bảng. Hai lượt Maven đạt 125/125, Eclipse/m2e full build thành công. JAR và app-image 0.5.0 ở target/release-0.5.0 đã được kiểm tra. [Luật vật phẩm](docs/game-design.md#luật-vật-phẩm-050).

## 25/11/2026 — 0.4.2-SNAPSHOT · 8A.2a

Bình hồi phục dùng được trong Adventure. Mỗi lần dùng hợp lệ hồi 1 HP và tiêu hao một bình. Giao dịch ghi UUID, kho, nhật ký và Snapshot. Engine và Replay đọc thêm archive v2 với dữ liệu sử dụng vật phẩm, đồng thời đọc v1 đã phát hành. SQLite tiếp tục V004. Ca hai JVM và nút hồi phục được xác nhận khi tiếp tục 8A.2. [Luật và luồng phát lại](docs/adventure-engine.md#bình-hồi-phục-và-archive-8a2a).

## 25/11/2026 — 0.4.1-SNAPSHOT · 8A.1

Thêm Gold từ ván thắng hợp lệ, danh mục tám vật phẩm, mua nguyên tử, túi đồ và lịch sử Gold. UUID chống ghi mua trùng và khóa sự kiện chống cấp trùng. V004 giữ 23 bảng, dữ liệu V003 và điều kiện thưởng của phiên cũ. Hai lượt Maven đạt 106/106 và cửa hàng đã chạy từ JAR thử ở target/shop-8a1. Bản chạy Windows 0.4.0 tiếp tục dùng được với dữ liệu của bản đó. [Luật và mức Gold](docs/game-design.md#gold-và-cửa-hàng-8a1).

## 25/11/2026 — 0.4.0 · Adventure chính thức

Thêm 25 layout cho đủ năm chương và 30 màn. Mỗi màn có chứng cứ thắng an toàn và ba sao bằng Engine. Bộ chọn bước qua quan sát ưu tiên địa vật cần cho nhiệm vụ. Bản đồ, mô tả song ngữ, kỷ lục, mục tiêu và hành động sau thắng đã áp dụng cho toàn tuyến. [Bảng kết quả riêng](docs/level-design.md).

SQLite V003 lưu riêng tiến trình thử dưới khóa trial:<id>. Bản chính thức bắt đầu từ màn 1, giữ lịch sử, journal, snapshot và kỷ lục cũ. Hai kết quả dùng UUID riêng, biên nhận chính thức chỉ tạo một lần, không ghi Gold hoặc XP. Không sửa file migration V001/V002. Hai lượt Maven đạt 96/96, Eclipse/m2e full build đạt. Phân phối JAR và app-image Windows phiên bản 0.4.0. [Bàn giao và lệnh kiểm thử](PROJECT_STATUS.md).

## 25/11/2026 — 0.3.0, Adventure 7A

Thêm năm màn đại diện năm chương, nhân vật và luật thám hiểm, validator có chứng cứ nhiệm vụ và suy luận, lưu/tiếp tục/Replay qua thư viện tài khoản và giao diện Swing VI/EN. Giữ codec v1 các ván bảng và schema V001. Tài liệu JSON, hợp đồng vật phẩm tương lai, ca kiểm thử và ảnh Swing nằm trong [hướng dẫn Adventure](docs/adventure-engine.md) và [báo cáo kiểm thử](docs/test-results.md). Mốc kế tiếp là 7B.

## 25/11/2026 — Giai đoạn 1

- Đối chiếu mã công khai tại commit cụ thể và khảo sát bốn sản phẩm.
- Chốt ranh giới trạng thái công khai/bí mật, tài khoản/khách, snapshot/ledger, thời gian thi và luật cạnh tranh.
- Lập ma trận yêu cầu, use case, thiết kế gameplay, ERD/từ điển 23 bảng và kế hoạch nghiệm thu theo 10 giai đoạn. Tạo quy ước và sổ bàn giao giữa các phiên.

## 25/11/2026 — Giai đoạn 2, nền tảng

- Khởi tạo repository main và Maven release 17. Main ghép FlatLaf, SQLite JDBC, danh mục preset và giao diện Swing.
- V001 tạo schema 23 bảng với 7 mode, 4 preset, kiểm soát migration cùng transaction và khóa ghi. Bổ sung script Windows, test DB tạm, kiểm tra danh mục và quy trình import Eclipse/m2e.

## 25/11/2026 — Giai đoạn 3, bàn chơi

- Chơi được Classic và Custom. Engine sinh mìn sau lượt mở đầu, bảo vệ vùng 3×3 khi đủ chỗ, tính clue, BFS, cờ/nghi vấn, chord, đồng hồ, pause, chơi lại cùng/bàn mới và kiểm thắng/thua.
- Kiểm thử luật, mìn, biên và determinism bằng oracle hộp đen, đồng hồ giả và nhiều seed.

## 25/11/2026 — Giai đoạn 4, giao diện và tài khoản

- Hình thành các card tài khoản/thiết lập/bàn chơi, canvas Java 2D với chuột/phím/zoom/cuộn, giao diện VI/EN, trạng thái thắng/thua và ảnh cửa sổ thật.
- Đăng ký, đăng nhập, đăng xuất, chơi khách, bootstrap Admin một lần, đổi tên/avatar/mật khẩu và kiểm tra tài khoản khóa tại Service. PBKDF2 và JDBC tài khoản chạy ngoài EDT.
- Chỉnh fallback ResourceBundle cho Windows tiếng Anh, căn giữa bàn và sửa kích thước nút tạm dừng sau khi xem ảnh từ lần chạy thực tế.

## Giai đoạn 5 — lưu trữ và lịch sử

GameFrame.begin gắn mỗi ván với một UUID và một GameService.Writer cho tài khoản. GameController.command gọi GameRun.execute. Sau lệnh có hiệu lực, changed chụp Archive, đưa persist vào hàng đợi SQLite tuần tự ngoài EDT. Cùng luồng đó phục vụ nút Lưu, về trang chủ và lưu trước đóng cửa sổ. Writer giữ revision cùng số lệnh đã commit. GameDao.write chỉ nối phần log mới, cập nhật metadata, eligibility và bản lưu trong cùng BEGIN IMMEDIATE. Hai cửa sổ cùng mở một ván sẽ phát hiện revision cũ. Khách dùng RAM, replay không gọi writer. Chưa triển khai trao thưởng.

Board.Snapshot v1 chứa cấu hình, seed, ô đầu, bitset layout mã Base64, mặt từng ô, flags, ô nổ, trạng thái và elapsedMs. Board.restore tính lại clue/bộ đếm và kiểm tra bất biến. Lần OPEN sinh layout lưu cả ảnh thật của lần mở đầu trong Move. GameRun.restore kiểm từng lệnh trên đồng hồ ảo, dựng lại hai stack và đối chiếu ảnh cuối trước khi tạo board sống. Khi thay đổi codec cần hỗ trợ đọc v1 và giữ layout thực tế. Schema vẫn user_version=1; cơ sở dữ liệu tài khoản hiện hữu không phải chuyển đổi.

GameFrame.library → LibraryPanel.fetch → GameService.list → GameDao.list lọc theo chủ tài khoản, mode, trạng thái và chuỗi tìm kiếm; mỗi trang 20 dòng. Chi tiết hiển thị kích thước, số mìn, thời gian, kết quả, mã ván và điều kiện hạng. Xóa bản lưu là một giao dịch kết thúc bỏ cuộc, vẫn giữ log và lịch sử. GameService.replay đọc Archive; LibraryPanel.playback dùng GameRun.Replay.seek, JSlider và Timer theo khoảng cách thời gian tương đối. Mở lại cùng bàn tạo UUID mới với lý do KNOWN_BOARD.

## 0.2.0 — 25/11/2026, giai đoạn 6

- Phát hành Solver theo ảnh quan sát, Basic, Subset, CSP từng cụm, xác suất theo tổng mìn và điều khiển Auto Solver. No Guess kiểm tới WON, Time Attack kiểm deadline, Daily quản lý lượt đầu và chuỗi ngày, Training có bài học với ô số, cờ và chord.
- Tích hợp sáu chế độ với menu, giao diện VI/EN, lịch sử, Replay, Undo theo quyền. Đóng gói Gson, thông báo giấy phép, chụp ba ảnh thực và cập nhật hướng dẫn. Toàn bộ 40 bài kiểm thử đạt. Điểm tiếp tục là Adventure.

Kiểm chứng 0.3.0 ngày 25/11/2026 gồm 64/64 JUnit trong cả hai build sạch, Eclipse/m2e, tương thích ván 0.2.0, JAR/app-image và danh mục 77 file. [Lệnh, lỗi đã sửa và phạm vi thử](docs/test-results.md#đối-chiếu-hiện-vật-windows-030).

## 25/11/2026 — 0.3.1-SNAPSHOT, Campaign 7B.1

Bản đồ năm chương dùng tuyến thử gồm năm màn có thật. Bổ sung mở khóa ở Service, sao theo cấu hình, kỷ lục và migration V002. Build nguồn và JAR thử riêng, giữ bản phân phối Windows 0.3.0. [Kết quả nghiệm thu](docs/test-results.md).
