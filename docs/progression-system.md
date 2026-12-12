# Tiến trình người chơi · 8B

## Quản trị danh mục qua MySQL

Sửa thành tích và nhiệm vụ dùng rule có kiểu, audit chung transaction. Snapshot đã mở/giao giữ căn cứ nhận thưởng. Giao kỳ mới lấy tên và rule từ cùng bản mẫu đã chọn. Quản trị lịch sử đọc ledger và claim. [Khóa nội dung](mysql-analytics-administration.md#quyền-và-thứ-tự-khóa).

## Quy tắc XP trên MySQL

Hệ thống 50 cấp, 55 thành tích và 13 mẫu nhiệm vụ chạy qua ProgressionDao MySQL với rule đã chụp tại lúc mở hoặc giao. Claim và hai số dư dùng một transaction. [Ánh xạ và kiểm thử](mysql-adventure-economy-progression.md).

## Quản trị danh mục 0.6.0

`ContentAdminService` kiểm điều kiện từ danh sách enum của Engine, giới hạn mục tiêu theo tài nguyên Campaign và số lượt Daily, cùng giới hạn thưởng. Với mốc thành tích LEVEL và GOLD gốc, thay đổi có thể giảm thưởng và điều chỉnh mục tiêu hợp lệ. `reward_claims` vẫn giữ một khóa sự kiện cho mỗi thành tích trên mỗi người chơi.

`ProgressionDao.saveAchievement` chụp rule khi mở khóa, và `achievements` tiếp tục đọc quyền nhận đã đạt trên bản ghi tắt. `ProgressionDao.assign` chụp rule và tên khi giao nhiệm vụ. `periodMissions`, `missionHistory` và `mission` dùng ảnh đó. Khi đổi danh mục, `ensurePeriod` tiếp tục vòng quay ba mẫu trên ngày và tuần Việt Nam, áp dụng thay đổi khi giao instance mới. Nhiệm vụ đã hoàn thành có thể nhận sau khi hết kỳ bằng khóa `mission:<code>:<ngày đầu kỳ>`.

Trang chủ và hồ sơ đọc tổng XP từ `user_profiles`, số màn đã thắng, tổng sao tốt nhất, các mục tiêu của kỳ hiện tại và thành tích mới nhất. Card Tiến trình dùng dữ liệu của cùng tài khoản để tìm, lọc, nhận thưởng và xem lịch sử. Khách dùng bộ nhớ của phiên chơi. Classic, Custom và Training dành cho khách không tạo tiến trình bền vững.

## XP, cấp độ và cân bằng

`src/main/resources/progression/xp.properties` là cấu hình XP tự động theo kết quả. Các dòng phía dưới dùng đúng thứ tự trong file.

| Kết quả thắng hợp lệ | Beginner | Intermediate | Expert | Master | Mặc định |
|---|---:|---:|---:|---:|---:|
| Classic | 60 | 90 | 130 | 170 | 60 |
| No Guess | 90 | 125 | 170 | 210 | 90 |
| Time Attack | 85 | 115 | 155 | 195 | 85 |
| Daily Challenge chính thức | 110 | 145 | 190 | 230 | 110 |
| Custom hoặc Training | 0 | 0 | 0 | 0 | 0 |

Classic, No Guess và Time Attack cần cờ hợp lệ đã lưu. Daily cần thêm lượt chính thức duy nhất. Thua, bỏ cuộc, bàn đã biết, lượt Daily luyện tập và hỗ trợ làm mất hạng đều có XP bằng 0. Custom và Training có thể lưu, hoàn tác và thực hành theo quyền của các chế độ đó.

Adventure chính thức cộng 100 XP lần thắng đầu, 25 XP cho mỗi sao tốt nhất tăng thêm, 150 XP khi hoàn thành chương lần đầu và 350 XP khi hoàn thành Campaign lần đầu. Ví dụ thắng màn đầu với 1★ được 125 XP, sau đó tăng từ 1★ lên 3★ nhận thêm 50 XP. Trở lại một màn và thắng cùng số sao hay thấp hơn có thể cập nhật nhiệm vụ đủ điều kiện, phần XP tự động là 0. Thắng toàn bộ 30 màn với 90 sao nhận 6.350 XP tự động. Điều này giữ giá trị của bàn sinh mới và giới hạn lợi ích của việc lặp lại Adventure. Gold từ 8A dùng cùng biên nhận và mức cũ. Thành tích và nhiệm vụ có mức Gold/XP riêng, cả hai cấp khi người chơi nhấn **Nhận thưởng**.

Tổng XP là số nguyên có dấu 64 bit và luôn không âm. `PlayerLevel.threshold(L)` cho XP tối thiểu là `50 × L × (L−1)`. `PlayerLevel.from(xp)` chọn cấp cao nhất đạt ngưỡng, giới hạn 50, rồi tính `earned = xp − threshold(L)`, `required = threshold(L+1) − threshold(L)` và `floor(100 × earned / required)`. 0, 100, 300 và 122.500 XP là các mốc cấp 1, 2, 3 và 50. Một giao dịch có thể vượt nhiều ngưỡng. Cấp 50 hiển thị 100% và giữ toàn bộ XP đã tích lũy. Cấp được dẫn xuất khi đọc nên hồ sơ chỉ cần lưu một giá trị XP.

| Cấp | Danh hiệu |
|---|---|
| 1–4 | Tân binh |
| 5–9 | Nhà thám hiểm |
| 10–19 | Chuyên gia dò mìn |
| 20–34 | Bậc thầy chiến thuật |
| 35–49 | Huyền thoại dò mìn |
| 50 | Bậc thầy Minefield |

Danh hiệu dùng hai ResourceBundle, phục vụ hiển thị. Có 55 thành tích để ghi nhận các mốc nhỏ bên cạnh mục tiêu dài hạn. Phần thưởng mở khóa được giữ ở mức 15–25 Gold và 30–50 XP cho các mốc thông thường. Mốc cấp 50 có 200 Gold và 200 XP. Nhiệm vụ tuần cần nhiều kết quả hợp lệ hơn và thưởng cao hơn nhiệm vụ ngày.

## Danh mục 55 thành tích

V005 lưu nhóm, mã điều kiện, ngưỡng, tên/mô tả VI và EN, biểu tượng và thưởng trong `achievements`. Mỗi ngưỡng trong bảng phải đạt theo đơn vị của điều kiện. Các mốc tốc độ dùng giới hạn giây, tiến độ là 0 hoặc đạt. Chuỗi dùng kỷ lục dài nhất, thua hợp lệ ngắt chuỗi ván bàn. Chuỗi Daily đếm các ngày chính thức liên tiếp. Thành tích sao tính tổng sao tốt nhất trước đó, kho báu tính theo số đã thu trong các phiên Adventure thắng và Gold dùng tổng Gold dương từ sổ thưởng qua mọi kỳ.

| Mã | Nhóm | Tên VI / EN | Điều kiện | Mục tiêu | Gold | XP |
|---|---|---|---|---:|---:|---:|
| `classic-1` | Kỹ năng dò mìn | Bước đầu tiên / First steps | Thắng ván Classic hợp lệ | 1 | 15 | 30 |
| `classic-10` | Kỹ năng dò mìn | Người dò mìn / Minesweeper | Thắng ván Classic hợp lệ | 10 | 20 | 40 |
| `classic-50` | Kỹ năng dò mìn | Chuyên gia chiến thuật / Tactical expert | Thắng ván Classic hợp lệ | 50 | 25 | 50 |
| `speed-30` | Kỹ năng dò mìn | Tốc độ ánh sáng / Light speed | Thắng Classic Beginner trong dưới 30 giây | 30 | 15 | 30 |
| `expert` | Kỹ năng dò mìn | Chinh phục Expert / Expert conqueror | Thắng Classic Expert hợp lệ | 1 | 20 | 40 |
| `logic-1` | Suy luận và thử thách | Không cần may mắn / No luck needed | Thắng ván No Guess hợp lệ | 1 | 25 | 50 |
| `logic-10` | Suy luận và thử thách | Bậc thầy suy luận / Master of deduction | Thắng ván No Guess hợp lệ | 10 | 15 | 30 |
| `timed-1` | Suy luận và thử thách | Chạy đua thời gian / Against the clock | Thắng ván Time Attack hợp lệ | 1 | 20 | 40 |
| `timed-10` | Suy luận và thử thách | Chiến thắng tốc độ / Speed victor | Thắng ván Time Attack hợp lệ | 10 | 25 | 50 |
| `daily-1` | Suy luận và thử thách | Thử thách đầu tiên / First challenge | Thắng Daily Challenge chính thức | 1 | 15 | 30 |
| `chapter-1` | Phiêu lưu | Nhà thám hiểm / Explorer | Hoàn thành các chương Adventure | 1 | 20 | 40 |
| `chapter-2` | Phiêu lưu | Thợ săn khoáng sản / Mineral hunter | Hoàn thành các chương Adventure | 2 | 25 | 50 |
| `chapter-3` | Phiêu lưu | Bí mật cổ đại / Ancient secrets | Hoàn thành các chương Adventure | 3 | 15 | 30 |
| `chapter-4` | Phiêu lưu | Chinh phục băng giá / Ice conqueror | Hoàn thành các chương Adventure | 4 | 20 | 40 |
| `campaign` | Phiêu lưu | Chinh phục thế giới / World conqueror | Hoàn thành đủ 30 màn Adventure | 30 | 25 | 50 |
| `stars-15` | Tiến trình Phiêu lưu | Người săn sao / Star hunter | Đạt tổng sao tốt nhất Adventure | 15 | 15 | 30 |
| `stars-45` | Tiến trình Phiêu lưu | Nhà sưu tập sao / Star collector | Đạt tổng sao tốt nhất Adventure | 45 | 20 | 40 |
| `stars-90` | Tiến trình Phiêu lưu | Hoàn hảo / Perfection | Đạt tổng sao tốt nhất Adventure | 90 | 25 | 50 |
| `survivor` | Tiến trình Phiêu lưu | Người sống sót / Survivor | Thắng một màn khi còn đúng 1 HP | 1 | 15 | 30 |
| `unscathed` | Tiến trình Phiêu lưu | Không một vết xước / Unscathed | Thắng màn có mìn mà không nhận sát thương | 1 | 20 | 40 |
| `buyer` | Kinh tế và vật phẩm | Khách hàng đầu tiên / First customer | Mua một vật phẩm trong Cửa hàng | 1 | 25 | 50 |
| `collector` | Kinh tế và vật phẩm | Nhà sưu tập / Collector | Sở hữu đồng thời tám loại vật phẩm | 8 | 15 | 30 |
| `item-20` | Kinh tế và vật phẩm | Người sử dụng chiến thuật / Tactical item user | Dùng thành công vật phẩm hỗ trợ | 20 | 20 | 40 |
| `gold-10000` | Kinh tế và vật phẩm | Triệu phú / Fortune maker | Kiếm Gold tích lũy từ sổ thưởng | 10000 | 25 | 50 |
| `style` | Kinh tế và vật phẩm | Phong cách riêng / Personal style | Trang bị trang trí đã sở hữu | 1 | 15 | 30 |
| `streak-10` | Kiên trì và phát triển | Bất bại / Unbeaten | Thắng liên tiếp các ván bàn hợp lệ đã kết thúc | 10 | 20 | 40 |
| `daily-streak` | Kiên trì và phát triển | Thói quen hằng ngày / Daily habit | Thắng Daily Challenge chính thức trong các ngày liên tiếp | 7 | 25 | 50 |
| `missions-10` | Kiên trì và phát triển | Nhà thực hiện nhiệm vụ / Mission regular | Hoàn thành nhiệm vụ ngày hoặc tuần | 10 | 15 | 30 |
| `missions-50` | Kiên trì và phát triển | Chuyên gia nhiệm vụ / Mission expert | Hoàn thành nhiệm vụ ngày hoặc tuần | 50 | 20 | 40 |
| `level-max` | Kiên trì và phát triển | Cấp độ tối đa / Maximum level | Đạt cấp 50 | 50 | 200 | 200 |
| `treasure-1` | Tiến trình Phiêu lưu | Kho báu đầu tiên / First treasure | Thu thập kho báu trong các màn Adventure thắng | 1 | 15 | 30 |
| `treasure-20` | Tiến trình Phiêu lưu | Người tìm kho báu / Treasure hunter | Thu thập kho báu trong các màn Adventure thắng | 20 | 20 | 40 |
| `treasure-100` | Tiến trình Phiêu lưu | Kho báu huyền thoại / Legendary hoard | Thu thập kho báu trong các màn Adventure thắng | 100 | 25 | 50 |
| `wins-1` | Kỹ năng dò mìn | Chiến thắng đầu tiên / First victory | Thắng ván bàn hợp lệ | 1 | 15 | 30 |
| `wins-10` | Kỹ năng dò mìn | Mười chiến thắng / Ten victories | Thắng ván bàn hợp lệ | 10 | 20 | 40 |
| `wins-50` | Kỹ năng dò mìn | Năm mươi chiến thắng / Fifty victories | Thắng ván bàn hợp lệ | 50 | 25 | 50 |
| `speed-180` | Kỹ năng dò mìn | Về đích nhanh / Quick finish | Thắng Classic Beginner trong thời gian cho phép | 180 | 15 | 30 |
| `speed-120` | Kỹ năng dò mìn | Hai phút / Two minutes | Thắng Classic Beginner trong thời gian cho phép | 120 | 20 | 40 |
| `speed-60` | Kỹ năng dò mìn | Một phút / One minute | Thắng Classic Beginner trong thời gian cho phép | 60 | 25 | 50 |
| `streak-3` | Kiên trì và phát triển | Ba ván liên tiếp / Three in a row | Thắng liên tiếp các ván bàn hợp lệ đã kết thúc | 3 | 15 | 30 |
| `streak-5` | Kiên trì và phát triển | Năm ván liên tiếp / Five in a row | Thắng liên tiếp các ván bàn hợp lệ đã kết thúc | 5 | 20 | 40 |
| `logic-5` | Suy luận và thử thách | Suy luận bền bỉ / Steady deduction | Thắng ván No Guess hợp lệ | 5 | 25 | 50 |
| `logic-20` | Suy luận và thử thách | Suy luận lão luyện / Veteran deduction | Thắng ván No Guess hợp lệ | 20 | 15 | 30 |
| `stages-1` | Phiêu lưu | Màn đầu tiên / First stage | Hoàn thành các màn Adventure khác nhau | 1 | 20 | 40 |
| `stages-12` | Phiêu lưu | Mười hai màn / Twelve stages | Hoàn thành các màn Adventure khác nhau | 12 | 25 | 50 |
| `stars-3` | Tiến trình Phiêu lưu | Ba sao đầu tiên / First three stars | Đạt tổng sao tốt nhất Adventure | 3 | 15 | 30 |
| `stars-30` | Tiến trình Phiêu lưu | Ba mươi sao / Thirty stars | Đạt tổng sao tốt nhất Adventure | 30 | 20 | 40 |
| `gold-100` | Kinh tế và vật phẩm | Túi Gold đầu tiên / First purse | Kiếm Gold tích lũy từ sổ thưởng | 100 | 25 | 50 |
| `gold-1000` | Kinh tế và vật phẩm | Kho Gold / Gold reserve | Kiếm Gold tích lũy từ sổ thưởng | 1000 | 15 | 30 |
| `gold-5000` | Kinh tế và vật phẩm | Năm nghìn Gold / Five thousand Gold | Kiếm Gold tích lũy từ sổ thưởng | 5000 | 20 | 40 |
| `item-1` | Kinh tế và vật phẩm | Lần hỗ trợ đầu tiên / First boost | Dùng thành công vật phẩm hỗ trợ | 1 | 25 | 50 |
| `item-10` | Kinh tế và vật phẩm | Mười lượt hỗ trợ / Ten boosts | Dùng thành công vật phẩm hỗ trợ | 10 | 15 | 30 |
| `item-50` | Kinh tế và vật phẩm | Chuyên gia tiếp tế / Supply expert | Dùng thành công vật phẩm hỗ trợ | 50 | 20 | 40 |
| `daily-7` | Suy luận và thử thách | Bảy thử thách / Seven challenges | Thắng Daily Challenge chính thức | 7 | 25 | 50 |
| `daily-30` | Suy luận và thử thách | Ba mươi thử thách / Thirty challenges | Thắng Daily Challenge chính thức | 30 | 15 | 30 |

## Nhiệm vụ ngày và tuần

| Mã | Kỳ | Tên VI / EN | Điều kiện | Mục tiêu | Gold | XP |
|---|---|---|---|---:|---:|---:|
| `day-classic` | Ngày | Dò mìn mỗi ngày / Daily minesweeping | Thắng ván Classic hợp lệ | 3 | 35 | 65 |
| `day-logic` | Ngày | Một ngày suy luận / Daily deduction | Thắng ván No Guess hợp lệ | 1 | 35 | 65 |
| `day-timed` | Ngày | Hai lượt đua tốc độ / Two timed wins | Thắng ván Time Attack hợp lệ | 2 | 40 | 75 |
| `day-adventure` | Ngày | Hai cuộc phiêu lưu / Two expeditions | Thắng màn Adventure chính thức | 2 | 30 | 55 |
| `day-challenge` | Ngày | Thử thách hôm nay / Today's challenge | Thắng Daily Challenge chính thức | 1 | 35 | 65 |
| `day-treasures` | Ngày | Săn kho báu / Treasure hunt | Thu kho báu trong các màn Adventure thắng | 5 | 30 | 55 |
| `day-star` | Ngày | Màn chơi ba sao / Three-star stage | Thắng màn Adventure với ba sao | 1 | 30 | 55 |
| `week-wins` | Tuần | Tuần chiến thắng / Winning week | Thắng ván bàn hợp lệ | 15 | 140 | 220 |
| `week-exploration` | Tuần | Tuần phiêu lưu / Adventure week | Thắng màn Adventure chính thức | 10 | 120 | 200 |
| `week-perfection` | Tuần | Năm màn ba sao / Five three-star stages | Đạt ba sao ở các màn Adventure khác nhau | 5 | 130 | 210 |
| `week-daily` | Tuần | Năm ngày thử thách / Five challenge days | Thắng Daily Challenge chính thức ở năm ngày khác nhau | 5 | 140 | 220 |
| `week-reasoning` | Tuần | Tuần suy luận / Deduction week | Thắng ván No Guess hợp lệ | 5 | 120 | 200 |
| `week-classic` | Tuần | Tuần Classic / Classic week | Thắng ván Classic hợp lệ | 10 | 120 | 200 |

`ProgressionService.ensurePeriod` sắp xếp mã nhiệm vụ đang hoạt động, rồi lấy tối đa ba mục liên tiếp bắt đầu tại phần dư của số ngày hoặc số tuần từ epoch theo kích thước danh mục. Việc cấp dòng `user_missions` xảy ra lần đầu người chơi mở phần tiến trình hoặc kết thúc ván đủ điều kiện trong kỳ. Cách chọn tất định cho cùng một kỳ, không có danh mục rỗng ở cấu hình phát hành.

Kỳ ngày là [00:00 hôm nay, 00:00 ngày kế), kỳ tuần là [00:00 thứ Hai, 00:00 thứ Hai kế) theo `Asia/Ho_Chi_Minh`. `Clock` của service xác định mốc thời gian sự kiện và đổi sang ngày địa phương. Biên nhận kết quả mang thời điểm kết thúc do Service ghi. Daily Challenge vẫn dùng ngày và UUID của lượt thi. Nhóm mục tiêu theo tuần đếm các lượt Daily chính thức với ngày thi khác nhau và đạt 3★ ở các slot Adventure phân biệt. Mục tiêu thắng Adventure và kho báu chấp nhận lượt chơi mới đã thắng cùng màn vì mỗi kỳ có chỉ tiêu và thưởng hữu hạn.

`OPEN` biểu thị đang thực hiện. Dòng `OPEN` của kỳ đã qua được trả về giao diện là `EXPIRED`. `COMPLETE` giữ quyền nhận vô thời hạn. `CLAIMED` lưu lịch sử đã nhận. Người chơi bỏ qua nhiều kỳ chỉ cần cấp nhiệm vụ cho kỳ mới khi quay lại. Khi đồng hồ lùi, mốc lớn nhất từng cấp theo ngày/tuần ngăn việc tiếp tục dòng kỳ cũ. Đồng hồ Windows vẫn là nguồn thời gian của ứng dụng offline, nên người dùng thay giờ hệ thống có thể làm thay đổi thời điểm ứng dụng quan sát hoặc khiến việc cấp kỳ chờ tới mốc đã quan sát.

## Nghiệp vụ, thứ tự cập nhật và lỗi

```mermaid
sequenceDiagram
    participant UI as GameFrame hoặc AdventurePanel
    participant W as GameService.Writer hoặc AdventureWriter
    participant DB as SQLite
    participant P as ProgressionService
    UI->>W: save(archive) ngoài EDT
    W->>DB: BEGIN IMMEDIATE và kiểm chủ cùng revision
    W->>DB: Ghi journal, snapshot, kết quả; cập nhật Campaign nếu thắng
    W->>DB: Ghi Gold 8A nếu đủ điều kiện
    W->>P: boardResult hoặc adventureResult
    P->>DB: Ghi progression_at và biên nhận XP duy nhất
    P->>DB: Đếm tiến trình trong kỳ và mở khóa thành tích
    W->>DB: COMMIT
    W-->>UI: Change và kết quả sau commit
```

`GameService.Writer.save` kiểm UUID và revision, sau đó gọi `ShopService.boardVictory`. `AdventureWriter.finish` dùng `CampaignDao.finish` để tính thắng đầu, sao tăng, chương và Campaign. Qua cùng giao dịch, `ProgressionDao.recordResult` chỉ đặt `progression_at` một lần, sau khi xác nhận trạng thái đã lưu và điều kiện hợp lệ. Trước khi ghi, Writer kiểm ván đã kết thúc hay chưa để phân biệt dữ liệu cũ với sự kiện mới. `xp:game:<uuid>` là khóa cấp XP tự động. Gold giữ khóa `win:<mode>:<uuid>`, `daily:<ngày>` hoặc `adventure:<slot>:<uuid>`. Mục nhiệm vụ chỉ tổng hợp kết quả có mốc tiến trình nằm trong khoảng kỳ. Nhật ký cũ vẫn có ích cho thành tích tích lũy.

Sau XP tự động, Service cập nhật nhiệm vụ rồi đánh giá thành tích một lần. `ShopService.buy/equip` và `AdventureWriter.useItem` đánh giá thành tích trong transaction đã cập nhật kho, trạng thái trang bị hoặc UUID tiêu hao. Mốc không sát thương yêu cầu màn có mìn và journal không có hiệu ứng `DAMAGED`. Hồi HP hoặc thẻ hoàn tác không xóa sự kiện sát thương khỏi journal. Mốc 1 HP đọc trực tiếp HP cuối của kết quả Adventure chính thức.

```text
nhận_thưởng(tài_khoản, mục_tiêu, kỳ):
    BEGIN IMMEDIATE và kiểm phép theo chủ
    kiểm mục tiêu đạt, chưa nhận, thưởng hợp lệ
    chuyển COMPLETE → CLAIMED nếu là nhiệm vụ
    INSERT reward_claims theo khóa của mục tiêu và kỳ
    UPDATE user_profiles đồng thời gold và xp, chặn vượt long
    tính cấp mới, đánh giá thêm thành tích và ghi dấu mở khóa
    COMMIT rồi hiển thị biên nhận
```

`achievement:<mã>` và `mission:<mã>:<đầu-kỳ>` là các khóa thủ công. `EconomyDao.grant` ràng buộc amounts không âm, tổng thưởng có ít nhất một thành phần dương, biên nhận chưa tồn tại và cả hai số dư có thể cộng trong giới hạn `Long.MAX_VALUE`. Transaction rollback khi không thể cập nhật cả hai giá trị hoặc khi phát sinh lỗi SQL. Một lần nhận có thể làm tăng cấp và mở thêm thành tích. Bước đánh giá chỉ ghi điều kiện, không tự claim, nên không có vòng thưởng đệ quy. Các thao tác replay chỉ đọc; bản lưu giữ UUID và revision; các hiệu ứng hoàn tác Adventure giữ UUID tiêu hao và journal.

Migration V005 thực hiện trong cùng cơ chế `BEGIN IMMEDIATE` và tăng `user_version` của Database. V001–V004 giữ nguyên. Dữ liệu từ 0.2.0–0.5.0 cung cấp kết quả hợp lệ, sao, mua, tiêu hao và Gold tích lũy để công nhận thành tích có thể chứng minh. Hệ thống không hồi tố XP/Gold tự động, mục tiêu nhiệm vụ và sự kiện kết thúc. Người chơi có thể tự nhận một lần phần thưởng **thành tích** đã được công nhận từ lịch sử. Ván lưu đã đủ chuẩn Gold V004 và hoàn thành lần đầu sau nâng cấp có thể nhận XP. Phiên cũ không đủ chuẩn Gold giữ điều kiện đã ghi.

Chi phí dẫn xuất Level bị chặn bởi 50 vòng kiểm. Một sự kiện đọc lịch sử riêng tài khoản, gom và sắp xếp các ván hợp lệ cho chuỗi thắng, dò journal Adventure cần kiểm sát thương, rồi đánh giá tối đa A định nghĩa thành tích và 6 dòng nhiệm vụ. Chỉ mục theo chủ/mốc tiến trình giới hạn phạm vi của truy vấn kỳ. Lịch sử nhận thưởng và nhiệm vụ lấy 25 dòng mỗi trang.

## Thay đổi và kiểm thử quy tắc

1. Đổi XP của mode theo năm giá trị trong `progression/xp.properties`, hoặc chỉnh các khóa `ADVENTURE.first/star/chapter/campaign`. Thay đổi chỉ áp dụng cho biên nhận mới. Thêm ca mỗi độ khó hoặc mỗi dấu Adventure khi thay đổi cấu hình.
2. Điều chỉnh số cấp hoặc đường cong trong `PlayerLevel` và các ngưỡng thành tích tương ứng trong migration mới. Mốc `level-max` dùng mục tiêu 50 trong V005, cần đồng bộ bằng migration nếu đổi cấp tối đa. Định nghĩa thêm danh hiệu trong `titleKey()` và khai báo khóa trong cả hai bundle. Kiểm XP ngay dưới và ngay tại từng ngưỡng.
3. Thêm thành tích bằng migration kế tiếp, với mã chưa dùng, tên VI/EN, mô tả, biểu tượng, nhóm và `rule_json`. Chấp nhận số liệu có thật từ `achievementMetrics`. Với điều kiện mới, thêm `Metric`, truy vấn dữ liệu, giới hạn và ca đạt/chưa đạt. Mã đã công bố gắn với lịch sử nhận, nên một quy tắc mới có ý nghĩa khác dùng mã mới.
4. Thêm nhiệm vụ cũng bằng migration kế tiếp. Gắn mã, kỳ `DAY` hoặc `WEEK`, mục tiêu và thưởng. Điều kiện phải được `missionMetrics` tổng hợp từ các sự kiện hợp lệ trong kỳ. Với điều kiện mới, đưa kết quả thật qua `GameService`, đặt Clock hai phía biên kỳ và kiểm tiến trình, hết hạn, nhận, nhận lại cùng khóa và rollback. Khi thay đổi luật hoặc thưởng của mẫu nhiệm vụ, cấp mã mới cho kỳ tương lai và giữ định nghĩa của các kỳ trước để người chơi còn nhận được thưởng.
5. Sửa hàm `periodStart/periodEnd` và ordinal nếu thay kỳ. Đánh giá trách nhiệm chuyển đổi khóa kỳ trong migration và giữ quyền đối với các dòng đã hoàn thành. Thử ranh 00:00, đầu tuần, nhiều ngày vắng và lúc đồng hồ lùi.

[API theo file](source-code-guide.md#tiến-trình-8b) · [SQLite V005](database-design.md#tiến-trình-v005) · [Ma trận kiểm thử](test-plan.md#nghiệm-thu-tiến-trình-8b).
