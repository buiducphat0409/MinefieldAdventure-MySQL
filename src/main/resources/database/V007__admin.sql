ALTER TABLE admin_logs ADD COLUMN subject_id TEXT;

-- @next

ALTER TABLE admin_logs ADD COLUMN before_json TEXT NOT NULL DEFAULT '{}' CHECK(json_valid(before_json));

-- @next

ALTER TABLE admin_logs ADD COLUMN after_json TEXT NOT NULL DEFAULT '{}' CHECK(json_valid(after_json));

-- @next

ALTER TABLE admin_logs ADD COLUMN outcome TEXT NOT NULL DEFAULT 'COMMITTED' CHECK(outcome='COMMITTED');

-- @next

CREATE INDEX admin_audit_target ON admin_logs(target,action,id DESC);

-- @next

CREATE INDEX admin_audit_time ON admin_logs(created_at DESC,id DESC);

-- @next

CREATE TRIGGER keep_admin_log_update BEFORE UPDATE ON admin_logs
BEGIN
    SELECT RAISE(ABORT,'immutable audit');
END;

-- @next

CREATE TRIGGER keep_admin_log_delete BEFORE DELETE ON admin_logs
BEGIN
    SELECT RAISE(ABORT,'immutable audit');
END;

-- @next

ALTER TABLE game_sessions ADD COLUMN admin_exclusion_id INTEGER REFERENCES admin_logs(id);

-- @next

DROP VIEW analytics_sessions;

-- @next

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
    THEN 'ADMIN_EXCLUDED' ELSE gameplay_rejection END AS rejection FROM gameplay;
