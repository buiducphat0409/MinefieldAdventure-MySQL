package com.minefield.service;

import com.minefield.audio.AudioSettings;

import com.minefield.dao.AccountDao;
import com.minefield.model.PlayerProfile;
import com.minefield.database.Database;
import com.minefield.database.MySqlConnectionFactory;
import com.minefield.database.MySqlRecoveryRoute;
import com.minefield.dao.GameDao;
import com.minefield.security.Passwords;
import java.security.GeneralSecurityException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.util.Set;

/** Nghiệp vụ danh tính cục bộ. Session do service cấp và có thể thu hồi khi đăng xuất. */
public final class AccountService {
    /** Chính sách hiển thị animation theo tài khoản. */
    public enum Motion { FULL, REDUCED, OFF }

    public static final class Session {
        private final long userId;
        private final AccountService issuer;
        private final long lockEvent;
        private final long generation;
        private final byte[] credential;
        private volatile boolean active = true;
        private Session(long userId,long lockEvent,AccountService issuer,long generation,byte[] credential) {
            this.userId=userId; this.lockEvent=lockEvent; this.issuer=issuer;this.generation=generation;
            this.credential=credential;
        }
    }

    /** Mã lỗi dùng được với cả hai ResourceBundle, không mang dữ liệu xác thực. */
    public static final class Rejected extends RuntimeException {
        private static final long serialVersionUID = 1L;
        public Rejected(String key) { super(key); }
    }

    /** Chưa xác định kết quả commit. Giữ định danh để đối chiếu qua kết nối mới. */
    public static final class CommitUnknown extends SQLException {
        private static final long serialVersionUID = 1L;
        private final String reference;
        private CommitUnknown(String reference) {
            super("Commit outcome unknown" + (reference.isEmpty() ? "" : " (" + reference + ")"), "08007");
            this.reference = reference;
        }
        public String reference() { return reference; }

        public static String message(Throwable error,java.util.ResourceBundle words,String fallbackKey) {
            if (error instanceof CommitUnknown pending) {
                return words.getString("err.mysql.unknown") + (pending.reference.isEmpty() ? "" : " · " + pending.reference);
            }
            return words.getString(fallbackKey);
        }
    }

    @FunctionalInterface
    interface Receipt<T> {
        boolean matches(Connection connection, long owner, T result) throws SQLException;
    }

    @FunctionalInterface
    private interface Work<T> { T run(Connection c) throws SQLException; }
    private final Database database;
    @FunctionalInterface
    interface MySqlConnections { Connection open() throws SQLException; }
    private final MySqlConnections mysql;
    private final MySqlRecoveryRoute recovery;
    private final boolean releaseRegistration;
    private final AccountDao accounts;
    private final ProgressionService progression;
    private final StatisticsService statistics;
    private final AdminService admin;
    private static final String RECOVERY_DIGEST = "recoveryCodeDigest";

    public AccountService(Database database) { this(database, Clock.systemUTC()); }

    AccountService(Database database, Clock clock) { this(database, null, clock); }

    /** Khởi tạo rõ ràng cho luồng đã chuyển đổi và harness MySQL. */
    public AccountService(MySqlConnectionFactory mysql) { this(mysql, Clock.systemUTC()); }

    AccountService(MySqlConnectionFactory mysql, Clock clock) {
        this(null, java.util.Objects.requireNonNull(mysql)::open, clock, null, mysql.usesReleaseRegistration());
    }

    AccountService(MySqlConnections mysql, Clock clock) {
        this(null, java.util.Objects.requireNonNull(mysql), clock);
    }

    private AccountService(Database database, MySqlConnections mysql, Clock clock) {
        this(database, mysql, clock, null, false);
    }

    public AccountService(MySqlRecoveryRoute recovery) {
        this(null, java.util.Objects.requireNonNull(recovery)::open, Clock.systemUTC(), recovery,
                recovery.usesReleaseRegistration());
    }

    private AccountService(Database database, MySqlConnections mysql, Clock clock, MySqlRecoveryRoute recovery,
            boolean releaseRegistration) {
        this.database = database;
        this.mysql = mysql;
        this.recovery = recovery;
        this.releaseRegistration = releaseRegistration;
        this.accounts = new AccountDao(mysql != null);
        this.progression = new ProgressionService(this, clock);
        this.statistics = new StatisticsService(this, clock);
        this.admin = new AdminService(this);
    }

    public ProgressionService progression() { return progression; }

    public StatisticsService statistics() { return statistics; }

    public AdminService admin() { return admin; }
    Database database(){requireSqliteFeature(); return database;}

    public LeaderboardService leaderboard() { return new LeaderboardService(this); }

    /** Cấp quyền kho ván chơi với cùng nguồn xác thực và cơ sở dữ liệu. */
    public GameService games() { return new GameService(this); }

    /** Dùng cùng tài khoản và cơ sở dữ liệu với kho ván. */
    public ShopService shop() { return new ShopService(this); }

    boolean isMySql() { return mysql != null; }

    /** Archive SQLite chỉ dùng được khi ứng dụng khởi động với SQLite. */
    public boolean backupRestoreAvailable() { return !isMySql(); }
    MySqlRecoveryRoute recovery() { return recovery; }

    void requireSqliteFeature() {
        if (isMySql()) throw new Rejected("err.mysql.pending");
    }

    private Connection open() throws SQLException { return isMySql() ? mysql.open() : database.open(); }

    private long generation() throws SQLException {
        if (recovery != null) return recovery.generation();
        return isMySql() ? 0 : database.generation();
    }

    @FunctionalInterface
    interface AccountWork<T> {
        T run(Connection c, long owner) throws SQLException;
    }

    private enum Access {
        ACCOUNT(null,null), PLAYER("PLAYER","err.playerOnly"), ADMIN("ADMIN","admin.denied");

        private final String role;
        private final String rejection;

        Access(String role,String rejection) {
            this.role=role;
            this.rejection=rejection;
        }

        void check(PlayerProfile profile) {
            if (role!=null && !role.equals(profile.role())) throw new Rejected(rejection);
        }
    }

    <T> T transaction(Session session, boolean write, AccountWork<T> work) throws SQLException {
        return transaction(session,write,Access.ACCOUNT,null,work,"",null,false);
    }

    <T> T playerTransaction(Session session,boolean write,AccountWork<T> work) throws SQLException {
        return transaction(session,write,Access.PLAYER,null,work,"",null,false);
    }

    <T> T adminTransaction(Session session,boolean write,AccountWork<T> work) throws SQLException {
        return transaction(session,write,Access.ADMIN,null,work,"",null,false);
    }

    <T> T adminUserTransaction(Session session,long target,AccountWork<T> work) throws SQLException {
        // Kiểm quyền trước khi người gọi có thể lấy khóa trên tài khoản khác.
        if (isMySql()) adminTransaction(session,false,(c,actor)->null);
        return transaction(session,true,Access.ADMIN,target,work,"",null,false);
    }

    <T> T confirmedWrite(Session session, String reference, AccountWork<T> work, Receipt<T> receipt)
            throws SQLException {
        return transaction(session,true,Access.ACCOUNT,null,work,reference,receipt,false);
    }

    <T> T confirmedPlayerWrite(Session session,String reference,AccountWork<T> work,Receipt<T> receipt)
            throws SQLException {
        return transaction(session,true,Access.PLAYER,null,work,reference,receipt,false);
    }

    private <T> T transaction(Session session,boolean write,Access access,Long target,AccountWork<T> work,
            String reference,Receipt<T> receipt,boolean consistentSnapshot) throws SQLException {
        boolean audited = isMySql() && access==Access.ADMIN && write;
        long[] audit = {0};
        return usingConnection(c -> inTransaction(c, write, consistentSnapshot, connection -> {
                verifySession(session);
                if (write && isMySql()) {
                    long actor=session.userId;
                    // Hai Admin khóa chéo vẫn lấy hàng users theo cùng thứ tự ID.
                    if (target!=null && target<actor && !accounts.lockOwner(connection,target))
                        throw new Rejected("admin.missing");
                    if (!accounts.lockOwner(connection,actor)) throw new Rejected("err.session");
                    if (target!=null && target>actor && !accounts.lockOwner(connection,target))
                        throw new Rejected("admin.missing");
                }
                access.check(requireActive(connection,session));
                T result = work.run(connection,session.userId);
                if (audited) {
                    audit[0] = Long.parseLong(sqlString(connection,"SELECT COALESCE(@minefield_audit_id,0)"));
                }
                return result;
            }, (verification,result)->{
                if (receipt == null && audit[0] == 0) return false;
                // Khóa actor trước lần đọc nhất quán đầu tiên. Khi khóa này về tay kết nối mới,
                // giao dịch cũ đã nhả khóa, nên thiếu đúng ID audit bất biến chứng minh chưa commit.
                if (audit[0]!=0 && !accounts.lockOwner(verification,session.userId)) return false;
                access.check(requireActive(verification,session));
                if (audit[0] != 0) {
                    if (!"1".equals(sqlString(verification,"SELECT 1 FROM admin_logs WHERE id=? AND admin_id=?",
                            audit[0],session.userId))) throw new MissingAudit();
                    return true;
                }
                return receipt.matches(verification,session.userId,result);
            }, ()->audit[0] == 0 ? reference : "audit:" + audit[0]));
    }

    long activeId(Connection c, Session session) throws SQLException {
        requireActive(c, session);
        return session.userId;
    }

    public boolean needsAdmin() throws SQLException {
        try (var c = open()) { return !accounts.hasAdmin(c); }
    }

    /** Giữ tương thích với lời gọi đăng ký cũ và từ chối mọi yêu cầu nâng vai trò qua API này. */
    public void create(String login, char[] password, boolean bootstrap) throws SQLException, GeneralSecurityException {
        if (bootstrap) throw new Rejected("err.bootstrapOperator");
        registerPlayer(login, password);
    }

    public void registerPlayer(String login, char[] password) throws SQLException, GeneralSecurityException {
        createAccount(login, password, null);
    }

    /** Bootstrap chỉ nhận kết nối vận hành đã xác thực, kể cả khi gọi ngoài launcher. */
    public static void bootstrapFirstAdmin(MySqlConnectionFactory operator, String login, char[] password)
            throws SQLException, GeneralSecurityException {
        if (!operator.isBootstrapOperator()) throw new Rejected("err.bootstrapOperator");
        new AccountService(operator).createAccount(login, password, operator.schema());
    }

    private void createAccount(String login, char[] password, String bootstrapCatalog)
            throws SQLException, GeneralSecurityException {
        boolean bootstrap = bootstrapCatalog != null;
        String username = validUsername(login);
        String digest = newPasswordDigest(password);
        usingConnection(c -> {
            // GET_LOCK thuộc connection và chỉ được nhả sau commit/rollback.
            if (bootstrap) {
                if (!"minefield_dev@127.0.0.1".equals(sqlString(c, "SELECT CURRENT_USER()"))
                        || !bootstrapCatalog.equals(sqlString(c, "SELECT DATABASE()")))
                    throw new Rejected("err.bootstrapOperator");
                String key = "minefield:admin:" + sqlString(c, "SELECT LEFT(SHA2(DATABASE(),256),40)");
                if (!"1".equals(sqlString(c, "SELECT GET_LOCK(?, 10)", key)))
                    throw new SQLException("Admin initialization lock timed out", "HYT00");
            }
            // Factory dùng connection vật lý, đóng connection nhả khóa cả khi transaction thất bại.
            return inTransaction(c, true, false, tx -> {
                if (bootstrap && accounts.hasAdmin(tx)) throw new Rejected("err.bootstrap");
                insertAccount(tx, username, digest, bootstrap);
                return null;
            }, (verification,unused)->{
                var row=accounts.credentials(verification,username);
                return row!=null && digest.equals(row.digest()) && row.role().equals(bootstrap?"ADMIN":"PLAYER");
            }, ()->"registration");
        });
    }

    static String validUsername(String login) {
        String username = login.strip();
        if (!username.matches("[A-Za-z0-9_.-]{3,32}")) throw new Rejected("err.username");
        return username;
    }

    static String newPasswordDigest(char[] password) throws GeneralSecurityException {
        validatePassword(password);
        return Passwords.encode(password);
    }

    long insertPlayer(Connection c, String username, String digest) throws SQLException {
        return insertAccount(c, username, digest, false);
    }

    private long insertAccount(Connection c, String username, String digest, boolean bootstrap) throws SQLException {
        if (!isMySql() && accounts.credentials(c, username) != null) throw new Rejected("err.duplicate");
        try {
            if (releaseRegistration) return accounts.createReleasePlayer(c, username, digest);
            return accounts.create(c, username, digest, bootstrap ? "ADMIN" : "PLAYER");
        } catch (SQLException e) {
            if (isMySql() && e.getErrorCode() == 1062) throw new Rejected("err.duplicate");
            throw e;
        }
    }

    private <T> T usingConnection(Work<T> operation) throws SQLException {
        T result=null;
        boolean completed=false;
        try (var connection=open()) {
            result=operation.run(connection);
            completed=true;
        } catch (SQLException closeOrWork) {
            if (!completed) throw closeOrWork;
            // Lỗi giải phóng socket sau khi đã nhận COMMIT không đảo ngược kết quả nghiệp vụ.
            java.util.logging.Logger.getLogger(AccountService.class.getName()).log(java.util.logging.Level.WARNING,
                    "Closing completed database operation",safeSqlError(closeOrWork));
        }
        return result;
    }

    private static String sqlString(Connection c, String sql, Object... args) throws SQLException {
        try (var q = GameDao.query(c, sql, args); var row = q.executeQuery()) {
            return row.next() ? row.getString(1) : null;
        }
    }

    public Session login(String username, char[] password) throws SQLException, GeneralSecurityException {
        try (var c = open()) {
            var found = accounts.credentials(c, username.strip());
            if (found == null || found.locked() || !Passwords.matches(password, found.digest())) throw new Rejected("err.login");
            return new Session(found.id(),found.lockEvent(),this,generation(),Passwords.sessionFingerprint(found.digest()));
        }
    }

    public void logout(Session session) {
        if (session != null && session.issuer == this) session.active = false;
    }

    public PlayerProfile profile(Session session) throws SQLException {
        try (var c = open()) { return requireActive(c, session); }
    }

    public PlayerProfile playerProfile(Session session) throws SQLException {
        var profile=profile(session);
        Access.PLAYER.check(profile);
        return profile;
    }

    /** Dữ liệu của cùng một lượt dựng trang hồ sơ, gồm quyền đã giao và tùy chọn của owner. */
    public record ProfileSnapshot(PlayerProfile profile,ProgressionService.Overview progress,boolean light,
            boolean dusk,boolean ranger,Motion motion,AudioSettings sound,String language,
            com.minefield.model.ControlSettings controls) {}

    public record HomeSnapshot(ShopService.Overview shop, ProgressionService.Overview progress,
            GameDao.Entry lastSave) {}

    /** Đọc trang chủ cùng ảnh dữ liệu, kể cả khi lượt đọc cần gán nhiệm vụ mới. */
    public HomeSnapshot homeSnapshot(Session session) throws SQLException {
        return transaction(session, true, Access.PLAYER, null, (c, owner) -> {
            var shop = ShopService.overview(c, owner);
            var progress = progression.overview(c, owner);
            var last = GameDao.list(c, owner, true, "", "", "", 0).stream().findFirst().orElse(null);
            return new HomeSnapshot(shop, progress, last);
        }, "", null, true);
    }

    public ProfileSnapshot profileSnapshot(Session session) throws SQLException {
        return transaction(session,true,(c,owner)->{
            var profile=requireActive(c,session);
            boolean player="PLAYER".equals(profile.role());
            var equipped=player?com.minefield.dao.EconomyDao.items(c,owner).stream()
                    .filter(item->item.equipped()).toList():java.util.List.<com.minefield.dao.EconomyDao.Item>of();
            boolean dusk=equipped.stream().anyMatch(item->item.code().equals("theme-dusk"));
            boolean ranger=equipped.stream().anyMatch(item->item.code().equals("outfit-ranger"));
            return new ProfileSnapshot(profile,player?progression.overview(c,owner):null,accounts.lightMode(c,owner),
                    dusk,ranger,decodeMotion(accounts.option(c,owner,"motion")),AudioSettings.decode(accounts.option(c,owner,"audio")),
                    supportedLanguage(accounts.option(c,owner,"language")),decodeControls(accounts.option(c,owner,"controls")));
        });
    }

    /** Đọc chế độ sáng đã lưu của phiên hợp lệ. Hồ sơ mới dùng chế độ tối. */
    public boolean lightMode(Session session) throws SQLException {
        return transaction(session, false, accounts::lightMode);
    }

    /** Lưu Light/Dark cho đúng tài khoản và kiểm tra lại quyền trong cùng giao dịch. */
    public void lightMode(Session session, boolean light) throws SQLException {
        transaction(session, true, (c, owner) -> {
            accounts.lightMode(c, owner, light);
            return null;
        });
    }

    /** Hồ sơ cũ chưa có khóa motion sẽ dùng hiệu ứng đầy đủ. */
    public Motion motion(Session session) throws SQLException {
        return transaction(session,false,(c,owner)->decodeMotion(accounts.option(c,owner,"motion")));
    }

    private static Motion decodeMotion(String value) {
        if (Motion.REDUCED.name().equals(value)) return Motion.REDUCED;
        if (Motion.OFF.name().equals(value)) return Motion.OFF;
        return Motion.FULL;
    }

    /** Ghi lựa chọn đã xác thực. Những khóa cài đặt khác vẫn nằm trong cùng object JSON. */
    public void motion(Session session, Motion value) throws SQLException {
        transaction(session, true, (c, owner) -> {
            accounts.option(c, owner, "motion", value.name());
            return null;
        });
    }

    /** Cài đặt theo phiên xác thực, dùng mặc định cho hồ sơ cũ. */
    public AudioSettings audio(Session session) throws SQLException {
        return transaction(session, false, (c, owner) -> AudioSettings.decode(accounts.option(c, owner, "audio")));
    }

    /** Ghi cài đặt âm thanh cùng các khóa phiên bản V010 hiện có. */
    public void audio(Session session, AudioSettings value) throws SQLException {
        transaction(session, true, (c, owner) -> {
            accounts.option(c, owner, "audio", value.encode());
            return null;
        });
    }

    /** Kiểm tra quyền hiện tại bằng cùng connection với thao tác được bảo vệ. */
    public PlayerProfile requireActive(Connection c, Session session) throws SQLException {
        return activeAccount(c,session).profile();
    }

    private AccountDao.AuthenticatedProfile activeAccount(Connection c, Session session) throws SQLException {
        verifySession(session);
        var account = accounts.activeProfile(c,session.userId,session.lockEvent);
        if (account == null || !java.security.MessageDigest.isEqual(
                session.credential,Passwords.sessionFingerprint(account.digest())))
            throw new Rejected("err.session");
        return account;
    }

    private void verifySession(Session session) throws SQLException {
        if (session == null || !session.active || session.issuer != this || session.generation != generation())
            throw new Rejected("err.session");
    }

    /** Map khóa ngôn ngữ của hồ sơ sang hai ResourceBundle hiện có. */
    public String language(Session session) throws SQLException {
        return transaction(session, false, (c, owner) ->
                "en".equals(accounts.option(c, owner, "language")) ? "en" : "vi");
    }

    private static String supportedLanguage(String value) {
        return "en".equals(value) || "vi".equals(value)?value:null;
    }

    public void language(Session session, String language) throws SQLException {
        if (!"vi".equals(language) && !"en".equals(language)) throw new IllegalArgumentException("Unsupported language");
        transaction(session, true, (c, owner) -> {
            accounts.option(c, owner, "language", language);
            return null;
        });
    }

    public void controls(Session session,com.minefield.model.ControlSettings settings) throws SQLException {
        java.util.Objects.requireNonNull(settings);
        transaction(session,true,(c,owner)->{
            accounts.option(c,owner,"controls",GameDao.JSON.toJson(settings));
            return null;
        });
    }

    private static com.minefield.model.ControlSettings decodeControls(String value) {
        if(value!=null) try {
            var settings=GameDao.JSON.fromJson(value,com.minefield.model.ControlSettings.class);
            if(settings!=null) return settings;
        } catch(com.google.gson.JsonParseException invalid) { /* Dùng mặc định khi hồ sơ cũ không hợp lệ. */ }
        return com.minefield.model.ControlSettings.DEFAULT;
    }

    public void update(Session session, String name, String avatar) throws SQLException {
        String display = validDisplayName(name, avatar);
        transaction(session, true, (c, owner) -> {
            accounts.updateProfile(c, owner, display, avatar);
            return null;
        });
    }

    static String validDisplayName(String name, String avatar) {
        String display = name.strip();
        if (display.isEmpty() || display.length() > 40 || !Set.of("default","forest","ice","lava").contains(avatar)) {
            throw new Rejected("err.profile");
        }
        return display;
    }

    public void changePassword(Session session, char[] oldPassword, char[] newPassword)
            throws SQLException, GeneralSecurityException {
        validatePassword(newPassword);
        String observed;
        try (var c = open()) {
            observed = activeAccount(c,session).digest();
        }
        if (!Passwords.matches(oldPassword, observed)) throw new Rejected("err.login");
        String replacement = Passwords.encode(newPassword);
        transaction(session, true, (c, owner) -> {
            // transaction kiểm lại dấu mật khẩu sau khi giữ khóa ghi của owner.
            replacePassword(c, owner, replacement);
            return null;
        });
        logout(session);
    }

    /** Cấp hoặc thay mã dự phòng sau khi xác nhận lại mật khẩu của PLAYER đang đăng nhập. */
    public String issueRecoveryCode(Session session,char[] password) throws SQLException,GeneralSecurityException {
        AccountDao.AuthenticatedProfile current;
        try(var c=open()) {
            current=activeAccount(c,session);
        }
        if (!"PLAYER".equals(current.profile().role()) || !Passwords.matches(password,current.digest()))
            throw new Rejected("err.login");
        String code=Passwords.recoveryCode(),digest=Passwords.recoveryDigest(code);
        return confirmedWrite(session,"recovery-code",(c,owner)->{
            if (!"PLAYER".equals(requireActive(c,session).role())) throw new Rejected("err.session");
            accounts.option(c,owner,RECOVERY_DIGEST,digest);
            return code;
        },(c,owner,unused)->digest.equals(accounts.option(c,owner,RECOVERY_DIGEST)));
    }

    /** Đổi mật khẩu và xóa mã trong cùng giao dịch, chỉ một yêu cầu đồng thời được dùng mã. */
    public void recoverPassword(String login,char[] code,char[] newPassword) throws SQLException,GeneralSecurityException {
        validatePassword(newPassword);
        String username=login.strip();
        String digest=Passwords.recoveryDigest(new String(code));
        if (digest==null || !username.matches("[A-Za-z0-9_.-]{3,32}")) throw new Rejected("err.recovery");
        long id;
        try(var c=open()) {
            var account=accounts.credentials(c,username);
            if (!matchesRecovery(c,account,digest)) throw new Rejected("err.recovery");
            id=account.id();
        }
        String replacement=Passwords.encode(newPassword);
        usingConnection(c->inTransaction(c,true,false,tx->{
            if (isMySql() && !accounts.lockOwner(tx,id)) throw new Rejected("err.recovery");
            var account=accounts.credentials(tx,username);
            if (account==null || account.id()!=id || !matchesRecovery(tx,account,digest))
                throw new Rejected("err.recovery");
            replacePassword(tx,id,replacement);
            return null;
        },(tx,unused)->{
            var account=accounts.credentials(tx,username);
            return account!=null && account.id()==id && replacement.equals(account.digest());
        },()->"password-recovery"));
    }

    private boolean matchesRecovery(Connection c,AccountDao.Credentials account,String digest) throws SQLException {
        if (account==null || account.locked() || !"PLAYER".equals(account.role())) return false;
        String stored=accounts.option(c,account.id(),RECOVERY_DIGEST);
        return stored!=null && java.security.MessageDigest.isEqual(
                digest.getBytes(java.nio.charset.StandardCharsets.US_ASCII),
                stored.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    }

    void replacePassword(Connection c,long owner,String digest) throws SQLException {
        accounts.changeDigest(c,owner,digest);
        accounts.clearOption(c,owner,RECOVERY_DIGEST);
    }

    private static void validatePassword(char[] value) {
        if (value.length < 10 || value.length > 128) throw new Rejected("err.password");
    }

    private static final class MissingAudit extends java.sql.SQLTransactionRollbackException {
        private static final long serialVersionUID=1L;
        MissingAudit() { super("Original audit transaction rolled back","40000"); }
    }

    @FunctionalInterface
    private interface CommitReceipt<T> { boolean matches(Connection c,T result) throws SQLException; }

    private <T> T inTransaction(Connection c, boolean write, boolean consistentSnapshot, Work<T> work, CommitReceipt<T> receipt,
            java.util.function.Supplier<String> reference) throws SQLException {
        if (isMySql()) {
            if (!write || consistentSnapshot) {
                c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
                if (!write) c.setReadOnly(true);
            }
            c.setAutoCommit(false);
            T result;
            try {
                result = work.run(c);
            } catch (SQLException | RuntimeException failure) {
                Throwable reported = failure instanceof SQLException sql ? safeSqlError(sql) : failure;
                try { c.rollback(); } catch (SQLException rollback) { reported.addSuppressed(safeSqlError(rollback)); }
                if (reported instanceof SQLException sql) throw sql;
                throw (RuntimeException)reported;
            }
            try {
                c.commit();
            } catch (SQLException failure) {
                // ROLLBACK sau lỗi truyền thông không chứng minh COMMIT trước đó đã thất bại.
                if (!write || failure.getErrorCode()==1213 || failure.getErrorCode()==1205) {
                    SQLException reported=safeSqlError(failure);
                    try { c.rollback(); } catch (SQLException rollback) { reported.addSuppressed(safeSqlError(rollback)); }
                    throw reported;
                }
                var unknown = new CommitUnknown(reference.get());
                unknown.addSuppressed(safeSqlError(failure));
                try { c.close(); } catch (SQLException close) { unknown.addSuppressed(safeSqlError(close)); }
                try (var verification=open()) {
                    verification.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
                    // RR cho nhiều SELECT đối soát, cho phép khóa hàng actor khi kiểm audit.
                    verification.setAutoCommit(false);
                    boolean matched = receipt.matches(verification,result);
                    verification.rollback();
                    if (matched) return result;
                } catch (MissingAudit absent) { throw absent; }
                catch (SQLException check) { unknown.addSuppressed(safeSqlError(check)); }
                catch (Rejected revoked) { /* Quyền đã thay đổi, không trả dữ liệu cho phiên cũ. */ }
                throw unknown;
            }
            return result;
        }
        try (var sql = c.createStatement()) {
            sql.execute(write ? "BEGIN IMMEDIATE" : "BEGIN");
            try {
                T result = work.run(c);
                sql.execute("COMMIT");
                return result;
            } catch (SQLException | RuntimeException failure) {
                try { sql.execute("ROLLBACK"); } catch (SQLException rollback) { failure.addSuppressed(rollback); }
                throw failure;
            }
        }
    }

    private static SQLException safeSqlError(SQLException error) {
        String state = error.getSQLState();
        String detail = switch (error.getErrorCode()) {
            case 1062 -> "Duplicate key";
            case 1451, 1452 -> "Foreign key violation";
            case 3819 -> "CHECK violation";
            case 1644 -> "Database trigger rejected change";
            case 1213 -> "Transaction deadlock";
            case 1205 -> "Lock wait timeout";
            case 0 -> state == null ? null : switch (state) {
                case "40001" -> "Stale game revision";
                case "02000" -> "Game unavailable";
                case "22000" -> "Invalid game data";
                case "08S01", "08003", "08006" -> "Database connection lost";
                case "HYT00", "HYT01" -> "Database operation timed out";
                default -> "MySQL operation failed";
            };
            default -> "MySQL operation failed (error " + error.getErrorCode() + ")";
        };
        return new SQLException(detail == null ? "MySQL operation failed" : detail, state, error.getErrorCode());
    }
}
