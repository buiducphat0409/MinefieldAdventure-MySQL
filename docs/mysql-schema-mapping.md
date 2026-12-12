# Ánh xạ SQLite V010 sang MySQL 8.0.46

## Mapping thực thi ở 11A.5a

Các bảng cột lịch sử bên dưới ghi phương án 11A.1. Import lấy kiểu, độ dài, PK, unique và FK từ metadata MySQL V001 đã xác minh. UUID dùng VARCHAR(36), username ASCII VARCHAR(32), JSON dùng LONGTEXT, thời gian dùng DATETIME(6) UTC. Generated column được đối chiếu sau khi MySQL tính. [Ánh xạ và kiểm chênh lệch](mysql-data-migration.md#mapping-và-thứ-tự).

## Statistics, Leaderboard và Admin ở 11A.3c

V001 giữ định nghĩa và checksum. `analytics_sessions` phục vụ thống kê/kỷ lục/hạng. Lịch sử dùng `sequence`; JDBC generated keys lấy `admin_logs.id`. `rank_exclusion` và `admin_exclusion_id` có ý nghĩa riêng. [Truy vấn và dấu loại](mysql-analytics-administration.md).

## Sử dụng V001 ở 11A.3b

Archive v1–v3 tiếp tục lưu JSON văn bản. Campaign gắn ván với level_id, kỷ lục phân theo phiên bản. Inventory và claim dùng khóa hiện có. [DAO và hợp đồng](mysql-adventure-economy-progression.md).

## Áp dụng ở 11A.3a

SQL Account và gameplay dùng generated ID, JSON văn bản, DATE và sequence của V001. Snapshot JSON giữ định dạng v1. [Cách gọi và lưu](mysql-account-gameplay.md).

## Hiện thực trong baseline V001

Kiểu và cấu trúc đích đang được thực thi tại src/main/resources/database/mysql/V001__baseline.sql. Giữ JSON dạng LONGTEXT. Generated keys và sequence thay rowid. [Phương án thực thi](mysql-foundation.md).

Ảnh demo đã kiểm qua DatabaseArchive. Số seed dưới đây được đo riêng sau khi chạy V001–V010 trong SQLite trống, trước bước chuẩn bị Campaign của Java. DDL trích nguyên văn ghi CHECK, UNIQUE, FK và hành vi xóa/cập nhật. FK bỏ trống hành động dùng NO ACTION. PK thứ tự từ 1. Không có bảng metadata trong file nguồn, phiên bản nằm ở PRAGMA user_version.

Đề xuất InnoDB, utf8mb4, chế độ strict. FK phải trùng kiểu, độ dài và collation ở hai đầu. Mã/ID dùng đối chiếu nhị phân, tên hiển thị dùng đối chiếu tiếng Việt khi tìm kiếm. Tách khóa username chuẩn hóa ASCII theo hành vi NOCASE hiện tại, tiền kiểm mọi va chạm trước UNIQUE. Tránh rút ngắn TEXT trong import. Đo CHAR_LENGTH, OCTET_LENGTH thực tế trước khi chốt VARCHAR. UUID chỉ dùng CHAR(36) sau khi xác minh định dạng toàn bộ nguồn, kể cả FK.

Giữ nguyên JSON dạng văn bản ở trường cần kiểm checksum byte và thêm CHECK(JSON_VALID(...)). Với JSON native đối chiếu theo cấu trúc vì MySQL chuẩn hóa. Snapshot và Replay hiện là văn bản. Đọc theo lô và thử payload lớn nhất dưới max_allowed_packet. Dùng DATETIME(6) UTC cho mốc đã chuẩn hóa, DATE cho ngày nghiệp vụ, BIGINT cho epoch và thời lượng. Kiểm riêng độ chính xác, ngày biên Asia/Ho_Chi_Minh và NULL. Mặc định JSON/TEXT chuyển thành biểu thức nếu cần. DEFAULT CURRENT_TIMESTAMP dùng UTC cho session.

Bốn unique index có điều kiện dùng khóa sinh NULL khi điều kiện sai, UNIQUE trên bộ khóa tương ứng. Hai index tìm kiếm có điều kiện thay bằng composite index với cột lọc và EXPLAIN ANALYZE. Giữ thứ tự lịch sử bằng sequence nhập từ rowid đối với truy vấn dùng rowid. Đặt tên cột có nguy cơ từ khóa như rows, rank bằng định danh trích dẫn. Trigger bất biến dùng SIGNAL SQLSTATE, kiểm thử cả update/delete.

## achievements

Mẫu thành tích. Seed SQL 55. Truy cập trực tiếp trong DAO: AdminDao, ContentAdminDao, ProgressionDao, StatisticsDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| code | TEXT | VARCHAR(191) | Không | — | 1 | — |
| name | TEXT | VARCHAR(191) | Không | — | — | — |
| description | TEXT | TEXT | Không | — | — | — |
| icon | TEXT | VARCHAR(191) | Không | — | — | — |
| rule_json | TEXT | JSON | Không | — | — | — |
| active | INTEGER | TINYINT + CHECK | Không | 1 | — | — |

~~~sql
CREATE TABLE achievements (
    code TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    description TEXT NOT NULL,
    icon TEXT NOT NULL,
    rule_json TEXT NOT NULL CHECK(json_valid(rule_json)),
    active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0,1))
) STRICT;

~~~

## admin_logs

Nhật ký quản trị. Seed SQL 0. Truy cập trực tiếp trong DAO: AccountDao, AdminDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| id | INTEGER | BIGINT AUTO_INCREMENT | Không | — | 1 | — |
| admin_id | INTEGER | BIGINT | Không | — | — | users.id |
| action | TEXT | VARCHAR(191) | Không | — | — | — |
| target | TEXT | VARCHAR(255) | Không | — | — | — |
| reason | TEXT | TEXT | Không | — | — | — |
| created_at | TEXT | DATETIME(6) | Không | CURRENT_TIMESTAMP | — | — |
| subject_id | TEXT | VARCHAR(255) | Có | — | — | — |
| before_json | TEXT | JSON | Không | '{}' | — | — |
| after_json | TEXT | JSON | Không | '{}' | — | — |
| outcome | TEXT | VARCHAR(191) | Không | 'COMMITTED' | — | — |
| operation_result | TEXT | VARCHAR(191) | Có | — | — | — |

~~~sql
CREATE TABLE admin_logs (
    id INTEGER PRIMARY KEY,
    admin_id INTEGER NOT NULL REFERENCES users(id),
    action TEXT NOT NULL,
    target TEXT NOT NULL,
    reason TEXT NOT NULL,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
, subject_id TEXT, before_json TEXT NOT NULL DEFAULT '{}' CHECK(json_valid(before_json)), after_json TEXT NOT NULL DEFAULT '{}' CHECK(json_valid(after_json)), outcome TEXT NOT NULL DEFAULT 'COMMITTED' CHECK(outcome='COMMITTED'), operation_result TEXT CHECK(operation_result IS NULL OR operation_result IN ('DENIED','FAILED'))) STRICT;
CREATE INDEX admin_audit_target ON admin_logs(target,action,id DESC);
CREATE INDEX admin_audit_time ON admin_logs(created_at DESC,id DESC);
CREATE TRIGGER keep_admin_log_update BEFORE UPDATE ON admin_logs
BEGIN
    SELECT RAISE(ABORT,'immutable audit');
END;
CREATE TRIGGER keep_admin_log_delete BEFORE DELETE ON admin_logs
BEGIN
    SELECT RAISE(ABORT,'immutable audit');
END;
~~~

## adventure_levels

Phiên bản màn. Seed SQL 0. Truy cập trực tiếp trong DAO: AdminDao, AdminHistoryDao, AdventureAdminDao, CampaignDao, ProgressionDao, StatisticsDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| id | INTEGER | BIGINT AUTO_INCREMENT | Không | — | 1 | — |
| world_id | INTEGER | BIGINT | Không | — | — | adventure_worlds.id |
| level_key | TEXT | VARCHAR(191) | Không | — | — | — |
| version | INTEGER | BIGINT | Không | — | — | — |
| position | INTEGER | BIGINT | Không | — | — | — |
| name | TEXT | VARCHAR(191) | Không | — | — | — |
| map_json | TEXT | LONGTEXT + JSON_VALID | Không | — | — | — |
| active | INTEGER | TINYINT + CHECK | Không | 0 | — | — |
| draft | INTEGER | TINYINT + CHECK | Không | 0 | — | — |
| validation_json | TEXT | JSON | Có | — | — | — |
| no_guess | INTEGER | TINYINT + CHECK | Không | 0 | — | — |
| publication_id | INTEGER | BIGINT | Có | — | — | admin_logs.id |

~~~sql
CREATE TABLE adventure_levels (
    id INTEGER PRIMARY KEY,
    world_id INTEGER NOT NULL REFERENCES adventure_worlds(id),
    level_key TEXT NOT NULL,
    version INTEGER NOT NULL CHECK(version>0),
    position INTEGER NOT NULL CHECK(position>0),
    name TEXT NOT NULL,
    map_json TEXT NOT NULL CHECK(json_valid(map_json)),
    active INTEGER NOT NULL DEFAULT 0 CHECK(active IN (0,1)), draft INTEGER NOT NULL DEFAULT 0 CHECK(draft IN (0,1)), validation_json TEXT CHECK(validation_json IS NULL OR json_valid(validation_json)), no_guess INTEGER NOT NULL DEFAULT 0 CHECK(no_guess IN (0,1)), publication_id INTEGER REFERENCES admin_logs(id),
    UNIQUE(level_key,version)
) STRICT;
CREATE UNIQUE INDEX one_active_level ON adventure_levels(level_key) WHERE active=1;
CREATE UNIQUE INDEX one_active_position ON adventure_levels(world_id,position) WHERE active=1;
CREATE UNIQUE INDEX adventure_one_draft ON adventure_levels(level_key) WHERE draft=1;
~~~

## adventure_worlds

Chương. Seed SQL 0. Truy cập trực tiếp trong DAO: AdventureAdminDao, CampaignDao, StatisticsDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| id | INTEGER | BIGINT AUTO_INCREMENT | Không | — | 1 | — |
| name | TEXT | VARCHAR(191) | Không | — | — | — |
| position | INTEGER | BIGINT | Không | — | — | — |
| name_vi | TEXT | VARCHAR(191) | Có | — | — | — |
| name_en | TEXT | VARCHAR(191) | Có | — | — | — |
| description | TEXT | TEXT | Có | — | — | — |
| theme | TEXT | VARCHAR(191) | Có | — | — | — |

~~~sql
CREATE TABLE adventure_worlds (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL,
    position INTEGER NOT NULL UNIQUE CHECK(position>0)
, name_vi TEXT, name_en TEXT, description TEXT, theme TEXT) STRICT;

~~~

## daily_challenges

Thử thách ngày. Seed SQL 0. Truy cập trực tiếp trong DAO: Service hoặc FK gián tiếp.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| day | TEXT | DATE | Không | — | 1 | — |
| difficulty | TEXT | VARCHAR(191) | Không | — | — | difficulty_levels.code |
| config_json | TEXT | JSON | Không | — | — | — |
| seed | INTEGER | BIGINT | Không | — | — | — |
| start_cell | INTEGER | BIGINT | Không | — | — | — |
| generator_version | INTEGER | BIGINT | Không | — | — | — |

~~~sql
CREATE TABLE daily_challenges (
    day TEXT PRIMARY KEY,
    difficulty TEXT NOT NULL REFERENCES difficulty_levels(code),
    config_json TEXT NOT NULL CHECK(json_valid(config_json)),
    seed INTEGER NOT NULL,
    start_cell INTEGER NOT NULL CHECK(start_cell>=0),
    generator_version INTEGER NOT NULL CHECK(generator_version>0)
) STRICT;

~~~

## difficulty_levels

Độ khó. Seed SQL 4. Truy cập trực tiếp trong DAO: DifficultyDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| code | TEXT | VARCHAR(191) | Không | — | 1 | — |
| rows | INTEGER | BIGINT | Không | — | — | — |
| cols | INTEGER | BIGINT | Không | — | — | — |
| mines | INTEGER | BIGINT | Không | — | — | — |

~~~sql
CREATE TABLE difficulty_levels (
    code TEXT PRIMARY KEY,
    rows INTEGER NOT NULL CHECK(rows BETWEEN 2 AND 60),
    cols INTEGER NOT NULL CHECK(cols BETWEEN 2 AND 60),
    mines INTEGER NOT NULL CHECK(mines BETWEEN 1 AND rows*cols-1)
) STRICT;

~~~

## game_modes

Chế độ. Seed SQL 7. Truy cập trực tiếp trong DAO: Service hoặc FK gián tiếp.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| code | TEXT | VARCHAR(191) | Không | — | 1 | — |

~~~sql
CREATE TABLE game_modes (
    code TEXT PRIMARY KEY
) STRICT;

~~~

## game_moves

Nhật ký Replay. Seed SQL 0. Truy cập trực tiếp trong DAO: AdminDao, AdventureDao, GameDao, ProgressionDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| session_id | TEXT | CHAR(36) ASCII bin | Không | — | 1 | game_sessions.id |
| seq | INTEGER | BIGINT | Không | — | 2 | — |
| elapsed_ms | INTEGER | BIGINT | Không | — | — | — |
| kind | TEXT | VARCHAR(191) | Không | — | — | — |
| payload_json | TEXT | LONGTEXT + JSON_VALID | Không | — | — | — |

~~~sql
CREATE TABLE game_moves (
    session_id TEXT NOT NULL REFERENCES game_sessions(id),
    seq INTEGER NOT NULL CHECK(seq>=0),
    elapsed_ms INTEGER NOT NULL CHECK(elapsed_ms>=0),
    kind TEXT NOT NULL,
    payload_json TEXT NOT NULL CHECK(json_valid(payload_json)),
    PRIMARY KEY(session_id,seq)
) STRICT;

~~~

## game_sessions

Kết quả và điều kiện xếp hạng. Seed SQL 0. Truy cập trực tiếp trong DAO: AdminDao, AdminHistoryDao, AdventureAdminDao, AdventureDao, CampaignDao, EconomyDao, GameDao, ProgressionDao, StatisticsDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| id | TEXT | CHAR(36) ASCII bin | Không | — | 1 | — |
| user_id | INTEGER | BIGINT | Không | — | — | users.id |
| mode | TEXT | VARCHAR(191) | Không | — | — | game_modes.code |
| difficulty | TEXT | VARCHAR(191) | Có | — | — | difficulty_levels.code |
| level_id | INTEGER | BIGINT | Có | — | — | adventure_levels.id |
| daily_day | TEXT | DATE | Có | — | — | daily_challenges.day |
| official_attempt | INTEGER | TINYINT + CHECK | Không | 0 | — | — |
| started_at | TEXT | DATETIME(6) | Không | CURRENT_TIMESTAMP | — | — |
| ended_at | TEXT | DATETIME(6) | Có | — | — | — |
| status | TEXT | VARCHAR(191) | Không | — | — | — |
| elapsed_ms | INTEGER | BIGINT | Không | 0 | — | — |
| seed | INTEGER | BIGINT | Không | — | — | — |
| rules_version | INTEGER | BIGINT | Không | — | — | — |
| generator_version | INTEGER | BIGINT | Không | — | — | — |
| initial_json | TEXT | LONGTEXT + JSON_VALID | Không | — | — | — |
| rank_eligible | INTEGER | TINYINT + CHECK | Không | 0 | — | — |
| rank_reason | TEXT | TEXT | Có | — | — | — |
| campaign_stars | INTEGER | BIGINT | Có | — | — | — |
| campaign_edition | INTEGER | TINYINT + CHECK | Không | 0 | — | — |
| campaign_result | TEXT | JSON | Có | — | — | — |
| gold_eligible | INTEGER | TINYINT + CHECK | Không | 0 | — | — |
| progression_at | INTEGER | BIGINT | Có | — | — | — |
| no_guess_verified | INTEGER | TINYINT + CHECK | Có | — | — | — |
| rank_exclusion | TEXT | TEXT | Có | — | — | — |
| admin_exclusion_id | INTEGER | BIGINT | Có | — | — | admin_logs.id |

~~~sql
CREATE TABLE game_sessions (
    id TEXT PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id),
    mode TEXT NOT NULL REFERENCES game_modes(code),
    difficulty TEXT REFERENCES difficulty_levels(code),
    level_id INTEGER REFERENCES adventure_levels(id),
    daily_day TEXT REFERENCES daily_challenges(day),
    official_attempt INTEGER NOT NULL DEFAULT 0 CHECK(official_attempt IN (0,1)),
    started_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at TEXT,
    status TEXT NOT NULL CHECK(status IN ('READY','GENERATING','PLAYING','PAUSED','WON','LOST','ABANDONED')),
    elapsed_ms INTEGER NOT NULL DEFAULT 0 CHECK(elapsed_ms>=0),
    seed INTEGER NOT NULL,
    rules_version INTEGER NOT NULL CHECK(rules_version>0),
    generator_version INTEGER NOT NULL CHECK(generator_version>0),
    initial_json TEXT NOT NULL CHECK(json_valid(initial_json)),
    rank_eligible INTEGER NOT NULL DEFAULT 0 CHECK(rank_eligible IN (0,1)),
    rank_reason TEXT, campaign_stars INTEGER CHECK(campaign_stars BETWEEN 1 AND 3), campaign_edition INTEGER NOT NULL DEFAULT 0 CHECK(campaign_edition IN (0,1)), campaign_result TEXT CHECK(campaign_result IS NULL OR json_valid(campaign_result)), gold_eligible INTEGER NOT NULL DEFAULT 0 CHECK(gold_eligible IN (0,1)), progression_at INTEGER, no_guess_verified INTEGER CHECK(no_guess_verified IN (0,1)), rank_exclusion TEXT CHECK(rank_exclusion IS NULL OR length(trim(rank_exclusion))>0), admin_exclusion_id INTEGER REFERENCES admin_logs(id),
    CHECK(official_attempt=0 OR (mode='DAILY' AND daily_day IS NOT NULL))
) STRICT;
CREATE UNIQUE INDEX daily_attempt ON game_sessions(user_id,daily_day) WHERE official_attempt=1;
CREATE INDEX history_by_user ON game_sessions(user_id,started_at DESC,id);
CREATE INDEX ranking ON game_sessions(mode,difficulty,elapsed_ms,id) WHERE rank_eligible=1 AND status='WON';
CREATE INDEX progression_by_owner_time ON game_sessions(user_id,progression_at)
WHERE progression_at IS NOT NULL;
CREATE INDEX analytics_by_owner_date ON game_sessions(user_id,coalesce(ended_at,started_at));
CREATE INDEX analytics_unverified ON game_sessions(difficulty,user_id,id)
WHERE mode='NO_GUESS' AND status='WON' AND rank_eligible=1 AND rank_reason IS NULL
  AND no_guess_verified IS NULL AND rank_exclusion IS NULL;
CREATE INDEX adventure_version_results ON game_sessions(user_id,level_id,elapsed_ms) WHERE campaign_edition=1 AND status='WON';
CREATE TRIGGER keep_disqualified BEFORE UPDATE OF rank_eligible ON game_sessions
WHEN OLD.rank_eligible=0 AND NEW.rank_eligible=1
BEGIN
  SELECT RAISE(ABORT,'ineligible session');
END;
CREATE TRIGGER keep_rank_exclusion BEFORE UPDATE OF rank_exclusion ON game_sessions
WHEN OLD.rank_exclusion IS NOT NULL AND NEW.rank_exclusion IS NULL
BEGIN
    SELECT RAISE(ABORT,'excluded result');
END;
~~~

## item_usage_logs

Lịch sử dùng. Seed SQL 0. Truy cập trực tiếp trong DAO: AdminDao, AdminHistoryDao, ContentAdminDao, EconomyDao, ProgressionDao, StatisticsDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| id | TEXT | CHAR(36) ASCII bin | Không | — | 1 | — |
| user_id | INTEGER | BIGINT | Không | — | — | users.id |
| session_id | TEXT | CHAR(36) ASCII bin | Không | — | — | game_sessions.id |
| item_code | TEXT | VARCHAR(191) | Không | — | — | items.code |
| effect_json | TEXT | JSON | Không | — | — | — |
| created_at | TEXT | DATETIME(6) | Không | CURRENT_TIMESTAMP | — | — |

~~~sql
CREATE TABLE item_usage_logs (
    id TEXT PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id),
    session_id TEXT NOT NULL REFERENCES game_sessions(id),
    item_code TEXT NOT NULL REFERENCES items(code),
    effect_json TEXT NOT NULL CHECK(json_valid(effect_json)),
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
) STRICT;
CREATE INDEX usage_admin_item ON item_usage_logs(item_code,created_at);
CREATE INDEX usage_admin_time ON item_usage_logs(created_at);
~~~

## items

Danh mục vật phẩm. Seed SQL 8. Truy cập trực tiếp trong DAO: ContentAdminDao, EconomyDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| code | TEXT | VARCHAR(191) | Không | — | 1 | — |
| name | TEXT | VARCHAR(191) | Không | — | — | — |
| kind | TEXT | VARCHAR(191) | Không | — | — | — |
| effect_json | TEXT | JSON | Không | — | — | — |
| name_vi | TEXT | VARCHAR(191) | Có | — | — | — |
| name_en | TEXT | VARCHAR(191) | Có | — | — | — |
| description_vi | TEXT | TEXT | Có | — | — | — |
| description_en | TEXT | TEXT | Có | — | — | — |

~~~sql
CREATE TABLE items (
    code TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    kind TEXT NOT NULL CHECK(kind IN ('CONSUMABLE','OUTFIT','THEME')),
    effect_json TEXT NOT NULL CHECK(json_valid(effect_json))
, name_vi TEXT, name_en TEXT, description_vi TEXT, description_en TEXT) STRICT;

~~~

## missions

Mẫu nhiệm vụ. Seed SQL 13. Truy cập trực tiếp trong DAO: AdminDao, ContentAdminDao, ProgressionDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| code | TEXT | VARCHAR(191) | Không | — | 1 | — |
| name | TEXT | VARCHAR(191) | Không | — | — | — |
| period | TEXT | VARCHAR(191) | Không | — | — | — |
| rule_json | TEXT | JSON | Không | — | — | — |
| active | INTEGER | TINYINT + CHECK | Không | 1 | — | — |

~~~sql
CREATE TABLE missions (
    code TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    period TEXT NOT NULL CHECK(period IN ('DAY','WEEK')),
    rule_json TEXT NOT NULL CHECK(json_valid(rule_json)),
    active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0,1))
) STRICT;

~~~

## reward_claims

Sổ chống trùng. Seed SQL 0. Truy cập trực tiếp trong DAO: AdminDao, AdminHistoryDao, ContentAdminDao, EconomyDao, ProgressionDao, StatisticsDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| user_id | INTEGER | BIGINT | Không | — | 1 | users.id |
| event_key | TEXT | VARCHAR(255) | Không | — | 2 | — |
| gold | INTEGER | BIGINT | Không | — | — | — |
| xp | INTEGER | BIGINT | Không | — | — | — |
| created_at | TEXT | DATETIME(6) | Không | CURRENT_TIMESTAMP | — | — |

~~~sql
CREATE TABLE reward_claims (
    user_id INTEGER NOT NULL REFERENCES users(id),
    event_key TEXT NOT NULL,
    gold INTEGER NOT NULL CHECK(gold>=0),
    xp INTEGER NOT NULL CHECK(xp>=0),
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY(user_id,event_key)
) STRICT;
CREATE INDEX reward_admin_time ON reward_claims(created_at);
~~~

## saved_games

Bản lưu. Seed SQL 0. Truy cập trực tiếp trong DAO: AdventureDao, CampaignDao, GameDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| session_id | TEXT | CHAR(36) ASCII bin | Không | — | 1 | game_sessions.id |
| revision | INTEGER | BIGINT | Không | — | — | — |
| snapshot_json | TEXT | LONGTEXT + JSON_VALID | Không | — | — | — |
| updated_at | TEXT | DATETIME(6) | Không | CURRENT_TIMESTAMP | — | — |

~~~sql
CREATE TABLE saved_games (
    session_id TEXT PRIMARY KEY REFERENCES game_sessions(id),
    revision INTEGER NOT NULL CHECK(revision>=0),
    snapshot_json TEXT NOT NULL CHECK(json_valid(snapshot_json)),
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
) STRICT;

~~~

## shop_items

Cửa hàng. Seed SQL 8. Truy cập trực tiếp trong DAO: ContentAdminDao, EconomyDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| item_code | TEXT | VARCHAR(191) | Không | — | 1 | items.code |
| price | INTEGER | BIGINT | Không | — | — | — |
| active | INTEGER | TINYINT + CHECK | Không | 1 | — | — |

~~~sql
CREATE TABLE shop_items (
    item_code TEXT PRIMARY KEY REFERENCES items(code),
    price INTEGER NOT NULL CHECK(price>=0),
    active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0,1))
) STRICT;

~~~

## transactions

Lịch sử mua. Seed SQL 0. Truy cập trực tiếp trong DAO: AdminDao, AdminHistoryDao, ContentAdminDao, EconomyDao, ProgressionDao, StatisticsDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| id | TEXT | CHAR(36) ASCII bin | Không | — | 1 | — |
| user_id | INTEGER | BIGINT | Không | — | — | users.id |
| item_code | TEXT | VARCHAR(191) | Không | — | — | items.code |
| quantity | INTEGER | BIGINT | Không | — | — | — |
| unit_price | INTEGER | BIGINT | Không | — | — | — |
| created_at | TEXT | DATETIME(6) | Không | CURRENT_TIMESTAMP | — | — |

~~~sql
CREATE TABLE transactions (
    id TEXT PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id),
    item_code TEXT NOT NULL REFERENCES items(code),
    quantity INTEGER NOT NULL CHECK(quantity>0),
    unit_price INTEGER NOT NULL CHECK(unit_price>=0),
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
) STRICT;
CREATE INDEX transactions_owner_time ON transactions(user_id,created_at DESC);
CREATE INDEX purchase_admin_item ON transactions(item_code,created_at);
CREATE INDEX transaction_admin_time ON transactions(created_at);
~~~

## user_achievements

Thành tích cá nhân. Seed SQL 0. Truy cập trực tiếp trong DAO: AdminDao, ContentAdminDao, ProgressionDao, StatisticsDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| user_id | INTEGER | BIGINT | Không | — | 1 | users.id |
| achievement | TEXT | VARCHAR(191) | Không | — | 2 | achievements.code |
| progress | INTEGER | BIGINT | Không | 0 | — | — |
| unlocked_at | TEXT | DATETIME(6) | Có | — | — | — |
| earned_rule_json | TEXT | JSON | Có | — | — | — |

~~~sql
CREATE TABLE user_achievements (
    user_id INTEGER NOT NULL REFERENCES users(id),
    achievement TEXT NOT NULL REFERENCES achievements(code),
    progress INTEGER NOT NULL DEFAULT 0 CHECK(progress>=0),
    unlocked_at TEXT, earned_rule_json TEXT CHECK(earned_rule_json IS NULL OR json_valid(earned_rule_json)),
    PRIMARY KEY(user_id,achievement)
) STRICT;
CREATE INDEX achievement_admin_counts ON user_achievements(achievement,unlocked_at);
~~~

## user_inventory

Kho. Seed SQL 0. Truy cập trực tiếp trong DAO: EconomyDao, ProgressionDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| user_id | INTEGER | BIGINT | Không | — | 1 | users.id |
| item_code | TEXT | VARCHAR(191) | Không | — | 2 | items.code |
| quantity | INTEGER | BIGINT | Không | — | — | — |
| equipped_slot | TEXT | VARCHAR(191) | Có | — | — | — |

~~~sql
CREATE TABLE user_inventory (
    user_id INTEGER NOT NULL REFERENCES users(id),
    item_code TEXT NOT NULL REFERENCES items(code),
    quantity INTEGER NOT NULL CHECK(quantity>=0),
    equipped_slot TEXT CHECK(equipped_slot IS NULL OR (equipped_slot IN ('OUTFIT','THEME') AND quantity>0)),
    PRIMARY KEY(user_id,item_code),
    UNIQUE(user_id,equipped_slot)
) STRICT;

~~~

## user_level_progress

Kỷ lục và mở khóa. Seed SQL 0. Truy cập trực tiếp trong DAO: AdminDao, CampaignDao, ProgressionDao, StatisticsDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| user_id | INTEGER | BIGINT | Không | — | 1 | users.id |
| level_key | TEXT | VARCHAR(191) | Không | — | 2 | — |
| last_level_id | INTEGER | BIGINT | Không | — | — | adventure_levels.id |
| unlocked | INTEGER | TINYINT + CHECK | Không | 0 | — | — |
| attempts | INTEGER | BIGINT | Không | 0 | — | — |
| best_stars | INTEGER | BIGINT | Không | 0 | — | — |
| best_ms | INTEGER | BIGINT | Có | — | — | — |
| wins | INTEGER | BIGINT | Không | 0 | — | — |
| best_moves | INTEGER | BIGINT | Có | — | — | — |
| first_win_at | TEXT | DATETIME(6) | Có | — | — | — |

~~~sql
CREATE TABLE user_level_progress (
    user_id INTEGER NOT NULL REFERENCES users(id),
    level_key TEXT NOT NULL,
    last_level_id INTEGER NOT NULL REFERENCES adventure_levels(id),
    unlocked INTEGER NOT NULL DEFAULT 0 CHECK(unlocked IN (0,1)),
    attempts INTEGER NOT NULL DEFAULT 0 CHECK(attempts>=0),
    best_stars INTEGER NOT NULL DEFAULT 0 CHECK(best_stars BETWEEN 0 AND 3),
    best_ms INTEGER CHECK(best_ms>=0), wins INTEGER NOT NULL DEFAULT 0 CHECK(wins>=0), best_moves INTEGER CHECK(best_moves>=0), first_win_at TEXT,
    PRIMARY KEY(user_id,level_key)
) STRICT;

~~~

## user_missions

Nhiệm vụ theo kỳ. Seed SQL 0. Truy cập trực tiếp trong DAO: AdminDao, ContentAdminDao, ProgressionDao, StatisticsDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| user_id | INTEGER | BIGINT | Không | — | 1 | users.id |
| mission | TEXT | VARCHAR(191) | Không | — | 2 | missions.code |
| period_start | TEXT | DATE | Không | — | 3 | — |
| progress | INTEGER | BIGINT | Không | 0 | — | — |
| state | TEXT | VARCHAR(191) | Không | — | — | — |
| assigned_rule_json | TEXT | JSON | Có | — | — | — |
| assigned_name | TEXT | VARCHAR(191) | Có | — | — | — |

~~~sql
CREATE TABLE user_missions (
    user_id INTEGER NOT NULL REFERENCES users(id),
    mission TEXT NOT NULL REFERENCES missions(code),
    period_start TEXT NOT NULL,
    progress INTEGER NOT NULL DEFAULT 0 CHECK(progress>=0),
    state TEXT NOT NULL CHECK(state IN ('OPEN','COMPLETE','CLAIMED')), assigned_rule_json TEXT CHECK(assigned_rule_json IS NULL OR json_valid(assigned_rule_json)), assigned_name TEXT,
    PRIMARY KEY(user_id,mission,period_start)
) STRICT;
CREATE INDEX mission_admin_counts ON user_missions(mission,state,period_start);
~~~

## user_profiles

Hồ sơ và số dư. Seed SQL 0. Truy cập trực tiếp trong DAO: AccountDao, AdminDao, AdminHistoryDao, EconomyDao, LeaderboardDao, ProgressionDao, StatisticsDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| user_id | INTEGER | BIGINT | Không | — | 1 | users.id |
| display_name | TEXT | VARCHAR(191) | Không | — | — | — |
| avatar | TEXT | VARCHAR(191) | Không | 'default' | — | — |
| gold | INTEGER | BIGINT | Không | 0 | — | — |
| xp | INTEGER | BIGINT | Không | 0 | — | — |

~~~sql
CREATE TABLE user_profiles (
    user_id INTEGER PRIMARY KEY REFERENCES users(id),
    display_name TEXT NOT NULL,
    avatar TEXT NOT NULL DEFAULT 'default',
    gold INTEGER NOT NULL DEFAULT 0 CHECK(gold>=0),
    xp INTEGER NOT NULL DEFAULT 0 CHECK(xp>=0)
) STRICT;

~~~

## user_settings

Cấu hình. Seed SQL 0. Truy cập trực tiếp trong DAO: AccountDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| user_id | INTEGER | BIGINT | Không | — | 1 | users.id |
| options_json | TEXT | JSON | Không | '{}' | — | — |

~~~sql
CREATE TABLE user_settings (
    user_id INTEGER PRIMARY KEY REFERENCES users(id),
    options_json TEXT NOT NULL DEFAULT '{}' CHECK(json_valid(options_json))
) STRICT;

~~~

## users

Đăng nhập. Seed SQL 0. Truy cập trực tiếp trong DAO: AccountDao, AdminDao, AdminHistoryDao, LeaderboardDao.

| Cột | SQLite | MySQL dự kiến | Cho NULL | Default nguồn | PK | FK |
|---|---|---|---|---|---|---|
| id | INTEGER | BIGINT AUTO_INCREMENT | Không | — | 1 | — |
| username | TEXT | VARCHAR(255) | Không | — | — | — |
| password_hash | TEXT | VARCHAR(255) | Không | — | — | — |
| role | TEXT | VARCHAR(191) | Không | — | — | — |
| locked | INTEGER | TINYINT + CHECK | Không | 0 | — | — |
| created_at | TEXT | DATETIME(6) | Không | CURRENT_TIMESTAMP | — | — |

~~~sql
CREATE TABLE users (
    id INTEGER PRIMARY KEY,
    username TEXT NOT NULL COLLATE NOCASE UNIQUE,
    password_hash TEXT NOT NULL,
    role TEXT NOT NULL CHECK(role IN ('PLAYER','ADMIN')),
    locked INTEGER NOT NULL DEFAULT 0 CHECK(locked IN (0,1)),
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
) STRICT;

~~~

## View, index và trigger

Tổng cộng 41 index, gồm cả autoindex do UNIQUE/PK tạo, 4 trigger và 1 view. Tái tạo analytics_sessions sau bảng nguồn, kiểm xuất từng trường JSON về đúng kiểu số, boolean hoặc SQL NULL. Giữ phân biệt gameplay_rejection và loại hạng do Admin. IS NOT 1 cần phép so NULL-safe tương đương. Kiểm leaderboard, heatmap và kỷ lục trên cùng fixture. Đề xuất SQL SECURITY INVOKER nếu quyền đọc bảng nguồn đã cấp.

~~~sql
CREATE VIEW analytics_sessions AS
WITH facts AS (
    SELECT g.id,g.rowid AS sequence,g.user_id,g.mode,g.difficulty,g.status,g.elapsed_ms,
      g.started_at,g.ended_at,coalesce(g.ended_at,g.started_at) AS stamp,g.daily_day,
      g.rank_exclusion,g.admin_exclusion_id,g.no_guess_verified,g.campaign_stars,g.level_id,g.campaign_edition,
      json_extract(g.campaign_result,'$.result.moves') AS moves,
      json_extract(g.campaign_result,'$.slot') AS slot,
      json_extract(g.initial_json,'$.header.limitMs') AS limit_ms,
      coalesce(json_extract(g.initial_json,'$.header.initial.config.rows'),json_extract(g.initial_json,'$.level.rows')) AS rows,
      coalesce(json_extract(g.initial_json,'$.header.initial.config.cols'),json_extract(g.initial_json,'$.level.cols')) AS cols,
      coalesce(json_extract(g.initial_json,'$.header.initial.config.mines'),json_extract(g.initial_json,'$.mines')) AS mines,
      g.rules_version,g.generator_version,g.rank_eligible,g.rank_reason,g.official_attempt,g.seed,
      json_extract(g.initial_json,'$.header.initial.config.safeArea') AS safe_area,
      json_extract(g.initial_json,'$.header.initial.config.questionMarks') AS questions,
      json_extract(g.initial_json,'$.last.first') AS first_cell
    FROM game_sessions g
), categorized AS (
    SELECT f.*, CASE
      WHEN f.mode='ADVENTURE' THEN CASE
        WHEN f.campaign_edition<>1 THEN 'ADVENTURE_TRIAL'
        WHEN f.status='WON' AND (f.level_id IS NULL OR f.slot IS NULL OR f.slot NOT BETWEEN 1 AND 30
          OR f.moves IS NULL OR f.campaign_stars NOT BETWEEN 1 AND 3) THEN 'RULES'
      END
      WHEN f.rank_reason IS NOT NULL THEN f.rank_reason
      WHEN f.mode IN ('CUSTOM','TRAINING') THEN 'PRACTICE'
      WHEN f.rank_eligible<>1 THEN 'INELIGIBLE'
      WHEN f.rules_version<>1 OR f.generator_version<>1 THEN 'RULES'
      WHEN f.mode='DAILY' THEN CASE
        WHEN f.official_attempt<>1 THEN 'DAILY_PRACTICE'
        WHEN d.day IS NULL OR f.generator_version<>d.generator_version OR f.seed<>d.seed
          OR f.difficulty IS NOT d.difficulty OR f.limit_ms IS NOT 0
          OR f.first_cell IS NOT d.start_cell
          OR f.rows IS NOT json_extract(d.config_json,'$.rows')
          OR f.cols IS NOT json_extract(d.config_json,'$.cols')
          OR f.mines IS NOT json_extract(d.config_json,'$.mines')
          OR f.safe_area IS NOT json_extract(d.config_json,'$.safeArea')
          OR f.questions IS NOT json_extract(d.config_json,'$.questionMarks') THEN 'RULES'
      END
      WHEN f.mode IN ('CLASSIC','NO_GUESS','TIME_ATTACK') THEN CASE
        WHEN p.code IS NULL OR f.rows IS NOT p.rows OR f.cols IS NOT p.cols OR f.mines IS NOT p.mines
          OR f.safe_area IS NOT 1 OR f.questions IS NOT 0 THEN 'RULES'
        WHEN f.mode='TIME_ATTACK' AND (f.limit_ms IS NOT CASE f.difficulty
          WHEN 'BEGINNER' THEN 90000 WHEN 'INTERMEDIATE' THEN 240000
          WHEN 'EXPERT' THEN 420000 WHEN 'MASTER' THEN 600000 END
          OR f.first_cell IS NOT ((f.rows/2)*f.cols+f.cols/2)
          OR (f.status='WON' AND f.elapsed_ms>=f.limit_ms)) THEN 'DEADLINE'
      END
      ELSE 'PRACTICE'
    END AS restriction
    FROM facts f LEFT JOIN difficulty_levels p ON p.code=f.difficulty
    LEFT JOIN daily_challenges d ON d.day=f.daily_day
), gameplay AS (
SELECT *, CASE
    WHEN restriction IS NOT NULL THEN restriction
    WHEN mode='TIME_ATTACK' AND status='LOST' AND elapsed_ms>=limit_ms THEN 'DEADLINE'
    WHEN status<>'WON' THEN status
    WHEN ended_at IS NULL THEN 'RULES'
    WHEN mode='NO_GUESS' AND no_guess_verified IS NOT 1 THEN 'NO_GUESS_UNVERIFIED'
END AS gameplay_rejection
FROM categorized
)
SELECT *, CASE WHEN rank_exclusion IS NOT NULL OR admin_exclusion_id IS NOT NULL
    THEN 'ADMIN_EXCLUDED' ELSE gameplay_rejection END AS rejection FROM gameplay
~~~

## Đối chiếu index trong V001

Mọi index SQLite khai báo tường minh có đối chiếu dưới đây. Các autoindex còn lại do SQLite dựng từ khóa đều chuyển thành PRIMARY KEY hoặc UNIQUE trên cùng tập cột. InnoDB bổ sung index phục vụ FK khi chưa có prefix phù hợp. UNIQUE(sequence) chỉ phục vụ thứ tự lịch sử và mã cấp tăng.

| Index SQLite | Phương án V001 |
|---|---|
| achievement_admin_counts | INDEX(achievement,unlocked_at) giữ thứ tự cột. |
| admin_audit_target | INDEX(target,action,id DESC) giữ thứ tự cột. |
| admin_audit_time | INDEX(created_at DESC,id DESC) giữ thứ tự cột. |
| adventure_one_draft | UNIQUE(draft_key) với draft_key sinh khi draft=1. |
| adventure_version_results | INDEX(user_id,level_id,campaign_edition,status,elapsed_ms). |
| analytics_by_owner_date | INDEX(user_id,ended_at,started_at), view tính COALESCE. |
| analytics_unverified | INDEX(mode,status,rank_eligible,no_guess_verified,difficulty,user_id,id). |
| daily_attempt | UNIQUE(user_id,official_day) với official_day sinh khi official_attempt=1. |
| history_by_user | INDEX(user_id,started_at DESC,id) giữ thứ tự cột. |
| mission_admin_counts | INDEX(mission,state,period_start) giữ thứ tự cột. |
| one_active_level | UNIQUE(active_key) với active_key sinh khi active=1. |
| one_active_position | UNIQUE(world_id,active_position) với vị trí sinh khi active=1. |
| progression_by_owner_time | INDEX(user_id,progression_at), áp điều kiện IS NOT NULL trong truy vấn. |
| purchase_admin_item | INDEX(item_code,created_at) giữ thứ tự cột. |
| ranking | INDEX(mode,difficulty,rank_eligible,status,elapsed_ms,id). |
| reward_admin_time | INDEX(created_at) giữ thứ tự cột. |
| transaction_admin_time | INDEX(created_at) giữ thứ tự cột. |
| transactions_owner_time | INDEX(user_id,created_at DESC) giữ thứ tự cột. |
| usage_admin_item | INDEX(item_code,created_at) giữ thứ tự cột. |
| usage_admin_time | INDEX(created_at) giữ thứ tự cột. |
