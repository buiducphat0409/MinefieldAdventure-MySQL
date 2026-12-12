# Adventure · Định dạng màn và hợp đồng thực thi

## Layout độc lập, vật phẩm và Archive v4

`AdventureAdminService.create/copy` tạo bản nháp, `validate` ghi kết quả kiểm, `publish` xác nhận đúng bản đã kiểm, `setActive` điều chỉnh khả năng mở ván mới. 30 slot Campaign giữ thứ tự và quyền mở khóa, màn độc lập có hành trình riêng. Đích tối đa 90 sao chỉ tính Campaign. Kiểm chứng vật lý dùng trạng thái nhiệm vụ và giới hạn lượt/thời gian, mức ba sao thêm điều kiện mục tiêu. [Mô hình MySQL](mysql-adventure-economy-progression.md)

`AdventureWriter.useItem` nhận UUID và expected revision. Cùng transaction trừ kho, ghi lượt và chốt hiệu ứng đã dùng. Codec v4 lưu revision/tham số thực và trạng thái khiên nhiều lần chặn. `AdventureEngine.restore` và Replay đọc v1–v4. Codec 0.8.0 từ chối v4. Replay chỉ dựng lại lượt, phạm vi này khác archive MySQL `.mfmysql` dùng cho snapshot nhiều bảng.

## Archive MySQL và Campaign 11A.3b

Layout theo phiên bản vẫn nằm trong archive. MySQL ghi snapshot và journal cùng revision, kiểm roster V001 và tách kỷ lục theo level_id. Sáu hiệu ứng vật phẩm vẫn do Engine kiểm tra. [Phần lưu trữ và kho](mysql-adventure-economy-progression.md).

## Trình bày lượt Adventure 10A.2a

Sau lệnh thành công, `AdventurePanel` đọc `lastTurn()` để phát cue và `facing()` để lấy hướng. Callback thành công của `AdventureWriter.useItem` thay ảnh ván và phát cue của lượt sau commit. Rollback trả thông báo lỗi và giữ ảnh trước khi dùng. Replay chạy `game.replay(turn)` trên Engine riêng rồi vẽ từ cùng lượt lịch sử.

Một bước nội suy tuyến tính theo đơn vị ô trong 120 ms. Frame 1 là nửa đầu, frame 2 là nửa sau, frame 0 là đứng. Khi lệnh mới đến, hiển thị bắt đầu lại từ ô logic nguồn của lệnh đó. Engine tiếp tục xử lý từng input theo thứ tự. Undo và Giảm chuyển động đặt sprite tại ô logic hiện tại. Renderer vẽ các ô trong clip, sprite, rồi clue. Cue chỉ hiện khi ô đang nhìn thấy hoặc đã khám phá.

## Lớp vẽ 10A.1

`AdventureEngine.facing()` trả hướng hiện tại từ cùng trường đã có trong Snapshot. `Surface` lấy mỗi ô bằng `observe(cell)`, chọn họa tiết theo chương và chỉ số ô, dùng cùng nền cho mìn và đất khi trạng thái quan sát giống nhau. Ô ngoài tầm nhìn dùng hai lớp sương theo trạng thái đã khám phá. Sprite và icon vẽ trước số clue. Các tư thế di chuyển đã có trong atlas để thử ở giai đoạn sau. [Kích thước, quy tắc scale và cache](assets-guide.md).

## Đường chạy phiên bản quản trị

`GameService.startAdventure` đọc lại layout active trong transaction trước khi ghi Snapshot đầu. `AdventureWriter` giữ `AdventureLevel` bất biến của ván và kiểm journal dựa trên layout đó. `CampaignDao.finish` đối chiếu FK và phiên bản của ván rồi tính mở khóa theo tuyến logic hiện hành. Snapshot, Replay và chứng cứ Validator đều được diễn lại bằng `AdventureEngine` sử dụng layout thực của đối tượng đang xem. [Bảo toàn tiến trình và kỷ lục](level-design.md#quản-trị-phiên-bản-060).

Bản 0.4.0 có 30 màn theo tiến trình năm chương, kế thừa định dạng của năm chuyến thám hiểm trong 0.3.0. Màn mới lấy cấu hình từ tài nguyên `/adventure/levels.json`. Ván đang chơi giữ nguyên cấu hình phiên bản đã bắt đầu.

## Mô hình màn

| Trường JSON | Ý nghĩa và ràng buộc của format 1 |
|---|---|
| `format, id, world, version` | Format bằng 1, khóa màn duy nhất trong catalog (chữ thường ASCII, số, dấu gạch ngang), chương 1–5, phiên bản dương. Khi sửa layout phát hành, tăng version. |
| `nameVi, nameEn, author` | Tên hiển thị theo locale và tác giả của cấu hình. Chuỗi bắt buộc có nội dung. |
| `rows, cols, tiles` | Tối đa 60 × 60. Mỗi chuỗi là một hàng từ trên xuống. Ký tự thứ c, hàng r nằm tại i = r × cols + c. Chiều dài và số hàng phải đúng khai báo. |
| `hp, damage` | Mặc định 3 HP nếu bỏ trường hp. HP ban đầu cũng là HP tối đa. HP và sát thương từ 1 đến 100. |
| `moves, seconds, radius` | 0 là không giới hạn. Lượt tính theo bước di chuyển thành công. Bán kính là khoảng cách Manhattan, tính từ nhân vật. |
| `required, optional, stars` | Mỗi nhóm ánh xạ tên mục tiêu sang số nguyên dương. EXIT luôn bằng 1 trong required. TREASURE, KEY, DOOR dùng số vật thể phân biệt đã nhặt/mở. HP là cận dưới, MOVES và SECONDS là cận trên. Các tiêu chí sao là dữ kiện kết quả cho Campaign. |
| `treasureValue, reward` | Giá trị mỗi kho báu trong màn và mã cấu hình phần thưởng. Nhật ký lưu vị trí và giá trị. Hệ thống hiện ghi kết quả chơi, chưa có giao dịch cấp thưởng. |

Bảng ký hiệu cố định gồm `.` đất, `#` tường, `*` mìn, `S` spawn, `X` lối ra, `K` chìa, `D` cửa và `T` báu. Một ký tự xác định lớp địa hình/đối tượng ban đầu. Các vị trí S/X/K/D/T đều là đất an toàn. Cách mã hóa chỉ cho phép một ký hiệu ban đầu tại một tọa độ, nên không thể đặt mìn trùng spawn hay vật thể. Engine lưu lớp khám phá, cờ và kích hoạt riêng bằng ba BitSet. Tọa độ vật thể cùng ID và phiên bản màn xác định một vật thể lâu dài. Mỗi màn format 1 hỗ trợ tổng cộng tối đa 63 chìa, cửa và báu.

Ví dụ hàng `SKDTX` với mục tiêu EXIT=1, TREASURE=1. Bốn lần đi sang phải lần lượt nhận một chìa, dùng chìa mở cửa, nhận báu rồi ra ngoài. Quay lại cửa đã mở tốn một bước, số chìa giữ nguyên. Đưa K ra sau D tạo màn bị khóa nếu không còn lối khác. Bộ tạo catalog báo lỗi khi sai kiểu, thiếu trường bắt buộc, sai chiều, token lạ hoặc trùng ID.

## Luật thực thi

Classic kết thúc khi đã mở đủ ô an toàn. Adventure kiểm tra mục tiêu tại lối ra. Bước không hợp lệ giữ nguyên vị trí, hướng và số lượt. Cờ chặn bước đi và được bật/tắt trên đất ẩn sát người chơi. Đến ô số 0 làm lộ các ô trực giao an toàn trong tầm nhìn ở khoảng cách một. Lần mở này không thu vật thể, không mở khóa cửa và không tiếp tục lan qua hành lang. Số đếm đủ tám láng giềng, gồm cả mìn đã kích hoạt. Mìn đã nổ có dấu riêng, chỉ trừ HP trong lần đầu. Nhân vật có thể đi lại qua ô đó.

Engine kiểm hết giờ trước hành động. Một bước hợp lệ xử lý chìa/cửa/báu, sát thương và khám phá, rồi xét hết HP, thắng đủ mục tiêu, cuối cùng là hết lượt. Thắng đúng lượt cuối được công nhận. Đến exit quá sớm hiện yêu cầu hoàn thành phần thiếu. Giới hạn giây dùng thời gian chơi tích lũy, loại khoảng tạm dừng và thời gian đóng ứng dụng. Ván có đồng hồ chỉ bắt đầu tính lại sau khi card mới nhận quyền điều khiển. Ô ngoài radius giữ thông tin từng khám phá, vùng chưa khám phá chỉ hiện sương. Mốc an toàn (vật thể và lối ra) trong vùng nhìn có thể dùng làm căn cứ chọn bước.

## Kiểm chứng

`LevelValidator.validate(level, inference, states, millis, cancel)` trả Report gồm verdict, cấp, lý do, lỗi/cảnh báo, số trạng thái đã ghi nhận, thời gian, đường đi, số bước, tập mục tiêu đã gặp và các mục tiêu phụ đạt được tại ít nhất một kết quả thắng. Hai mục tiêu phụ có thể đạt trên hai hành trình khác nhau. Khi kết quả cấp 4 chưa kết luận, path chứa chứng cứ vật lý cấp 3. Kiểm cờ inferred trước khi dùng path làm chứng cứ suy luận.

1. Cấp 1 chạy `AdventureLevel.check` trước khi cấp phát lưới. Lỗi cấu trúc trả INVALID. Bộ đọc JSON kiểm thêm hình dạng dữ liệu và ID trùng trong catalog.
2. Overload validate(level, stage, states, millis, cancel) cho phép yêu cầu riêng một cấp từ 1 đến 4. Cấp 2 kiểm khả năng tiếp cận từng mục tiêu vật lý, trả đường đến exit và tập mục tiêu tiếp cận được, chưa áp giới hạn lượt. Cấp 3 đòi hỏi một chuỗi chung thắng hợp lệ. Hai cấp dùng cùng thuật toán BFS. Mỗi cạnh qua `AdventureMap.enter` chặn biên, tường và cửa thiếu chìa. Validator loại bước vào mìn. Tập các vị trí đã đến là phép chiếu vật lý của những trạng thái thực sự hợp lệ. Phương pháp này tránh kết luận nhầm khi đường ngắn nhất đến exit xuyên qua cửa khóa.
3. Trạng thái gồm vị trí và ba mặt nạ long cho chìa đã nhặt, cửa đã mở, báu đã lấy. Chìa trong túi bằng số bit chìa trừ số bit cửa. Hai đường tới cùng trạng thái có cùng các bước đi kế tiếp. BFS giữ đường ngắn hơn vì mỗi cạnh tốn đúng một lượt. Sức khỏe luôn bằng HP ban đầu trong chứng cứ an toàn. Thời gian mô phỏng bằng 0 vì luật không ấn định thời lượng tối thiểu cho một bước. Kết quả vật lý không dự báo tốc độ thao tác của người chơi. Bắt gặp trạng thái thắng đầu tiên, lưu node để truy cha dựng đường đi, tiếp tục các nhánh hợp lệ khác để kiểm mục tiêu phụ. Đồ thị hết mà chưa đạt mục tiêu trả INVALID.
4. Cấp 4 khởi tạo engine mới. `observedStep` chỉ nhận kích thước, vị trí, số chìa, mảng Cell công khai và các ô đã đi. Nó dùng mốc an toàn, ô đã khám phá và láng giềng của clue 0, tìm đường ngắn đến ô an toàn chưa thăm, rồi thực hiện một bước thật. Khi nhặt đồ/mở cửa, đánh giá lại các ô đã đi. Chỉ trả VALID khi thực sự WON bằng chuỗi bước đó. Hết nước có chứng cứ trả INCONCLUSIVE. Chính sách hiện tại không giải mọi trường hợp có nghiệm suy luận. Solver cổ điển biểu diễn số 0–8 hoặc ô chưa biết/cờ, thiếu biểu diễn tường an toàn và cửa. Bộ chọn bước Adventure có hợp đồng quan sát riêng.
5. Dùng thời gian đơn điệu, kiểm hủy/interrupt trong vòng lặp, giới hạn đầu vào tối đa 150.000 trạng thái. UI cấp 100.000 trạng thái và 3 giây. Dừng theo ngân sách trả INCONCLUSIVE, giữ các chứng cứ đã tìm được trong báo cáo. Với N ô, B vật thể, S trạng thái đã sinh, BFS cần O(S) bộ nhớ và O(4S) bước chuyển, chưa tính số mục tiêu hữu hạn trên mỗi node. Cận thô S ≤ N × 2ᴮ. Dò quan sát quét O(N) mỗi lần chọn bước và cần O(N) bộ nhớ cho lưới làm việc, cộng nhật ký các bước đã thực hiện.

```text
hàng đợi ← (spawn, 0, 0, 0)
lấy trạng thái theo độ sâu tăng dần
    cập nhật tập tiếp cận và kiểm mục tiêu tại exit
    nếu chưa thắng và còn lượt
        thử bốn hướng qua đúng luật enter
        thêm trạng thái an toàn chưa gặp, lưu cha và hướng
    kiểm ngân sách trước khi sinh thêm
```

## Nhật ký, kết quả và mở rộng vật phẩm

Archive v1 gồm layout bất biến theo phiên bản màn, danh sách Turn và Snapshot cuối. Snapshot lưu hướng, Mission, HP, lượt, thời gian, trạng thái/kết cục và ba BitSet ở Base64. Các clue, tầm nhìn, số chìa sở hữu, bộ mục tiêu và giá trị sao được tính lại từ dữ liệu ấy. Turn giữ lệnh, hướng, mili giây và từng Effect (loại, ô, giá trị). Ví dụ bước vào mìn có MOVED, TRIGGERED, DAMAGED và DISCOVERED nếu lần đầu đến ô. Effect OBJECTIVE dùng thứ tự Goal của format 1. Không đổi thứ tự enum trong phiên bản này.

`AdventureEngine.restore` dựng lại từ layout nhúng, áp từng lệnh với giờ đã ghi, so cả danh sách sự kiện theo thứ tự và ảnh cuối. Dữ liệu sai hoặc codec tương lai bị từ chối. Lưu/đọc dùng cùng khóa sở hữu và tài khoản hoạt động với các loại ván trước. Một lượt Replay chỉ có archive và engine riêng trong RAM. `result()` tổng hợp mục tiêu, số hỗ trợ (0 ở 7A), HP, thời gian và cấu hình phần thưởng.

`AdventureEngine.ItemRequest` dành cho giai đoạn 8, chứa UUID ván, UUID sự kiện, loại SHIELD/HEAL/DETECTOR/LANTERN/EXTRA_TIME/UNDO, ô đích (−1 cho toàn ván) và revision dự kiến. Service triển khai sau phải kiểm quyền, số lượng thật, loại đích, giới hạn HP/giờ và revision trong cùng giao dịch khi nối hiệu ứng vào journal. Replay dùng hiệu ứng đã ghi. Bất kỳ thay đổi luật làm khác kết quả phát lại cần codec tương thích cho v1.

## Luồng gọi và điểm sửa

| Bước | Phương thức, dữ liệu và kết quả |
|---|---|
| 1–2. Chọn và tải | GameFrame.start → selectAdventure → AdventureLevel.catalog/decode. Executor I/O đọc JSON UTF-8. EDT hiển thị danh sách tên hai ngôn ngữ. |
| 3–4. Kiểm và tạo phiên | GameFrame.prepareAdventure → SwingWorker.doInBackground → LevelValidator.validate. Khi VALID, GameService.startAdventure tạo AdventureEngine, ghi session đầu và trả AdventureOpened. GameFrame.showAdventure gắn card. |
| 5–6. Nhận điều khiển và va chạm | AdventurePanel.bind → action → AdventureEngine.act → AdventureMap.enter. Direction chuyển sang tọa độ trong phạm vi bản đồ, kiểm cờ, cửa và địa hình trước khi tăng lượt. |
| 7–8. Vật thể, sát thương, mục tiêu | AdventureEngine.move → discover/reveal → result/markObjectives. Mission mới ghi việc tiêu hao chìa. Triggered giữ căn cước mìn đã nổ. |
| 9–10. Kết thúc và vẽ | AdventureMap.complete và AdventureEngine.finish quyết định kết quả trước khi AdventurePanel.refresh gọi Surface.repaint. Surface.paintComponent chỉ dùng observe và vị trí nhân vật để vẽ vùng nhớ, tầm nhìn, cờ và clue. |
| 11. Lưu | AdventurePanel.persist → GameFrame.task → GameService.AdventureWriter.save → AdventureDao.write. BEGIN IMMEDIATE ghi revision, phần đuôi journal và slot cùng nhau. |
| 12. Mở lại | LibraryPanel → GameFrame.openAdventure → GameService.loadAdventure → AdventureDao.read → AdventureEngine.restore → GameFrame.showAdventure. Clock tiếp tục từ snapshot. |
| 13. Xem lịch sử | GameService.replayAdventure → AdventureEngine.restore kiểm archive → AdventurePanel.stepReplay → AdventureEngine.replay. Điều khiển xem gồm từng bước, về đầu, chạy và dừng. |
| 14. Ghi nhận kết quả | AdventureEngine.result xuất Level Result. AdventureDao.write ghi WON/LOST/ABANDONED, elapsed và ended_at vào game_sessions, gỡ slot, giữ journal và các tiêu chí trong archive. |

```mermaid
sequenceDiagram
    actor P as Người chơi
    participant V as AdventurePanel
    participant E as AdventureEngine
    participant S as GameService
    participant D as AdventureDao
    P->>V: Bước sang phải
    V->>E: act(MOVE, EAST, activeTime)
    E-->>V: Turn và Effect
    V->>V: refresh trên EDT
    V->>S: Writer.save(archive) trên luồng I/O
    S->>D: write sau kiểm activeId
    D-->>S: commit session, moves và slot
```

## Liên kết Campaign 7B.1

Với ván mới, startAdventure kiểm catalog và quyền trước khi commit session. Engine, snapshot format 1 và chứng cứ đường đi của năm layout giữ cùng quy tắc. [Mô hình tiến trình và sao](source-code-guide.md#campaign-7b1).

## Campaign chính thức 0.4.0

1. GameFrame.selectAdventure gọi GameService.campaign trên luồng I/O. Transaction xác thực activeId, CampaignDao.prepare đồng bộ bản chiếu catalog 30 màn và tạo quyền màn 1. CampaignDao.list đọc kỷ lục, số lần chơi và bản lưu chính thức theo chủ.
2. CampaignPanel đọc Progress để hiển thị chương, mô tả, điều kiện sao và nút chơi. GameFrame.prepareAdventure chạy LevelValidator.validate cấp 3 trong SwingWorker có thể hủy. GameService.startAdventure so khớp toàn bộ cấu hình với Campaign.route. CampaignDao.begin kiểm unlocked và gắn edition=1 vào UUID mới. Lỗi ở bất kỳ bước nào rollback cả session lẫn attempts.
3. AdventurePanel chuyển phím sang AdventureEngine.act. AdventureMap.enter trả Mission mới sau khi xét vị trí, tiêu chìa và cập nhật bit vật thể. AdventureEngine.move tính HP, khám phá, điều kiện kết thúc và hiệu ứng. UI chỉ nhận Cell từ observe để vẽ. Khi di chuyển bị khóa, panel kiểm địa vật công khai để báo thiếu chìa.
4. Mỗi lệnh có hiệu lực đưa Archive sang hàng đợi I/O của GameFrame. AdventureWriter.save so tiền tố journal, revision, activeId. Với WON chính thức, AdventureEngine.restore phát lại rồi Campaign.stars mới tính sao. CampaignDao.finish đọc kỷ lục cũ, lưu Completion, số sao tốt nhất, min thời gian/lượt và mở phần tử kế của manifest trong cùng giao dịch. Khi gặp lại cùng session trả đúng biên nhận cũ.
5. Sau commit, AdventurePanel hiển thị sao, kỷ lục trước/sau, nút màn tiếp hoặc lời chúc mừng ở màn 30. Khi về bản đồ, GameFrame.selectAdventure truy vấn lại tiến trình. Replay từ LibraryPanel chỉ có Archive, không có writer. Save/Load tiếp tục đúng UUID.

`Completion.sessionId` là khóa kết quả. `firstWin`, `gainedStars`, `chapterCompleted`, `campaignCompleted` chỉ phản ánh lần ghi nhận của phiên đó. Để tích hợp 8A, kết hợp UUID với loại sự kiện hoặc số thứ tự journal và chỉ số Effect cho từng TREASURE. Result mang khóa cấu hình reward, số báu, lượt, HP, thời gian, mục tiêu và phiên bản. Biên nhận không tạo giao dịch Gold/XP. [Danh mục chỉ số thật theo màn](level-design.md).

## Gold Adventure ở 8A.1

Sau AdventureDao.write và CampaignDao.finish, AdventureWriter gọi `ShopService.adventureVictory` trong cùng transaction để ghi Gold cho `firstWin` và `gainedStars`. Giữ id phiên trong biên nhận để kết quả gửi lại an toàn. Phép tính dùng biên nhận đã xác thực và cờ gold_eligible của phiên, kể cả khi nạp lại snapshot. Effect.TREASURE vẫn lưu sự kiện thực trong journal. ItemRequest và trường effect_json chuẩn bị tích hợp 8A.2, nơi revision, tiêu hao, item_usage_logs và Snapshot sẽ được commit cùng nhau. [Hợp đồng SQLite](database-design.md#hợp-đồng-tiêu-hao-cho-8a2).

## Bình hồi phục và archive 8A.2a

`ItemRequest(sessionId,eventId,item,cell,expectedRevision)` đặt quyền, UUID sự kiện và ràng buộc revision ở Service. ItemUse(eventId,item,cell) là payload riêng trong Turn, giữ dữ liệu cần thiết để chạy lại luật. Bình hồi phục luôn dùng cell=-1 vì tác động lên nhân vật. canHeal(at) kiểm trạng thái PLAYING, HP, thời gian một chiều và hạn giây. useItem(itemUse,at) hồi 1 HP, ghi HEALED tại ô hiện tại, cập nhật mục tiêu và kết thúc thắng nếu đã ở lối ra và đạt mọi mục tiêu. Không tăng bộ đếm moves. Engine giữ tập UUID đã áp dụng để tránh phát lại một lệnh hai lần.

Archive, metadata và Snapshot chuyển từ format 1 sang 2 khi có USE_ITEM đã commit. Snapshot lưu HP và assists. Journal là nguồn tái dựng tập UUID và kiểm số lượt hỗ trợ. Dữ liệu v1 thiếu trường itemUse/assists đọc thành null/0. AdventureEngine.restore phát từng Turn, gồm USE_ITEM, rồi so lại toàn bộ Snapshot. Format hoặc số liệu không khớp bị từ chối. AdventurePanel phát lại HEALED từ Turn và không dựng nút dùng bình.

Vật phẩm sở hữu nằm ở SQLite. Ván được tiếp tục bằng revision mới nhất. Ghi Snapshot cũ gặp kiểm tra revision và tiền tố journal. Gọi save trực tiếp với USE_ITEM mới bị từ chối, đường ghi duy nhất đi qua useItem của Writer. [Ràng buộc giao dịch](database-design.md#giao-dịch-tiêu-hao-bình-hồi-phục).

## Hiệu ứng và archive v3

Engine.canRequest(Item,long) kiểm trạng thái, thời điểm và điều kiện có thể công khai. Máy dò và đèn chỉ tìm mục tiêu thực khi useItem chạy, qua validTarget/findTarget. ItemUse lưu ô thực đã chọn trong Turn. Bộ đồ họa lấy xác nhận mìn qua Cell.detected. Khóa cửa/tường ngăn đèn, bước tới ô mới thu vật thể. Khiên bật ngay khi lệnh được ghi, engine đánh dấu SHIELD_SPENT ngay lần mìn tiếp theo. Đồng hồ lưu hạn mở rộng bằng extraMillis, timer của panel vẫn là một Timer.

Ván không có lệnh vật phẩm dùng format 1, chỉ hồi phục dùng format 2, có vật phẩm khác dùng format 3. Snapshot v3 thêm shield, detected và extraMillis, giữ assists và HP. restore áp lại Turn rồi so ảnh cuối, bao gồm số UUID đã dùng. ItemUse của Replay không đi qua JDBC. Result.itemsUsed là bản sao bất biến của sáu bộ đếm. Biên nhận Campaign cũ thiếu trường mới đọc thành map rỗng.

rememberGameplay sao chép Mission, hướng, HP, số lượt và các BitSet của bước MOVE/FLAG hợp lệ. undoGameplay áp lại memento khi đó là hành động cuối và ván đang chạy. Khiên đã tiêu mất, xác nhận mìn, thời gian, Gold và kho tiếp tục theo lịch sử commit. Memento xây lại khi phát journal nên Save/Load giữa nước đi và hoàn tác vẫn có cùng hành vi. Sau một lệnh vật phẩm, cần một nước đi/cờ mới để dùng thẻ tiếp. Nếu ván đã kết thúc, đường xử lý lệnh từ chối hoàn tác.
