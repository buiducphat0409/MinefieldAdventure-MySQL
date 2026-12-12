CREATE TRIGGER keep_disqualified BEFORE UPDATE ON game_sessions FOR EACH ROW
BEGIN
    IF OLD.rank_eligible=0 AND NEW.rank_eligible=1 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='ineligible session';
    END IF;
END;

-- @next

CREATE TRIGGER keep_rank_exclusion BEFORE UPDATE ON game_sessions FOR EACH ROW
BEGIN
    IF OLD.rank_exclusion IS NOT NULL AND NEW.rank_exclusion IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='excluded result';
    END IF;
END;

-- @next

CREATE TRIGGER keep_admin_log_update BEFORE UPDATE ON admin_logs FOR EACH ROW
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='immutable audit';

-- @next

CREATE TRIGGER keep_admin_log_delete BEFORE DELETE ON admin_logs FOR EACH ROW
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='immutable audit';
