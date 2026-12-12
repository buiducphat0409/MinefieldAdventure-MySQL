# Nền tảng MySQL 11A.2

## Quyền kiểm READY của profile triển khai

Hai profile triển khai dùng kiểm kê và định nghĩa trigger qua view metadata điều hành, cùng kiểm journal và canonical DDL V001. Foundation migration vẫn dùng profile operator. [Quyền và thứ tự provision](mysql-deployment-accounts.md#trigger-view-và-readiness).

## Kiểm readiness khi mở Swing MySQL

`MySqlMigration.verifyReady()` kiểm số checkpoint, checksum, định nghĩa và trigger V001 mà không áp migration. `Main --mysql-test` dùng API này trước khi mở GameFrame trên schema test. Để áp hoặc tiếp tục migration dùng CLI MySqlFoundation như hướng dẫn bên dưới. [Launcher và phân hệ](mysql-analytics-administration.md).

## Trạng thái nghiệm thu

Ngày 27/11/2026, runner xác nhận cả minefield_adventure_test và minefield_adventure READY trên MySQL 8.0.46 cổng 3306. Mỗi schema có 26 checkpoint DONE và bốn trigger với DEFINER minefield_dev@127.0.0.1. Đã đối chiếu định nghĩa cùng toàn bộ seed bằng JDBC. Quy trình dưới đây áp dụng khi dựng schema mới hoặc cần xác minh migration đã cài. [Biên bản](test-results.md).

JDBC dùng Connector/J 9.7.0 trên Java 17 và MySQL 8.0.46. Release notes của 9.7.0 hỗ trợ Server 8.0 từ JDBC 4.2 và có các bản sửa sau 8.0.33. Đã đối chiếu mục MySQL Connectors trong CPU tháng 10/2026. 26.10.0 đặt mức hỗ trợ Server 8.4. Quyết định phụ thuộc phiên bản Server do giảng viên quy định. [Release notes 9.7.0](https://dev.mysql.com/doc/relnotes/connector-j/en/news-9-7-0.html) · [CPU tháng 10/2026](https://www.oracle.com/security-alerts/cpuoct2026.html).

## Cấu hình và API

| File và package | Hợp đồng |
|---|---|
| config/migration.example.properties | Khóa mẫu của file ngoài artifact. File .local.properties bị Git ignore. |
| com.minefield.database.MySqlConfig | load() đọc UTF-8 từ config/migration.local.properties. Thuộc tính JVM minefield.mysql.config chọn đường dẫn. Biến môi trường DB_* ghi đè từng khóa. Constructor từ Properties kiểm host, port, hai schema khác nhau, account và TLS. Thông báo lỗi chỉ chứa tên khóa. Giá trị tuân theo escape Java Properties. |
| com.minefield.database.MySqlConnectionFactory | Constructor nhận config và lựa chọn schema test/main. schema() trả tên đích, url() không chứa thông tin xác thực. open() trả Connection JDBC cần đóng. DriverManager nhận thông tin xác thực qua Properties, mã lỗi SQLState/vendor được giữ mà không kèm exception gốc khi kết nối thất bại. |
| com.minefield.database.MySqlMigration | Constructor nhận factory. initialize() đọc năm resource, giữ advisory lock, kiểm catalog và lịch sử, chạy DDL và seed. Hook AfterDdl package-private phục vụ thử dừng JVM sau DDL. |
| com.minefield.database.MySqlFoundation | main nhận probe, migrate hoặc trigger-sql và test/main. probe chỉ đọc metadata và quyền. migrate trả READY khi cả bốn trigger đã được kiểm. trigger-sql đọc checkpoint và in DDL có DEFINER theo CURRENT_USER. |
| MySqlFoundationIT | Profile mysql-it yêu cầu Server 8.0.46 và xác thực thật. Có thể chỉ định cổng loopback của tiến trình test độc lập bằng minefield.mysql.it.port, mặc định 3306. Các fixture ghi kiểm tra JDBC URL, current user và catalog, riêng schema minefield_adventure_test. Thiếu cấu hình hoặc server là lỗi. |
| pom.xml | Maven quản lý Connector/J; SQLite JDBC tiếp tục dùng cho launcher 0.7.0 và suite hồi quy cũ. Profile mysql-it chọn suite MySQL. Thuộc tính minefield.build.directory hỗ trợ clean trong cây build cô lập. |

Connection có autocommit mặc định và READ COMMITTED. Factory đặt UTC, utf8mb4 qua UTF-8, timeout kết nối 5 giây và socket 20 giây. Service về sau sở hữu transaction và chuyển cùng một connection xuống DAO. JDBC giữ PreparedStatement và generated keys. Mất kết nối trả lỗi cho caller để đối soát nghiệp vụ trước khi thử lại. Loopback dùng REQUIRED, phiên thực đo TLS 1.3. VERIFY_IDENTITY dùng CA tin cậy và kiểm tên/IP trên SAN. Thí nghiệm với CA hiện tại chỉ xác minh trường hợp từ chối khi thiếu trust. Host ngoài loopback yêu cầu VERIFY_IDENTITY. File mật khẩu ở ngoài resource và ngoài JAR.

## Baseline và tài nguyên

| Resource trong database/mysql | Vai trò |
|---|---|
| history.sql | schema_history PK (version,step), checksum, mô tả, STARTED/DONE và thời gian UTC. |
| V001__baseline.sql | 23 bảng nền V010 và view analytics_sessions; giữ FK RESTRICT theo mặc định InnoDB. |
| V001__catalog.sql | Seed cố định từ SQLite V010 và manifest Campaign. Một transaction lưu seed cùng DONE. |
| V001__triggers.sql | Một nhóm bốn trigger kiểm tính hợp lệ vĩnh viễn và nhật ký Admin bất biến. |
| V001__definitions.properties | SHA-256 định nghĩa SHOW CREATE do MySQL 8.0.46 chuẩn hóa. Bỏ bộ đếm AUTO_INCREMENT, tên schema cục bộ, DEFINER view và thứ tự khai báo index. Định nghĩa FK, CHECK, UNIQUE và biểu thức vẫn được kiểm. |

Baseline có 161 cột nghiệp vụ gồm 153 cột nguồn và 8 cột kỹ thuật. schema_history có 7 cột riêng. Server đếm 63 index, gồm PK và index hỗ trợ FK. Đối chiếu toàn bộ 153 cột gốc trong bảng ánh xạ 11A.1. Baseline dùng BIGINT cho ID, seed, epoch, số dư, số lượng và thời lượng, TINYINT cho cờ, DATE cho ngày, DATETIME(6) UTC cho mốc. JSON dùng LONGTEXT có CHECK theo từng cột nguồn để giữ byte và đủ dung lượng Snapshot. utf8mb4_0900_bin là mặc định của bảng, có đối chiếu NO PAD cho ID và mã. Username giới hạn ASCII và đối chiếu ascii_general_ci theo tập ký tự hợp lệ trong AccountService. Dữ liệu không đi qua Service phải được tiền kiểm độ dài, ký tự và khoảng trắng khi import. Password_hash giữ nguyên chuỗi thuật toán, salt và tham số PBKDF2. Các FK dùng cùng kiểu và đối chiếu ở hai đầu.

Bốn unique index có điều kiện dùng khóa sinh NULL cho bản ghi ngoài điều kiện. adventure_levels giữ active_key, active_position, draft_key. game_sessions giữ official_day. MySQL cho phép nhiều NULL trong UNIQUE, vì vậy có thể có nhiều lượt luyện Daily. Thêm sequence AUTO_INCREMENT trên game_sessions, transactions, item_usage_logs và reward_claims. Import phải chép rowid SQLite vào sequence tương ứng, sau đó đặt bộ đếm cao hơn giá trị lớn nhất. ORDER BY phải dùng sequence hoặc khóa phân định sẵn. Các index lọc phục vụ ranking, progression và kết quả theo version trở thành composite index. Index theo mốc thống kê dùng (user_id,ended_at,started_at) và view vẫn tính COALESCE. Tinh chỉnh truy vấn EXPLAIN thuộc 11A.3c.

analytics_sessions giữ CTE dữ kiện, lý do không hợp lệ và quyết định Admin. JSON_UNQUOTE/CAST đưa số về kiểu SQL, CASE đưa boolean về 1/0. So sánh NULL-safe dùng <=>, tọa độ giữa dùng DIV. SQL SECURITY INVOKER giữ quyền đọc của caller. Bốn trigger dùng SIGNAL SQLSTATE 45000. Chúng ngăn bật lại rank_eligible, bỏ rank_exclusion và sửa/xóa Admin audit.

Seed có 7 chế độ, 4 preset, 5 chương, 30 màn chính thức, 8 vật phẩm và giá bán, 55 thành tích, 7 nhiệm vụ ngày và 6 nhiệm vụ tuần. Tất cả ID màn theo slot, JSON chụp từ Campaign.route() qua Gson như tầng SQLite. Không tạo tài khoản hoặc tiến trình. Seed viết bằng INSERT trong cùng transaction với checkpoint, có tiền kiểm bảng catalog rỗng. Khi checkpoint DONE, lần khởi tạo sau kiểm cấu trúc và bảo toàn thay đổi catalog hợp lệ.

## Migration và phục hồi

GET_LOCK nhận tên theo SHA-256 schema và giữ cùng connection tới khi RELEASE_LOCK. Trình chạy tính checksum V001 trên năm resource sau chuẩn hóa LF. Nó kiểm journal tuần tự, version, checksum và định nghĩa các object trước khi áp dụng. Mỗi DDL ghi STARTED trước vì MySQL implicit commit. Nếu JVM dừng giữa chừng, bước STARTED có object hợp lệ được xác nhận DONE, bước STARTED thiếu object chạy tiếp. Object lạ, version mới, thiếu object đã DONE, định nghĩa sai hoặc checksum khác đều dừng. Nâng cấp tương lai cần thêm migration mới và lịch sử thay vì đổi file V001 đã áp dụng.

Trong môi trường đang dùng, log_bin bật và log_bin_trust_function_creators tắt. CREATE TRIGGER trả lỗi 1419 dưới tài khoản minefield_dev. Runner dừng ở checkpoint triggers với 25 bước trước đó đã DONE. Từ Workbench, quản trị viên chạy file ứng với schema đang chờ. Hai script được lưu ngoài target, sinh từ resource V001 và đối chiếu nội dung. Chúng chỉ tạo bốn trigger với DEFINER minefield_dev@127.0.0.1. Lần chạy migrate tiếp theo kiểm lại tên, bảng, event, timing và nội dung trước khi xuất READY. Kiểm tra DEFINER trong SHOW TRIGGERS. [Script test](../scripts/install-v001-triggers-test.sql) · [Script chính](../scripts/install-v001-triggers-main.sql) · [Quy tắc binary logging](https://dev.mysql.com/doc/refman/8.0/en/stored-programs-logging.html).

## Lệnh vận hành

Chạy tại D:/MinefieldAdventure-MySQL. Có thể thay target bằng thư mục build riêng khi đã chọn minefield.build.directory.

~~~powershell
mvn test
mvn package
java -cp "target/classes;target/lib/*" com.minefield.database.MySqlFoundation probe test
java -cp "target/classes;target/lib/*" com.minefield.database.MySqlFoundation probe main
java -cp "target/classes;target/lib/*" com.minefield.database.MySqlFoundation migrate test
mvn -Pmysql-it test
~~~

Nếu migrate test gặp 1419, chạy script test bằng phiên Workbench quản trị, chạy lại migrate test rồi chạy profile mysql-it. Khi test đạt và main còn trống, chạy migrate main. Nếu gặp 1419 trên main, dùng script chính và chạy lại migrate main. Hai script mặc định dành cho tên schema và account trong cấu hình mẫu. Nếu đổi tên, dùng lệnh trigger-sql test hoặc trigger-sql main để xuất SQL từ checkpoint đang STARTED.

Trong Workbench làm mới Schemas, mở Tables và Views. Chạy SELECT version,step,description,state FROM schema_history ORDER BY step để kiểm đủ 26 bước DONE. Kiểm SHOW TRIGGERS và SELECT COUNT(*) FROM adventure_levels. Các lần chạy tiếp trên schema READY xác minh cấu trúc hiện có. Trước 0.8.0 sẽ tách minefield_app CRUD tối thiểu và account bảo trì. Launcher Swing 0.7.0 dùng SQLite trong giai đoạn chuyển DAO. [Quy trình trên máy thành viên](mysql-setup-guide.md).
