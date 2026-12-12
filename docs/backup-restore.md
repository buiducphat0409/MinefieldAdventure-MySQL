# Sao lưu và khôi phục SQLite

## Tuyến MySQL 11A.5b

MySQL dùng archive `.mfmysql` và catalog recovery qua launcher kiểm chứng riêng. Tài liệu dưới đây tiếp tục mô tả SQLite. [Backup/Restore MySQL](mysql-backup-restore.md).

## Chuẩn bị ảnh chuyển 11A.5a

Dùng Backup SQLite để chụp ảnh nhất quán kể cả khi WAL chứa giao dịch đã commit. CLI kiểm ảnh tĩnh và có thể nâng bản V001–V009 trên một bản sao mới. [Quy trình chuyển dữ liệu](mysql-data-migration.md).

Từ hồ sơ Admin, mở **Quản trị → Sao lưu và khôi phục**. Tạo bản sao trong thư mục có quyền ghi. Giữ tệp `.db` cùng tệp `.db.json` có cùng tên gốc. Giao diện hiển thị thời gian UTC, phiên bản schema, số byte và SHA-256 sau khi kiểm tra. Sao lưu bao gồm tài khoản (mã băm có salt), hồ sơ, cấu hình, Gold, XP, kho, tiến trình, lịch sử, bản lưu, Replay và audit nằm trong SQLite. Bảo quản tệp như database đang dùng. Runtime, resource JAR, khóa tiến trình và nhật ký bảo trì nằm ngoài bản sao nghiệp vụ.

## Tạo bản sao

`BackupRestoreService.backup(Session, Path)` dùng `adminTransaction` để xác thực actor. `DatabaseArchive.backup` dùng `VACUUM INTO ?` trên connection độc lập, tạo một ảnh nhất quán gồm các commit trong WAL. Sau khi định dạng, schema, `integrity_check` và `foreign_key_check` qua kiểm tra, service tính SHA-256, ghi metadata và audit thành công. Thao tác ghi một tên mới có timestamp UTC và hậu tố ngẫu nhiên. Audit cho lần sao lưu được ghi vào DB hiện hành sau khi kiểm bản sao.

## Kiểm tra và áp dụng

`inspect(Session, Path)` nhận file thường có đuôi `.db`, `.sqlite` hoặc `.sqlite3`, kiểm header SQLite và chặn DB đang mở hoặc có sidecar. `DatabaseArchive.stage` kiểm hash trên bản đọc lại, đối chiếu metadata nếu có rồi so schema với schema được tạo từ migrations đóng gói, gồm bảng, index, view và trigger. V001–V009 được kiểm và nâng trong staging riêng. V010 được kiểm trực tiếp trong staging. File gốc giữ phiên bản cũ. Bản sao ngoài ứng dụng có đối tượng khác với schema phát hành sẽ bị từ chối.

Sau xác nhận thay thế dữ liệu và nhập lý do, `restore` kiểm lại file cùng checksum trước, rồi vào `Database.maintenance`. `DatabaseGate` từ chối connection mới, đợi connection đang dùng đóng với thời hạn 6 giây, rồi lấy khóa độc quyền hệ điều hành. `Main` giữ lease chia sẻ cho mỗi cửa sổ đang chạy, kể cả lúc không có truy vấn. SQLite nhận khóa `EXCLUSIVE` riêng cho giai đoạn tạo bản bảo vệ và chép dữ liệu. Chạy tất cả thao tác trong ứng dụng phiên bản này và đóng các bản Minefield Adventure cũ hoặc công cụ SQLite đang mở database trước khi khôi phục.

```mermaid
sequenceDiagram
    participant A as Admin
    participant S as BackupRestoreService
    participant G as DatabaseGate
    participant D as DatabaseArchive
    A->>S: Kiểm tra bản sao
    S->>D: Staging, SHA-256, schema, FK và integrity
    A->>S: Xác nhận và lý do
    S->>G: Chặn nghiệp vụ mới và lấy khóa bảo trì
    G->>D: Sao lưu bảo vệ và ghi PREPARED
    D->>D: SQLite JDBC restore, kiểm lại database
    alt Thành công
        D->>S: Ghi audit và COMMITTED
        S->>A: Thu hồi phiên, đóng ứng dụng
    else Hậu kiểm lỗi
        D->>D: Khôi phục bản bảo vệ và kiểm lại
        S->>A: Thông báo lỗi, giữ bản bảo vệ
    end
```

Đường cài dữ liệu dùng SQLite Online Backup API của Xerial SQLite JDBC 3.46.1.0. SQLite quản lý journal, WAL/SHM và rollback ghi chưa hoàn tất. `DatabaseArchive.restore` kiểm lại trên connection đích trước khi bỏ khóa. Nếu cài xong nhưng hậu kiểm hoặc audit lỗi, phương thức cài lại bản `before-restore-*.db` trong `maintenance-backups` và kiểm toàn vẹn lần nữa. Cặp bản bảo vệ và SHA-256 vẫn có thể dùng khi thao tác bị gián đoạn bởi lỗi hệ điều hành. [SQLite Online Backup API](https://sqlite.org/c3ref/backup_finish.html).

## Phiên và dấu vết

Bản sao thay thế toàn bộ lịch sử SQLite về thời điểm sao lưu. `maintenance-events.jsonl` nằm cạnh SQLite, ghi lần chuẩn bị và kết quả `COMMITTED`, `DENIED` hoặc `FAILED`, UUID, Admin và checksum. File này cùng `maintenance-backups` giữ dấu vết ngoài SQLite. Audit SQLite mới được ghi nếu tài khoản cùng tên vẫn có vai trò ADMIN trong bản được khôi phục. Với bản sao trước khi tạo Admin, luồng tạo Admin đầu tiên hiện lại khi mở ứng dụng.

`AccountService.Session` giữ thế hệ database lúc đăng nhập. `DatabaseArchive.restore` tăng thế hệ sau khi cài dữ liệu. Các phiên và Writer cũ bị từ chối qua `requireActive`. Sau thành công màn Swing đóng để mở lại từ trạng thái mới. Nếu bảo trì lỗi, giữ cả tệp bảo vệ và nhật ký. Khi hậu kiểm thất bại lần nữa, dùng tệp bảo vệ đã xác minh để phục hồi trong phiên vận hành riêng. Tất cả ca thử khôi phục và làm hỏng file dùng cơ sở dữ liệu tạm.
