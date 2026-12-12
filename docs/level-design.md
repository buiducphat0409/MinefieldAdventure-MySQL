# Thiết kế và kiểm chứng 30 màn Adventure · 0.4.0

## Quản trị phiên bản 0.6.0

Chương và vị trí lấy từ manifest cố định. `CampaignDao.route(Connection)` lấy layout active theo ID logic. Bản mới được kiểm chứng độc lập, giữ phiên bản cũ và khóa ngoại trên ván. Bản phát hành từ resource tiếp tục có chứng cứ ở bảng kết quả bên dưới. Bản quản trị mới ghi chứng cứ cùng layout và trạng thái No Guess. Sau phát hành, danh mục hiển thị phiên bản cũ để đối chiếu.

Quyền mở khóa, số lượt thử, số thắng, sao tích lũy và mốc hoàn thành lần đầu giữ theo ID logic. Thời gian và số lượt tốt nhất tính cho layout đang phát hành. Lịch sử ván và Replay cũ giữ kết quả gốc theo phiên bản. Ván đã lưu vẫn hoàn thành và mở khóa màn kế theo ID logic. Lượt hoàn thành phiên bản mới chỉ hưởng thưởng nếu có mốc thắng hoặc số sao cá nhân mới. Thống kê và xếp hạng Campaign tiếp tục chấm sao theo màn logic, bảng xếp hạng Adventure dùng tổng sao và số màn thay vì so thời gian giữa các layout.

Mỗi dòng là một màn bản phát hành, format 1 và version 1. Số thứ tự là `slot` trong campaign.json, khóa tiếng Anh là `id` bất biến trong levels.json. Năm layout 1, 7, 13, 19, 25 giữ nguyên toàn bộ cấu hình đã phát hành. Màn mới có mô tả song ngữ ở `campaign.brief.<id>`. Cả 30 màn chơi bằng bốn hướng, cờ và các vật thể trên bản đồ.

## Cấu hình và cân bằng

Ô đi được = hàng × cột trừ tường, kể cả mìn và cửa có thể mở. Mật độ = số mìn / ô đi được. Mật độ này cho biết rủi ro trên diện tích có thể bước tới theo loại ô, chưa xét đường nối giữa các vùng. Bán kính là khoảng cách Manhattan, ∞ là toàn bản đồ hoặc ngân sách không giới hạn. K/D/T lần lượt là số chìa, cửa và kho báu thực trên layout. Trong cột sao, 1★ luôn yêu cầu đến X và đạt mọi điều kiện bắt buộc. 2★ thêm toàn bộ mục tiêu phụ, 3★ thêm toàn bộ điều kiện cuối trên **cùng một lần thắng**. Trong bảng, HP là mức tối thiểu còn lại, L là số lượt tối đa.

### Rừng khởi đầu · Nhập môn

| Màn · khóa | Tên VI / EN | H×C | Ô đi | Mìn · % | HP / sát thương | K/D/T | 1★ | 2★ thêm | 3★ thêm | Lượt / giây / bán kính | Tối thiểu | Ý đồ thiết kế |
|---|---|---|---:|---|---|---|---|---|---|---|---:|---|
| 1 · forest | Lối mòn ven suối / Creek trail | 4×7 | 27 | 2 · 7.4% | 3/1 | 0/0/1 | X T1 | HP≥3 | HP≥3 | ∞ / ∞ / ∞ | 6 | Lần theo bờ suối lấy rương trước lối ra. |
| 2 · fern | Bậc thềm dương xỉ / Fern steps | 5×6 | 27 | 2 · 7.4% | 3/1 | 0/0/1 | X T1 | L≤11 | HP≥3 | ∞ / ∞ / ∞ | 7 | Đọc số ở khúc ngoặt rồi lên thềm lấy rương. |
| 3 · clearing | Khoảng rừng đôi / Twin clearings | 5×7 | 30 | 2 · 6.7% | 3/1 | 0/0/2 | X T1 | T2 | HP≥3 L≤17 | ∞ / ∞ / ∞ | 9 | Chọn một trong hai rương rồi tìm đường về bìa rừng. |
| 4 · footbridge | Cầu gỗ qua khe / Ravine footbridge | 5×8 | 33 | 2 · 6.1% | 3/1 | 0/0/2 | X T1 | T2 | HP≥3 L≤17 | ∞ / ∞ / ∞ | 11 | Băng qua eo hẹp để nối hai bờ khe. |
| 5 · grove | Vòng cây cổ thụ / Old growth ring | 5×8 | 32 | 2 · 6.3% | 3/1 | 0/0/2 | X T2 | L≤21 | HP≥3 | ∞ / ∞ / ∞ | 15 | Đi vòng gốc cổ thụ, lấy báu vật ở hai phía. |
| 6 · watershed | Ngã ba nguồn nước / Headwater fork | 6×9 | 45 | 3 · 6.7% | 3/1 | 0/0/3 | X T2 | T3 | HP≥3 L≤24 | ∞ / ∞ / ∞ | 11 | Khảo sát các nhánh suối trước khi trở về cửa rừng. |

### Mỏ khoáng sản · Cơ bản

| Màn · khóa | Tên VI / EN | H×C | Ô đi | Mìn · % | HP / sát thương | K/D/T | 1★ | 2★ thêm | 3★ thêm | Lượt / giây / bán kính | Tối thiểu | Ý đồ thiết kế |
|---|---|---|---:|---|---|---|---|---|---|---|---:|---|
| 7 · quarry | Đường hầm thạch anh / Quartz tunnel | 5×8 | 27 | 2 · 7.4% | 3/1 | 1/1/1 | X K1 D1 T1 | HP≥3 | HP≥3 | ∞ / ∞ / ∞ | 15 | Lấy chìa ở đường cụt rồi quay lại cửa thạch anh. |
| 8 · switchback | Dốc ray gấp khúc / Switchback rails | 5×9 | 34 | 2 · 5.9% | 3/1 | 1/1/1 | X T1 K1 D1 | L≤19 | HP≥3 | ∞ / ∞ / ∞ | 14 | Lấy chìa dưới dốc, trở lên tầng ray phía đông. |
| 9 · sidings | Ga tránh tàu / Passing siding | 5×9 | 36 | 2 · 5.6% | 3/1 | 1/1/2 | X T1 K1 D1 | T2 | HP≥3 L≤21 | ∞ / ∞ / ∞ | 14 | Hai đường ray vòng quanh vách đá dẫn tới ga khóa. |
| 10 · lift | Giếng thang máy / Lift shaft | 5×9 | 34 | 3 · 8.8% | 3/1 | 1/1/2 | X T1 K1 D1 | T2 | HP≥3 L≤21 | ∞ / ∞ / ∞ | 12 | Quay lại trục giếng sau khi nhặt chìa ở nhánh cụt. |
| 11 · pumps | Hai trạm bơm / Twin pump rooms | 5×9 | 37 | 2 · 5.4% | 3/1 | 2/2/2 | X T1 K2 D2 | T2 | HP≥3 L≤25 | ∞ / ∞ / ∞ | 20 | Chia hai chìa cho hai buồng bơm có cửa riêng. |
| 12 · ore | Kho quặng ba tầng / Ore terraces | 6×10 | 47 | 4 · 8.5% | 3/1 | 2/2/2 | X T2 K2 D2 | L≤37 | HP≥3 | ∞ / ∞ / ∞ | 27 | Nối các tầng quặng bằng hai cửa và tìm đủ hai kiện hàng. |

### Sa mạc cổ đại · Trung bình

| Màn · khóa | Tên VI / EN | H×C | Ô đi | Mìn · % | HP / sát thương | K/D/T | 1★ | 2★ thêm | 3★ thêm | Lượt / giây / bán kính | Tối thiểu | Ý đồ thiết kế |
|---|---|---|---:|---|---|---|---|---|---|---|---:|---|
| 13 · desert | Hai cổng cát / Twin sand gates | 3×11 | 27 | 2 · 7.4% | 3/1 | 2/2/2 | X K2 D2 T2 | L≤15 | HP≥3 | 18 / ∞ / ∞ | 14 | Ra khỏi trục cát để tìm rương thứ hai dưới hai cổng. |
| 14 · cistern | Bể nước cổ / Ancient cistern | 5×8 | 32 | 2 · 6.3% | 3/1 | 1/1/2 | X T2 K1 D1 | L≤21 | HP≥3 L≤17 | 27 / ∞ / ∞ | 15 | Ghé hai bể chứa trước khi rời sân đá. |
| 15 · obelisk | Bóng tháp đá / Obelisk shadow | 6×8 | 39 | 3 · 7.7% | 3/1 | 2/2/2 | X T2 K2 D2 | L≤46 | HP≥3 L≤40 | 60 / ∞ / ∞ | 34 | Đi vòng chân tháp để tìm chìa phía đối diện. |
| 16 · caravan | Trạm lữ hành / Caravan halt | 6×9 | 43 | 3 · 7.0% | 3/1 | 2/2/3 | X T2 K2 D2 | T3 | HP≥3 L≤29 | 41 / ∞ / ∞ | 23 | Thu hàng trên hai nhánh rồi mở lối cho đoàn xe. |
| 17 · mirage | Hành lang ảo ảnh / Mirage arcade | 6×10 | 48 | 2 · 4.2% | 3/1 | 2/2/2 | X T2 K2 D2 | L≤41 | HP≥3 L≤35 | 53 / ∞ / ∞ | 30 | Dự tính lượt quay lại khi phải dùng hết hai chìa. |
| 18 · sundial | Sân đồng hồ mặt trời / Sundial court | 7×10 | 56 | 4 · 7.1% | 3/1 | 3/3/3 | X T2 K3 D3 | T3 | HP≥3 L≤41 | 55 / ∞ / ∞ | 31 | Ghép ba chặng quanh sân để mở đủ ba cửa. |

### Vùng đất băng giá · Khó

| Màn · khóa | Tên VI / EN | H×C | Ô đi | Mìn · % | HP / sát thương | K/D/T | 1★ | 2★ thêm | 3★ thêm | Lượt / giây / bán kính | Tối thiểu | Ý đồ thiết kế |
|---|---|---|---:|---|---|---|---|---|---|---|---:|---|
| 19 · ice | Đèo sương trắng / White mist pass | 5×7 | 29 | 2 · 6.9% | 3/1 | 0/0/1 | X T1 | HP≥3 | HP≥3 | ∞ / ∞ / 2 | 10 | Dùng dấu chân đã khám phá để vượt đèo sương. |
| 20 · floe | Bến băng trôi / Drift ice landing | 5×8 | 32 | 2 · 6.3% | 3/1 | 0/0/2 | X T2 | L≤21 | HP≥3 L≤17 | ∞ / ∞ / 3 | 15 | Dùng các mốc đá để nhớ đường quay lại bến. |
| 21 · beacon | Đèn hiệu phương bắc / Northern beacon | 6×8 | 40 | 4 · 10.0% | 3/1 | 0/0/2 | X T2 | L≤27 | HP≥3 L≤23 | ∞ / ∞ / 3 | 20 | Ghi nhớ hai nhánh quanh sườn đồi dưới màn sương. |
| 22 · fissure | Khe nứt xanh / Blue fissure | 6×9 | 43 | 5 · 11.6% | 3/1 | 1/1/2 | X T2 K1 D1 | L≤30 | HP≥3 L≤25 | ∞ / ∞ / 2 | 22 | Mang chìa qua khe rồi lần theo vách đến kho phía nam. |
| 23 · aurora | Hồ cực quang / Aurora lake | 6×9 | 43 | 5 · 11.6% | 3/1 | 1/1/3 | X T2 K1 D1 | T3 | HP≥3 L≤29 | ∞ / ∞ / 2 | 21 | Thu báu quanh bờ hồ có ba nhánh và một cửa chắn. |
| 24 · glacier | Đường sống băng / Glacier ridge | 7×10 | 57 | 8 · 14.0% | 3/1 | 2/2/3 | X T2 K2 D2 | T3 | HP≥3 L≤37 | ∞ / ∞ / 2 | 26 | Nhớ hai vị trí chìa bên sườn băng và trở lại cửa đèo. |

### Thành trì dung nham · Thử thách

| Màn · khóa | Tên VI / EN | H×C | Ô đi | Mìn · % | HP / sát thương | K/D/T | 1★ | 2★ thêm | 3★ thêm | Lượt / giây / bán kính | Tối thiểu | Ý đồ thiết kế |
|---|---|---|---:|---|---|---|---|---|---|---|---:|---|
| 25 · lava | Hầm tro đỏ / Ember vault | 6×9 | 45 | 8 · 17.8% | 3/2 | 1/1/2 | X T1 K1 D1 | T2 HP≥3 | HP≥3 | 38 / 180 / 3 | 14 | Cân nhắc đường vòng tới rương thứ hai trước khi thoát hầm. |
| 26 · kiln | Lò nung bỏ hoang / Abandoned kiln | 6×10 | 51 | 12 · 23.5% | 3/2 | 2/2/2 | X T2 K2 D2 | L≤34 | HP≥3 L≤29 | 44 / ∞ / ∞ | 25 | Đi giữa hai lò, đổi chìa lấy đường vào phòng chứa. |
| 27 · slag | Kênh xỉ nóng / Slag canal | 6×10 | 49 | 7 · 14.3% | 3/2 | 2/2/3 | X T2 K2 D2 | T3 | HP≥3 L≤51 | 77 / ∞ / ∞ | 44 | Lấy hàng bên hai bờ trước khi hết lượt. |
| 28 · forge | Xưởng đúc ngầm / Buried foundry | 7×11 | 62 | 12 · 19.4% | 3/2 | 2/2/3 | X T2 K2 D2 | T3 | HP≥3 L≤43 | 55 / 180 / ∞ | 31 | Mở cửa xưởng theo đường vòng qua kho chìa phía nam. |
| 29 · bastion | Pháo đài ba cổng / Three gate bastion | 7×10 | 55 | 9 · 16.4% | 3/2 | 3/3/3 | X T2 K3 D3 | T3 | HP≥3 L≤38 | 55 / 180 / 3 | 31 | Dùng sương, đồng hồ và ba chìa để vượt phòng tuyến. |
| 30 · caldera | Tâm thành dung nham / Heart of the caldera | 9×12 | 84 | 13 · 15.5% | 3/2 | 3/3/4 | X T3 K3 D3 | T4 | HP≥3 L≤59 | 77 / 240 / 3 | 44 | Từ sân giữa, ghép ba chìa và ba cửa để đưa báu vật ra khỏi thành. |

Độ khó là dự kiến thiết kế. Rừng có sáu chứng cứ thắng qua quan sát, chấp nhận quay lại ô cũ. Mỏ tăng chi phí đi nhầm nhánh vì một chìa chỉ mở một cửa. Sa mạc dùng đường tối thiểu làm mốc đặt ngân sách và dành lượt cho thăm dò. Băng giới hạn thông tin quanh nhân vật, giữ clue đã thấy khi quay lại. Dung nham gây 2 sát thương trên 3 HP, phối hợp cửa và đồng hồ. Màn cuối xuất phát ở sân giữa, thu ba trong bốn rương để thắng, lấy cả bốn và về đích trong 59 lượt với đủ HP để đạt ba sao. Chưa đo độ khó bằng thử nghiệm người dùng.

## Biên bản theo màn

Lệnh `mvn -o -B -ntp clean test` trên Windows, Java 17.0.5. `AdventureTest.chapterHasSafeWinningReplay` kiểm riêng từng màn. C1 là kiểm cấu trúc, C2 là tiếp cận vật lý, C3 là nhiệm vụ an toàn, C4 là suy luận qua ảnh quan sát. V = VALID, I = INCONCLUSIVE. Đường 3★ được Engine chạy với 1 giây/lượt. Số trạng thái là C3/C4, trong đó C4 tính cả BFS nhiệm vụ và công việc tìm bước quan sát. Thời gian là mili giây cho kiểm thử của một màn, gồm kiểm cấu trúc, BFS, phát lại, đối chiếu snapshot và kiểm ba sao. Ngân sách mỗi lần gọi là 100.000 trạng thái và 3.000 ms. Kết quả đường ngắn nhất chỉ dùng C3.

| ID | Tên | C1 | C2 | C3 | Lượt tối thiểu / giới hạn | Engine | 3★ lượt | C4 | Lượt chứng cứ C4 hoặc lý do | Trạng thái C3/C4 | ms |
|---:|---|---|---|---|---|---|---:|---|---|---|---:|
| 1 | Lối mòn ven suối | V | V | V | 6 / ∞ | WON, đủ HP | 6 | V | 6 | 49/80 | 34 |
| 2 | Bậc thềm dương xỉ | V | V | V | 7 / ∞ | WON, đủ HP | 7 | V | 7 | 49/86 | 4 |
| 3 | Khoảng rừng đôi | V | V | V | 9 / ∞ | WON, đủ HP | 15 | V | 11 | 106/212 | 6 |
| 4 | Cầu gỗ qua khe | V | V | V | 11 / ∞ | WON, đủ HP | 15 | V | 15 | 120/266 | 4 |
| 5 | Vòng cây cổ thụ | V | V | V | 15 / ∞ | WON, đủ HP | 15 | V | 15 | 114/236 | 3 |
| 6 | Ngã ba nguồn nước | V | V | V | 11 / ∞ | WON, đủ HP | 21 | V | 17 | 324/493 | 8 |
| 7 | Đường hầm thạch anh | V | V | V | 15 / ∞ | WON, đủ HP | 15 | V | 15 | 71/145 | 2 |
| 8 | Dốc ray gấp khúc | V | V | V | 14 / ∞ | WON, đủ HP | 14 | V | 16 | 88/221 | 2 |
| 9 | Ga tránh tàu | V | V | V | 14 / ∞ | WON, đủ HP | 18 | V | 14 | 264/365 | 4 |
| 10 | Giếng thang máy | V | V | V | 12 / ∞ | WON, đủ HP | 18 | V | 12 | 143/215 | 3 |
| 11 | Hai trạm bơm | V | V | V | 20 / ∞ | WON, đủ HP | 22 | V | 26 | 847/1100 | 8 |
| 12 | Kho quặng ba tầng | V | V | V | 27 / ∞ | WON, đủ HP | 27 | V | 39 | 823/1313 | 7 |
| 13 | Hai cổng cát | V | V | V | 14 / 18 | WON, đủ HP | 14 | I | Hết lượt thăm dò | 138/352 | 2 |
| 14 | Bể nước cổ | V | V | V | 15 / 27 | WON, đủ HP | 15 | V | 15 | 161/242 | 2 |
| 15 | Bóng tháp đá | V | V | V | 34 / 60 | WON, đủ HP | 34 | I | Hết bước có chứng cứ | 513/514 | 4 |
| 16 | Trạm lữ hành | V | V | V | 23 / 41 | WON, đủ HP | 25 | V | 25 | 1814/1997 | 16 |
| 17 | Hành lang ảo ảnh | V | V | V | 30 / 53 | WON, đủ HP | 30 | I | Hết lượt thăm dò | 1820/2979 | 9 |
| 18 | Sân đồng hồ mặt trời | V | V | V | 31 / 55 | WON, đủ HP | 35 | V | 41 | 7857/8368 | 26 |
| 19 | Đèo sương trắng | V | V | V | 10 / ∞ | WON, đủ HP | 10 | V | 10 | 40/114 | 1 |
| 20 | Bến băng trôi | V | V | V | 15 / ∞ | WON, đủ HP | 15 | V | 17 | 116/283 | 1 |
| 21 | Đèn hiệu phương bắc | V | V | V | 20 / ∞ | WON, đủ HP | 20 | V | 46 | 140/826 | 2 |
| 22 | Khe nứt xanh | V | V | V | 22 / ∞ | WON, đủ HP | 22 | V | 82 | 393/1863 | 3 |
| 23 | Hồ cực quang | V | V | V | 21 / ∞ | WON, đủ HP | 25 | V | 43 | 804/1320 | 3 |
| 24 | Đường sống băng | V | V | V | 26 / ∞ | WON, đủ HP | 32 | I | Hết bước có chứng cứ | 2506/3835 | 7 |
| 25 | Hầm tro đỏ | V | V | V | 14 / 38 | WON, đủ HP | 20 | I | Hết bước có chứng cứ | 281/282 | 2 |
| 26 | Lò nung bỏ hoang | V | V | V | 25 / 44 | WON, đủ HP | 25 | I | Hết bước có chứng cứ | 279/413 | 2 |
| 27 | Kênh xỉ nóng | V | V | V | 44 / 77 | WON, đủ HP | 44 | I | Hết bước có chứng cứ | 423/1148 | 3 |
| 28 | Xưởng đúc ngầm | V | V | V | 31 / 55 | WON, đủ HP | 37 | I | Hết bước có chứng cứ | 1353/1354 | 4 |
| 29 | Pháo đài ba cổng | V | V | V | 31 / 55 | WON, đủ HP | 33 | I | Hết lượt thăm dò | 5508/6638 | 19 |
| 30 | Tâm thành dung nham | V | V | V | 44 / 77 | WON, đủ HP | 50 | I | Hết lượt thăm dò | 24661/26871 | 64 |

**Kết quả suy luận.** 20 màn có chuỗi thắng được chứng nhận từ góc nhìn người chơi. Mỗi đường C4 đạt V đều được phát lại, đòi hỏi chiến thắng và nguyên HP. Các màn có I chỉ được công nhận ở C1–C3 và chứng cứ đạt ba sao. Cả 30 phép tìm nhiệm vụ và ba sao đã chạy xong trong ngân sách.

- **Màn 13, trước và sau đều I.** Bản 7B.1 gộp hết lượt với hết bước an toàn vào cùng lý do. Khi tách nguyên nhân, chiến lược thăm ô gần nhất đi hết 18 lượt. Adapter ưu tiên chìa/cửa/rương nhìn thấy vẫn không kịp quay lại lấy đủ hai rương và tới X. Màn không có sương, có đường an toàn 14 lượt, có hai mìn ở nhánh dưới. Đây là giới hạn của thứ tự thăm dò, chưa phải kết luận rằng mọi chiến lược quan sát đều thất bại.
- **Màn 25, trước và sau đều I.** Tại góc xuất phát, clue bằng 1, các ô đất bên phải, bên dưới và chéo cùng khớp quan sát ban đầu. Tầm nhìn 3 cho thấy địa vật, chưa có clue thứ hai để phân biệt hai bước trực giao. Adapter dừng trước bước đầu. Có đường thắng vật lý 14 lượt và đường hai rương 20 lượt. Không đổi vị trí mìn, phiên bản hoặc ngân sách để lấy nhãn No Guess.
- Trong thiết kế nháp, màn 11, 26, 29 và 30 có đoạn hành lang bị ngăn khỏi chìa hoặc cửa. Đã mở lối nối và kiểm lại ngay trong bước dựng dữ liệu. C3 ghi cảnh báo một số ô an toàn ngoài đường chơi của màn 8, 26, 28, 29 và 30 (lần lượt 1, 10, 2, 2, 4 ô). Các vật thể bắt buộc và mọi tiêu chí sao có chứng cứ Engine trong bảng. Các dòng khác không phát hiện lỗi nghiệm thu.
- Luồng Swing dùng bàn phím qua Key Bindings để đi theo đường C3, do đó có màn chỉ nhận 1★. Kiểm thử Service dùng đường 3★ riêng và kiểm tổng 90. Thời gian máy thực trong ảnh GUI phụ thuộc tốc độ thực thi tự động. Kết quả ở đây không đo thời gian chơi của con người.
