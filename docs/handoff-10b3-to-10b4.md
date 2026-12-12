# Bàn giao tài liệu 10B.3 cho 10B.4

Mã nguồn và artifact nghiệm thu giữ theo 10B.2.8. RC4 là ứng viên, 1.0.0 chưa được phát hành. D-02 còn mở ở mức Medium. [Trạng thái](../PROJECT_STATUS.md) · [Ứng viên và nguồn tương ứng](handoff-10b2-to-10b3.md)

## Tài liệu bắt đầu theo vai trò

| Việc | Tài liệu |
|---|---|
| Thành viên nhập project, dựng môi trường và Debug | [Eclipse/MySQL](eclipse-guide.md) · [Hướng dẫn phát triển](development-guide.md) |
| Lần lớp, phương thức, luật và dữ liệu | [Bản đồ mã](source-code-guide.md) · [Kiến trúc](architecture.md) · [Thuật toán](algorithms.md) · [Adventure](adventure-engine.md) · [MySQL và SQLite](database-design.md) |
| Chạy thử, vận hành và bảo vệ đồ án | [Người chơi](user-guide.md) · [Admin](admin-guide.md) · [Demo và câu hỏi](demo-guide.md) |
| Tìm từng file và kết quả kiểm | [Danh mục](file-index.md) · [Kế hoạch](test-plan.md) · [Biên bản](test-results.md) |

## Phát hiện và yêu cầu

| Nhóm | Đã đóng | Còn mở |
|---|---|---|
| Kiến trúc, yêu cầu, test | A-01–A-12 (12) | 0 |
| MySQL, bảo mật, nhất quán | B-01–B-05 (5) | 0 |
| Gameplay và nghiệp vụ | C-01–C-05 (5) | 0 |
| Triển khai và vận hành | D-01, D-03, D-04 (3) | D-02 (Medium) |

Tổng 25/26 đã đóng. Sổ giữ mã, nguyên nhân, độ nghiêm trọng và bằng chứng đóng từng phát hiện. Ma trận giữ R01–R38 và các cập nhật nghiệm thu. R16 ghi giới hạn Undo/Redo sau terminal ở Custom/Training có tài khoản, khách vẫn luyện trong RAM. R32 ghi mặc định dấu hỏi chỉ áp dụng bàn Custom/Training tự do mới. Codec Adventure RC4 đọc v1–v4, 0.8.0 đọc v1–v3. Giữ bản lưu cũ khi cần quay lại. [Sổ phát hiện](final-audit-findings.md) · [Ma trận 38 yêu cầu](final-audit-requirements-matrix.md)

## Bằng chứng giữ từ 10B.2

| Phép kiểm | Kết quả lưu |
|---|---|
| Maven | 230/230, gồm 27 ca Desktop. |
| MySQL | 107 ca profile đạt. Các lượt riêng đạt 8/8 gồm import, bootstrap/ACL, Swing/cutover. Ba ca legacy đạt 3/3 trên 33532. |
| Eclipse/m2e | Import và full build đạt trên máy kiểm, 0 lỗi và 14 cảnh báo. |
| RC4 và runtime | JAR/EXE smoke trên máy hiện tại, xác minh TLS và grant fixture, probe mixer qua vòng lặp, đổi scene và gain. |
| Toàn vẹn | 185 file RC4, 434 file phát hành 0.8.0 và V001/checksum đối chiếu SHA-256 với baseline. |

10B.3 kiểm danh mục, liên kết và tính nhất quán của tài liệu. Số test ở trên là kết quả đã lưu từ 10B.2, chưa có lượt chạy mới ở 10B.3. [Biên bản](test-results.md)

## Điều kiện chuyển sang 10B.4

Có thể chuẩn bị ứng viên 1.0.0 và hồ sơ kiểm chứng trong khi D-02 còn mở. Các điều kiện dưới đây áp dụng trước khi chốt phát hành chính thức. [Hồ sơ ứng viên 1.0.0](release-1.0.0.md)

1. Nhận checklist có căn cứ từ máy Windows thứ hai hoặc VM Windows sạch, gồm xác minh hash, READY với TLS đúng, các luồng JAR/EXE và nghe thực tế khi lặp nhạc, chuyển màn, đổi gain và mở lại. Giữ D-02 mở nếu thiếu bằng chứng hoặc có lỗi. [Checklist](windows-clean-test-guide.md)
2. Đối chiếu kết quả với sổ phát hiện, ma trận và biên bản. Nếu đạt, cập nhật D-02 bằng chứng thực tế và chốt giới hạn R16/R32, Archive v4 hoặc bổ sung hồ sơ sai lệch trước khi bàn giao.
3. Khi được giao 10B.4, dùng RC4 và tài liệu này làm đầu vào. Trước mọi công bố, xác nhận quyền cung cấp mã nguồn/tài nguyên, thông báo giấy phép, gói nguồn tương ứng và checksum. Việc phê duyệt phát hành cần quyết định riêng của nhóm. [Nguồn và giấy phép](rc4-source-distribution.md)
