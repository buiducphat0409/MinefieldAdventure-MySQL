# Giao dịch và cạnh tranh InnoDB

## Hợp đồng RC4 sau 10B.2

Với nghiệp vụ có nhiều bảng, Service mở transaction, xác minh session/owner, gọi DAO qua cùng connection và chỉ công bố thành công sau COMMIT. Cập nhật journal dùng revision để từ chối writer cũ. Các giao dịch mua, claim và tiêu hao dựa vào khóa sự kiện/biên nhận. Khi mất ACK, `AccountService.confirmedWrite` đối chiếu biên nhận đã commit qua connection mới nếu nghiệp vụ có oracle, hoặc báo trạng thái chưa xác định để người dùng kiểm lại. 

Home đọc Gold, XP và slot trong cùng snapshot MySQL. Autosave tuần tự theo writer, giữ ảnh đang ghi và coalescing yêu cầu chờ. Race giữa giao diện và lần ghi kết quả được xử lý bằng chặn Undo/Redo sau terminal đối với Custom/Training có tài khoản. Hai khóa khác phạm vi phục vụ phần quản trị. Bootstrap dùng khóa theo schema để chọn Admin đầu tiên. Recovery dùng lease file liên JVM để ngăn route chuyển trong khi kết nối đang phục vụ. [Kiến trúc](architecture.md) · [Ca kiểm thực tế](test-results.md)

## Giao dịch backup và recovery

Backup dùng một snapshot read-only; restore candidate dùng DML nguyên khối với FK và trigger luôn bật. Điểm commit đổi catalog là file route ngoài JDBC transaction. [Cửa sổ sự cố](mysql-backup-restore.md#maintenance-restore-và-audit).

## Chính sách thực thi đã kiểm ở 11A.4

AccountService rollback toàn giao dịch khi lỗi trong callback. 1205 và 1213 phân biệt qua vendor code. Chính sách thực thi hiện hành không tự retry. SQLSTATE 08007 yêu cầu đối soát. Đề xuất retry tối đa hai lượt trong kế hoạch ban đầu bên dưới chưa được triển khai. [Ma trận và bằng chứng](mysql-consistency-audit.md).

## Giao dịch Admin ở 11A.3c

InnoDB lấy actor và target theo ID tăng dần, kiểm duyệt khóa game, chỉnh draft khóa theo phiên bản gốc, giá dùng cùng hàng với mua, template khóa theo code/kỳ. Audit dùng chung giao dịch. CSV kiểm lại quyền sau snapshot đọc. [Thứ tự khóa và rủi ro cần kiểm 11A.4](mysql-analytics-administration.md#quyền-và-thứ-tự-khóa).

## Giao dịch 11A.3b

Khóa hàng users điều phối giao dịch theo owner. Mua khóa giá bằng FOR SHARE và kiểm số dư khi trừ. Dùng đồ và hoàn thành ván giữ chung Connection qua CAS, journal, snapshot, tiến trình và thưởng. [Thứ tự thao tác và rollback](mysql-adventure-economy-progression.md).

## Giao dịch đã triển khai ở 11A.3a

Khóa bootstrap Admin giữ theo connection. Ghi theo owner khóa hàng users trước, revision chặn writer cũ, đọc archive dùng một snapshot REPEATABLE READ. Daily được bảo vệ thêm qua unique chính thức. [Chi tiết và các ca tranh chấp](mysql-account-gameplay.md).

## Cấu hình và bảo vệ đã triển khai

Factory dùng READ COMMITTED, UTC và một connection cho mỗi caller. V001 dùng GET_LOCK trên riêng schema trong toàn bộ migration. [Thiết kế migration](mysql-foundation.md).

SQLite lấy khóa ghi trước qua BEGIN IMMEDIATE ở AccountService. synchronized trên Writer chỉ bảo vệ một instance. Đề xuất READ COMMITTED cho CRUD, explicit transaction cho ảnh đọc nhiều câu khi cần REPEATABLE READ. Một connection cho cả xác thực, nghiệp vụ, audit và commit. Thử trên hai JVM. Quy ước lấy khóa theo user ID tăng dần (gồm actor và subject), sau đó cùng thứ tự catalog, session, profile, inventory, progression trong mọi luồng có giao nhau. Không giữ transaction khi người dùng xác nhận hoặc trong khi vẽ Swing.

| Điểm vào | Chuỗi nghiệp vụ và điều kiện | Phòng tranh chấp trên MySQL | Thử chấp nhận |
|---|---|---|---|
| Database.initialize | Kiểm phiên bản → DDL → seed → ghi version | GET_LOCK theo schema cùng connection, thời hạn hữu hạn, ghi checkpoint từng bước | Hai JVM, dừng sau DDL, chạy lại |
| AccountService.create | Kiểm điều kiện Admin đầu → users → user_profiles | Một hàng bootstrap hoặc named lock cho Admin đầu, unique username ASCII. Lấy ID qua generated keys | Hai tên khác nhau tranh Admin đầu, đăng ký cùng tên khác hoa/thường |
| AccountService.update/changePassword/option | users → profile/settings, kiểm digest hoặc trạng thái trong transaction | Khóa user trước xác thực ghi, cập nhật digest theo giá trị cũ, JSON_SET trên từng khóa | Hai đổi mật khẩu, đổi audio và motion đồng thời |
| ShopService.buy | User hoạt động, kiểm UUID → giá hiện hành → số dư → kho → transactions | Giữ hàng shop qua commit, trừ gold có điều kiện và kiểm số dòng, unique UUID kèm owner/item/quantity/giá | Hai JVM mua với số dư cuối, UUID trùng khác payload, thay giá giữa hai bước |
| ShopService.equip | Sở hữu vật phẩm → bỏ/chọn slot → ghi kho | Khóa theo user và thứ tự item_code cố định, kiểm unique slot | Hai trang bị cùng slot và hủy |
| GameService.AdventureWriter.useItem | Kiểm phiên/revision và receipt → tiêu kho → item_usage_logs → ghi lượt/snapshot → xét kết quả | UPDATE quantity=quantity-1 WHERE quantity>0, journal và receipt cùng commit | Hai phiên tranh vật phẩm cuối, inject lỗi sau ghi log, phát lại UUID |
| GameService.Writer.save và AdventureWriter.save | Chứng minh prefix và revision → sessions → moves → saved_games → xử lý terminal | So revision bằng UPDATE có điều kiện, unique session_id/seq, trả receipt sau commit | Hai Writer cùng revision, nhánh khác, Save/Load và Replay bảo toàn |
| GameService.daily/recoverInterrupted | daily_challenges theo ngày → game_sessions official → archive | Unique có điều kiện qua cột sinh, khóa chủ trước ghi, một hàng cấu hình/ngày; lưu nguồn tiến trình theo máy và instance nếu mở rộng | Hai JVM cùng ngày, qua nửa đêm VN, ván time attack bị ngắt |
| CampaignDao.finish trong save | Kiểm kết quả lần đầu và version → progress màn, mở màn kế → Gold/XP → sổ nhận | Cùng transaction với terminal, unique user/level_key và event_key. Atomic best/wins theo trạng thái cũ | Hai lần kết thúc, bản màn cũ, Replay/Undo/Load |
| ProgressionService.claimAchievement/claimMission | User → điều kiện snapshot/kỳ → reward_claims → profile → trạng thái claim | Unique (user,event_key), số dư tăng bằng UPDATE, dùng cùng ngày VN trong suốt transaction | Claim song song và đổi kỳ khi phần thưởng đang chờ |
| ProgressionService.overview / ghi kết quả | Gán nhiệm vụ theo period_start, chụp assigned_rule_json và earned_rule_json | Unique user/mission/kỳ, sắp thứ tự code, giữ quy tắc đã gán | Hai lần mở hồ sơ, Admin sửa rule cùng lúc |
| AdminService.setLocked | Xác thực actor → users đối tượng → admin_logs | Khóa actor/subject ổn định, kiểm lại vai trò và lock-event trong giao dịch. Lần mở khóa cũng giữ hiệu lực thu hồi phiên cũ | Khóa trong lúc mua, đăng nhập và ghi sau unlock |
| AdminService.exclude/restore | Kiểm quyết định hiện tại → insert audit → FK quyết định trong session | CAS trên quyết định quan sát, trigger bảo vệ loại hạng vĩnh viễn; rollback cả audit nghiệp vụ thành công khi lỗi | Hai Admin quyết định trái nhau, không trao lại Gold |
| AdventureAdminService.save/publish/chapter | Kiểm draft/version/validator → đóng bản active → publish → audit | Khóa chapter/hàng đại diện level_key để giữ cả trường hợp chưa có draft; unique có điều kiện cho key và vị trí | Hai publish, trùng vị trí, lịch sử tham chiếu đúng phiên bản |
| ContentAdminService.editShop/editTemplate/createMission | Xác thực, so dữ liệu đang hiển thị, đổi catalog → audit | So revision hoặc khóa hàng rồi so lại, một transaction với audit, cùng thứ tự khóa với buy | Thay giá và mua, sửa rule đã gán, rollback audit |
| AdminCsvService.export và dashboard | Xác thực Admin, lọc theo range rồi đọc nhiều bảng | Read-only snapshot khi cần đối chiếu nhiều truy vấn; phân trang có khóa thứ tự ổn định | Ghi mới giữa hai trang và thu hồi quyền |
| BackupRestoreService.restore | Kiểm Admin → maintenance → bảo vệ → staging → cutover → thu hồi toàn bộ phiên | Khóa liên JVM, generation lưu ngoài dữ liệu restore, dừng writer trước đổi đích | Hai JVM, import dở, phiên đã mở trước restore |

Mọi lỗi trước commit phải rollback toàn bộ. Deadlock 1213 chỉ thử lại toàn giao dịch có receipt ổn định, tối đa hai lượt với jitter. Với timeout 1205 chủ động rollback toàn giao dịch. Khi kết nối mất lúc commit, truy vấn receipt bằng connection mới, đối chiếu cả payload và actor. Nếu không có chứng cứ quyết định, trả trạng thái cần đối soát, không tự gửi lại thao tác quản trị. Sau commit mới đổi Engine và phát audio/thông báo. Với backup/restore lưu cả trạng thái vận hành ngoài schema bị thay thế.
