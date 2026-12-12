# Mô hình dữ liệu MySQL và SQLite

## Đọc schema của RC4

Schema MySQL hiện hành ở `src/main/resources/database/mysql`. V001 gồm DDL baseline, catalog seed, trigger và hợp đồng metadata. `schema_history` theo dõi các checkpoint cùng checksum. Các mục SQLite bên dưới phục vụ đọc lịch sử thiết kế và ánh xạ import. [Ánh xạ từng bảng và cột](mysql-schema-mapping.md)

| Quan hệ | Mục đích |
|---|---|
| `users` → `user_profiles`, `user_settings`, `game_sessions` | Tách danh tính và role khỏi hồ sơ, tùy chọn và các ván có owner. |
| `game_sessions` → `game_moves`, `saved_games` | Metadata và kết quả ở session, journal theo thứ tự ở moves, slot phục vụ tiếp tục. UUID và revision phân biệt các lần ghi. |
| `adventure_worlds` → `adventure_levels` → `user_level_progress` | Chương, phiên bản layout và tiến trình tài khoản. Kỷ lục thời gian/lượt được đọc theo layout phù hợp. |
| `items` → `shop_items`, `user_inventory`, `item_usage_logs` | Danh mục hiệu ứng, giá, số sở hữu và biên nhận tiêu hao. `transactions` lưu biến động Gold. |
| `achievements`, `missions` → bảng tiến trình và `reward_claims` | Theo dõi mục tiêu và thời điểm nhận thưởng. Khóa sự kiện ngăn nhận lặp. |

`analytics_sessions` là view đọc tổng hợp. Trigger bảo vệ bất biến về xếp hạng và audit. `register_release_player` chỉ chèn PLAYER ở hai catalog cố định. View/hàm readiness kiểm metadata giới hạn phạm vi. SQL operator chuẩn bị V001 và quyền. Runtime 54 dòng grant cho nghiệp vụ, recovery 29 dòng cho candidate. Phân quyền game và phân quyền MySQL là hai biên riêng. [SQL triển khai và quyền](mysql-release-0.8.0.md) · [Giao dịch](mysql-transaction-analysis.md)

## Catalog phát hành MySQL

Baseline V001 phục vụ cặp release. Hai hàm và hai view readiness phát hành nằm trong schema điều hành, với phạm vi chỉ đọc metadata của cặp catalog cố định. [Cấu hình 11A.6](mysql-release-0.8.0.md).

## Schema điều hành MySQL 11A.5c

Cặp catalog kiểm quyền giữ V001 nguyên vẹn. Schema điều hành tách riêng cung cấp hai view metadata chỉ đọc phục vụ readiness. [Thiết kế DEFINER và view](mysql-deployment-accounts.md#trigger-view-và-readiness).

## Archive logic và route MySQL

Backup giữ 23 bảng nghiệp vụ trong payload. Manifest giữ journal V001 để đối chiếu và tái tạo đúng cấu trúc. Thay route ở ngoài catalog tránh viết đè audit và tránh kéo DDL vào giao dịch. [Cấu trúc archive](mysql-backup-restore.md#archive-và-xác-minh).

## Dữ liệu nhập từ SQLite

11A.5a nhập bằng PK nguồn và khóa ngoại đích đã bật. Một số lịch sử lấy sequence từ rowid, generated key do MySQL tính. Quy tắc catalog và baseline seed nằm ở [thiết kế import](mysql-data-migration.md).

## Receipt và định danh 11A.4

transactions, item_usage_logs, reward_claims, game_sessions và admin_logs là bằng chứng lưu trữ cho các loại thao tác khác nhau. ID audit được lấy từ chính INSERT. Thứ tự khóa actor cho phép chứng minh một audit không tồn tại sau khi giao dịch cũ kết thúc. [Ma trận và bằng chứng](mysql-consistency-audit.md).

## Báo cáo và quản trị MySQL 11A.3c

Các DAO dùng view và bảng V001 hiện có. Audit lấy ID tự tăng, lịch sử dùng sequence, bảng hạng đọc luật từ view. Bản đồ, audit và cấu hình tiến trình giữ các FK. [Công thức và chỉ mục](mysql-analytics-administration.md).

## Adventure, Economy và Progression trên MySQL

11A.3b giữ checksum V001. Các bảng session, kho, log, tiến trình và claim được ghi cùng giao dịch theo owner. [Thiết kế và SQL](mysql-adventure-economy-progression.md).

## Sử dụng MySQL V001 ở 11A.3a

Account dùng generated keys, khóa hàng users và settings JSON. Game dùng revision trong archive, slot đồng bộ và sequence V001. [Ánh xạ và transaction](mysql-account-gameplay.md).

## Baseline MySQL V001

Giữ 23 bảng, bổ sung schema_history và cột sinh/sequence phục vụ unique và thứ tự lịch sử. [Thiết kế thực thi](mysql-foundation.md).

Đích chính thức dùng InnoDB và utf8mb4. [Ánh xạ V010](mysql-schema-mapping.md) · [Giao dịch](mysql-transaction-analysis.md).

Trong 0.7.0, `user_settings.options_json.audio` giữ cấu hình âm thanh theo tài khoản cạnh `motion` và `appearance`. DAO cập nhật một khóa mỗi thao tác và V010 tiếp tục giữ 23 bảng.

## Tuần tự hóa khởi tạo 10A.2a

`Database.initialize()` tạo thư mục rồi gọi `DatabaseGate.initialize(work)`. Cổng theo đường dẫn chuẩn dùng khóa JVM và byte 2 trên tệp `.lck` trước lần mở JDBC. Lease byte 0 giữ kênh mở và phối hợp với khóa bảo trì byte 1. Sau khi JDBC mở, migration tiếp tục giao dịch `BEGIN IMMEDIATE`, giữ kiểm phiên bản và rollback hiện có. Ca `DatabaseTest` giữ kiểm thử nguyên gốc và thêm 24 vòng hai instance trên đường dẫn mới. [Bằng chứng](test-results.md#kiểm-chứng-10a2a).

## Thiết lập hiển thị 10A.1

`AccountDao.lightMode` đọc và UPSERT khóa `appearance` trong `user_settings.options_json`. Hồ sơ tạo trước có thể chưa có hàng, được đọc thành Tối. Khi ghi, SQLite thay một khóa trong object JSON và giữ các tùy chọn khác. Quyền phiên được xác minh trong cùng transaction. V010 giữ 23 bảng. [Điều khiển giao diện](ui-design-system.md#lưu-và-áp-dụng-giao-diện).

## V008 đến V010 · Quản trị 0.6.0

Cơ sở dữ liệu vẫn có 23 bảng. Mỗi migration chạy qua `Database.migrate` trong `BEGIN IMMEDIATE` và chỉ tăng `user_version` sau khi áp dụng hết câu lệnh của phiên bản.

```mermaid
erDiagram
    adventure_worlds ||--o{ adventure_levels : groups
    admin_logs o|--o{ adventure_levels : publishes
    adventure_levels ||--o{ game_sessions : layout_version
    game_sessions ||--o| saved_games : snapshot
    adventure_levels ||--o{ user_level_progress : last_played_version
    achievements ||--o{ user_achievements : earned_rule_snapshot
    missions ||--o{ user_missions : assigned_rule_snapshot
    items ||--|| shop_items : price_and_sale
    items ||--o{ transactions : purchase_at_unit_price
    items ||--o{ item_usage_logs : recorded_effect
    users ||--o{ reward_claims : unique_event
```

| Migration | Dữ liệu bổ sung và ràng buộc |
|---|---|
| V008 | `adventure_worlds` có `name_vi`, `name_en`, `description`, `theme`. `adventure_levels` có `draft`, `validation_json`, `no_guess` và FK `publication_id`. Index từng ID logic tối đa một nháp, index thắng theo phiên bản. Cấu hình chính thức cũ tiếp tục dùng `map_json`. |
| V009 | Bốn cột tên/mô tả bản địa hóa trong `items`. `user_achievements.earned_rule_json` chụp lúc mở khóa. `user_missions.assigned_rule_json`, `assigned_name` chụp lúc xuất hiện. Migration điền ảnh điều kiện cũ bằng danh mục V007 cho thành tích đã mở và nhiệm vụ đã giao. Chỉ mục phục vụ đếm gộp. |
| V010 | `admin_logs.operation_result` ghi `DENIED` hay `FAILED` khi cần. `coalesce(operation_result,outcome)` đọc đồng nhất bản mới và cũ. Trigger bất biến và FK audit cũ tiếp tục được áp dụng. Ba chỉ mục thời gian phục vụ sổ giao dịch, hiệu ứng và thưởng. |

`DatabaseGate` cung cấp lease connection và khóa file `.lck`. Backup ghi database nhất quán bằng `VACUUM INTO`. Restore kiểm schema chính xác, FK và integrity trên staging, rồi dùng backup API của SQLite trong cửa sổ bảo trì. Các tệp `maintenance-backups/` và `maintenance-events.jsonl` đặt cạnh database dữ liệu. [Quy trình](backup-restore.md).

23 bảng nghiệp vụ. AccountDao đang dùng users và user_profiles, DifficultyDao đang đọc difficulty_levels. GameDao dùng game_sessions, game_moves, saved_games và cùng GameService truy cập daily_challenges. EconomyDao ở 8A.1 dùng user_profiles, items, shop_items, user_inventory, transactions và reward_claims. Các DAO tương lai trong bảng được mô tả ở mức thiết kế. Khách chỉ dùng RAM. Mỗi ván tài khoản có đúng một chủ. Dùng INTEGER cho Gold/XP/thời lượng, TEXT UTC cho mốc thời gian. Ngày Daily và đầu kỳ tính ở Asia/Ho_Chi_Minh. Kiểu bảng STRICT, khóa ngoại trên từng connection, không xóa dây chuyền lịch sử. Cột không có NOT NULL có thể là NULL, khóa chính của bảng STRICT không nhận NULL. JSON chứa trạng thái linh hoạt/có version. Số dư và điều kiện duy nhất được ràng buộc quan hệ.

```mermaid
erDiagram
    users ||--o| user_profiles : user_id
    users ||--o| user_settings : user_id
    adventure_worlds ||--o{ adventure_levels : world_id
    difficulty_levels ||--o{ daily_challenges : difficulty
    users ||--o{ game_sessions : user_id
    game_modes ||--o{ game_sessions : mode
    difficulty_levels |o--o{ game_sessions : difficulty
    adventure_levels |o--o{ game_sessions : level_id
    daily_challenges |o--o{ game_sessions : daily_day
    game_sessions ||--o{ game_moves : session_id
    game_sessions ||--o| saved_games : session_id
    users ||--o{ user_level_progress : user_id
    adventure_levels ||--o{ user_level_progress : last_level_id
    items ||--o| shop_items : item_code
    users ||--o{ user_inventory : user_id
    items ||--o{ user_inventory : item_code
    users ||--o{ transactions : user_id
    items ||--o{ transactions : item_code
    users ||--o{ item_usage_logs : user_id
    game_sessions ||--o{ item_usage_logs : session_id
    items ||--o{ item_usage_logs : item_code
    users ||--o{ user_achievements : user_id
    achievements ||--o{ user_achievements : achievement
    users ||--o{ user_missions : user_id
    missions ||--o{ user_missions : mission
    users ||--o{ reward_claims : user_id
    users ||--o{ admin_logs : admin_id
```

## Giao dịch và truy vấn

- Tạo tài khoản và profile trong cùng transaction. Tạo admin kiểm tra số admin dưới khóa ghi. Mỗi lần mở kết nối bật foreign_keys và busy_timeout. Migration lấy khóa ghi trước khi đọc user_version, nạp schema + seed + tăng version cùng commit. Version tương lai/lỗi SQL → rollback và báo lỗi, không khởi tạo lại file.
- Hoàn thành ván dùng chuyển trạng thái có điều kiện. INSERT reward_claims với event_key ổn định, chỉ khi ghi mới mới cộng profile, cập nhật progress, nhiệm vụ và thành tích. Lượt Daily chiếm bằng unique index có điều kiện ngay khi bắt đầu. Tải lại không thể nâng rank_eligible từ 0 lên 1 (trigger).
- Mua dùng UPDATE user_profiles SET gold=gold-? WHERE user_id=? AND gold>=? rồi kiểm tra affected rows, UPSERT kho, INSERT transactions cùng transaction. Dùng vật phẩm kiểm tra owner/mode, hiệu ứng khả thi, giảm kho có điều kiện, ghi log và snapshot. Replay và Undo không ghi các bảng ledger.
- Level ổn định theo level_key, version mới có id mới, mỗi key và mỗi vị trí trong chương chỉ có một bản active. last_level_id phải thuộc đúng level_key, kiểm tra cùng service khi ghi. Dữ liệu cá nhân theo tài khoản; truy vấn theo id phải kèm điều kiện user_id.
- Lịch sử dùng index (user_id,started_at,id), lọc thêm mode, kết quả, độ khó. BXH Classic dùng SELECT user_id, MIN(elapsed_ms) FROM game_sessions WHERE mode='CLASSIC' AND difficulty=? AND status='WON' AND rank_eligible=1 GROUP BY user_id ORDER BY MIN(elapsed_ms),user_id. Kỷ lục Daily bổ sung ngày và official_attempt=1. Biểu đồ gom theo ngày địa phương, phân mẫu rỗng và tỉ lệ với NULLIF. Adventure gom sao tốt nhất theo từng màn.
- Seed khởi tạo ở V001 chỉ gồm 7 mã mode và 4 preset; danh mục này không bật UI cho mode chưa triển khai. Seed level/item/achievement/mission trong migration nội dung của giai đoạn tương ứng. Không tạo tài khoản, số liệu thi hoặc lịch sử giả.

## Từ điển dữ liệu

### users

Tài khoản và phân quyền, Auth/AccountDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `id INTEGER PRIMARY KEY` | định danh tài khoản |
| `username TEXT NOT NULL COLLATE NOCASE UNIQUE` | tên đăng nhập ASCII chuẩn hóa |
| `password_hash TEXT NOT NULL` | chuỗi PBKDF2 gồm phiên bản, số vòng, salt, digest |
| `role TEXT NOT NULL CHECK(role IN ('PLAYER','ADMIN'))` | vai trò |
| `locked INTEGER NOT NULL DEFAULT 0 CHECK(locked IN (0,1))` | khóa phiên |
| `created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP` | thời điểm tạo UTC |

### user_profiles

Hồ sơ và số dư, ProfileDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `user_id INTEGER PRIMARY KEY REFERENCES users(id)` | chủ hồ sơ |
| `display_name TEXT NOT NULL` | tên hiển thị |
| `avatar TEXT NOT NULL DEFAULT 'default'` | mã avatar |
| `gold INTEGER NOT NULL DEFAULT 0 CHECK(gold>=0)` | số dư |
| `xp INTEGER NOT NULL DEFAULT 0 CHECK(xp>=0)` | XP tích lũy, dẫn xuất cấp |

### user_settings

Tùy chọn UI và âm thanh, SettingsDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `user_id INTEGER PRIMARY KEY REFERENCES users(id)` | chủ cài đặt |
| `options_json TEXT NOT NULL DEFAULT '{}' CHECK(json_valid(options_json))` | theme, locale, âm lượng, keymap, zoom, hiệu ứng và nghi vấn |

### game_modes

Danh mục mode, CatalogDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `code TEXT PRIMARY KEY` | mã mode ổn định |

### difficulty_levels

Preset Classic, CatalogDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `code TEXT PRIMARY KEY` | mã độ khó |
| `rows INTEGER NOT NULL CHECK(rows BETWEEN 2 AND 60)` | số hàng |
| `cols INTEGER NOT NULL CHECK(cols BETWEEN 2 AND 60)` | số cột |
| `mines INTEGER NOT NULL CHECK(mines BETWEEN 1 AND rows*cols-1)` | số mìn |

### adventure_worlds

Danh mục chương, LevelDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `id INTEGER PRIMARY KEY` | mã chương |
| `name TEXT NOT NULL` | tên chương |
| `position INTEGER NOT NULL UNIQUE CHECK(position>0)` | thứ tự |

### adventure_levels

Phiên bản bản đồ, LevelDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `id INTEGER PRIMARY KEY` | khóa bản ghi phiên bản |
| `world_id INTEGER NOT NULL REFERENCES adventure_worlds(id)` | chương |
| `level_key TEXT NOT NULL` | mã màn xuyên phiên bản |
| `version INTEGER NOT NULL CHECK(version>0)` | phiên bản nội dung |
| `position INTEGER NOT NULL CHECK(position>0)` | vị trí trong chương |
| `name TEXT NOT NULL` | tên màn |
| `map_json TEXT NOT NULL CHECK(json_valid(map_json))` | tile và entity, mục tiêu, giới hạn, tiêu chí sao, thưởng |
| `active INTEGER NOT NULL DEFAULT 0 CHECK(active IN (0,1))` | được phép mở |
| `UNIQUE(level_key,version)` | Ràng buộc cấp bảng. |

### daily_challenges

Bàn thi chung mỗi ngày, DailyDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `day TEXT PRIMARY KEY` | ngày địa phương YYYY-MM-DD |
| `difficulty TEXT NOT NULL REFERENCES difficulty_levels(code)` | preset |
| `config_json TEXT NOT NULL CHECK(json_valid(config_json))` | cấu hình đóng băng gồm kích thước và số mìn |
| `seed INTEGER NOT NULL` | seed sinh bàn |
| `start_cell INTEGER NOT NULL CHECK(start_cell>=0)` | ô đầu row-major |
| `generator_version INTEGER NOT NULL CHECK(generator_version>0)` | phiên bản thuật toán |

### game_sessions

Lịch sử và điều kiện thi, SessionDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `id TEXT PRIMARY KEY` | UUID ván |
| `user_id INTEGER NOT NULL REFERENCES users(id)` | chủ ván |
| `mode TEXT NOT NULL REFERENCES game_modes(code)` | chế độ |
| `difficulty TEXT REFERENCES difficulty_levels(code)` | preset hoặc NULL cho Custom |
| `level_id INTEGER REFERENCES adventure_levels(id)` | phiên bản màn Adventure |
| `daily_day TEXT REFERENCES daily_challenges(day)` | ngày thử thách |
| `official_attempt INTEGER NOT NULL DEFAULT 0 CHECK(official_attempt IN (0,1))` | lượt thi Daily |
| `started_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP` | thời điểm tạo UTC |
| `ended_at TEXT` | lúc kết thúc UTC |
| `status TEXT NOT NULL CHECK(status IN ('READY','GENERATING','PLAYING','PAUSED','WON','LOST','ABANDONED'))` | trạng thái |
| `elapsed_ms INTEGER NOT NULL DEFAULT 0 CHECK(elapsed_ms>=0)` | thời gian chơi |
| `seed INTEGER NOT NULL` | seed signed long |
| `rules_version INTEGER NOT NULL CHECK(rules_version>0)` | phiên bản luật |
| `generator_version INTEGER NOT NULL CHECK(generator_version>0)` | phiên bản sinh |
| `initial_json TEXT NOT NULL CHECK(json_valid(initial_json))` | cấu hình, layout thực sau lượt đầu, snapshot ban đầu và phiên bản codec |
| `rank_eligible INTEGER NOT NULL DEFAULT 0 CHECK(rank_eligible IN (0,1))` | điều kiện hợp lệ chỉ có thể hạ |
| `rank_reason TEXT` | nguyên nhân loại |
| `CHECK(official_attempt=0 OR (mode='DAILY' AND daily_day IS NOT NULL))` | Ràng buộc cấp bảng. |

### game_moves

Lệnh để phát lại, MoveDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `session_id TEXT NOT NULL REFERENCES game_sessions(id)` | ván |
| `seq INTEGER NOT NULL CHECK(seq>=0)` | thứ tự |
| `elapsed_ms INTEGER NOT NULL CHECK(elapsed_ms>=0)` | mốc tương đối |
| `kind TEXT NOT NULL` | loại hành động |
| `payload_json TEXT NOT NULL CHECK(json_valid(payload_json))` | tọa độ và dữ liệu tất định |
| `PRIMARY KEY(session_id,seq)` | Ràng buộc cấp bảng. |

### saved_games

Snapshot gần nhất của mỗi ván, SaveDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `session_id TEXT PRIMARY KEY REFERENCES game_sessions(id)` | ván và chủ qua FK |
| `revision INTEGER NOT NULL CHECK(revision>=0)` | khóa ghi lạc quan |
| `snapshot_json TEXT NOT NULL CHECK(json_valid(snapshot_json))` | ô, cursor, thời gian, trạng thái Adventure và phiên bản |
| `updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP` | thời điểm lưu UTC |

### user_level_progress

Tiến trình theo màn xuyên phiên bản, ProgressDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `user_id INTEGER NOT NULL REFERENCES users(id)` | người chơi |
| `level_key TEXT NOT NULL` | mã logic của màn |
| `last_level_id INTEGER NOT NULL REFERENCES adventure_levels(id)` | phiên bản vừa chơi |
| `unlocked INTEGER NOT NULL DEFAULT 0 CHECK(unlocked IN (0,1))` | đã mở khóa |
| `attempts INTEGER NOT NULL DEFAULT 0 CHECK(attempts>=0)` | số lần vào |
| `best_stars INTEGER NOT NULL DEFAULT 0 CHECK(best_stars BETWEEN 0 AND 3)` | sao tốt nhất |
| `best_ms INTEGER CHECK(best_ms>=0)` | thời gian thắng tốt nhất |
| `PRIMARY KEY(user_id,level_key)` | Ràng buộc cấp bảng. |

### items

Định nghĩa hiệu ứng và trang bị, ItemDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `code TEXT PRIMARY KEY` | mã hàng |
| `name TEXT NOT NULL` | tên hiển thị |
| `kind TEXT NOT NULL CHECK(kind IN ('CONSUMABLE','OUTFIT','THEME'))` | kiểu |
| `effect_json TEXT NOT NULL CHECK(json_valid(effect_json))` | loại và cường độ hiệu ứng |

### shop_items

Giá bán hiện hành, ShopDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `item_code TEXT PRIMARY KEY REFERENCES items(code)` | mặt hàng |
| `price INTEGER NOT NULL CHECK(price>=0)` | Gold một đơn vị |
| `active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0,1))` | mở bán |

### user_inventory

Quyền sở hữu và trang bị, InventoryDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `user_id INTEGER NOT NULL REFERENCES users(id)` | chủ |
| `item_code TEXT NOT NULL REFERENCES items(code)` | mặt hàng |
| `quantity INTEGER NOT NULL CHECK(quantity>=0)` | số lượng |
| `equipped_slot TEXT CHECK(equipped_slot IS NULL OR (equipped_slot IN ('OUTFIT','THEME') AND quantity>0))` | slot đang dùng hoặc NULL, được giữ hàng kho số lượng 0 khi đã tháo |
| `PRIMARY KEY(user_id,item_code)` | Ràng buộc cấp bảng. |
| `UNIQUE(user_id,equipped_slot)` | Ràng buộc cấp bảng. |

### transactions

Lịch sử mua, EconomyDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `id TEXT PRIMARY KEY` | mã thao tác duy nhất |
| `user_id INTEGER NOT NULL REFERENCES users(id)` | người mua |
| `item_code TEXT NOT NULL REFERENCES items(code)` | mặt hàng |
| `quantity INTEGER NOT NULL CHECK(quantity>0)` | số lượng mua |
| `unit_price INTEGER NOT NULL CHECK(unit_price>=0)` | giá tại lúc mua |
| `created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP` | thời điểm UTC |

### item_usage_logs

Tiêu hao có đối soát, EconomyDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `id TEXT PRIMARY KEY` | mã thao tác duy nhất |
| `user_id INTEGER NOT NULL REFERENCES users(id)` | người tiêu dùng |
| `session_id TEXT NOT NULL REFERENCES game_sessions(id)` | ván Adventure |
| `item_code TEXT NOT NULL REFERENCES items(code)` | vật phẩm |
| `effect_json TEXT NOT NULL CHECK(json_valid(effect_json))` | hiệu ứng đã áp dụng |
| `created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP` | thời điểm UTC |

### achievements

Định nghĩa thành tích, nạp qua V005 và đọc qua ProgressionDao.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `code TEXT PRIMARY KEY` | mã ổn định |
| `name TEXT NOT NULL` | tên |
| `description TEXT NOT NULL` | mô tả |
| `icon TEXT NOT NULL` | mã icon |
| `rule_json TEXT NOT NULL CHECK(json_valid(rule_json))` | sự kiện, ngưỡng, thưởng |
| `active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0,1))` | cho phép mở khóa |

### user_achievements

Thành tích cá nhân, ObjectiveDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `user_id INTEGER NOT NULL REFERENCES users(id)` | người chơi |
| `achievement TEXT NOT NULL REFERENCES achievements(code)` | thành tích |
| `progress INTEGER NOT NULL DEFAULT 0 CHECK(progress>=0)` | giá trị đã đạt |
| `unlocked_at TEXT` | thời điểm đạt UTC |
| `PRIMARY KEY(user_id,achievement)` | Ràng buộc cấp bảng. |

### missions

Định nghĩa nhiệm vụ lặp, nạp qua V005 và đọc qua ProgressionDao.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `code TEXT PRIMARY KEY` | mã nhiệm vụ |
| `name TEXT NOT NULL` | tên |
| `period TEXT NOT NULL CHECK(period IN ('DAY','WEEK'))` | loại kỳ |
| `rule_json TEXT NOT NULL CHECK(json_valid(rule_json))` | bộ lọc, ngưỡng, thưởng |
| `active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0,1))` | cho phép giao |

### user_missions

Tiến trình theo kỳ, ObjectiveDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `user_id INTEGER NOT NULL REFERENCES users(id)` | người chơi |
| `mission TEXT NOT NULL REFERENCES missions(code)` | nhiệm vụ |
| `period_start TEXT NOT NULL` | ngày đầu kỳ địa phương |
| `progress INTEGER NOT NULL DEFAULT 0 CHECK(progress>=0)` | giá trị |
| `state TEXT NOT NULL CHECK(state IN ('OPEN','COMPLETE','CLAIMED'))` | trạng thái nhận |
| `PRIMARY KEY(user_id,mission,period_start)` | Ràng buộc cấp bảng. |

### reward_claims

Sổ cấp thưởng bất biến theo sự kiện, EconomyDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `user_id INTEGER NOT NULL REFERENCES users(id)` | tài khoản |
| `event_key TEXT NOT NULL` | định danh nguồn gồm loại, ván hoặc ngày/kỳ/màn |
| `gold INTEGER NOT NULL CHECK(gold>=0)` | Gold đã cấp |
| `xp INTEGER NOT NULL CHECK(xp>=0)` | XP đã cấp |
| `created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP` | thời điểm cấp UTC |
| `PRIMARY KEY(user_id,event_key)` | Ràng buộc cấp bảng. |

### admin_logs

Audit quản trị, AdminDAO.

| Cột và khai báo SQLite | Ý nghĩa |
|---|---|
| `id INTEGER PRIMARY KEY` | thứ tự |
| `admin_id INTEGER NOT NULL REFERENCES users(id)` | người thực hiện |
| `action TEXT NOT NULL` | loại thao tác |
| `target TEXT NOT NULL` | mã đối tượng |
| `reason TEXT NOT NULL` | lý do hoặc thay đổi đã lọc dữ liệu nhạy cảm |
| `created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP` | thời điểm UTC |

## Đường ghi v1

GameDao dùng game_sessions.initial_json cho Stored(revision,header,last), saved_games.snapshot_json cho ảnh tiếp tục, game_moves.payload_json cho Move. Cặp (session_id,seq) duy nhất. SELECT/UPDATE kiểm user_id trong cùng transaction với kiểm lock. Xóa slot không xóa history. Phiên bản schema giữ nguyên v1.

## Dữ liệu ván trong schema V001

| Vị trí | Nội dung bản 0.2.0 | Ràng buộc nghiệp vụ |
|---|---|---|
| game_sessions | UUID, user_id, mode, difficulty, seed, rules_version=1, generator_version=1, status, elapsed_ms, started_at/ended_at, rank_eligible/reason, daily_day, official_attempt. initial_json bọc revision, header, last, processId và processStart. | Một UUID xuyên suốt kể cả nhiều lần lưu. Đọc theo cả id và owner. Ghi dùng revision kỳ vọng. |
| header.initial / last | Snapshot v1 chứa BoardConfig, first, exploded, layout (bitset Base64), covers, flags, state, elapsedMs. Header chứa cả mode, difficulty, UUID, day và limitMs. | Lúc READY chưa có mìn sinh. Move của lần mở đầu mang ảnh opening thực. Khi nạp, Board khôi phục clue từ layout và kiểm bất biến. |
| game_moves | (session_id,seq), elapsed_ms là thời điểm tương đối trong journal, kind, payload_json gồm kind,row,col,atMs,beforeMs,afterMs,opening. seq bắt đầu từ 0. | Hai mốc thời gian bàn có thể giảm sau Undo, atMs vẫn tăng hoặc bằng. Khi đọc so kiểu/mốc thời gian giữa cột và payload. |
| saved_games | session_id, revision, snapshot_json, updated_at. | Upsert một slot của ván có thể tiếp tục. Kết thúc hoặc xóa slot vẫn giữ game_sessions và game_moves. |
| daily_challenges | day, difficulty, config_json, seed, start_cell, generator_version. | Cấu hình xuất hiện lần đầu trong transaction; tài khoản sau đọc lại đúng hàng đó. |

`BEGIN IMMEDIATE → activeId → cập nhật session + nối batch moves + upsert/xóa slot → COMMIT`. Bất kỳ lỗi nào rollback cả ba bước. Writer chỉ đổi revision và số lệnh đã ghi sau commit. Eligible chỉ có thể giảm; SQL giữ lý do đầu tiên. Chỉ mục duy nhất của lượt Daily chính thức bảo vệ cả hai yêu cầu đồng thời. Các ván thi có processId và thời điểm khởi động tiến trình, giúp GameService.recoverInterrupted kết thúc ván mồ côi sau khi đăng nhập lại.

Ví dụ kiểm tra trên bản sao DB bằng SQLite:

```sql
SELECT id,mode,status,rank_eligible,rank_reason,elapsed_ms
FROM game_sessions WHERE user_id=? ORDER BY started_at DESC;
SELECT seq,kind,elapsed_ms FROM game_moves WHERE session_id=? ORDER BY seq;
SELECT daily_day,official_attempt,status FROM game_sessions
WHERE mode='DAILY' AND user_id=? ORDER BY daily_day DESC;
PRAGMA user_version;
PRAGMA foreign_key_check;
```

Phiên bản cơ sở dữ liệu vẫn là 1. Không thay bảng tài khoản/hồ sơ và không thêm migration rỗng. Phát lại và tải không cấp sự kiện kinh tế. Giai đoạn 8 dùng khóa sự kiện duy nhất trong transaction kinh tế. Thống kê và BXH giai đoạn 9 có thể đọc thời lượng/kết quả thực rồi lọc mode, difficulty, official_attempt và rank_eligible.

## Dữ liệu Adventure trong V001

Nguồn tạo màn là levels.json. Ở 7A, level_id của session là NULL và initial_json chứa bản layout theo phiên chơi (level.id, level.version, format). Các bảng adventure_worlds, adventure_levels và user_level_progress dành cho nội dung và tiến trình Campaign tiếp theo. Không seed lại, tạo bảng hay nâng user_version. Khóa game_sessions.user_id, UUID phiên và revision điều phối cập nhật. Mã mode ADVENTURE có sẵn từ V001.

AdventureDao.write ghi metadata, thêm game_moves theo seq và upsert saved_games cùng transaction đã kiểm tài khoản. Khi terminal, xóa đúng slot và giữ history. rank_eligible=0, rank_reason=ADVENTURE. AdventureDao.read kiểm owner, mode, phiên bản, revision, slot và từng seq/kind/elapsed trước khi phát lại. GameDao.list lấy dimensions/mines từ cấu trúc tương ứng từng codec. [Hợp đồng archive](adventure-engine.md#nhật-ký-kết-quả-và-mở-rộng-vật-phẩm).

## Migration V002 của Campaign

Vẫn có 23 bảng. user_level_progress.wins là số lượt thắng đã commit, best_moves và best_ms có thể NULL khi chưa thắng, first_win_at là thời điểm SQLite UTC ghi lần đầu. game_sessions.campaign_stars nhận 1–3 một lần khi thắng. level_id NULL nhận diện ván 7A. adventure_levels.map_json là bản chiếu từ JSON phát hành theo (level_key,version), adventure_worlds.position ánh xạ chương. Bản lưu vẫn nhúng layout. user_level_progress dùng (user_id,level_key) để giữ quyền mở qua phiên bản. AdventureWriter ghi kết quả có điều kiện campaign_stars IS NULL và level_id IS NOT NULL, đồng thời ghi kỷ lục/mở khóa dưới BEGIN IMMEDIATE. Kiểm thử gây lỗi lúc INSERT quyền mở chương sau đã chứng minh cả snapshot và tiến trình rollback. SQLite đã chuyển V002 cần binary hỗ trợ V002.

## V003 · Dữ liệu thử và Campaign chính thức

Database.initialize khóa BEGIN IMMEDIATE trước khi đọc user_version. V001 và V002 giữ nguyên. V003 thêm game_sessions.campaign_edition (0 cho lịch sử, 1 cho phiên chính thức) và campaign_result (JSON biên nhận), giữ 23 bảng. Mỗi dòng user_level_progress của V002 đổi khóa thành `trial:<level_key>` và giữ user_id, last_level_id, attempts, wins, best_stars, best_ms, best_moves, first_win_at, unlocked. Dấu hai chấm nằm ngoài bảng chữ cái cho id màn. Ví dụ `trial:lava` vẫn chứa kỷ lục thử ở màn 25. Session cũ, layout nhúng, thời điểm, mật khẩu, journal, slot và khóa ngoại không bị đổi. Tiến trình chính thức dùng khóa gốc và bắt đầu ở màn 1 cho mọi tài khoản. Tổng sao chính thức chỉ lấy từ route hiện hành.

Bản lưu V002 có level_id chỉ tải khi màn tương ứng đã mở trên tuyến chính thức. Tiếp tục ván này vẫn có edition=0, không ghi sao hoặc mở màn. Ván 7A với level_id NULL là phiên độc lập đã phát hành và tiếp tục qua thư viện của đúng tài khoản. Replay của chủ luôn dùng archive nhúng. Ván chính thức sinh sau nâng cấp mới đi qua begin/finish. Tất cả ván cũ có thể xem trong lịch sử, các dòng trial vẫn có thể truy vấn để đối chiếu kỷ lục trước nâng cấp.

CampaignDao.finish xác nhận owner, edition, last_level_id, unlocked và layout của phiên. Ghi game_sessions.campaign_result cùng campaign_stars, cập nhật tiến trình và mở màn liền sau trong giao dịch ghi snapshot. Ghi lại UUID trả biên nhận lần đầu, kể cả khi sau này kỷ lục đã thay đổi. Chiến thắng lại bằng UUID mới có thể cải thiện kỷ lục, chỉ phần sao tăng được ghi vào gainedStars. Các bảng transactions, reward_claims, user_inventory, số dư và XP không tham gia migration này. Fixture V002 và rollback có trong CampaignTest.

## V004 · Danh mục, kho và sổ Gold

V004 thêm `game_sessions.gold_eligible INTEGER NOT NULL DEFAULT 0 CHECK(gold_eligible IN (0,1))`. Migration không suy diễn quyền thưởng của các phiên cũ, kể cả đang lưu. GameDao.write đặt 1 lúc bắt đầu phiên bàn mới, CampaignDao.begin đặt 1 cho phiên Adventure chính thức mới. GameService kiểm WON, quyền của phiên, rank_eligible và official_attempt trước khi ghi thưởng. Các phiên V003 đã có biên nhận Campaign chỉ giữ tiến trình và kỷ lục đã lưu. SQLite vẫn có 23 bảng. `transactions_owner_time` đánh chỉ mục theo người dùng và thời gian ghi. Seed INSERT … ON CONFLICT giữ nguyên mặt hàng và giá đã có cùng mã. Mỗi danh mục dùng `items.effect_json` cho hiệu ứng dự kiến, `shop_items` cho giá/trạng thái và bundle cho mô tả song ngữ.

AccountService.transaction xác thực issuer, phiên còn hiệu lực và trạng thái khóa trong cùng kết nối. Giao dịch mua chạy dưới BEGIN IMMEDIATE. Request định danh bằng UUID và gồm item_code, quantity, unit_price. Kiểm lại giá trước debit, nhân giá bằng Math.multiplyExact, UPDATE số dư chỉ khi gold đủ, UPSERT quantity có cận long, rồi INSERT transactions. Nếu bất kỳ bước nào lỗi, kết nối rollback cả ba bảng. Request lặp với cùng UUID/chủ/nội dung trả trạng thái hiện tại. UUID trùng khác nội dung hoặc khác chủ làm rollback và từ chối. `transactions.unit_price` giữ nguyên giá đã trả.

Reward cập nhật `reward_claims(user_id,event_key,gold,xp)` với xp=0. UPDATE user_profiles kiểm cận trên của long. Một kết quả, dấu nhận và số dư cùng COMMIT, nên lỗi ở bảng phần thưởng sẽ làm rollback cả ván thắng và tiến trình. Ledger đọc UNION ALL từ transactions và reward_claims, giá mua âm, thưởng dương, giới hạn 25 dòng mỗi trang. Bản ghi sắp theo timestamp UTC, loại sự kiện và ID. Bảng user_inventory, transactions và reward_claims có ràng buộc số không âm theo nghiệp vụ của từng cột.

### Hợp đồng tiêu hao cho 8A.2

Dùng mã hiệu ứng trong effect_json để ánh xạ `AdventureEngine.Item`. Hợp đồng `AdventureEngine.ItemRequest(sessionId,eventId,item,cell,expectedRevision)` là đầu vào đề nghị. Luồng tích hợp dự kiến xác thực chủ và phiên Adventure còn hoạt động, đối chiếu revision và tính khả thi bằng Engine, giảm `user_inventory.quantity` với điều kiện đủ, ghi `item_usage_logs.id=eventId`, nối lệnh có hiệu lực vào game_moves và lưu Snapshot trong cùng giao dịch. Nếu receipt đã có, trả kết quả cùng sự kiện cho cùng chủ và cùng payload. Game archive lưu hiệu ứng đã thực thi để replay có thể dựng bàn. Khi undo/load, số lượng do SQLite quyết định theo lịch sử tiêu hao đã commit. Snapshot chỉ mang trạng thái chơi, tránh phục hồi số lượng từ ảnh chụp. Trang bị sẽ dùng equipped_slot của user_inventory. Mốc 8A.1 tạo danh mục, thao tác mua và hợp đồng này. [Chi tiết ở tài liệu Adventure](adventure-engine.md).

## Giao dịch tiêu hao Bình hồi phục

SQLite giữ V004 và 23 bảng. `item_usage_logs.id` là UUID sự kiện toàn cục. `effect_json` chứa ItemUsage(request,turn), trong đó request giữ session và expectedRevision, turn giữ USE_ITEM, thời điểm, vị trí nhân vật và hiệu ứng HEALED. `game_moves` ghi cùng Turn theo seq. `game_sessions.initial_json` và `saved_games.snapshot_json` chứa format, HP và số lần hỗ trợ của ảnh mới. Ảnh v1 vẫn tương thích. Với dữ liệu v2, dùng bản 8A.2a trở lên để tải/phát lại.

AccountService.transaction lấy BEGIN IMMEDIATE, xác thực owner và trạng thái tài khoản. Writer đọc phiên mode ADVENTURE, tra UUID và đối chiếu payload nếu retry. Khi tạo sự kiện mới, writer đối chiếu revision và journal dự kiến, dựng Engine từ trạng thái lưu, chạy hiệu ứng trên Engine riêng, rồi giảm kho bằng UPDATE … WHERE quantity>0. Sau đó, ghi usage, journal, revision và snapshot. Thành công cùng commit. Lỗi ở bất kỳ bước nào rollback. UUID cùng owner, session và cùng request đọc trạng thái đã commit và số lượng hiện có. UUID khác payload hoặc thuộc phiên/chủ khác không ghi lượt mới. Save/Load đọc HP từ journal và sở hữu từ kho thật, nên ảnh chụp cũ không hồi kho.

## Kho vật phẩm và trang bị 0.5.0

V004 giữ 23 bảng. Cả sáu vật phẩm dùng ItemUsage trong item_usage_logs, Turn trong game_moves và archive v3 cho hiệu ứng mới. Cùng UUID và cùng request trả trạng thái đã ghi. Crash trước commit khôi phục lần ghi đang làm, crash sau commit đọc hiệu ứng, kho và biên nhận từ lần mở sau. Khóa theo account, session, format, revision và journal ngăn phiên cũ ghi đè lệnh đã tiêu hao.

Trang bị dùng user_inventory.equipped_slot với miền OUTFIT/THEME, đã có UNIQUE(user_id,equipped_slot). ShopService.equip kiểm số lượng dương và loại trang trí trong transaction, tháo món cũ cùng slot nếu chọn món mới, rồi cập nhật hàng do chủ sở hữu. Tháo trang bị đặt NULL. Hai thao tác giữ Gold và số lượng. [Luồng Service và hiển thị](source-code-guide.md#vật-phẩm-và-trang-bị-050).

## Tiến trình V005

V005 giữ 23 bảng và thêm `game_sessions.progression_at INTEGER` với NULL cho kết quả trước 8B. Mốc khác NULL là mili giây UTC của lần lưu kết thúc đủ điều kiện. Chỉ mục riêng phần `progression_by_owner_time(user_id,progression_at)` phục vụ truy vấn theo kỳ. Giữ `user_profiles.xp` là trường số nguyên không âm duy nhất để dẫn xuất cấp. CSDL dùng quy ước SQLite `BEGIN IMMEDIATE` của AccountService và các khóa ngoại hiện có.

| Bảng | Điều kiện và ghi ở 8B |
|---|---|
| achievements | Nạp 55 mã cùng tên/mô tả Việt, biểu tượng, `rule_json` chứa nhóm, tên/mô tả Anh, metric, mục tiêu và Gold/XP. |
| user_achievements | Theo khóa `(user_id,achievement)`, lưu số tiến trình và `unlocked_at` UTC. JOIN `reward_claims` để suy ra đã nhận. |
| missions | Nạp 7 DAY, 6 WEEK, mã ổn định cùng định nghĩa Việt và Anh trong dữ liệu. |
| user_missions | Theo khóa `(user_id,mission,period_start)`, lưu tiến độ và `OPEN → COMPLETE → CLAIMED`. `EXPIRED` là trạng thái đọc dẫn xuất. |
| reward_claims | Khóa `(user_id,event_key)`, Gold/XP, thời điểm UTC. Claims thủ công dùng một dòng cho cả hai tài sản. |
| user_level_progress | Sao tốt nhất, lượt thắng chính thức, chương và Campaign kiểm từ hành trình và biên nhận. |
| game_moves | Danh sách hiệu ứng Adventure dùng để kiểm sát thương, giữ cả khi dùng thẻ hoàn tác. |

`ProgressionDao` tái sử dụng `GameDao.query/update` với tham số bind. `EconomyDao.grant` ghi khóa thưởng, sau đó cộng Gold, XP có điều kiện ở cùng Connection. Lỗi ghi một bước rollback journal, snapshot, số dư, khóa thưởng, tiến trình và trạng thái claim. SQLite V004 và cũ hơn nâng cấp từ `Database.initialize`. [Chi tiết tương thích và kỳ](progression-system.md).

## Báo cáo V006

Schema vẫn có 23 bảng. Migration thêm `game_sessions.no_guess_verified INTEGER` với NULL trong lúc chờ và 0/1 sau khi kiểm, `rank_exclusion TEXT` là lý do loại khỏi bảng hạng với trigger ngăn xóa dấu. `analytics_sessions` dẫn xuất `stamp`, metadata cấu hình, `restriction` và `rejection` cùng `moves/slot` từ Campaign. Dấu hợp lệ cũ và archive vẫn do GameDao/AdventureDao quản lý.

`analytics_by_owner_date` hỗ trợ owner và COALESCE mốc ngày. Index riêng phần `analytics_unverified` lấy lô No Guess đang chờ. Chỉ mục `ranking` V001 tiếp tục phục vụ các ván bàn WON có rank_eligible. `LeaderboardDao` dùng ROW_NUMBER theo owner, kết hợp users/user_profiles để loại người bị khóa và hiển thị định danh công khai. `StatisticsDao` dùng ngày và trạng thái để tổng hợp, đọc ledger theo chủ. Số sao bảng hạng tổng hợp theo kết quả hợp lệ từng slot. Số sao hồ sơ đọc tiến trình Campaign. [Truy vấn, lý do và thứ tự](statistics-leaderboard.md).

## Quản trị V007

V007 giữ tổng 23 bảng. Thêm `admin_logs.subject_id TEXT`, `before_json TEXT`, `after_json TEXT` có CHECK JSON, và `outcome TEXT` mặc định COMMITTED. Bản ghi cũ dùng subject rỗng và JSON rỗng. Hai trigger giữ audit bất biến với UPDATE/DELETE. Chỉ mục theo `target,action,id` phục vụ mốc khóa phiên. Chỉ mục theo UTC và ID phục vụ nhật ký.

`game_sessions.admin_exclusion_id INTEGER REFERENCES admin_logs(id)` là quyết định còn hiệu lực. View `analytics_sessions` giữ gameplay_rejection và tính rejection hiệu lực từ gameplay, trường loại cũ V006 và audit quyết định. `rank_exclusion` của V006 tiếp tục chịu trigger cũ. Gỡ con trỏ quản trị trong V007 cần AdminService, đúng audit ID, lý do và một dòng nhật ký trong transaction. Kỷ lục/bảng hạng trực tiếp đọc view. Sao Campaign và biên nhận Gold/XP tiếp tục lưu qua các DAO hiện có. [Quyền, rollback và công thức](admin-system.md).
