# Thuật toán, ví dụ và kiểm chứng

## Thuật toán đã chạy

| Thuật toán / API | Đầu vào → thao tác → đầu ra | Chi phí, ví dụ và phép thử |
|---|---|---|
| Board.generate | Nhận ô đầu và BoardConfig. Lập pool chỉ số hợp lệ; nếu vùng che 3×3 không đủ chỗ, giữ riêng ô đầu. Khởi tạo java.util.Random(seed). Lặp M lần: chọn k trong [0,count), lấy pool[k], thay bằng pool[--count]. Ghi mìn và tăng clue ở tối đa 8 hàng xóm. | Với N ô/M mìn: O(N+8M), bộ nhớ O(N). 2×2/3 mìn bắt buộc hạ vùng bảo vệ. Cùng seed **và ô đầu**, cấu hình, phiên bản cho cùng kết quả. BoardTest so bố trí, vùng góc, cạnh, giữa và số mìn ở 36 seed. |
| Board.neighbors, Board.clue | Chặn hình chữ nhật 3×3 vào biên thực, bỏ ô trung tâm; clue là tổng từ pha đặt mìn. Chỉ trả số nếu ô OPEN. | O(1) mỗi ô. Góc trên trái có 3 láng giềng; clue của ô ẩn là −1. Test tính lại từ layout công khai sau thua. |
| Board.openArea / uncover | Mìn → LOST; ô an toàn → mở, tăng bộ đếm; ô có clue=0 → đưa vào deque. Lấy từng zero khỏi hàng, mở hàng xóm chưa mở và chưa cắm cờ. | Đánh dấu khi phát hiện nên mỗi ô vào hàng tối đa một lần. O(K) thời gian và O(K) bộ nhớ với K ô bị ảnh hưởng. Biên có số chỉ mở, không nối BFS. BoardTest so tập reachability và bàn 60×60. |
| Board.chord | Kiểm tra số trên ô đang mở và số cờ kề. Nếu khớp, lần lượt mở mọi hàng xóm ngoại trừ cờ; khi nổ dừng thay đổi tiếp. | Quét 8 vị trí, O(K) gồm flood. Số 1 sát cờ sai có thể nổ; test xác minh MINE/EXPLODED/WRONG_FLAG và trường hợp cờ đúng. |
| Board.checkWin / stop | Sau reveal hoặc chord: nếu opened=N−M và trạng thái PLAYING, đóng đồng hồ và WON. Nếu trúng mìn ưu tiên LOST. | O(1), không đếm cờ làm điều kiện thắng. Test thắng khi không cắm cờ, lệnh lặp và trạng thái terminal. |
| Board.elapsedMillis | Khi bắt đầu/resume lưu nanoTime; khi pause/terminal cộng now−began vào accumulated. Elapsed là accumulated cộng khoảng đang chơi, quy đổi ms. | O(1), Swing Timer chỉ refresh. Đồng hồ giả trong BoardTest cho 50 ms trước pause và 52 ms sau resume rồi abandon. |
| Passwords.encode / matches | SecureRandom sinh salt 16 byte; PBKDF2-HMAC-SHA256 600.000 vòng tạo 32 byte; ghi version, rounds, salt và digest, kiểm bằng MessageDigest.isEqual. | O(rounds) với kích thước băm cố định. Cùng mật khẩu sinh hai giá trị lưu khác nhau; AccountServiceTest kiểm hash sai, trùng username, khóa giữa phiên và đổi mật khẩu. |
| PlayerLevel và ProgressionService | `PlayerLevel` dẫn xuất cấp từ XP với ngưỡng `50 × level × (level − 1)`. Service đánh giá kết quả đủ điều kiện, tiến trình mục tiêu và claim trong giao dịch tương ứng. | Cấp 1 tại XP 0, cấp 2 tại XP 100, tối đa 50. Đối chiếu biên và việc cấp một lần trong [hệ thống tiến trình](progression-system.md). |

```text
reveal(start):
    nếu READY: chọn mìn từ pool hợp lệ bằng seed
    nếu start là mìn: kết thúc LOST
    nếu start an toàn và không có cờ: mở start, xếp hàng nếu clue bằng 0
    trong khi hàng đợi còn ô:
        lấy một ô trống, lần lượt mở hàng xóm chưa mở và chưa cắm cờ
        xếp hàng những ô vừa mở có clue bằng 0
    nếu đã mở đủ N−M: kết thúc WON
```

## Thuật toán đã thiết kế cho giai đoạn 5–9

| Thuật toán | Pseudocode và ví dụ | Cấu trúc, giới hạn và tiêu chí kiểm thử |
|---|---|---|
| Basic deduction | Với mỗi số n: U=ô kề chưa biết, k=n−mìn đã chứng minh. k=0 ⇒ U an toàn; k=|U| ⇒ U là mìn. | Map từ tập ô đến k; k ngoài [0,|U|] là mâu thuẫn. Cờ người chơi đưa vào chẩn đoán riêng. O(8N)/lượt, T04. |
| Subset | Nếu A⊂B thì thêm B\\A với số mìn b−a; ví dụ {x,y}=1, {x,y,z}=1 ⇒ z an toàn. | BitSet, loại trùng; O(C²×W) cho C ràng buộc, W số word của tập. Giới hạn số ràng buộc sinh thêm và thời gian. |
| CSP + xác suất | Chia frontier thành thành phần; DFS gán biến 0/1, cắt khi tổng hiện tại quá k hoặc không thể đủ k. Đếm nghiệm theo số mìn mỗi cụm; ghép các cụm và nhân C(ô ngoài biên,mìn còn lại). P(i)=trọng số nghiệm i=1 / tổng trọng số. | Tối đa O(2^b) cho cụm b ô trước cắt nhánh; dùng BigInteger. Ví dụ x+y=1 chỉ cho P=1/2 nếu hai lựa chọn có cùng trọng số toàn cục. Không có nghiệm → báo mâu thuẫn; cắt sớm → không dùng tỉ lệ mẫu để chứng minh. |
| No Guess | Sinh ứng viên, mở đúng ô đầu, lặp áp dụng tập suy luận chắc chắn. WON → chấp nhận, kẹt/hủy/hết hạn → loại ứng viên. | Chi phí theo số ứng viên × chi phí solver; worker có deadline và kiểm hủy trong DFS. T04 phát lại lời giải trên layout đã lưu. |
| Adventure / validator | BFS từ spawn, sinh nước di chuyển hợp lệ, cập nhật key mask, cửa, nhặt mục tiêu, HP/lượt, chặn trạng thái bị trạng thái tốt hơn lấn át. Chạm exit đủ mục tiêu → có đường. | O(V+E) trên đồ thị trạng thái mở rộng; số khóa làm số trạng thái tăng theo hàm mũ. Màn bắt buộc chứng minh an toàn còn cần solver trên góc nhìn người chơi. T06 kiểm cả 30 bản đồ. |
| Sao | Thắng → 1; đạt mục tiêu phụ → thêm 1; đồng thời đạt ngưỡng riêng của màn → thêm 1. Lưu max(cũ,mới). | Thua không ghi bestTime. Không cộng dồn sao khi chơi lại. T06. |
| Replay / Undo | Replay nhận layout version + moves, khôi phục checkpoint gần nhất rồi áp lệnh tới cursor. Undo phục hồi memento, chuyển sang redo; lệnh mới xóa redo. | O(k) lệnh từ checkpoint, giới hạn bộ nhớ; ledger và eligibility ngoài vùng hoàn tác. T07 so trạng thái từng bước và số dư. |
| Thống kê / xếp hạng | Nhóm theo tài khoản, ngày địa phương và mode; đếm trạng thái, AVG elapsed của tập đã định, MIN cho best, quét kết quả theo thứ tự thời gian để tính streak. Lọc eligibility trước khi xếp hạng. | O(n) quét, sắp xếp O(n log n) nếu thiếu index. Không có ván → không có kỷ lục. T09 so dữ liệu mẫu và trường hợp đồng hạng. |

Bảng trên ghi lại thiết kế ban đầu. Phần dưới mô tả các thuật toán đang chạy trong phiên bản 0.2.0. Adventure, sao và bảng xếp hạng tổng hợp thuộc các mốc sau.

## Replay và hoàn tác đã triển khai

Pseudocode: nhận lệnh → chụp before → áp luật → nếu khác trạng thái, push before vào undo của Custom/Training, xóa redo và nối Move. Khi undo, push trạng thái hiện hành sang redo rồi restore đỉnh undo. Replay seek tiến áp phần log còn lại; seek lùi reset về Header.initial rồi phát tới cursor. Layout lúc mở đầu được ghi để không phụ thuộc RNG hiện tại. Với N ô, M lệnh, mỗi snapshot O(N), undo có giới hạn 80 ảnh mỗi stack; seek lại từ đầu O(MN) ở trường hợp xấu nhất. Chi phí tái lập bảng lớn đổi lấy khả năng so sánh từng bước với ảnh lưu cuối. Nhật ký ghi thời gian trước/sau để undo và pause không làm mất nhịp phát.

## Mô hình quan sát

Với bàn R hàng, C cột, đánh số i = r × C + c, từ 0. `Board.observe()` trả `Observation(R,C,M,cells)`. Mảng chỉ chứa số đã mở từ 0 tới 8, −1 cho ô chưa biết và −2 cho cờ người chơi. Constructor sao chép mảng. Hai bàn có đúng cùng đầu vào này tạo ra cùng bài toán. Phần kiểm chứng No Guess dùng Board để thực thi nước đi trong mô phỏng, chỉ chuyển Observation cho Solver. Không có đường dẫn từ package solver tới Board, Snapshot, bộ sinh, Swing hoặc SQLite.

### Basic Deduction

`Solver.solve → add → deduce` lập một phương trình cho mỗi ô số. Ẩn xᵢ ∈ {0,1} biểu diễn ô kề còn che có mìn. Duy trì tập kết luận đã chứng minh trong TreeMap. Cờ tự đặt vẫn là biến. Đầu ra Finding ghi tọa độ chứng cứ, giá trị chứng minh và phương pháp để UI giải thích.

```text
lặp đến điểm cố định:
    với mỗi ô số v:
        U ← các ô kề còn che chưa có kết luận
        k ← v − số mìn kề đã chứng minh
        nếu k ngoài [0, |U|]: trả mâu thuẫn
        nếu k = 0: ghi x = 0 cho mọi x trong U
        nếu k = |U|: ghi x = 1 cho mọi x trong U
    cũng xét tổng M − số mìn đã chứng minh cho các ô còn lại toàn bàn
```

Ví dụ kiểm thử `[0, cờ, ?, 1]` với một mìn. Ô số 0 chứng minh cờ ở vị trí 2 sai, ô số 1 chứng minh vị trí 3 là mìn. Ô cắm cờ sai được cảnh báo riêng. Cùng một tập có hai tổng khác nhau hoặc hai kết luận trái nhau tạo mâu thuẫn. Duyệt hàng xóm ban đầu O(8N) với N=R×C. Mỗi vòng rút gọn quét lại các phương trình và tra cứu cây kết luận O(log N) mỗi ô. Số vòng phụ thuộc số kết luận mới. Khi còn nhiều cấu hình hợp lệ, quy tắc cục bộ có thể dừng dù vẫn còn nước an toàn.

### Subset Reasoning

`Solver.solve` biểu diễn tập biến bằng BitSet. Sau khi rút gọn, nếu A ⊂ B và tổng lần lượt là a,b thì tổng trên B∖A bằng b−a. `add` khử trùng và phát hiện hai tổng bất đồng. Ràng buộc sinh ra có thể tham gia so cặp tiếp theo. Finding giữ cả hai ô số đã chứng kiến phép trừ.

```text
với mỗi cặp phương trình khác kích thước:
    nếu tập nhỏ nằm trong tập lớn:
        D ← tập lớn trừ tập nhỏ
        đưa (D, tổng_lớn − tổng_nhỏ) vào bộ suy luận Basic
        nếu đây là ràng buộc mới và chưa bão hòa: thêm vào danh sách so cặp
nếu phát hiện thêm sự kiện: rút gọn lại các ràng buộc gốc
```

Ví dụ `{a,b}=1` và `{a,b,c,d}=1` buộc c,d an toàn. Bài `subsetCanProveSafeBeforeSearch` kiểm hai ô an toàn trên lưới 2×3. Một lượt có tới O(E²W) thao tác với E phương trình và W từ máy cho BitSet. Bảng khử trùng chiếm O(EW). Solver giới hạn so cặp ở 160.000 và danh sách suy diễn ở khoảng 1.500 trước khi chuyển sang CSP. Các tập giao nhau nhưng không bao hàm cần phương pháp khác.

### CSP theo từng thành phần

`ModelCounter.count` nối các phương trình dùng chung ít nhất một biến cho tới khi mỗi thành phần đóng. `dfs` chỉ thử biến trong thành phần hiện hành. `need` là số mìn còn thiếu của một phương trình, `left` là số biến chưa gán. Khôi phục cả hai sau khi rời nhánh.

```text
DFS(i, tổng, mask):
    kiểm ngân sách
    nếu đã gán hết: tăng H[tổng] và H_mìn[ô][tổng] theo mask
    với v thuộc {0, 1}:
        trừ v khỏi need và trừ 1 khỏi left của các ràng buộc chứa i
        nếu mọi ràng buộc có 0 ≤ need ≤ left: DFS(i+1, tổng+v, mask mới)
        phục hồi need, left
```

Ví dụ x+y=1, y+z=1, x+z+w=1 và tổng mìn bằng 2 chỉ nhận x=z=0, y=w=1. Đổi phương trình cuối thành x+z=1 tạo chu trình lẻ vô nghiệm. Cả hai trường hợp được kiểm độc lập ở `cspFindsForcedCellsAndDetectsAnOddCycleWithNoModels`. Chi phí xấu nhất tăng theo tổng 2ᵇ của từng cụm b biến nhân chi phí cập nhật/ghi kết quả mỗi nút. Bảng đếm một cụm dùng O(b²), ngăn xếp DFS O(b), kèm danh sách liên kết biến–ràng buộc. Khi một cụm vượt ngân sách, kết quả đã chứng minh trước đó vẫn có giá trị trên bàn hợp lệ. UI dùng tối đa 22 biến/cụm, 350.000 nút và 1.200 ms/lần. Việc hủy được kiểm trong các vòng lặp và định kỳ khi duyệt cây.

### Xác suất và tổng mìn toàn bàn

Với F ô nằm ngoài mọi ràng buộc, K mìn chưa phân bổ, Hⱼ[t] là số nghiệm dùng t mìn ở cụm j. `ModelCounter.multiply` tích chập các histogram. `weighted` nhân với số tổ hợp ngoài biên. Tử số của ô i trong cụm j thay Hⱼ bằng histogram chỉ đếm nghiệm có mìn tại i. Với ô ngoài biên, giữ chỗ cho chính ô ấy bằng cách thay F,K bằng F−1,K−1.

```text
P ← tích chập H của các cụm
Z ← tổng theo t của P[t] × C(F, K−t)
nếu Z = 0: báo vô nghiệm
với mỗi ô chưa biết i:
    Zi ← số cấu hình có xᵢ=1, ghép với tổng còn lại
    nếu Zi = 0 hoặc Zi = Z: chứng minh an toàn hoặc có mìn
    trả xác suất Zi/Z
```

Hai mảng prefix/suffix tái sử dụng tích các cụm khác. BigInteger giữ số tổ hợp chính xác, giao diện làm tròn chỉ ở bước hiển thị. `Solver.percent` dùng “<1” hay “>99” cho xác suất không chắc chắn ở hai đầu. Chi phí mỗi tích hai histogram bậc a,b là O(ab) phép toán số nguyên lớn. Sau DFS còn chi phí tích chập, tổ hợp và bộ nhớ chứa các hệ số trung gian. Trên hàng `? 1 ? ? ? ? ? 1 ?` có 3 mìn, mỗi cặp ngoài cùng dùng đúng 1 mìn, ba ô chưa biết ở giữa chia nhau 1 mìn. Xác suất tương ứng 1/2 và 1/3. `SolverTest` so kết quả với phép liệt kê độc lập trên 90 ảnh 2×3 hoặc 3×4 có nhiều mật độ.

Khi không đếm trọn được, `Solver.result` dùng mật độ còn lại làm **ước lượng**, giữ proof=−1 cho ô chưa chứng minh. `Result.next` ưu tiên mở an toàn, rồi đánh dấu mìn đã chứng minh, cuối cùng mới chọn rủi ro nhỏ nhất nếu cho phép. Với phân tích đầy đủ, kiểm tra phụ có thể phát hiện tổ hợp cờ xung đột mặc dù mỗi cờ riêng lẻ khả thi. Nếu kiểm tra phụ hết ngân sách thì chưa kết luận được mọi xung đột giữa cờ.

### Chứng nhận No Guess

`GameFrame.generate → Challenges.generate → verify → Solver.analyze`. Đầu vào gồm cấu hình, vị trí mở, giới hạn, tín hiệu hủy và callback tiến độ. Mỗi ứng viên độc lập. Bàn mô phỏng dùng cùng luật flood và thắng như bàn thật.

```text
đặt hạn cuối chung, khởi tạo stream seed từ seed yêu cầu
lặp tối đa 100 ứng viên trong 3 giây:
    báo số thứ tự, mở đúng ô đầu trên ứng viên
    trong khi ván đang chơi:
        phân tích ảnh quan sát với ngân sách không vượt thời gian còn lại
        chỉ mở proof=0 hoặc đánh dấu proof=1
        nếu không có tiến triển hoặc vô nghiệm: loại ứng viên
    nếu WON trong hạn: trả đúng cấu hình vừa chứng nhận
hết hạn/hết ứng viên: trả kết quả không tìm thấy
```

Mỗi lần phân tích trong bộ sinh giới hạn 19 biến/cụm, 100.000 nút và tối đa 350 ms. Thời gian tăng theo số ứng viên × số lượt suy luận × chi phí mỗi lần giải, bộ nhớ dùng lại cho từng bàn. Hủy phát CancellationException, worker bỏ kết quả cũ. Lưới 2×2 có một mìn, mở ra số 1 mà ba ô còn lại đối xứng sẽ bị loại. Tám seed Beginner với ô đầu giữa/góc đã được giải lại từng bước tới WON chỉ bằng kết luận chắc chắn. Một yêu cầu Expert hoặc Master có thể hết ngân sách mà chưa tìm ra bàn. Chứng nhận áp dụng cho đúng cấu hình, ô đầu và phiên bản bộ sinh.

### Đồng hồ, Daily và tự động luyện tập

- `GameRun.execute` so thời gian còn lại trước mọi lệnh Time Attack. Hết hạn chuyển thành EXPIRE, lưu LOST và chặn thời gian tại giới hạn. Timer Swing làm mới hiển thị mỗi 250 ms. Kiểm tra trước thao tác bảo vệ cả khoảng giữa hai tick. Chi phí so đồng hồ O(1). Test đặt đồng hồ vượt hạn ngay trước cú nhấp và kiểm một bàn thắng trong hạn.
- `Challenges.daily` lấy ngày theo múi giờ Việt Nam, hash SHA-256 chuỗi phiên bản/ngày/kích thước/mìn/quy tắc tâm. Tám byte đầu tạo seed long. Dùng ô (R/2,C/2) với tọa độ lập trình bắt đầu từ 0. Chi phí sinh mã O(độ dài chuỗi). `GameService.streak` quét lượt thắng hợp lệ mới nhất theo ngày tới khoảng trống đầu tiên, O(d) hàng. Test chuyển ngày lúc 17:00 UTC, cạnh tranh nhận lượt, luyện lại và chuỗi ngày.
- `SolverPanel.analyze` chụp Observation và revision, chạy Solver trong worker, kiểm lại màn hình và revision trên EDT. Nếu chạy liên tục, hẹn lần kế bằng Timer một lần sau khi đã áp nước trước. Một lần phân tích có cùng giới hạn với Solver; không tích lũy worker song song cho cùng ván. Training chỉ thực hiện nước rủi ro khi người chơi bật tùy chọn. Ca Swing chạy bài học tới thắng, hoàn tác và thử lại.

## BFS theo trạng thái nhiệm vụ và bằng chứng quan sát (7A)

Một ô hành lang có thể xuất hiện ở nhiều node vì số chìa còn giữ và các cửa đã mở ảnh hưởng đường đi sau đó. AdventureMap.enter áp cùng phép chuyển cho màn thật và bộ duyệt. LevelValidator lưu Node.previous để dựng danh sách bước trong path(Node). Trên màn Sa mạc, BFS tìm lời giải 14 bước trong giới hạn 18. Chiến lược dựa trên quan sát chưa tìm được chuỗi thắng trong giới hạn ấy. [Pseudocode, chi phí, ngân sách và chính sách suy luận](adventure-engine.md#kiểm-chứng).

## Chứng cứ Adventure 7B.2

BFS của LevelValidator dùng khóa (ô, mặt nạ chìa đã lấy, cửa đã mở, báu đã lấy). Số chìa trong tay bằng số bit chìa trừ số bit cửa. Đến cùng trạng thái ít lượt hơn chi phối đường dài hơn vì các điều kiện lượt là cận trên. Cấp 2 tìm khả năng tiếp cận, cấp 3 dừng mở rộng nhánh khi Engine sẽ kết thúc. threeStars chỉ nhận trạng thái thắng thỏa **đồng thời** required, optional và stars. Một nhánh đã thắng ít sao không thể đi tiếp gom rương. Validator dùng đồng hồ lý tưởng cho BFS, kiểm thử chạy lại đường ba sao ở 1.000 ms mỗi bước để kiểm đồng hồ và trần lượt thực.

Cấp 4 xây đồ thị an toàn từ Cell công khai, gồm ô đã khám phá, địa vật thấy được và lân cận của clue 0. Bộ chọn tránh tường và cửa chưa có chìa, ưu tiên mục tiêu còn thiếu nhìn thấy được, sau đó tới ô an toàn chưa thăm. Hết lượt khi đi thăm và hết bước có chứng cứ có lý do riêng. Mốc thời gian, số trạng thái và tín hiệu hủy chặn cả tìm kiếm nhiệm vụ và tìm bước quan sát. Đường vật lý chỉ được dùng cho cột nhiệm vụ. [Đối chiếu C1–C4 và thời gian thực chạy](level-design.md).

## Vật phẩm Adventure

Ô dò hoặc soi phải kề trực giao và trong vùng nhìn. Từ bốn hướng cố định, Engine lấy ứng viên đầu thỏa luật của vật phẩm. Máy dò đọc tile * chưa kích hoạt/chưa xác nhận. Đèn lấy ô an toàn, chưa khám phá, không có cờ/tường/cửa. Hiệu ứng ở một tọa độ được ghi trong Turn để Replay kiểm được. Solver và LevelValidator tiếp tục nhận quan sát và đo đường chơi không dùng vật phẩm.

Memento chỉ giữ một nước gameplay gần nhất. Kích thước BitSet theo diện tích bàn. Khi hoàn tác, khôi phục các mặt nạ Mission và bit khám phá/cờ/mìn kích hoạt cùng HP/lượt, đồng thời giữ đồng hồ và quyền sử dụng. Replay tính lại memento từ các bước trước ở cùng thời điểm đã ghi.

## Thuật toán XP và mục tiêu 8B

`PlayerLevel.from` tìm cấp cao nhất có ngưỡng 50L(L−1) thấp hơn hoặc bằng tổng XP. Với 175 XP, cấp 2 có 75/200 XP trong cấp và hiển thị 37%. Số vòng lặp tối đa 49 và bộ nhớ phụ hằng số. Chặn cấp sau khi xét mốc 122.500 duy trì tính an toàn với mọi XP kiểu long không âm.

`ProgressionDao.achievementMetrics` phân nhóm chuỗi thắng bằng tổng tiền tố các ván thua và chuỗi ngày bằng hiệu số ngày trừ chỉ số đã sắp xếp. `ProgressionService` duyệt danh mục, đo và chặn tiến độ tại ngưỡng, giữ thời điểm mở khóa đầu tiên. `ProgressionDao.missionMetrics` gom cửa sổ ngày/tuần theo thời điểm hoàn thành. [Pseudocode giao dịch, ví dụ XP và chi phí](progression-system.md).

## Tổng hợp, chuỗi và xếp hạng 9A

`StatisticsDao` dùng COUNT và AVG theo điều kiện, tổng tiền tố ván thua để chia chuỗi thắng, và hiệu ngày trừ thứ tự để tìm chuỗi Daily. `LeaderboardDao` lấy một ván theo tài khoản bằng ROW_NUMBER rồi xếp RANK; thứ tự phụ chỉ ổn định hiển thị. Nếu N kết quả khớp, bước sắp cửa sổ có thể cần O(N log N), cùng O(N) vùng tạm theo query planner. Kỳ thống kê và trang 20 dòng giảm dữ liệu chuyển sang Swing. [Pseudocode và ví dụ](statistics-leaderboard.md).
