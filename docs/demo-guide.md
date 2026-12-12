# Kịch bản demo Minefield Adventure

## Demo RC4 và bảo vệ đồ án

Chuẩn bị fixture riêng và một Admin thử trước buổi trình bày. Mở RC4, chỉ rõ banner READY, chạy Guest để cho thấy giới hạn quyền, rồi đăng nhập PLAYER và mở một ván có History/Save/Load. Dùng bài Training để trình bày proof Solver. Sau đó mở Campaign, Replay qua lượt sử dụng vật phẩm, đối chiếu kho và số dư. Cuối buổi mở Admin, lọc thống kê, xem audit và giải thích Backup/Restore. Nếu diễn cutover trực tiếp, dùng fixture mới có candidate seed và ghi lại generation 1. [Cài đặt Eclipse](eclipse-guide.md) · [Bàn giao RC4](handoff-10b2-to-10b3.md)

| Câu hỏi có thể gặp | Trả lời dựa trên mã |
|---|---|
| Vì sao dùng Swing và MySQL JDBC? | Swing/Graphics2D cho desktop Windows offline và vòng đời cửa sổ chủ động. JDBC cho phép Service quyết định transaction, kiểm metadata và phân quyền ở MySQL, đồng thời duy trì backend SQLite cho test và import. |
| Có bảng xếp hạng thì game online hay offline? | Game là ứng dụng desktop offline khi chạy cùng MySQL trên máy cài. Máy vẫn cần dịch vụ MySQL đang chạy. Bảng xếp hạng so sánh các tài khoản trong cùng catalog. Hai máy dùng hai CSDL riêng có hai bảng riêng. |
| Vì sao ván có gợi ý đứng sau? | Bảng ưu tiên thắng chính thức rồi mới đến thắng luyện. Cột loại kết quả ghi lý do. Gold/XP xét riêng theo chế độ và biên nhận. |
| Quên mật khẩu khi chưa khai email thì xử lý thế nào? | Người chơi tạo mã ngẫu nhiên từ Hồ sơ khi còn đăng nhập được, lưu riêng rồi dùng một lần ở màn Quên mật khẩu. CSDL chỉ lưu dấu SHA-256. Mật khẩu mới dùng PBKDF2 và làm mất hiệu lực phiên cũ. |
| Solver có nhìn mìn khi giải No Guess không? | `Board.observe` chỉ chuyển dữ kiện người chơi quan sát được. `Solver.analyze` suy ra ô chắc chắn hoặc xác suất. `Challenges.prove` chỉ áp dụng proof và phân biệt hết ngân sách với bác bỏ. |
| Vì sao Validator không chỉ tìm đường trên tọa độ? | Một tọa độ có thể đến với HP, tập chìa khóa, cửa đã mở và kho báu khác nhau. Tìm đường trên trạng thái nhiệm vụ mới kiểm được điều kiện mở cửa, thoát và các sao. |
| Hai người gửi cùng một lần dùng đồ thì sao? | Writer đối chiếu owner, session, revision và UUID. Trừ kho, journal và biên nhận cùng giao dịch. Yêu cầu lặp đọc biên nhận, không thực thi lần nữa. |
| Vì sao giới hạn Undo sau kết quả? | Kết quả, slot và thưởng đã chốt. Ván tài khoản không mở lại lịch sử bằng Undo/Redo ở terminal. Khách không có writer SQL nên vẫn luyện tiếp trong RAM. |
| Khi nào dữ liệu khôi phục được dùng? | Chỉ sau khi archive được kiểm, candidate được nạp và route được công bố nguyên tử. Phiên gắn generation cũ phải đăng nhập lại. Thiếu route mà còn dấu phục hồi sẽ dừng. |
| Vì sao Admin game khác root MySQL? | Admin game đi qua role và audit tại Service. Operator SQL chuẩn bị quyền, schema và bootstrap. Runtime chỉ gọi thủ tục đăng ký PLAYER, recovery nạp candidate trong phạm vi riêng. |
| Vì sao bản cũ không mở được archive v4? | v4 chốt revision và tham số hiệu ứng theo lượt đã dùng. Codec RC4 đọc định dạng cũ. Codec 0.8.0 hiểu v1–v3 nên từ chối v4. |
| Vì sao còn D-02 dù EXE đã khởi động? | Có smoke và probe mixer trên máy hiện tại. Biên bản thiết bị nghe và vận hành JAR/EXE trên Windows sạch vẫn đang chờ. |

Các kịch bản có số phiên bản bên dưới là hồ sơ demo lịch sử, ưu tiên quy trình RC4 ở trên khi bảo vệ.

## Chuẩn bị demo MySQL 0.8.0

Kiểm `--mysql-release-check` bằng account phát hành, sau đó mở JAR hoặc app-image từ working directory bất kỳ. Dùng cặp fixture cho diễn tập restore. Tài khoản smoke của hồ sơ local hiện cấp cho schema thử. [Hướng dẫn phát hành](mysql-release-0.8.0.md).

## Demo quyền runtime MySQL 11A.5c

Dùng `--mysql-runtime-check` trước khi mở `--mysql-runtime-test` với profile cục bộ. Bằng chứng đăng nhập demo đã nghiệm thu trên stage/test ở 11A.5b tiếp tục được lưu. Demo trên account SQL hạn quyền chờ provision. [Hướng dẫn](mysql-deployment-accounts.md).

## Demo recovery MySQL

Dùng hai catalog recovery riêng, chọn `--mysql-recovery` và thư mục route dùng chung cho các JVM. Hai schema stage hiện hữu là bằng chứng 11A.5a. [Lệnh chạy và chuẩn bị dữ liệu](mysql-backup-restore.md#provision-và-lệnh-vận-hành).

## Demo trên dữ liệu SQLite đã chuyển

Dùng `VerifyMigratedDemoAccounts.java` với hồ sơ demo SQLite cục bộ để kiểm vai trò trên schema `minefield_adventure_stage`. Hồ sơ cục bộ phân biệt trạng thái tài khoản nguồn, test và staging. [Hướng dẫn import](mysql-data-migration.md).

Lượt chốt 11A.5a đã xác nhận PLAYER và ADMIN trên `minefield_adventure_stage` bằng tài khoản từ ảnh 11A.1. Cặp tài khoản smoke riêng của `minefield_adventure_test` cũng đăng nhập thành công qua `MySqlSmokeAccounts.java verify`. Cả hai lượt kết nối cổng 3306. [Biên bản và lệnh](test-results.md#xác-nhận-11a5a-trên-cổng-3306--30112026).

## JAR kiểm chứng 11A.3c

Từ gốc workspace MySQL, dùng Java 17 và schema test READY. Để `lib` cùng thư mục với JAR.

~~~powershell
java -jar target/11a3c/minefield-adventure.jar --mysql-test
java "-Dminefield.language=en" -jar target/11a3c/minefield-adventure.jar --mysql-test
java -cp "target/11a3c/minefield-adventure.jar;target/11a3c/lib/*" scripts/MySqlSmokeAccounts.java verify
~~~

Dùng PLAYER mở trang chủ, thống kê và phát lại kết quả. Dùng ADMIN mở Dashboard, bảng hạng công bố, các tab nội dung và lịch sử. Tab backup ghi mốc 11A.5. `DEMO_ACCOUNTS.local.md` giữ thông tin đăng nhập trên máy. [Kết quả](test-results.md).

## Smoke MySQL 11A.3b

Hai tài khoản game hiện có đã đăng nhập lại từ JAR 11A.3b trên schema test. Dùng hồ sơ local đã Git ignore. Bản JAR smoke nằm tại target/11a3b.

~~~powershell
$cp = "target/11a3b/minefield-adventure.jar;target/11a3b/lib/*"
java -cp $cp scripts/MySqlSmokeAccounts.java verify
mvn -Pmysql-it "-Dtest=MySqlAdventureEconomyIT" test
~~~

Suite chơi đủ 30 màn bằng Engine và Service, thử Store, 6 hiệu ứng, hai skin/theme và các giao dịch thưởng. [Giới hạn launcher](mysql-adventure-economy-progression.md).

## Smoke MySQL 11A.3a

Tài khoản game PLAYER và ADMIN nằm trong DEMO_ACCOUNTS.local.md đã Git ignore. Schema được cấp phép là minefield_adventure_test. Trạng thái AVAILABLE ghi sau khi đăng nhập cả hai qua AccountService thật. Dùng verify để đối chiếu trạng thái sau khi mở lại terminal.

~~~powershell
$cp = "target/11a3a/minefield-adventure.jar;target/11a3a/lib/*"
java -cp $cp scripts/MySqlSmokeAccounts.java verify
mvn -Pmysql-it "-Dtest=MySqlAccountSwingIT" test
~~~

Tại máy mới, Maven package tạo target/minefield-adventure.jar và target/lib. Dùng classpath đó với prepare khi cần tạo hai tài khoản smoke trong schema test chưa có Admin. Chạy từ gốc workspace với config/migration.local.properties hiện có. File local phục vụ kiểm thử và nằm ngoài artifact. [Thiết lập máy](mysql-setup-guide.md).

## Kiểm thử và demo 0.7.0

Dùng tài khoản Player và Admin trong hồ sơ nội bộ ở gốc dự án. Thư mục demo có thể chỉ định bằng VM argument `-Dminefield.data=<thư mục demo>`. Mở Classic, đặt cờ, đổi Giảm chuyển động và thử các mức Âm thanh ngay trong ván. Sau đó mở Adventure để thử bước chân và chuyển nhạc. Đăng nhập Admin từ hồ sơ riêng. Dùng bản sao SQLite riêng khi diễn các thao tác ghi hoặc bảo trì.

Bản JAR và EXE 0.7.0 đều đã đăng nhập hai vai trò trên các bản sao SQLite. Thư mục phát hành là `target/release-0.7.0`. Mở EXE trong app-image hoặc dùng Java 17 chạy `java "-Dminefield.data=<thư mục demo>" -jar target/release-0.7.0/minefield-adventure.jar` với thư mục lib bên cạnh.

## Chạy thử giao diện 10A.1

1. Mở `DEMO_ACCOUNTS.local.md` tại gốc dự án để tìm thư mục SQLite demo và thông tin đăng nhập riêng của nhóm.
2. Giữ `lib` cạnh `target/10a1/minefield-adventure.jar` và chạy bằng Java 17 từ gốc dự án. Thay tên thư mục bên dưới bằng thư mục ghi trong hồ sơ nội bộ.

```powershell
java "-Dminefield.data=data/<thư-mục-demo>" -jar target/10a1/minefield-adventure.jar
```

Nếu thiết lập trên máy mới và chưa có hồ sơ demo cục bộ, khởi tạo hai vai trò qua AccountService. Lệnh tạo một thư mục dữ liệu mới trong `data`, thử đăng nhập hai vai trò và ghi thông tin vào file nội bộ đã Git ignore.

```powershell
java -cp "target/10a1/minefield-adventure.jar;target/10a1/lib/*" scripts/CreateDemoAccounts.java
```

Đăng nhập Player để chọn Sáng/Tối trong hồ sơ, mở Campaign, chơi để kiếm Gold và trang bị đồ sở hữu. Đăng nhập Admin để xem Level Editor theo tileset, các tab quản trị và sao lưu. [Ảnh giao diện](screens-10a1/README.md).

## Khởi động

- Windows chạy `target/release-0.6.0/app-image/MinefieldAdventure/MinefieldAdventure.exe`. Giữ thư mục `app` và `runtime` cạnh EXE.
- Để trình diễn bằng database tạm với launcher Windows, dùng JVM option trong tiến trình PowerShell mới. Mỗi buổi có thư mục riêng.

```powershell
$env:JAVA_TOOL_OPTIONS = "-Dminefield.data=$env:TEMP/minefield-060-demo"
& .\target\release-0.6.0\app-image\MinefieldAdventure\MinefieldAdventure.exe
Remove-Item Env:JAVA_TOOL_OPTIONS
```

- Để chạy JAR với Java 17, giữ nguyên thư mục `lib` cạnh JAR.

```powershell
java "-Dminefield.data=$env:TEMP/minefield-060-demo" -jar target/release-0.6.0/minefield-adventure.jar
```

- Trong Eclipse chọn JavaSE-17, **Import → Existing Maven Projects**, rồi **Maven → Update Project**. Chạy `com.minefield.Main` với VM argument `-Dminefield.data=<thư mục demo>`. [Thiết lập Eclipse](eclipse-guide.md).
- Quy trình SQLite lịch sử dùng tài khoản demo cục bộ. Bản MySQL 0.8.0 tạo Admin theo [lệnh triển khai riêng](mysql-release-0.8.0.md#khởi-tạo-quản-trị-viên-đầu-tiên). Dùng fixture/demo riêng để diễn hai vai trò.

## Trình tự đề xuất

1. **0–2 phút** · Đăng nhập Player. Mở Classic, thao tác mở ô và cắm cờ. Mở Custom để chọn kích thước/mật độ, rồi mở Training để xem bài tập và dùng Undo/Redo.
2. **2–4 phút** · Mở No Guess và thử gợi ý. Mở Time Attack để xem đồng hồ. Trên tài khoản demo có ít nhất 100 Gold, vào Daily và bấm **Tự giải / tiếp tục** để xác nhận phí một lần. Nếu Solver dừng vì chưa có nước chắc chắn, dùng **Phân tích / gợi ý** để xem lựa chọn. Sau khi thắng, xem thưởng ván và nhiệm vụ **Thử thách hôm nay** trên trang chủ nếu nhiệm vụ đã được giao.
3. **4–7 phút** · Mở Adventure, trình bày năm chương, 30 màn và ba mức sao. Chơi màn đầu, lưu giữa ván, tải lại và hoàn thành. Từ lịch sử mở Replay, kéo thanh thời gian.
4. **7–9 phút** · Mở Shop, mua vật phẩm bằng Gold đã kiếm và dùng trong Adventure. Mở Tiến trình, xem XP/cấp độ, thành tích và nhiệm vụ ngày/tuần, nhận một thưởng đã đủ điều kiện. Mở Thống kê rồi Xếp hạng.
5. **9–12 phút** · Đăng xuất, đăng nhập Admin. Mở Dashboard, người chơi và kết quả có Replay. Chọn một màn Adventure, xem Tile Map, tạo bản nháp từ cấu hình, kiểm chứng và đọc riêng kết quả đường thắng, đường ba sao và suy luận. Hiển thị audit của thao tác.
6. **12–15 phút** · Mở Nội dung để tìm vật phẩm, thành tích và nhiệm vụ. Vào Lịch sử, lọc một người chơi và xuất CSV. Trong DB demo, sao lưu vào thư mục thử, thay đổi hồ sơ hoặc giá rồi khôi phục bản đã kiểm. Mở lại ứng dụng, đăng nhập và đối chiếu dữ liệu cũng như tệp bảo vệ.

Các ảnh và dữ liệu trên máy demo xuất phát từ lượt chơi trong database riêng. [Thao tác Admin](admin-system.md) · [Khôi phục chi tiết](backup-restore.md).
