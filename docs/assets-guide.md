# Tài nguyên đồ họa 10A.1

## Audio PCM 10A.2b

Chạy `java scripts/GenerateAudio.java` từ gốc bản sao để tạo 19 WAV nguyên bản. Mỗi file PCM mono, 22.050 Hz, 16 bit little-endian. Generator trộn tần số gốc với harmonic và đưa biên nốt về zero để giảm tiếng click ở vòng lặp. `menu.wav` dài khoảng 5,92 giây, `adventure.wav` khoảng 5,28 giây. Danh sách cue và file nằm trong [danh mục audio](file-index.md#audio-và-thông-báo-10a2b).

Các file nằm ở `src/main/resources/audio`, được đóng gói qua classpath `/audio`. `AudioManager` đọc WAV trên worker và cache PCM theo tên. Để thay file, giữ định dạng PCM trên, vị trí classpath, tên và mức âm lượng tương đối. [Nguồn và giấy phép](../THIRD_PARTY_NOTICES.md).

Tất cả ảnh dưới `src/main/resources/assets` được tạo cho Minefield Adventure bằng `scripts/GeneratePixelArt.java`. Nhóm dự án có thể sửa và phân phối chúng cùng sản phẩm. Không có font hoặc asset bên thứ ba được nhập trong 10A.1. [Thông báo bên thứ ba](../THIRD_PARTY_NOTICES.md).

Chạy từ thư mục chứa pom.xml bằng JDK 17.

```powershell
java scripts/GeneratePixelArt.java
```

Các ảnh được tạo từ hình khối và màu RGB cố định. Sửa mã nguồn trước khi chạy lại để giữ khả năng tái tạo. Java 2D vẽ ở độ phân giải gốc, app scale theo nearest-neighbor. Các atlas PNG dùng định dạng ARGB. Tệp ICO chứa 5 ảnh PNG nhúng.

| Đường dẫn con trong assets | Loại và kích thước | Vị trí dùng |
|---|---|---|
| `branding/compass.png` | PNG 24×24 | Đăng nhập, trang chủ, icon cửa sổ. |
| `branding/expedition.png` | PNG 192×56 | Dải nhận diện từ đồ họa rừng, nhân vật và ô cờ ở đăng nhập và trang chủ. |
| `branding/minefield.ico` | ICO 16, 24, 32, 48 và 256 px | Nguồn cho jpackage Windows. |
| `icons/symbols.png` | PNG 648×24, 27 ô | Gameplay, hồ sơ, Shop, Campaign, thành tích, nhiệm vụ, BXH và Admin. |
| `sprites/explorer.png` | PNG 96×72, 12 frame | Explorer ở Adventure và Replay. |
| `sprites/ranger.png` | PNG 96×72, 12 frame | Trang phục kiểm lâm sau khi trang bị. |
| `tilesets/forest.png` | PNG 192×24, 8 tile | Rừng, cỏ, đất và cấu trúc gỗ. |
| `tilesets/mine.png` | PNG 192×24, 8 tile | Đường vân đá, quặng và tinh thể. |
| `tilesets/desert.png` | PNG 192×24, 8 tile | Đụn cát và gạch cổ. |
| `tilesets/ice.png` | PNG 192×24, 8 tile | Vệt băng, tuyết và tinh thể. |
| `tilesets/lava.png` | PNG 192×24, 8 tile | Nền tro và vết nứt dung nham trên tường. |
| `worlds/forest.png` | PNG 96×48 | Hình chương rừng trong bản đồ. |
| `worlds/mine.png` | PNG 96×48 | Hình chương mỏ trong bản đồ. |
| `worlds/desert.png` | PNG 96×48 | Hình chương sa mạc trong bản đồ. |
| `worlds/ice.png` | PNG 96×48 | Hình chương băng trong bản đồ. |
| `worlds/lava.png` | PNG 96×48 | Hình chương dung nham trong bản đồ. |

## Các atlas

- Sprite dùng ô 24×24, bốn cột theo Bắc, Đông, Nam, Tây. 10A.2a đọc hàng 0 khi đứng, hàng 1 và 2 cho hai nửa bước. `GameArt.player` chọn cột bằng hướng từ Engine và hàng theo pose `MotionEffects`. Hai atlas cung cấp đủ 24 khung.
- Tileset có bốn biến thể nền đã khám phá, nền còn đóng, tường, sương đã biết và sương chưa biết. Mẫu trang trí nền chọn theo chỉ số ô. Cửa, rương, chìa, cờ, lối ra và trạng thái mìn dùng icon lớp trên thay vì đưa vào lớp nền.
- Atlas icon theo thứ tự shield, heal, radar, lantern, clock, rewind, ranger, dusk, flag, mine, key, door, open-door, chest, exit, lock, star, logic, coin, calendar, mission, rank, compass, forest, ice, lava, wrong. Tám vật phẩm có tám hình riêng. Thành tích chọn icon theo metric thực tế, rồi dùng cột trạng thái để phân biệt khóa, có thể nhận và đã nhận. Bốn lựa chọn avatar dùng compass, forest, ice và lava.

## Tải, hiển thị và thay thế

`Main` gọi `GameStyle.preload` trước khi chuyển sang EDT. `GameArt` tải PNG qua `getResourceAsStream`, giữ kết quả thành công hoặc vắng mặt trong cache, kiểm giới hạn kích thước ô nguồn và dùng hình Java 2D thay thế khi thiếu atlas. Thay ảnh với cùng kích thước và giữ thứ tự ô nguồn. Để đổi thứ tự, cập nhật generator, `GameArt` và thử `GameArtTest`.

`BoardCanvas` dùng `Board.Face` rồi đọc clue của ô mở. `AdventurePanel` chỉ dùng `AdventureEngine.observe(cell)` để chọn texture, icon, clue và sương. Sprite dùng tọa độ công khai và hướng `facing()`; Replay dựng lại hướng từ lượt phát. `ShopService.Overview` quyết định trang phục và hoàng hôn đang trang bị. Mọi hình ảnh là lớp View và không tham gia tính hành động, phần thưởng, Replay hoặc xếp hạng.
