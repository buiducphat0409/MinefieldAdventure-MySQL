# Sổ phát hiện kiểm toán 10B.1a–d

Các trạng thái bên dưới dùng cho 10B.2. Dòng mã của phát hiện ban đầu tính theo snapshot 0.8.0. Đường dẫn Java ngắn bắt đầu tại src/main/java/com/minefield, đường dẫn test tại src/test/java/com/minefield. “Qua mã” nghĩa là đã lần theo điều kiện và kết quả trong nguồn. “Rủi ro” không khẳng định đã xảy ra sự cố.

## Trạng thái sau 10B.2.8

25/26 phát hiện đã đóng. D-02 còn mở ở mức Medium trong khi chờ biên bản nghe âm thanh bằng runtime ứng viên và chạy trên Windows sạch. Phần mô tả và trạng thái gốc bên dưới ghi theo thời điểm kiểm toán.

10B.4 giữ trạng thái trên. Ứng viên 1.0.0 dùng đúng runtime đã ghim, đã chạy JAR/EXE trên máy kiểm và có checksum riêng. D-02 chờ kết quả thực tế với gói 1.0.0. [Hồ sơ ứng viên](release-1.0.0.md)

| Nhóm | Đã đóng | Còn mở |
|---|---|---|
| A | A-01 đến A-12 | — |
| B | B-01 đến B-05 | — |
| C | C-01 đến C-05 | — |
| D | D-01, D-03, D-04 | D-02 |

Xem điều kiện phát hành và quy trình kiểm Windows sạch trong [bàn giao 10B.3](handoff-10b2-to-10b3.md).

### A-01 · Low · Vòng phụ thuộc kiểu giữa Service, DAO và UI

**10B.2.5 · Đóng.** Chuyển dữ liệu lịch sử và hồ sơ hiển thị sang `model`, bộ nạp bundle sang `i18n`. `jdeps --multi-release 17` xác nhận các cạnh được nêu trong phát hiện đã chuyển sang kiểu dùng chung. Kiểm lịch sử CSV trên hai DB và đổi ngôn ngữ qua Swing. [Biên bản](test-results.md).

**Vị trí và điều kiện kiểm.** dao/AdminHistoryDao.java:3–4 lấy Event/HistoryFilter từ DataAdminService, service/DataAdminService.java:30 gọi ngược AdminHistoryDao.list. view/AccountPanel.java:5 dùng AccountDao.Profile, dòng 190 gọi Main.messages trong khi Main.show:129 tạo GameFrame.  
**Nguyên nhân và tác động.** Hợp đồng dữ liệu nằm trong lớp triển khai. Sửa bộ lọc phải biên dịch lại cả tầng đọc dữ liệu lẫn tầng nghiệp vụ. Đây là chi phí bảo trì, chưa ghi nhận lỗi chạy.  
**Bằng chứng và độ chắc chắn.** Cao, qua mã và đồ thị bytecode ở A2. **Khắc phục và kiểm lại.** Chuyển kiểu dùng chung và bộ nạp bundle về vị trí độc lập khi chỉnh phân hệ. Kiểm quy tắc phụ thuộc cùng các test lịch sử và bản địa hóa. **Trạng thái** mở.

### A-02 · Medium · GameFrame tập trung khởi tạo mode, lưu phiên và vòng đời cửa sổ

**10B.2.5 · Đóng.** `GameController` giữ quy tắc tạo và mở bàn, `GameStorage` giữ worker và hàng lưu. GameFrame điều phối chuyển card sau khi lưu được xác nhận. Swing kiểm Advanced Modes, Replay và tình huống chuyển màn cùng lúc đóng cửa sổ. Khi MySQL báo lỗi lưu, UI giữ ván để thử lại. Đăng nhập lại đọc đúng slot sau lần thử thành công. [Biên bản](test-results.md).

**Vị trí và điều kiện kiểm.** view/GameFrame.java:169, 234, 540, 901, 922 và 955. Lần từ start đến begin, changed, persist và windowClosing cho ván đang ghi. Constructor dài 103 dòng tính cả listener, xử lý nhiều trách nhiệm.  
**Nguyên nhân và tác động.** Frame sở hữu controller, writer, worker, đồng hồ, phản hồi phần thưởng và quy tắc mở đầu Time Attack. Thay đổi điều hướng hoặc đóng cửa sổ đụng đường ghi và phản hồi cuối ván. Rủi ro hồi quy, chưa tái hiện mất dữ liệu.  
**Bằng chứng và độ chắc chắn.** Cao về phân bố mã, trung bình về hậu quả. **Khắc phục và kiểm lại.** Tách khởi tạo mode và điều phối lưu theo vòng đời, giữ callback EDT; thêm ca đóng/chuyển màn khi save đang chờ và so trạng thái khi đăng nhập lại. **Trạng thái** mở.

### A-03 · Low · Sáu mã vật phẩm được ánh xạ độc lập

**10B.2.6 · Đóng.** Sáu mã ổn định ở `AdventureEngine.Item`. View và Service dùng cùng mã. Regression đối chiếu đủ sáu mã trong seed V001, icon thực và sáu giao dịch tiêu hao trên MySQL. [Biên bản](test-results.md).

**Vị trí và điều kiện kiểm.** view/AdventurePanel.java:170–181, constructor dựng icon, và service/GameService.java:164–173, itemCode cho nghiệp vụ. Đối chiếu hai switch trên cùng Item.  
**Nguyên nhân và tác động.** Hai bảng chuyển enum sang chuỗi giống nhau, gồm EXTRA_TIME → extra-time. Đổi mã ở một nơi có thể hiển thị sai biểu tượng dù ghi kho đúng. Hiện sáu mã khớp.  
**Bằng chứng và độ chắc chắn.** Cao về trùng lặp, rủi ro khi đổi catalog. **Khắc phục và kiểm lại.** Dùng một mã nghiệp vụ ổn định cho lookup, giữ việc vẽ icon ở View. Duyệt sáu Item qua tài nguyên và catalog. **Trạng thái** mở.

### A-04 · Medium · Đổi ngôn ngữ hồ sơ chỉ cập nhật một phần cửa sổ

**10B.2.7 · Đóng.** AccountPanel truyền locale tới GameFrame rồi dựng lại Home và dùng cùng bundle khi mở card. Hồi quy Swing kiểm Việt ↔ Anh, Home, Shop và đăng nhập lại. [Biên bản](test-results.md).

**Vị trí và điều kiện.** Main.main:33 và view/GameFrame.java:45,173–174,197–214,273–274 giữ bundle lúc mở launcher. Trong view/AccountPanel.java:187–193,238–248, đăng nhập tài khoản MySQL có sở thích khác launcher hoặc đổi ngôn ngữ trong hồ sơ rồi vào Chơi.  
**Nguyên nhân, tác động và bằng chứng.** changeLanguage lưu qua Service, showProfile chỉ gán words của AccountPanel. GameFrame.chooseMode:282–290 và các card con vẫn dùng bundle của frame. Có thể thấy hồ sơ tiếng Anh và màn chọn chế độ tiếng Việt trong cùng phiên. MySqlAccountSwingIT:43–68 đặt panel vào JFrame riêng, kiểm nhãn hồ sơ. **Chắc chắn** cao qua mã, chưa thao tác trực quan lại. **Khắc phục** truyền thay đổi locale đến frame và làm mới các card, giữ session. **Test** chạy GameFrame vi → hồ sơ en → Home → Shop → đăng nhập lại, kiểm cả hai chiều. **Trạng thái** mở.

### A-05 · Medium · Replay Adventure thiếu lùi một bước, tua vị trí và tốc độ

**10B.2.7 · Đóng.** Replay có lùi bước, timeline và 0,5×/1×/2×/4×. Worker dựng lại journal khi tua, bỏ yêu cầu cũ khi người dùng tua tiếp. Swing kiểm trước/sau lượt hồi máu ở bốn tốc độ, kho và biên nhận giữ nguyên. [Biên bản](test-results.md).

**Vị trí và điều kiện.** view/AdventurePanel.java:114–142 và tick/stepReplay:315–341, so với view/LibraryPanel.java:205–207,260,285–303 cho bàn dò mìn. Mở bản ghi Adventure nhiều lượt từ lịch sử và muốn xem lại một lượt giữa ván.  
**Nguyên nhân và tác động.** Trình phát riêng chỉ trở về đầu, tiến một lượt, phát/tạm dừng theo thời gian thực. Để lùi một bước phải phát lại từ đầu. Đặc tả §12 yêu cầu seek và 0.5x/1x/2x/4x. Journal và khôi phục trạng thái vẫn có bằng chứng. **Chắc chắn** cao qua mã. **Khắc phục** thêm điều khiển timeline trên archive chỉ đọc. **Test** tua hai chiều qua lượt dùng đồ rồi phát ở bốn tốc độ, kiểm snapshot, stock và receipt. **Trạng thái** mở.

### A-06 · Medium · Lịch sử ván của người chơi thiếu bộ lọc khoảng ngày

**10B.2.7 · Đóng.** History lọc theo ngày bắt đầu ở múi giờ Việt Nam, kết hợp mode, độ khó, kết quả và tìm kiếm. MySQL kiểm hai phía nửa đêm, 21 bản ghi qua hai trang, tiêu chí kết hợp và cách ly owner. [Biên bản](test-results.md).

**Vị trí và điều kiện.** view/LibraryPanel.java:98–120,166–181 → service/GameService.java:414–419 → dao/GameDao.java:193–215. Chọn History với hai ván hai bên ranh giới ngày.  
**Nguyên nhân và tác động.** API nhận text, mode, state và page. Difficulty và started_at nằm trong chuỗi tìm kiếm, không có khoảng bắt đầu/kết thúc và tiêu chí độ khó riêng có thể kết hợp. Filter trong AnalyticsPanel:249–265 phục vụ báo cáo, StatisticsService.records:35 phục vụ kỷ lục. Người chơi không thể lấy chính xác trang lịch sử thỏa tất cả tiêu chí §16. **Chắc chắn** cao qua mã. **Khắc phục** truyền filter có cấu trúc đến truy vấn phân trang. **Test** biên hai ngày, độ khó, mode, kết quả, nhiều trang và cô lập owner. **Trạng thái** mở.

### A-07 · Low · Thiếu Splash Screen trong tuyến khởi động phát hành

**10B.2.7 · Đóng.** Launcher GUI mở Splash trên EDT trước kiểm READY. Hồi quy Swing kiểm trạng thái chờ, bàn giao đến GameFrame và nhánh đóng Splash trước hộp lỗi tiếng Việt. [Biên bản](test-results.md).

**Vị trí và điều kiện.** MASTER_PROMPT.md:1050, Main.main:39–50 và show:125–130, GameFrame constructor:215–230. Khởi động ứng dụng với cấu hình hợp lệ.  
**Nguyên nhân và tác động.** Việc kiểm READY hoàn tất trước khi tạo cửa sổ. Card đầu là account; rà POM, script đóng gói, resource và Java không có splash/manifest tương ứng. Thiếu màn yêu cầu trong §19 và phản hồi trực quan ở thời gian chờ khởi động. **Chắc chắn** cao qua mã/packaging. **Khắc phục** thêm phản hồi khởi động và đóng đúng lúc sẵn sàng hoặc lỗi. **Test** khởi động nguội, thành công/chậm/thất bại, kiểm vòng đời hai cửa sổ. **Trạng thái** mở.

### A-08 · Medium · Giá sửa được nhưng thông số hiệu ứng vật phẩm không đi vào luật chơi

**10B.2.6 · Đóng.** Form Admin sửa được sáu thông số và tăng revision. Engine chốt hiệu ứng ở lần tiêu hao. MySQL kiểm hai cấu hình HEAL/EXTRA_TIME, từ chối tham số sai và chỉnh trên phiên bản cũ, đọc lại archive trước/sau đổi và gửi lại UUID. Test Engine kiểm phối hợp khiên, dò mìn, đèn, hồi máu, thời gian và hoàn tác. [Biên bản](test-results.md).

**Vị trí và điều kiện.** src/main/resources/database/mysql/V001__catalog.sql:20–28 mô tả heal và extra-time. service/ContentAdminService.java:21,41 định nghĩa trường chỉnh sửa, adventure/AdventureEngine.java:238,263–279 thi hành hiệu ứng. Đối chiếu trường seconds của catalog với nhánh EXTRA_TIME.  
**Nguyên nhân và tác động.** ShopEdit cho sửa giá và nội dung. Engine luôn cộng 30.000 ms, HEAL luôn cộng một HP. Không có luồng Admin → cấu hình → hiệu ứng như §13 yêu cầu. Việc đổi giá vẫn có hiệu lực. **Chắc chắn** cao qua mã cho hai thông số. **Khắc phục** lập phiên bản hiệu ứng dùng khi bắt đầu/dùng đồ, đóng băng giá trị ở journal để giữ replay cũ. **Test** hai phiên bản cấu hình, nạp/replay archive trước đổi và dùng đồ sau đổi. **Trạng thái** mở.

### A-09 · Low · Kích thước ô và phím điều khiển chưa là tùy chọn theo tài khoản

**10B.2.7 · Đóng.** Ô, cách di chuyển, phím và dấu hỏi được lưu trong settings theo người chơi. Ca MySQL đối chiếu hai người qua Service mới và phím xung đột. Swing xác nhận ô và binding, đổi ô qua form, đăng nhập lại và mặc định khách. Dấu hỏi tác động bàn Custom và Training tự do mới, preset thi giữ cấu hình chính thức. [Biên bản](test-results.md).

**Vị trí và điều kiện.** view/GameFrame.java:1188–1200 (showGame), view/BoardCanvas.java:99–105,185–187, view/AdventurePanel.java:94–98. Chọn zoom, mở bàn khác cùng cỡ; đối chiếu luồng với AccountService.profileSnapshot:309–317.  
**Nguyên nhân và tác động.** Mỗi canvas chọn lại 48 hoặc 32 theo kích thước bàn. Các binding được dựng từ hằng, màn cài đặt thiếu cơ chế chọn/lưu phím. Có zoom và thao tác bàn phím nhưng §21 yêu cầu lưu tùy chọn người chơi. **Chắc chắn** cao qua mã. **Khắc phục** lưu sở thích đã kiểm tra, xử lý xung đột phím. **Test** hai tài khoản có zoom và phím khác nhau, mở lại ứng dụng, kiểm cả Guest. **Trạng thái** mở.

### A-10 · Medium · Thiếu đối chứng xuyên suốt trên GameFrame với quyền tương đương bản phát hành

**10B.2.8 · Đóng.** GameFrame mở Admin tiếng Việt và Player tiếng Anh trên cùng fixture cấp 54/29 dòng grant. Kiểm màn Shop, Inventory, mở slot và Replay sau cutover, quyền khách và ba mode cho khách. Cùng ca đối chiếu thắng Campaign và giao dịch mua/dùng qua Service, Gold, revision, HP và biên nhận sau mở lại route. [Biên bản](test-results.md).

**Vị trí và điều kiện.** test/view/MySqlAccountSwingIT.java:27–34,43–70 và test/view/DesktopTest.java:774–808 (Shop). Đối chiếu actor SQL, backend, loại cửa sổ và hậu điều kiện. Đọc cùng test/database/MySqlDeploymentAccountsIT.java:56–90.  
**Nguyên nhân và tác động.** 20 biến thể Desktop lịch sử được giao 11A.6, các lượt MySQL chỉ bao phủ các lát cắt. Suite chính dùng SQLite hoặc SQL migration, trong khi fixture quyền hạn chế tập trung vào admin/restore. Có thể bỏ sót sai locale xuyên card hoặc lỗi grant ở một bước gameplay dù các suite riêng đều xanh. **Chắc chắn** cao về khoảng trống; chưa xác nhận lỗi grant. **Khắc phục** lập ánh xạ theo hậu điều kiện, ưu tiên locale, Shop → Inventory → Replay và campaign trên fixture grant release. **Test** so hiển thị, số dư, revision, receipt sau restart ở vi/en cho PLAYER/ADMIN và hành vi Guest. **Trạng thái** mở.

### A-11 · Low · Test bootstrap để lại cấu hình operator trong JVM chạy test

**10B.2.2 · Đóng ở mã nguồn.** Fixture bootstrap đọc đường dẫn tường minh, kiểm cổng 33531 và loopback trước khi kết nối, không gán System property ở JVM cha hoặc con. Regression so giá trị property trước/sau cả khi profile hợp lệ và khi bị từ chối cổng 3306. Ca cạnh tranh hai JVM mới chờ fixture 33531. [Biên bản](test-results.md).

**Vị trí và điều kiện.** test/database/AdminBootstrapIT.java:26,61–63, database/MySqlConfig.java:55–57 (load, đọc minefield.mysql.config). Test cha gán System property cho đường dẫn fixture; finally chỉ dọn process con. Khi một test khác gọi load trong cùng JVM sau ca này, đường dẫn mặc định đã thay đổi.
**Nguyên nhân và tác động.** Trạng thái toàn cục không được khôi phục. Chạy đơn lẻ như 11A.6 không chịu ảnh hưởng; chạy chung fork có thể chọn nhầm fixture hoặc bị guard chặn. **Chắc chắn** cao qua mã với trạng thái property, rủi ro phụ thuộc thứ tự. **Khắc phục** truyền cấu hình tường minh hoặc lưu/khôi phục giá trị cũ trong finally kể cả khi setup lỗi. **Test** đặt property ban đầu có/không có giá trị, chạy kiểm trước/sau trong cùng JVM, kiểm lại đường dẫn mà không mở DB. **Trạng thái** mở.

### A-12 · Low · Trạng thái staging quyết định có kiểm nhánh lỗi migration hay không

**10B.2.3 · Đóng.** Ca import mới bắt buộc READY_TO_IMPORT trên instance mới 33318. Lỗi khi ghi và JVM dừng trước COMMIT giữ digest seed. Lỗi mô phỏng mất ACK sau COMMIT thật trả 08007, rồi STATUS xác minh MATCHED. Ca độc lập trên staging 3306 bắt buộc MATCHED và dừng test nếu tới mốc ghi. Cả hai so digest, UUID/revision của slot và phục hồi qua Service. [Bằng chứng](test-results.md).

**Vị trí và điều kiện.** test/database/MySqlDataMigrationIT.java:80–100, importsOnStagingAcrossRollbackAbruptJvmExitAndRetryThenVerifiesServices. Với đích đã MATCHED, phương thức chấp nhận kế hoạch và bỏ khối READY_TO_IMPORT.  
**Nguyên nhân và tác động.** Một test gộp nhập lần đầu, rollback/crash và retry. Kết quả xanh khi chạy lại trên fixture đã khớp không chứng minh các nhánh lỗi vừa chạy. Bằng chứng lịch sử trên fixture mới vẫn có giá trị. **Chắc chắn** cao qua mã, chưa phát hiện sai dữ liệu. **Khắc phục** tách phép kiểm idempotency khỏi lỗi trước/sau commit, ghi trạng thái đầu và bằng chứng thực thi nhánh. **Test** kiểm riêng trên fixture mới và fixture đã khớp, xác nhận receipt/digest tương ứng. **Trạng thái** mở.

### B-01 · Medium · Đổi mật khẩu chưa thu hồi các phiên đăng nhập khác

**10B.2.2 · Đóng ở mã nguồn.** Phiên lưu fingerprint của digest, đối chiếu trong transaction qua dữ liệu đã có. Đổi thành công thu hồi mọi phiên cũ, kể cả phiên thao tác. Ca MySQL thật với hai JVM xác nhận đổi thất bại giữ phiên, đổi thành công từ chối thao tác ghi của phiên cũ và chấp nhận đăng nhập mới. [Biên bản](test-results.md).

**Vị trí.** service/AccountService.java:23–32,289–299,366–376,399–417; dao/AccountDao.java:87–95. **Điều kiện và tác động.** Nếu đã có hai phiên hợp lệ của cùng người chơi, đổi mật khẩu qua một phiên chỉ thay digest. Phiên kia vẫn thỏa điều kiện issuer, active, generation và lockEvent. Người dùng đổi mật khẩu nhằm kết thúc quyền truy cập cũ cần thêm hành động thu hồi.  
**Nguyên nhân và bằng chứng.** Phiên theo dõi sự kiện khóa và cutover; đổi digest không cập nhật hai dấu mốc này. Đối chiếu đường changePassword với requireActive và test thay mật khẩu (test hiện có kiểm *lần đăng nhập mới*). Chắc chắn cao về hành vi qua mã; đây là rủi ro vòng đời phiên, đặc tả hiện hành quy định rõ thu hồi khi khóa nhưng chưa quy định chính sách khi đổi mật khẩu. **Đề xuất** chốt chính sách thu hồi và dùng phiên bản thông tin xác thực bền vững nếu cần. **Kiểm sau sửa** hai phiên ở hai JVM, trước/sau đổi mật khẩu và khi đổi thất bại. **Trạng thái** mở; chưa tái hiện động trong phiên.

### B-02 · Medium · Readiness của launcher chỉ đối chiếu một phần ma trận quyền

**Đóng sau xác minh trên fixture 33531.** Hai danh tính trả 54/29 dòng grant khớp manifest. Launcher từ chối thiếu grant runtime và thừa grant recovery, báo READY sau khi hoàn nguyên. `VERIFY_IDENTITY` đạt với CA/SAN đúng và từ chối CA khác. Phép kiểm thực tế gồm bootstrap cạnh tranh hai JVM, procedure chỉ tạo PLAYER, quyền SQL được phép và bị từ chối, ACL archive bằng tài khoản vận hành. [Biên bản](test-results.md).

**10B.2.2 · Đã triển khai sửa, còn mở chờ xác minh.** Launcher đọc danh tính hiện hành, role và toàn bộ SHOW GRANTS theo manifest 54 dòng runtime / 29 dòng recovery. Test đối chiếu với script triển khai và bác bỏ quyền thiếu/thừa, role, cột rộng hơn và schema wildcard. Chưa chạy hai danh tính release trên fixture 33531, hiện chưa lắng nghe. Cần chạy ca đọc grant ở 33531 trước khi đóng B-02. [Lệnh xác nhận](admin-guide.md#xác-nhận-trong-fixture-tách-khỏi-phát-hành).

**Vị trí.** Main.readyPresets:116–123, database/MySqlConnectionFactory.java:66–98, scripts/install-11a6-release-grants.sql:28–101. **Điều kiện.** Khi DBA triển khai hoặc thay đổi grant theo đối tượng ngoài phần được kiểm, các quyền users/procedure vẫn có thể đúng.  
**Nguyên nhân và tác động.** Hàm xác minh có kiểm scope rộng, users và routine nhưng không so đầy đủ quyền tối thiểu của từng bảng nghiệp vụ hay danh mục grant recovery. Kiểm hình dạng V001 không thay thế so grant. READY vì thế không chứng nhận ma trận least privilege trọn vẹn, cũng có thể để lỗi thiếu quyền xuất hiện muộn ở một thao tác. Không có bằng chứng grant release hiện tại sai. **Bằng chứng và độ chắc chắn** cao qua mã; E3 có xác minh vận hành riêng. **Đề xuất** kiểm bằng manifest quyền theo từng danh tính/đối tượng và phân biệt thông báo schema READY với grant READY. **Kiểm sau sửa** so manifest chuẩn với fixture metadata sai khác từng loại quyền bằng dữ liệu tổng hợp, sau đó xác nhận danh tính đúng trên fixture MySQL. **Trạng thái** mở.

### B-03 · Medium · Thư mục lưu bản sao bảo vệ kế thừa quyền đọc rộng hơn hai profile

**10B.2.1 · Đóng ở mã nguồn.** Đích archive release phải có ACL chỉ cấp Allow cho chủ sở hữu. Kiểm lần nữa trên tệp rỗng trước khi ghi dữ liệu; atomic move trong cùng thư mục. Windows fixture xác nhận thư mục/tệp đúng chính sách, tệp sau move giữ ACL, và validator từ chối ACL cấp quyền đọc cho principal ngoài owner. Chưa chạy script bằng tài khoản Windows vận hành trên AppData và chưa sửa các archive cũ. [Script và hướng dẫn](admin-guide.md#chuẩn-bị-thư-mục-backup-ở-bản-sửa-10b21).

**Vị trí.** service/MySqlRecoveryService.java:61–69, database/MySqlBackupArchive.java:49–70, database/MySqlRecoveryRoute.java:199–226. **Điều kiện.** Restore hợp lệ tạo thư mục bảo vệ bên dưới route và tạo archive bằng ACL mặc định.  
**Nguyên nhân và tác động.** Trên máy kiểm, DACL của route có ACE Allow ReadAndExecute cho nhóm sandbox với cả ContainerInherit và ObjectInherit. Thư mục bảo vệ chưa tồn tại. Khi kế thừa theo cấu hình đã quan sát, một principal ngoài nhóm vận hành có thể đọc dữ liệu tài khoản/game và digest mật khẩu trong archive mới. File route hiện có quyền đọc kế thừa; chưa thấy quyền ghi của nhóm đó. **Bằng chứng** Get-Acl trên thư mục/file route và call site tạo thư mục/tệp. **Chắc chắn** cao về ACL cha, có điều kiện về archive tương lai; chưa quan sát hoặc đọc archive người dùng. **Đề xuất** provision vùng backup/route/journal có ACL bảo vệ trước khi tạo dữ liệu và kiểm quyền ngay tại đích backup do người vận hành chọn. **Kiểm sau sửa** so DACL của cây/tệp con mới trên fixture Windows bằng descriptor và tệp vô hại. **Trạng thái** mở.

### B-04 · Medium · Trang chủ ghép Gold, XP và slot từ ba thời điểm

**10B.2.3 · Đóng ở mã nguồn.** Home gọi một giao dịch REPEATABLE READ với cùng connection. Đối chứng trên MySQL cho thấy cách đọc cũ có thể ghép Gold 0 với XP 120. Với commit 60 Gold/120 XP xen giữa, phép đọc mới trả cặp 0/0 cùng slot, lần đọc tiếp theo trả 60/120. [Bằng chứng](test-results.md).

**Vị trí và nguyên nhân.** view/GameFrame.java:337–360 gọi GameService.list, ShopService.overview và ProgressionService.overview tuần tự qua ba transaction. Callback dùng Gold của Shop và XP/cấp của Progression. Kiểm cùng session khi vào EDT chỉ bảo vệ danh tính. **Điều kiện và tác động.** Nếu JVM thứ hai của cùng người chơi commit một kết quả tăng cả Gold và XP giữa hai lần đọc, cùng một trang có thể hiện Gold cũ với cấp/XP mới, hoặc nút tiếp tục trỏ đến slot vừa bị đóng. Đọc lại sẽ hội tụ; chưa thấy hỏng dữ liệu. **Bằng chứng và độ chắc chắn.** Đã lần tới từng lời gọi và giá trị gán vào widget; cao về các transaction riêng, có điều kiện về lịch hiển thị. A4-07 ở AccountPanel đã sửa, Home là entry point khác. **Đề xuất** lấy HomeData bằng một transaction với cùng connection cho các truy vấn thành phần. **Kiểm sau sửa** giữ barrier giữa các lần đọc, hoàn thành ván từ connection thứ hai, so toàn bộ khung với hai trạng thái hợp lệ trước và sau commit. **Trạng thái** mở, xác nhận qua mã.

### B-05 · High · Khởi động có thể quay về catalog cũ khi mất file route sau cutover

**Vị trí và nguyên nhân.** Main.java:39–48 tạo thư mục route; database/MySqlRecoveryRoute.java:53–65 khởi tạo initial/generation 0 khi file route vắng mặt và cả hai catalog READY. Nhánh khởi tạo không đối chiếu journal của lần chuyển trước. state/validReleaseState chấp nhận generation 0 trên initial. **Điều kiện.** Sau cutover thành công, bản khôi phục thư mục vận hành có journal nhưng thiếu file route. Hai catalog vẫn READY, có thể đã khác nhau từ khi tiếp tục chơi trên candidate. **Tác động.** Launcher có thể phục vụ lịch sử và số dư cũ, rồi để các giao dịch tiếp theo được ghi vào nhánh cũ. Dữ liệu ở candidate vẫn tồn tại; hợp nhất hai nhánh là công việc vận hành. High do chọn nhầm nguồn trên toàn ứng dụng mà readiness vẫn đạt. **Bằng chứng** đường khởi động và thứ tự công bố route/journal; kết quả phép diễn tập độc lập ở B5. **Đề xuất** phân biệt khởi tạo lần đầu với mất route, dừng phục vụ khi dấu vết xung đột và đối soát bằng chứng bền vững độc lập trước khi người vận hành xác nhận catalog. **Kiểm sau sửa** lần đầu, restart nguyên vẹn, có COMMITTED hoặc chỉ PREPARED mà thiếu route, route không hợp lệ và hai JVM mở cùng thư mục; kiểm catalog của connection tiếp theo. **Trạng thái** mở.

**Kết quả B5, 02/12/2026.** Đã tái hiện B-05 trên fixture MySQL 8.0.46 bằng JAR phát hành. SELECT DATABASE() qua route.open cho chuỗi initial/0 → candidate/1 khi mở lại đủ file → initial/0 khi chỉ khôi phục hai journal. Cả hai catalog READY. Độ chắc chắn cao về chọn nhầm catalog trên fixture. Tác động đến số dư/lịch sử có điều kiện. [Biên bản đo và giới hạn](final-audit-security-mysql.md).

**10B.2.1 · Đã sửa và kiểm chứng trên mã nguồn.** Mất route có dấu local hoặc có audit restore tại nguồn hay tài khoản tại candidate sẽ dừng startup. Route và journal còn nguyên được đối chiếu theo generation. 8/8 ca tập trung đạt, gồm 3 ca trên MySQL 3306 cô lập và dừng JVM trước/sau công bố. Hai JVM cùng mở lại sau cutover đều nối candidate generation 1. B-05 đóng cho mã nguồn sửa. Bản phát hành 0.8.0 lưu trữ vẫn có lỗi đã kiểm toán. [Kiểm thử](test-results.md) · [Runbook](mysql-backup-restore.md#khi-route-thiếu-hoặc-mâu-thuẫn).

### C-01 · Medium · Hậu kiểm No Guess có thể lưu kết quả âm khi hết ngân sách một bước

**10B.2.4 · Đóng.** Hậu kiểm phân biệt đạt, bác bỏ và chưa kết luận. Fixture MySQL giữ `NULL` khi bị hủy hoặc khi chạm giới hạn Solver 350 ms trên bàn đã chứng minh. Cùng bàn được thử lại, lưu `1` và có mặt trong bảng hạng sau proof. [Biên bản](test-results.md).

**Vị trí.** engine/modes/Challenges.java, verify; engine/solver/Solver.java, analyze/result; service/StatisticsService.java:75–84; dao/StatisticsDao.java:49–75. **Điều kiện và nguyên nhân.** Solver hết giới hạn trong một bước và không có proof làm thay đổi bàn. verify trả false giống trường hợp thực sự không tiến được. Nếu deadline chung ba giây còn hơn 1 ms, StatisticsService ghi false; pending lần sau chỉ chọn NULL. Giới hạn thời gian cục bộ 350 ms có thể chạm trước hạn chung. **Tác động.** Nếu một lượt hậu kiểm chậm hơn lúc sinh ứng viên, một chiến thắng No Guess hợp lệ có thể bị loại khỏi thống kê/xếp hạng được chứng nhận, không tự thử lại. **Bằng chứng và độ chắc chắn.** Cao về nhánh ghi và điều kiện chọn lại; chưa tái hiện một ván thắng cụ thể bị loại trên MySQL. **Đề xuất** phân biệt chứng minh được, chưa xác định và bằng chứng bác bỏ; giữ trạng thái chờ cho ngân sách hết. **Kiểm sau sửa** cho cùng bàn đã chứng nhận chạy với budget bước thấp rồi bình thường, kiểm lần đầu còn pending và lần sau được xét. **Trạng thái** mở.

**Phép kiểm C-01.** Cùng một bàn được xác nhận trước và sau phép đo. Lần có độ trễ 450 ms trả false khi hạn chung còn 2.541 ms. Việc lưu kết quả âm được xác nhận qua mã. [Bằng chứng C6](final-audit-gameplay.md#c6--kết-quả-kiểm-chứng-tập-trung).

### C-02 · Medium · Undo sau khi kết thúc Custom/Training tạo trạng thái không thể lưu

**10B.2.3 · Đóng ở mã nguồn.** Engine khóa Undo/Redo sau kết quả của ván tài khoản. Khách vẫn luyện tập trong RAM và nhật ký v1 cũ vẫn đọc được. MySQL fixture kiểm WON/LOST cho cả hai mode, từ chối writer dùng revision cũ và giữ nguyên replay, kết quả, không xếp hạng, slot đã đóng và sổ thưởng. Swing xác nhận bài Training khách vẫn Undo sau khi thắng. [Bằng chứng](test-results.md).

**Vị trí.** view/GameFrame.java:922,1204,1294; engine/GameRun.java:66–74,140–154; service/GameService.java:248–267; dao/GameDao.java:129–142. **Điều kiện.** Người chơi đăng nhập kết thúc một ván Custom/Training có memento rồi bấm Undo. **Nguyên nhân.** UI và Engine chỉ xét mode và ngăn Undo, trả bàn sống về trạng thái trước. Writer giữ nguyên UUID, còn GameDao từ chối nối journal của ván terminal đã ghi. **Tác động.** Màn chơi có thể tiếp tục thay đổi trong RAM; autosave/manual save không thể lưu nhánh đó, lịch sử vẫn giữ kết quả cuối trước Undo. Guest không dùng writer. **Bằng chứng** lần đường callback và điều kiện stale revision. **Đề xuất** thống nhất hợp đồng sau terminal; nếu cho luyện tiếp, dùng nhánh practice mới có định danh riêng và giữ receipt cũ. **Kiểm sau sửa** Custom và Training, sau WON/LOST, đối chiếu UI, reopen, journal và số thưởng. **Trạng thái** mở; xem kết quả phép kiểm Engine/DAO ở C6.

**Phép kiểm C-02.** Với JAR 0.8.0 và hai UUID fixture khác nhau, cả CUSTOM và TRAINING đều cho hoàn tác WON → READY nhưng GameDao.write trả SQLSTATE 40001. Đọc lại cùng giao dịch thấy WON tại revision 2, sau rollback kiểm không còn dòng cho mỗi UUID. Đã tái hiện ranh giới Engine/DAO trên MySQL 3306. Việc nút Swing gọi đúng nhánh này được xác nhận qua mã; chưa chạy toàn cửa sổ bằng danh tính release.

### C-03 · Low · Hai màn hình có thể báo chuỗi Daily khác nhau sau khi loại kết quả

**10B.2.4 · Đóng.** Màn Daily và thống kê gọi chung truy vấn ngày thắng chính thức đủ điều kiện. Ba ngày liên tiếp trên MySQL cho chuỗi 3 → 1 → 3 khi loại rồi khôi phục ngày giữa, đồng thời giữ Gold/XP. [Biên bản](test-results.md).

**Vị trí.** view/GameFrame.java:823–838,943–949; service/GameService.java:363–382; dao/StatisticsDao.java:258–273; dao/AdminDao.java:150–154. **Điều kiện.** Người chơi có Daily chính thức đã thắng trong chuỗi hiện tại. Admin loại một kết quả trong chuỗi. **Nguyên nhân.** Màn Daily dùng GameService.streak chỉ lọc WON, official_attempt, rank_eligible. Kiểm duyệt thay admin_exclusion_id. Dashboard dùng analytics_sessions.rejection IS NULL nên bỏ ngày đó. **Tác động.** Hai con số mang cùng ý nghĩa hiển thị có thể lệch sau refresh; kết quả vẫn rời bảng hạng, sổ thưởng không bị sửa. **Bằng chứng** xác nhận qua hai truy vấn và phương thức moderation; chưa chạy lại hành trình trên GUI/MySQL. **Đề xuất** thống nhất định nghĩa và truy vấn hoặc phân biệt rõ chuỗi gameplay với chuỗi xếp hạng. **Kiểm sau sửa** ba ngày official liên tiếp, loại ngày giữa, khôi phục đúng quyết định và đối chiếu hai màn. **Trạng thái** mở.

### C-04 · Medium · Admin chỉ thay phiên bản trong slot; thiếu quản lý vòng đời màn độc lập theo §17

**10B.2.6 · Đóng.** Admin thêm, sao chép, kiểm chứng, phát hành và bật/tắt phiên bản mới nhất của màn độc lập ngoài 30 slot Campaign. MySQL xác nhận quyền, audit, rollback, Save/Load và Replay theo từng version, trạng thái màn khác và tiến trình Campaign. Swing xác nhận người chơi mở được màn đã phát hành. [Biên bản](test-results.md).

**Vị trí.** MASTER_PROMPT.md:935; view/AdminAdventurePanel.java:37–47,120–163; service/AdventureAdminService.java:46–50,75–101,143–158. **Điều kiện và nguyên nhân.** Admin muốn thêm/sao chép thành một màn riêng hoặc tắt một màn mà không đồng thời phát hành bản thay. Danh sách lọc ID theo tuyến 30 slot, save bắt buộc giữ ID/world của source; publish chuyển active giữa hai version của cùng màn. **Tác động.** Có bản nháp, preview, sửa, thay version và lưu lịch sử. Các thao tác quản lý màn độc lập nêu ở §17 chưa có đường dùng. Đây là chênh lệch giữa thiết kế cố định 5×6 có chủ đích và đặc tả, không phải mất màn của Campaign. **Bằng chứng và độ chắc chắn** cao qua UI/Service và tài liệu quản trị. **Đề xuất** chốt với chủ yêu cầu phạm vi bản nháp/catalog ngoài tuyến và quy tắc bật/tắt bảo toàn 30 slot. **Kiểm sau sửa** tạo/copy một ID riêng và tắt/khôi phục nó trong khi save cũ và tuyến chính thức vẫn hợp lệ. **Trạng thái** mở, yêu cầu chưa hoàn thành theo cách hiểu thao tác trên màn độc lập.

### C-05 · Low · Màn kết quả báo ván Classic thua đủ điều kiện xếp hạng

**10B.2.4 · Đóng.** Màn kết quả dùng eligibility từ dữ liệu đã commit, cùng nguồn với Lịch sử và bảng hạng. MySQL kiểm thắng, thua, Help và Daily chính thức/luyện lại. Swing kiểm nhãn ván thua Việt/Anh và trạng thái khách. [Biên bản](test-results.md).

**Vị trí.** view/GameFrame.java:1284–1292; i18n/messages.properties và messages_en.properties, khóa rankYes; database/mysql/V001__baseline.sql, analytics_sessions và dao/LeaderboardDao.java:26–37. **Điều kiện và nguyên nhân.** Người chơi đăng nhập thua ván Classic bình thường, chưa dùng Help. refresh xét writer và rankReason của GameRun; LOST tự nó không đặt rankReason. Nhãn dùng chung cho WON/LOST. **Tác động.** Người chơi thấy đủ điều kiện nhưng ván không thể xuất hiện ở hạng. Câu SQL vẫn chỉ xếp hạng thắng hợp lệ. **Bằng chứng và độ chắc chắn.** Đã tái hiện trên GameFrame của JAR 0.8.0 với fixture SQLite, thông qua slot thật và sự kiện click. Lịch sử của cùng UUID trả LOST. Điều kiện lọc MySQL đã đối chiếu qua mã. **Đề xuất** xác định trạng thái hiển thị từ kết quả và lý do eligibility chung của báo cáo. **Kiểm sau sửa** LOST không trợ giúp, WON hợp lệ, WON có Help và guest, đối chiếu label hai ngôn ngữ với lịch sử. **Trạng thái** mở.

### D-01 · Medium · Bản phân phối thiếu toàn văn giấy phép Protobuf

**10B.2.8 · Đóng.** SHA-256 bản BSD khớp upstream v31.1. Gói rời và app-image RC4 có tám JAR trùng byte, cùng bộ license và notices. Đã xác minh bản LICENSE trong từng JAR áp dụng, Protobuf ngoài JAR và `runtime/legal` theo module. Hình thức cung cấp nguồn tương ứng trước khi phát hành được ghi trong hồ sơ bàn giao. [Thông báo](../THIRD_PARTY_NOTICES.md) · [Biên bản](test-results.md).

**Vị trí.** scripts/package-windows.ps1 copy NOTICE và thư mục licenses, pom.xml khai báo Connector/J, release lib/protobuf-java-4.31.1.jar. **Điều kiện và nguyên nhân.** Cả JAR/lib ngoài gói và app-image phân phối Protobuf Java. Bảng NOTICE chỉ nêu BSD-3-Clause. Gói có hai giấy phép ngoài JAR cho Apache và SLF4J; JAR Protobuf không có tệp LICENSE/NOTICE. **Tác động.** Gói chưa mang đủ thông báo bản quyền, điều khoản và miễn trừ BSD cần đi kèm binary. **Bằng chứng** kiểm entry ZIP và file của cả hai bố cục, đối chiếu [LICENSE upstream v31.1](https://raw.githubusercontent.com/protocolbuffers/protobuf/v31.1/LICENSE). **Đề xuất** đưa bản văn của đúng phiên bản vào khu vực licenses, lập bảng ánh xạ dependency–license và kiểm nội dung ở cả hai đích. **Kiểm sau sửa** dựng gói mới, so tên và digest giấy phép với upstream, kiểm đủ tám lib và runtime/legal. **Trạng thái** mở.

### D-02 · Medium · App-image mang Java 17.0.5 và thiếu kiểm phiên bản runtime trước đóng gói

**10B.2.8 · Đã sửa, còn mở ở cổng nghiệm thu.** Script kiểm SHA-256, nhà cung cấp, build và kiến trúc JDK Windows x64. ZIP thiếu và ZIP sai bị từ chối. RC4 có module `java.naming` và EXE tạo GameFrame bằng Temurin 17.0.21.1+2, trả mã 0 khi READY và 1 với CA sai. Maven kiểm SQLite. Probe Java Sound với JAR RC4 và tập module app-image xác nhận hai track lặp trên mixer, đổi scene, chỉnh gain, tắt từng kênh và giải phóng line. Đã chuẩn bị nguồn tương ứng theo bản phát hành. Còn thiếu biên bản nghe và chạy JAR/EXE từ Windows sạch, bao gồm lưu thiết lập âm lượng qua lần mở lại. [Biên bản](test-results.md) · [Checklist người vận hành](handoff-10b2-to-10b3.md).

**Vị trí.** scripts/package-windows.ps1 từ lúc chọn jpackage qua JAVA_HOME tới lựa chọn runtime-image, MinefieldAdventure/runtime/release, THIRD_PARTY_NOTICES.md. **Điều kiện và nguyên nhân.** Script xác minh version ứng dụng, lấy runtime theo JAVA_HOME và không kiểm patch Java theo đường cơ sở được duyệt. EXE dùng Java đi kèm nên việc cập nhật Java ngoài app-image không cập nhật runtime của ứng dụng. **Tác động.** Gói giữ patch cũ qua các đợt bảo trì Java 17 mới, kể cả các bản cập nhật an ninh. Chưa đánh giá khả năng áp dụng từng CVE. **Bằng chứng** metadata/runtime Java 17.0.5 và [chu kỳ bảo trì Temurin](https://adoptium.net/support/). **Đề xuất** chọn bản Java 17 được hỗ trợ và pin nhà cung cấp, phiên bản, kiến trúc, digest trước build. **Kiểm sau sửa** cho script từ chối Java thiếu/sai phiên bản rồi xác minh JAR, EXE, TLS, SQLite tương thích, thao tác GUI và audio với runtime đã chọn. **Trạng thái** mở.

### D-04 · Medium · Hàng đợi autosave giữ bản sao toàn journal khi storage chậm

**10B.2.5 · Đóng.** Autosave giữ một ảnh đang ghi và một yêu cầu đang chờ chưa chụp journal. MySQL giữ khóa qua 121 lệnh vẫn cho EDT phản hồi. Khi nhả khóa, revision, journal terminal, trạng thái slot và thưởng đều được kiểm. Ca Adventure kiểm thêm thứ tự lưu thủ công, ghi item receipt và đóng cửa sổ. Unit test kiểm lỗi ghi và ảnh mới nhất tiếp tục được gửi. [Biên bản](test-results.md).

**Vị trí.** view/GameFrame.java:102,144–167,922–935,970; view/AdventurePanel.java:263–276,417–431; engine/GameRun.java:27–33,80–82; adventure/AdventureEngine.java:52–55,159–162; service/GameService.java:248–264. **Điều kiện và nguyên nhân.** Phần lớn lệnh hợp lệ tạo một archive sao chép toàn bộ danh sách lệnh trên EDT và gửi worker một luồng có hàng đợi không giới hạn. Nếu storage phục vụ chậm hơn tốc độ thao tác, các snapshot chờ cùng giữ mảng tham chiếu journal kích thước tăng dần. Mỗi lần save bàn MySQL còn khôi phục journal để xác minh. **Tác động.** Backlog có thể tăng chi phí RAM, độ trễ lưu terminal và thời gian đóng cửa sổ khi phải chờ flush. Chưa đo được ngưỡng xuất hiện hoặc hỏng dữ liệu. **Bằng chứng** xác nhận qua đường tạo bản sao, executor và kiểm restore; ca 11A.4 về EDT đáp ứng khi khóa một lần không đo nhiều save chờ. **Đề xuất** gộp autosave cùng run theo revision với giới hạn hàng đợi, bảo toàn thứ tự của terminal, item receipt, save thủ công và close. **Kiểm sau sửa** giữ khóa trên fixture, phát chuỗi thao tác hữu hạn, đo số snapshot pending và EDT heartbeat, nhả khóa rồi so revision/journal/reward và việc drain khi đóng. **Trạng thái** mở, rủi ro vận hành.

### D-03 · Medium · Nút tiếp tục ở Home không mở được slot Adventure

**10B.2.5 · Đóng.** Nguồn và yêu cầu điều hướng đi cùng callback. Swing/MySQL kiểm Home trước và sau Library, Resume từ Library, đổi card rồi quay lại và đăng xuất trong khi truy vấn chờ khóa. Kết quả đến muộn không đổi card. [Biên bản](test-results.md).

**Vị trí.** view/GameFrame.java:369–382,784–792. **Điều kiện.** Home có slot Adventure mới nhất. Người chơi bấm tiếp tục trước khi vào thư viện. **Nguyên nhân.** resumeLastSave gọi openAdventure. Callback capture library làm nguồn và gọi source.isShowing() khi cả source và library đều null. Nếu card thư viện đã tạo và đang ẩn, guard cũng có thể bỏ callback. **Tác động.** Nút tiếp tục không mở ván; EDT nhận exception sau khi tải thành công. Ván vẫn có thể được mở từ thư viện với đúng nguồn. **Bằng chứng** tái hiện bằng GameFrame của JAR 0.8.0 trên SQLite riêng, oracle bắt NullPointerException đúng callback và Home còn hiển thị. Đường gọi UI dùng chung cho MySQL. **Đề xuất** truyền guard theo nguồn kích hoạt và xác minh session, request và card. **Kiểm sau sửa** bấm từ Home trước khi mở thư viện, quay lại Home sau khi mở/đóng thư viện, kiểm Resume từ thư viện và chuyển card giữa lúc tải. **Trạng thái** mở.

