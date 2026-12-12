package com.minefield.dao;

import com.minefield.model.PlayerProfile;
import java.sql.Connection;
import java.sql.SQLException;

/** Các truy vấn tài khoản nhận chung Connection của giao dịch đang xử lý. */
public final class AccountDao {
    private final boolean mysql;

    public AccountDao() { this(false); }

    public AccountDao(boolean mysql) { this.mysql = mysql; }

    public record Credentials(long id, String digest, String role, boolean locked, long lockEvent) {}

    public boolean hasAdmin(Connection c) throws SQLException {
        try (var q = c.prepareStatement("SELECT 1 FROM users WHERE role='ADMIN' LIMIT 1"); var row = q.executeQuery()) {
            return row.next();
        }
    }

    public Credentials credentials(Connection c, String username) throws SQLException {
        try (var q = c.prepareStatement("""
                SELECT u.id,u.password_hash,u.role,u.locked,
                    coalesce((SELECT max(id) FROM admin_logs WHERE target=%s AND action='USER_LOCK'),0)
                FROM users u WHERE u.username=?
                """.formatted(auditTarget()))) {
            q.setString(1, username);
            try (var row = q.executeQuery()) {
                return row.next() ? new Credentials(row.getLong(1),row.getString(2),row.getString(3),
                        row.getBoolean(4),row.getLong(5)) : null;
            }
        }
    }

    private String auditTarget() { return mysql ? "CONCAT('USER:',u.id)" : "'USER:'||u.id"; }

    public long create(Connection c, String username, String digest, String role) throws SQLException {
        long id;
        try (var q = c.prepareStatement("INSERT INTO users(username,password_hash,role) VALUES(?,?,?)",
                java.sql.Statement.RETURN_GENERATED_KEYS)) {
            q.setString(1, username);
            q.setString(2, digest);
            q.setString(3, role);
            q.executeUpdate();
            try (var keys = q.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Account ID unavailable");
                id = keys.getLong(1);
            }
        }
        createProfile(c, username, id);
        return id;
    }

    /** Routine chỉ cấp ID PLAYER. Hồ sơ và tùy chọn vẫn ghi trong transaction của Service. */
    public long createReleasePlayer(Connection c, String username, String digest) throws SQLException {
        long id;
        try (var q = c.prepareStatement("CALL minefield_adventure_deploy.register_release_player(?,?,?)")) {
            q.setString(1, c.getCatalog());
            q.setString(2, username);
            q.setString(3, digest);
            try (var row = q.executeQuery()) {
                if (!row.next() || (id = row.getLong(1)) <= 0) throw new SQLException("Account ID unavailable");
            }
        }
        createProfile(c, username, id);
        return id;
    }

    private void createProfile(Connection c, String username, long id) throws SQLException {
        GameDao.update(c, "INSERT INTO user_profiles(user_id,display_name) VALUES(?,?)", id, username);
        if (mysql) GameDao.update(c, "INSERT INTO user_settings(user_id) VALUES(?)", id);
    }

    /** Cùng thứ tự khóa users trước dữ liệu phiên, cài đặt và ván của chủ sở hữu. */
    public boolean lockOwner(Connection c, long id) throws SQLException {
        try (var q = GameDao.query(c, "SELECT id FROM users WHERE id=? FOR UPDATE", id);
             var row = q.executeQuery()) {
            return row.next();
        }
    }

    public record AuthenticatedProfile(PlayerProfile profile, String digest) {}

    public AuthenticatedProfile activeProfile(Connection c, long id, long lockEvent) throws SQLException {
        try (var q = c.prepareStatement("""
                SELECT u.username,p.display_name,p.avatar,u.role,p.gold,p.xp,u.password_hash FROM users u
                JOIN user_profiles p ON p.user_id=u.id WHERE u.id=? AND u.locked=0
                AND coalesce((SELECT max(id) FROM admin_logs WHERE target=%s AND action='USER_LOCK'),0)=?
                """.formatted(auditTarget()))) {
            q.setLong(1, id);
            q.setLong(2, lockEvent);
            try (var row = q.executeQuery()) {
                return row.next() ? new AuthenticatedProfile(new PlayerProfile(row.getString(1),row.getString(2),
                        row.getString(3),row.getString(4),row.getLong(5),row.getLong(6)),row.getString(7)) : null;
            }
        }
    }

    /** Đọc lựa chọn giao diện từ dữ liệu đã có, kể cả hồ sơ tạo trước 10A.1. */
    public boolean lightMode(Connection c, long id) throws SQLException {
        return "light".equals(option(c, id, "appearance"));
    }

    /** Đọc một tùy chọn của chủ sở hữu trong connection của Service. */
    public String option(Connection c, long id, String key) throws SQLException {
        String extract = "JSON_EXTRACT(options_json, ?)";
        if (mysql) extract = "JSON_UNQUOTE(" + extract + ")";
        try (var q = c.prepareStatement("SELECT " + extract + " FROM user_settings WHERE user_id=?")) {
            q.setString(1, "$." + key);
            q.setLong(2, id);
            try (var row = q.executeQuery()) {
                return row.next() ? row.getString(1) : null;
            }
        }
    }

    /** Cập nhật một khóa JSON, bảo toàn các tùy chọn khác của hồ sơ. */
    public void lightMode(Connection c, long id, boolean light) throws SQLException {
        option(c, id, "appearance", light ? "light" : "dark");
    }

    /** Upsert một khóa JSON và giữ nguyên các tùy chọn khác của hồ sơ. */
    public void option(Connection c, long id, String key, String value) throws SQLException {
        String conflict = mysql ? "ON DUPLICATE KEY UPDATE" : "ON CONFLICT(user_id) DO UPDATE SET";
        try (var q = c.prepareStatement("""
                INSERT INTO user_settings(user_id, options_json) VALUES(?, JSON_OBJECT(?,?))
                %s options_json=JSON_SET(user_settings.options_json,?,?)
                """.formatted(conflict))) {
            q.setLong(1, id);
            q.setString(2, key);
            q.setString(3, value);
            q.setString(4, "$." + key);
            q.setString(5, value);
            q.executeUpdate();
        }
    }

    public void clearOption(Connection c, long id, String key) throws SQLException {
        GameDao.update(c,"UPDATE user_settings SET options_json=JSON_REMOVE(options_json,?) WHERE user_id=?", "$."+key,id);
    }

    public void updateProfile(Connection c, long id, String name, String avatar) throws SQLException {
        try (var q = c.prepareStatement("UPDATE user_profiles SET display_name=?,avatar=? WHERE user_id=?")) {
            q.setString(1, name);
            q.setString(2, avatar);
            q.setLong(3, id);
            q.executeUpdate();
        }
    }

    public void changeDigest(Connection c, long id, String digest) throws SQLException {
        try (var q = c.prepareStatement("UPDATE users SET password_hash=? WHERE id=?")) {
            q.setString(1, digest);
            q.setLong(2, id);
            q.executeUpdate();
        }
    }
}
