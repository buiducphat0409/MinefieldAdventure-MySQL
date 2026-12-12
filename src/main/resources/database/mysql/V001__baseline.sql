CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(32) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(128) NOT NULL CHECK(role IN ('PLAYER','ADMIN')),
    locked TINYINT NOT NULL DEFAULT 0 CHECK(locked IN (0,1)),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE user_profiles (
    user_id BIGINT PRIMARY KEY,
    display_name TEXT NOT NULL,
    avatar VARCHAR(128) NOT NULL DEFAULT 'default',
    gold BIGINT NOT NULL DEFAULT 0 CHECK(gold>=0),
    xp BIGINT NOT NULL DEFAULT 0 CHECK(xp>=0),
    CONSTRAINT fk_user_profiles_user_id FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE user_settings (
    user_id BIGINT PRIMARY KEY,
    options_json LONGTEXT NOT NULL DEFAULT ('{}') CHECK(json_valid(options_json)),
    CONSTRAINT fk_user_settings_user_id FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE game_modes (
    code VARCHAR(128) PRIMARY KEY
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE difficulty_levels (
    code VARCHAR(128) PRIMARY KEY,
    `rows` BIGINT NOT NULL CHECK(`rows` BETWEEN 2 AND 60),
    cols BIGINT NOT NULL CHECK(cols BETWEEN 2 AND 60),
    mines BIGINT NOT NULL,
    CHECK(mines BETWEEN 1 AND `rows`*cols-1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE adventure_worlds (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name TEXT NOT NULL,
    position BIGINT NOT NULL UNIQUE CHECK(position>0),
    name_vi TEXT,
    name_en TEXT,
    description TEXT,
    theme VARCHAR(128)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE admin_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    admin_id BIGINT NOT NULL,
    action VARCHAR(128) NOT NULL,
    target VARCHAR(255) NOT NULL,
    reason TEXT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    subject_id VARCHAR(255),
    before_json LONGTEXT NOT NULL DEFAULT ('{}') CHECK(json_valid(before_json)),
    after_json LONGTEXT NOT NULL DEFAULT ('{}') CHECK(json_valid(after_json)),
    outcome VARCHAR(128) NOT NULL DEFAULT 'COMMITTED' CHECK(outcome='COMMITTED'),
    operation_result VARCHAR(128) CHECK(operation_result IS NULL OR operation_result IN ('DENIED','FAILED')),
    CONSTRAINT fk_admin_logs_admin_id FOREIGN KEY (admin_id) REFERENCES users(id),
    KEY admin_audit_target (target,action,id DESC),
    KEY admin_audit_time (created_at DESC,id DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE adventure_levels (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    world_id BIGINT NOT NULL,
    level_key VARCHAR(128) NOT NULL,
    version BIGINT NOT NULL CHECK(version>0),
    position BIGINT NOT NULL CHECK(position>0),
    name TEXT NOT NULL,
    map_json LONGTEXT NOT NULL CHECK(json_valid(map_json)),
    active TINYINT NOT NULL DEFAULT 0 CHECK(active IN (0,1)),
    draft TINYINT NOT NULL DEFAULT 0 CHECK(draft IN (0,1)),
    validation_json LONGTEXT CHECK(validation_json IS NULL OR json_valid(validation_json)),
    no_guess TINYINT NOT NULL DEFAULT 0 CHECK(no_guess IN (0,1)),
    publication_id BIGINT,
    UNIQUE(level_key,version),
    CONSTRAINT fk_adventure_levels_publication_id FOREIGN KEY (publication_id) REFERENCES admin_logs(id),
    CONSTRAINT fk_adventure_levels_world_id FOREIGN KEY (world_id) REFERENCES adventure_worlds(id),
    active_key VARCHAR(128) GENERATED ALWAYS AS (IF(active=1,level_key,NULL)) VIRTUAL,
    active_position BIGINT GENERATED ALWAYS AS (IF(active=1,position,NULL)) VIRTUAL,
    draft_key VARCHAR(128) GENERATED ALWAYS AS (IF(draft=1,level_key,NULL)) VIRTUAL,
    UNIQUE KEY one_active_level (active_key),
    UNIQUE KEY one_active_position (world_id,active_position),
    UNIQUE KEY adventure_one_draft (draft_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE daily_challenges (
    day DATE PRIMARY KEY,
    difficulty VARCHAR(128) NOT NULL,
    config_json LONGTEXT NOT NULL CHECK(json_valid(config_json)),
    seed BIGINT NOT NULL,
    start_cell BIGINT NOT NULL CHECK(start_cell>=0),
    generator_version BIGINT NOT NULL CHECK(generator_version>0),
    CONSTRAINT fk_daily_challenges_difficulty FOREIGN KEY (difficulty) REFERENCES difficulty_levels(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE game_sessions (
    id VARCHAR(36) PRIMARY KEY,
    user_id BIGINT NOT NULL,
    mode VARCHAR(128) NOT NULL,
    difficulty VARCHAR(128),
    level_id BIGINT,
    daily_day DATE,
    official_attempt TINYINT NOT NULL DEFAULT 0 CHECK(official_attempt IN (0,1)),
    started_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    ended_at DATETIME(6),
    status VARCHAR(128) NOT NULL CHECK(status IN ('READY','GENERATING','PLAYING','PAUSED','WON','LOST','ABANDONED')),
    elapsed_ms BIGINT NOT NULL DEFAULT 0 CHECK(elapsed_ms>=0),
    seed BIGINT NOT NULL,
    rules_version BIGINT NOT NULL CHECK(rules_version>0),
    generator_version BIGINT NOT NULL CHECK(generator_version>0),
    initial_json LONGTEXT NOT NULL CHECK(json_valid(initial_json)),
    rank_eligible TINYINT NOT NULL DEFAULT 0 CHECK(rank_eligible IN (0,1)),
    rank_reason VARCHAR(128),
    campaign_stars BIGINT CHECK(campaign_stars BETWEEN 1 AND 3),
    campaign_edition TINYINT NOT NULL DEFAULT 0 CHECK(campaign_edition IN (0,1)),
    campaign_result LONGTEXT CHECK(campaign_result IS NULL OR json_valid(campaign_result)),
    gold_eligible TINYINT NOT NULL DEFAULT 0 CHECK(gold_eligible IN (0,1)),
    progression_at BIGINT,
    no_guess_verified TINYINT CHECK(no_guess_verified IN (0,1)),
    rank_exclusion TEXT CHECK(rank_exclusion IS NULL OR length(trim(rank_exclusion))>0),
    admin_exclusion_id BIGINT,
    CHECK(official_attempt=0 OR (mode='DAILY' AND daily_day IS NOT NULL)),
    CONSTRAINT fk_game_sessions_admin_exclusion_id FOREIGN KEY (admin_exclusion_id) REFERENCES admin_logs(id),
    CONSTRAINT fk_game_sessions_daily_day FOREIGN KEY (daily_day) REFERENCES daily_challenges(day),
    CONSTRAINT fk_game_sessions_difficulty FOREIGN KEY (difficulty) REFERENCES difficulty_levels(code),
    CONSTRAINT fk_game_sessions_level_id FOREIGN KEY (level_id) REFERENCES adventure_levels(id),
    CONSTRAINT fk_game_sessions_mode FOREIGN KEY (mode) REFERENCES game_modes(code),
    CONSTRAINT fk_game_sessions_user_id FOREIGN KEY (user_id) REFERENCES users(id),
    sequence BIGINT NOT NULL AUTO_INCREMENT UNIQUE,
    official_day DATE GENERATED ALWAYS AS (IF(official_attempt=1,daily_day,NULL)) VIRTUAL,
    UNIQUE KEY daily_attempt (user_id,official_day),
    KEY history_by_user (user_id,started_at DESC,id),
    KEY ranking (mode,difficulty,rank_eligible,status,elapsed_ms,id),
    KEY progression_by_owner_time (user_id,progression_at),
    KEY analytics_by_owner_date (user_id,ended_at,started_at),
    KEY analytics_unverified (mode,status,rank_eligible,no_guess_verified,difficulty,user_id,id),
    KEY adventure_version_results (user_id,level_id,campaign_edition,status,elapsed_ms)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE game_moves (
    session_id VARCHAR(36) NOT NULL,
    seq BIGINT NOT NULL CHECK(seq>=0),
    elapsed_ms BIGINT NOT NULL CHECK(elapsed_ms>=0),
    kind VARCHAR(128) NOT NULL,
    payload_json LONGTEXT NOT NULL CHECK(json_valid(payload_json)),
    PRIMARY KEY(session_id,seq),
    CONSTRAINT fk_game_moves_session_id FOREIGN KEY (session_id) REFERENCES game_sessions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE saved_games (
    session_id VARCHAR(36) PRIMARY KEY,
    revision BIGINT NOT NULL CHECK(revision>=0),
    snapshot_json LONGTEXT NOT NULL CHECK(json_valid(snapshot_json)),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_saved_games_session_id FOREIGN KEY (session_id) REFERENCES game_sessions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE user_level_progress (
    user_id BIGINT NOT NULL,
    level_key VARCHAR(128) NOT NULL,
    last_level_id BIGINT NOT NULL,
    unlocked TINYINT NOT NULL DEFAULT 0 CHECK(unlocked IN (0,1)),
    attempts BIGINT NOT NULL DEFAULT 0 CHECK(attempts>=0),
    best_stars BIGINT NOT NULL DEFAULT 0 CHECK(best_stars BETWEEN 0 AND 3),
    best_ms BIGINT CHECK(best_ms>=0),
    wins BIGINT NOT NULL DEFAULT 0 CHECK(wins>=0),
    best_moves BIGINT CHECK(best_moves>=0),
    first_win_at DATETIME(6),
    PRIMARY KEY(user_id,level_key),
    CONSTRAINT fk_user_level_progress_last_level_id FOREIGN KEY (last_level_id) REFERENCES adventure_levels(id),
    CONSTRAINT fk_user_level_progress_user_id FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE items (
    code VARCHAR(128) PRIMARY KEY,
    name TEXT NOT NULL,
    kind VARCHAR(128) NOT NULL CHECK(kind IN ('CONSUMABLE','OUTFIT','THEME')),
    effect_json LONGTEXT NOT NULL CHECK(json_valid(effect_json)),
    name_vi TEXT,
    name_en TEXT,
    description_vi TEXT,
    description_en TEXT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE shop_items (
    item_code VARCHAR(128) PRIMARY KEY,
    price BIGINT NOT NULL CHECK(price>=0),
    active TINYINT NOT NULL DEFAULT 1 CHECK(active IN (0,1)),
    CONSTRAINT fk_shop_items_item_code FOREIGN KEY (item_code) REFERENCES items(code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE user_inventory (
    user_id BIGINT NOT NULL,
    item_code VARCHAR(128) NOT NULL,
    quantity BIGINT NOT NULL CHECK(quantity>=0),
    equipped_slot VARCHAR(128),
    CHECK(equipped_slot IS NULL OR (equipped_slot IN ('OUTFIT','THEME') AND quantity>0)),
    PRIMARY KEY(user_id,item_code),
    UNIQUE(user_id,equipped_slot),
    CONSTRAINT fk_user_inventory_item_code FOREIGN KEY (item_code) REFERENCES items(code),
    CONSTRAINT fk_user_inventory_user_id FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE transactions (
    id VARCHAR(36) PRIMARY KEY,
    user_id BIGINT NOT NULL,
    item_code VARCHAR(128) NOT NULL,
    quantity BIGINT NOT NULL CHECK(quantity>0),
    unit_price BIGINT NOT NULL CHECK(unit_price>=0),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_transactions_item_code FOREIGN KEY (item_code) REFERENCES items(code),
    CONSTRAINT fk_transactions_user_id FOREIGN KEY (user_id) REFERENCES users(id),
    sequence BIGINT NOT NULL AUTO_INCREMENT UNIQUE,
    KEY transactions_owner_time (user_id,created_at DESC),
    KEY purchase_admin_item (item_code,created_at),
    KEY transaction_admin_time (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE item_usage_logs (
    id VARCHAR(36) PRIMARY KEY,
    user_id BIGINT NOT NULL,
    session_id VARCHAR(36) NOT NULL,
    item_code VARCHAR(128) NOT NULL,
    effect_json LONGTEXT NOT NULL CHECK(json_valid(effect_json)),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_item_usage_logs_item_code FOREIGN KEY (item_code) REFERENCES items(code),
    CONSTRAINT fk_item_usage_logs_session_id FOREIGN KEY (session_id) REFERENCES game_sessions(id),
    CONSTRAINT fk_item_usage_logs_user_id FOREIGN KEY (user_id) REFERENCES users(id),
    sequence BIGINT NOT NULL AUTO_INCREMENT UNIQUE,
    KEY usage_admin_item (item_code,created_at),
    KEY usage_admin_time (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE achievements (
    code VARCHAR(128) PRIMARY KEY,
    name TEXT NOT NULL,
    description TEXT NOT NULL,
    icon VARCHAR(128) NOT NULL,
    rule_json LONGTEXT NOT NULL CHECK(json_valid(rule_json)),
    active TINYINT NOT NULL DEFAULT 1 CHECK(active IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE user_achievements (
    user_id BIGINT NOT NULL,
    achievement VARCHAR(128) NOT NULL,
    progress BIGINT NOT NULL DEFAULT 0 CHECK(progress>=0),
    unlocked_at DATETIME(6),
    earned_rule_json LONGTEXT CHECK(earned_rule_json IS NULL OR json_valid(earned_rule_json)),
    PRIMARY KEY(user_id,achievement),
    CONSTRAINT fk_user_achievements_achievement FOREIGN KEY (achievement) REFERENCES achievements(code),
    CONSTRAINT fk_user_achievements_user_id FOREIGN KEY (user_id) REFERENCES users(id),
    KEY achievement_admin_counts (achievement,unlocked_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE missions (
    code VARCHAR(128) PRIMARY KEY,
    name TEXT NOT NULL,
    period VARCHAR(128) NOT NULL CHECK(period IN ('DAY','WEEK')),
    rule_json LONGTEXT NOT NULL CHECK(json_valid(rule_json)),
    active TINYINT NOT NULL DEFAULT 1 CHECK(active IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE user_missions (
    user_id BIGINT NOT NULL,
    mission VARCHAR(128) NOT NULL,
    period_start DATE NOT NULL,
    progress BIGINT NOT NULL DEFAULT 0 CHECK(progress>=0),
    state VARCHAR(128) NOT NULL CHECK(state IN ('OPEN','COMPLETE','CLAIMED')),
    assigned_rule_json LONGTEXT CHECK(assigned_rule_json IS NULL OR json_valid(assigned_rule_json)),
    assigned_name TEXT,
    PRIMARY KEY(user_id,mission,period_start),
    CONSTRAINT fk_user_missions_mission FOREIGN KEY (mission) REFERENCES missions(code),
    CONSTRAINT fk_user_missions_user_id FOREIGN KEY (user_id) REFERENCES users(id),
    KEY mission_admin_counts (mission,state,period_start)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE TABLE reward_claims (
    user_id BIGINT NOT NULL,
    event_key VARCHAR(255) NOT NULL,
    gold BIGINT NOT NULL CHECK(gold>=0),
    xp BIGINT NOT NULL CHECK(xp>=0),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY(user_id,event_key),
    CONSTRAINT fk_reward_claims_user_id FOREIGN KEY (user_id) REFERENCES users(id),
    sequence BIGINT NOT NULL AUTO_INCREMENT UNIQUE,
    KEY reward_admin_time (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;

-- @next

CREATE SQL SECURITY INVOKER VIEW analytics_sessions AS
WITH facts AS (
    SELECT g.id,g.sequence,g.user_id,g.mode,g.difficulty,g.status,g.elapsed_ms,
      g.started_at,g.ended_at,coalesce(g.ended_at,g.started_at) AS stamp,g.daily_day,
      g.rank_exclusion,g.admin_exclusion_id,g.no_guess_verified,g.campaign_stars,g.level_id,g.campaign_edition,
      CAST(NULLIF(JSON_UNQUOTE(json_extract(g.campaign_result,'$.result.moves')),'null') AS SIGNED) AS moves,
      CAST(NULLIF(JSON_UNQUOTE(json_extract(g.campaign_result,'$.slot')),'null') AS SIGNED) AS slot,
      CAST(NULLIF(JSON_UNQUOTE(json_extract(g.initial_json,'$.header.limitMs')),'null') AS SIGNED) AS limit_ms,
      coalesce(CAST(NULLIF(JSON_UNQUOTE(json_extract(g.initial_json,'$.header.initial.config.rows')),'null') AS SIGNED),CAST(NULLIF(JSON_UNQUOTE(json_extract(g.initial_json,'$.level.rows')),'null') AS SIGNED)) AS `rows`,
      coalesce(CAST(NULLIF(JSON_UNQUOTE(json_extract(g.initial_json,'$.header.initial.config.cols')),'null') AS SIGNED),CAST(NULLIF(JSON_UNQUOTE(json_extract(g.initial_json,'$.level.cols')),'null') AS SIGNED)) AS cols,
      coalesce(CAST(NULLIF(JSON_UNQUOTE(json_extract(g.initial_json,'$.header.initial.config.mines')),'null') AS SIGNED),CAST(NULLIF(JSON_UNQUOTE(json_extract(g.initial_json,'$.mines')),'null') AS SIGNED)) AS mines,
      g.rules_version,g.generator_version,g.rank_eligible,g.rank_reason,g.official_attempt,g.seed,
      CASE JSON_UNQUOTE(json_extract(g.initial_json,'$.header.initial.config.safeArea')) WHEN 'true' THEN 1 WHEN 'false' THEN 0 WHEN '1' THEN 1 WHEN '0' THEN 0 END AS safe_area,
      CASE JSON_UNQUOTE(json_extract(g.initial_json,'$.header.initial.config.questionMarks')) WHEN 'true' THEN 1 WHEN 'false' THEN 0 WHEN '1' THEN 1 WHEN '0' THEN 0 END AS questions,
      CAST(NULLIF(JSON_UNQUOTE(json_extract(g.initial_json,'$.last.first')),'null') AS SIGNED) AS first_cell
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
          OR NOT (f.difficulty <=> d.difficulty) OR NOT (f.limit_ms <=> 0)
          OR NOT (f.first_cell <=> d.start_cell)
          OR NOT (f.`rows` <=> CAST(NULLIF(JSON_UNQUOTE(json_extract(d.config_json,'$.rows')),'null') AS SIGNED))
          OR NOT (f.cols <=> CAST(NULLIF(JSON_UNQUOTE(json_extract(d.config_json,'$.cols')),'null') AS SIGNED))
          OR NOT (f.mines <=> CAST(NULLIF(JSON_UNQUOTE(json_extract(d.config_json,'$.mines')),'null') AS SIGNED))
          OR NOT (f.safe_area <=> CASE JSON_UNQUOTE(json_extract(d.config_json,'$.safeArea')) WHEN 'true' THEN 1 WHEN 'false' THEN 0 WHEN '1' THEN 1 WHEN '0' THEN 0 END)
          OR NOT (f.questions <=> CASE JSON_UNQUOTE(json_extract(d.config_json,'$.questionMarks')) WHEN 'true' THEN 1 WHEN 'false' THEN 0 WHEN '1' THEN 1 WHEN '0' THEN 0 END) THEN 'RULES'
      END
      WHEN f.mode IN ('CLASSIC','NO_GUESS','TIME_ATTACK') THEN CASE
        WHEN p.code IS NULL OR NOT (f.`rows` <=> p.`rows`) OR NOT (f.cols <=> p.cols) OR NOT (f.mines <=> p.mines)
          OR NOT (f.safe_area <=> 1) OR NOT (f.questions <=> 0) THEN 'RULES'
        WHEN f.mode='TIME_ATTACK' AND (NOT (f.limit_ms <=> CASE f.difficulty
          WHEN 'BEGINNER' THEN 90000 WHEN 'INTERMEDIATE' THEN 240000
          WHEN 'EXPERT' THEN 420000 WHEN 'MASTER' THEN 600000 END)
          OR NOT (f.first_cell <=> ((f.`rows` DIV 2)*f.cols+f.cols DIV 2))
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
    WHEN mode='NO_GUESS' AND NOT (no_guess_verified <=> 1) THEN 'NO_GUESS_UNVERIFIED'
END AS gameplay_rejection
FROM categorized
)
SELECT *, CASE WHEN rank_exclusion IS NOT NULL OR admin_exclusion_id IS NOT NULL
    THEN 'ADMIN_EXCLUDED' ELSE gameplay_rejection END AS rejection FROM gameplay;
