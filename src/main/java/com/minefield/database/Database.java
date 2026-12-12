package com.minefield.database;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import org.sqlite.jdbc4.JDBC4Connection;

/** Mở kết nối SQLite theo yêu cầu và nâng cấp schema dưới khóa ghi của SQLite. */
public final class Database {
    private static final String[] MIGRATIONS = {"/database/V001__schema.sql", "/database/V002__campaign.sql",
            "/database/V003__official_campaign.sql", "/database/V004__shop.sql", "/database/V005__progression.sql",
            "/database/V006__analytics.sql", "/database/V007__admin.sql", "/database/V008__campaign_versions.sql",
            "/database/V009__content_admin.sql", "/database/V010__maintenance_audit.sql"};
    private final Path file;
    private final DatabaseGate gate;

    public Database(Path file) {
        this.file = canonical(file.toAbsolutePath().normalize());
        gate=DatabaseGate.forFile(this.file);
    }

    private static Path canonical(Path path){
        try{
            if(Files.exists(path))return path.toRealPath();
            return path.getParent().toRealPath().resolve(path.getFileName());
        }catch(IOException missing){return path;}
    }
    public Path path(){return file;}
    public long generation(){return gate.generation();}
    public static int schemaVersion(){return MIGRATIONS.length;}
    public static boolean busy(SQLException error){return DatabaseGate.BUSY.equals(error.getSQLState());}

    /** Giữ dấu hiện diện trong suốt vòng đời cửa sổ, kể cả khi không có connection. */
    public AutoCloseable pin()throws SQLException {
        gate.acquire(true);
        return ()->gate.release(true);
    }
    @FunctionalInterface
    public interface Maintenance<T>{T run()throws IOException,SQLException;}
    public <T> T maintenance(Maintenance<T> work)throws IOException,SQLException {
        return gate.exclusive(work);
    }

    /** Chọn vị trí dữ liệu theo tài khoản hệ điều hành; có thể chỉ định thư mục riêng để kiểm thử. */
    public static Path defaultFile() {
        String override = System.getProperty("minefield.data");
        if (override != null && !override.isBlank()) {
            return Path.of(override, "minefield.db");
        }
        String local = System.getenv("LOCALAPPDATA");
        Path base = local == null || local.isBlank() ? Path.of(System.getProperty("user.home")) : Path.of(local);
        return base.resolve("MinefieldAdventure").resolve("minefield.db");
    }

    /** @return kết nối do bên gọi đóng, đã bật khóa ngoại và thời hạn chờ ghi. */
    public Connection open() throws SQLException {
        gate.acquire(false);
        Connection connection;
        try{connection=new LeasedConnection(file,gate);}
        catch(SQLException | RuntimeException | Error failure){
            try{gate.release(false);}catch(SQLException close){failure.addSuppressed(close);}
            throw failure;
        }
        try (Statement sql = connection.createStatement()) {
            sql.execute("PRAGMA busy_timeout=5000");
            sql.execute("PRAGMA foreign_keys=ON");
            return connection;
        } catch (SQLException failure) {
            connection.close();
            throw failure;
        }
    }

    private static final class LeasedConnection extends JDBC4Connection {
        private DatabaseGate held;
        LeasedConnection(Path file,DatabaseGate gate)throws SQLException {
            super("jdbc:sqlite:"+file,file.toString(),new Properties());
            held=gate;
        }
        @Override public synchronized void close()throws SQLException {
            try{super.close();}
            finally{
                if(held!=null){
                    DatabaseGate release=held;held=null;release.release(false);
                }
            }
        }
        @Override public void abort(java.util.concurrent.Executor executor)throws SQLException {close();}
    }

    void requireMaintenance(){
        if(!gate.owner())throw new IllegalStateException("Exclusive maintenance required");
    }
    void revoke(){gate.revoke();}

    /** Nâng cấp nguyên tử. @throws SQLException khi schema mới hơn hoặc migration thất bại. */
    public void initialize() throws IOException, SQLException {
        Files.createDirectories(file.getParent());
        gate.initialize(() -> {
            try (var connection = open()) {
                migrate(connection, schemaVersion());
            }
            return null;
        });
    }

    static void migrate(Connection connection,int latest) throws IOException,SQLException{
        try(Statement sql=connection.createStatement()){
            sql.execute("BEGIN IMMEDIATE");
            try {
                int version;
                try (var row = sql.executeQuery("PRAGMA user_version")) {
                    row.next();
                    version = row.getInt(1);
                }
                if (version < 0 || version > latest) {
                    throw new SQLException("Unsupported schema version " + version);
                }
                for (int i = version; i < latest; i++) {
                    apply(sql, MIGRATIONS[i]);
                    sql.execute("PRAGMA user_version=" + (i + 1));
                }
                sql.execute("COMMIT");
            } catch (IOException | SQLException failure) {
                try {
                    sql.execute("ROLLBACK");
                } catch (SQLException rollback) {
                    failure.addSuppressed(rollback);
                }
                throw failure;
            }
        }
    }

    private static void apply(Statement sql, String resource) throws IOException, SQLException {
        try (InputStream input = Database.class.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IOException("Missing migration " + resource);
            }
            String script = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            // Tách theo mốc riêng để giữ nguyên dấu chấm phẩy trong thân trigger.
            for (String statement : script.split("(?m)^-- @next\\h*\\r?$")) {
                sql.execute(statement.strip());
            }
        }
    }
}
