CREATE TABLE users (
    id INTEGER PRIMARY KEY,
    username TEXT NOT NULL COLLATE NOCASE UNIQUE,
    password_hash TEXT NOT NULL,
    role TEXT NOT NULL CHECK(role IN ('PLAYER','ADMIN')),
    locked INTEGER NOT NULL DEFAULT 0 CHECK(locked IN (0,1)),
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
) STRICT;

-- @next

CREATE TABLE user_profiles (
    user_id INTEGER PRIMARY KEY REFERENCES users(id),
    display_name TEXT NOT NULL,
    avatar TEXT NOT NULL DEFAULT 'default',
    gold INTEGER NOT NULL DEFAULT 0 CHECK(gold>=0),
    xp INTEGER NOT NULL DEFAULT 0 CHECK(xp>=0)
) STRICT;

-- @next

CREATE TABLE user_settings (
    user_id INTEGER PRIMARY KEY REFERENCES users(id),
    options_json TEXT NOT NULL DEFAULT '{}' CHECK(json_valid(options_json))
) STRICT;

-- @next

CREATE TABLE game_modes (
    code TEXT PRIMARY KEY
) STRICT;

-- @next

CREATE TABLE difficulty_levels (
    code TEXT PRIMARY KEY,
    rows INTEGER NOT NULL CHECK(rows BETWEEN 2 AND 60),
    cols INTEGER NOT NULL CHECK(cols BETWEEN 2 AND 60),
    mines INTEGER NOT NULL CHECK(mines BETWEEN 1 AND rows*cols-1)
) STRICT;

-- @next

CREATE TABLE adventure_worlds (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL,
    position INTEGER NOT NULL UNIQUE CHECK(position>0)
) STRICT;

-- @next

CREATE TABLE adventure_levels (
    id INTEGER PRIMARY KEY,
    world_id INTEGER NOT NULL REFERENCES adventure_worlds(id),
    level_key TEXT NOT NULL,
    version INTEGER NOT NULL CHECK(version>0),
    position INTEGER NOT NULL CHECK(position>0),
    name TEXT NOT NULL,
    map_json TEXT NOT NULL CHECK(json_valid(map_json)),
    active INTEGER NOT NULL DEFAULT 0 CHECK(active IN (0,1)),
    UNIQUE(level_key,version)
) STRICT;

-- @next

CREATE TABLE daily_challenges (
    day TEXT PRIMARY KEY,
    difficulty TEXT NOT NULL REFERENCES difficulty_levels(code),
    config_json TEXT NOT NULL CHECK(json_valid(config_json)),
    seed INTEGER NOT NULL,
    start_cell INTEGER NOT NULL CHECK(start_cell>=0),
    generator_version INTEGER NOT NULL CHECK(generator_version>0)
) STRICT;

-- @next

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
    rank_reason TEXT,
    CHECK(official_attempt=0 OR (mode='DAILY' AND daily_day IS NOT NULL))
) STRICT;

-- @next

CREATE TABLE game_moves (
    session_id TEXT NOT NULL REFERENCES game_sessions(id),
    seq INTEGER NOT NULL CHECK(seq>=0),
    elapsed_ms INTEGER NOT NULL CHECK(elapsed_ms>=0),
    kind TEXT NOT NULL,
    payload_json TEXT NOT NULL CHECK(json_valid(payload_json)),
    PRIMARY KEY(session_id,seq)
) STRICT;

-- @next

CREATE TABLE saved_games (
    session_id TEXT PRIMARY KEY REFERENCES game_sessions(id),
    revision INTEGER NOT NULL CHECK(revision>=0),
    snapshot_json TEXT NOT NULL CHECK(json_valid(snapshot_json)),
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
) STRICT;

-- @next

CREATE TABLE user_level_progress (
    user_id INTEGER NOT NULL REFERENCES users(id),
    level_key TEXT NOT NULL,
    last_level_id INTEGER NOT NULL REFERENCES adventure_levels(id),
    unlocked INTEGER NOT NULL DEFAULT 0 CHECK(unlocked IN (0,1)),
    attempts INTEGER NOT NULL DEFAULT 0 CHECK(attempts>=0),
    best_stars INTEGER NOT NULL DEFAULT 0 CHECK(best_stars BETWEEN 0 AND 3),
    best_ms INTEGER CHECK(best_ms>=0),
    PRIMARY KEY(user_id,level_key)
) STRICT;

-- @next

CREATE TABLE items (
    code TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    kind TEXT NOT NULL CHECK(kind IN ('CONSUMABLE','OUTFIT','THEME')),
    effect_json TEXT NOT NULL CHECK(json_valid(effect_json))
) STRICT;

-- @next

CREATE TABLE shop_items (
    item_code TEXT PRIMARY KEY REFERENCES items(code),
    price INTEGER NOT NULL CHECK(price>=0),
    active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0,1))
) STRICT;

-- @next

CREATE TABLE user_inventory (
    user_id INTEGER NOT NULL REFERENCES users(id),
    item_code TEXT NOT NULL REFERENCES items(code),
    quantity INTEGER NOT NULL CHECK(quantity>=0),
    equipped_slot TEXT CHECK(equipped_slot IS NULL OR (equipped_slot IN ('OUTFIT','THEME') AND quantity>0)),
    PRIMARY KEY(user_id,item_code),
    UNIQUE(user_id,equipped_slot)
) STRICT;

-- @next

CREATE TABLE transactions (
    id TEXT PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id),
    item_code TEXT NOT NULL REFERENCES items(code),
    quantity INTEGER NOT NULL CHECK(quantity>0),
    unit_price INTEGER NOT NULL CHECK(unit_price>=0),
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
) STRICT;

-- @next

CREATE TABLE item_usage_logs (
    id TEXT PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id),
    session_id TEXT NOT NULL REFERENCES game_sessions(id),
    item_code TEXT NOT NULL REFERENCES items(code),
    effect_json TEXT NOT NULL CHECK(json_valid(effect_json)),
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
) STRICT;

-- @next

CREATE TABLE achievements (
    code TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    description TEXT NOT NULL,
    icon TEXT NOT NULL,
    rule_json TEXT NOT NULL CHECK(json_valid(rule_json)),
    active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0,1))
) STRICT;

-- @next

CREATE TABLE user_achievements (
    user_id INTEGER NOT NULL REFERENCES users(id),
    achievement TEXT NOT NULL REFERENCES achievements(code),
    progress INTEGER NOT NULL DEFAULT 0 CHECK(progress>=0),
    unlocked_at TEXT,
    PRIMARY KEY(user_id,achievement)
) STRICT;

-- @next

CREATE TABLE missions (
    code TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    period TEXT NOT NULL CHECK(period IN ('DAY','WEEK')),
    rule_json TEXT NOT NULL CHECK(json_valid(rule_json)),
    active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0,1))
) STRICT;

-- @next

CREATE TABLE user_missions (
    user_id INTEGER NOT NULL REFERENCES users(id),
    mission TEXT NOT NULL REFERENCES missions(code),
    period_start TEXT NOT NULL,
    progress INTEGER NOT NULL DEFAULT 0 CHECK(progress>=0),
    state TEXT NOT NULL CHECK(state IN ('OPEN','COMPLETE','CLAIMED')),
    PRIMARY KEY(user_id,mission,period_start)
) STRICT;

-- @next

CREATE TABLE reward_claims (
    user_id INTEGER NOT NULL REFERENCES users(id),
    event_key TEXT NOT NULL,
    gold INTEGER NOT NULL CHECK(gold>=0),
    xp INTEGER NOT NULL CHECK(xp>=0),
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY(user_id,event_key)
) STRICT;

-- @next

CREATE TABLE admin_logs (
    id INTEGER PRIMARY KEY,
    admin_id INTEGER NOT NULL REFERENCES users(id),
    action TEXT NOT NULL,
    target TEXT NOT NULL,
    reason TEXT NOT NULL,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
) STRICT;

-- @next

CREATE UNIQUE INDEX one_active_level ON adventure_levels(level_key) WHERE active=1;

-- @next

CREATE UNIQUE INDEX one_active_position ON adventure_levels(world_id,position) WHERE active=1;

-- @next

CREATE UNIQUE INDEX daily_attempt ON game_sessions(user_id,daily_day) WHERE official_attempt=1;

-- @next

CREATE INDEX history_by_user ON game_sessions(user_id,started_at DESC,id);

-- @next

CREATE INDEX ranking ON game_sessions(mode,difficulty,elapsed_ms,id) WHERE rank_eligible=1 AND status='WON';

-- @next

CREATE TRIGGER keep_disqualified BEFORE UPDATE OF rank_eligible ON game_sessions
WHEN OLD.rank_eligible=0 AND NEW.rank_eligible=1
BEGIN
  SELECT RAISE(ABORT,'ineligible session');
END;

-- @next

INSERT INTO game_modes(code) VALUES ('CLASSIC'),('CUSTOM'),('NO_GUESS'),('TIME_ATTACK'),('DAILY'),('TRAINING'),('ADVENTURE');

-- @next

INSERT INTO difficulty_levels(code,rows,cols,mines) VALUES ('BEGINNER',9,9,10),('INTERMEDIATE',16,16,40),('EXPERT',16,30,99),('MASTER',24,30,180);
