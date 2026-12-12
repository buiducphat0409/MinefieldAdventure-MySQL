package com.minefield.database;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.sqlite.SQLiteConnection;
import org.sqlite.core.DB;
import org.sqlite.jdbc4.JDBC4Connection;
import static java.nio.file.StandardOpenOption.*;

/** Sao lưu nhất quán, xác minh độc lập và cài lại dữ liệu dưới khóa SQLite. */
public final class DatabaseArchive {
    private static final Logger LOG=Logger.getLogger(DatabaseArchive.class.getName());
    private static final Gson JSON=new GsonBuilder().setStrictness(Strictness.STRICT).create();
    private static final DateTimeFormatter STAMP=DateTimeFormatter.ofPattern("uuuuMMdd-HHmmss-SSS").withZone(ZoneOffset.UTC);
    private static final byte[] HEADER="SQLite format 3\0".getBytes(StandardCharsets.US_ASCII);
    private final Database db;

    public record Snapshot(Path path,int schema,long bytes,String sha256,Instant time,boolean checksumVerified) {}
    private record Metadata(int schema,long bytes,String sha256,String time,String application) {}
    private record SchemaObject(String type,String name,String table,String statement) {}
    public static final class Invalid extends IOException {
        private static final long serialVersionUID=1L;
        Invalid(String reason){super(reason);}
        Invalid(String reason,Throwable cause){super(reason,cause);}
    }
    @FunctionalInterface public interface PrepareRestore {
        void run(Snapshot protection)throws IOException,SQLException;
    }
    @FunctionalInterface public interface CheckRestore {
        void run(Connection restored,Snapshot protection)throws IOException,SQLException;
    }

    public DatabaseArchive(Database db){this.db=db;}

    public Snapshot backup(Path directory)throws IOException,SQLException{
        if(directory==null || !Files.isDirectory(directory))throw new Invalid("Backup directory is unavailable");
        try(var c=db.open()){return backup(c,directory.toRealPath(),"minefield");}
    }

    private static Snapshot backup(Connection source,Path directory,String prefix)throws IOException,SQLException{
        Instant now=Instant.now();
        String name=prefix+"-"+STAMP.format(now)+"-"+UUID.randomUUID().toString().substring(0,8)+".db";
        Path output=directory.resolve(name);
        boolean complete=false,created=false;
        try{
            // Tạo file bằng CREATE_NEW để không chạm một bản sao đã tồn tại.
            Files.createFile(output);created=true;
            try(var q=source.prepareStatement("VACUUM INTO ?")){
                q.setString(1,output.toString());
                q.execute();
            }
            int version;
            try(var c=open(output,true)){
                version=version(c);verify(c,version);
            }
            try(var file=FileChannel.open(output,WRITE)){file.force(true);}
            var result=new Snapshot(output,version,Files.size(output),sha(output),now,true);
            String app=DatabaseArchive.class.getPackage().getImplementationVersion();
            String text=JSON.toJson(new Metadata(version,result.bytes(),result.sha256(),now.toString(),
                    app==null?"development":app));
            try(var file=FileChannel.open(metadata(output),CREATE_NEW,WRITE)){
                write(file,text+"\n");
                file.force(true);
            }
            complete=true;
            return result;
        }finally{
            if(!complete && created)delete(output);
        }
    }

    /** Phiên bản file cũ được nâng trên bản tạm đã kiểm chứng. Bản gốc để nguyên. */
    public Staged stage(Path selected)throws IOException,SQLException{
        if(selected==null || !Files.isRegularFile(selected,LinkOption.NOFOLLOW_LINKS))
            throw new Invalid("Select a regular SQLite backup file");
        Path source=selected.toRealPath();
        String name=source.getFileName().toString().toLowerCase(Locale.ROOT);
        if(!name.endsWith(".db") && !name.endsWith(".sqlite") && !name.endsWith(".sqlite3"))
            throw new Invalid("Unsupported backup file extension");
        if((Files.exists(db.path()) && Files.isSameFile(source,db.path())) || sidecars(source))
            throw new Invalid("Source is active, or has SQLite sidecar files");
        header(source);
        Path area=Files.createTempDirectory(db.path().getParent(),".minefield-restore-");
        Path staged=area.resolve("incoming.db");
        boolean ready=false;
        try{
            Files.copy(source,staged);
            if(sidecars(source))throw new Invalid("Source changed while reading the backup");
            long bytes=Files.size(staged);
            String hash=sha(staged);
            if(!hash.equals(sha(source)))throw new Invalid("Source changed while reading the backup");
            Metadata meta=readMetadata(source,hash,bytes);
            int version;
            try(var c=open(staged,true)){
                version=version(c);
                if(meta!=null && meta.schema()!=version)throw new Invalid("Metadata schema mismatch");
                verify(c,version);
            }catch(SQLException bad){throw new Invalid("SQLite backup failed structural or integrity checks",bad);}
            if(version<Database.schemaVersion()){
                try(var c=open(staged,false)){
                    Database.migrate(c,Database.schemaVersion());
                    verify(c,Database.schemaVersion());
                }catch(SQLException bad){throw new Invalid("Backup migration could not be verified",bad);}
            }
            Instant when=meta==null?Files.getLastModifiedTime(source).toInstant():Instant.parse(meta.time());
            var snapshot=new Snapshot(source,version,bytes,hash,when,meta!=null);
            ready=true;
            return new Staged(staged,snapshot);
        }finally{if(!ready)cleanup(staged);}
    }

    public static final class Staged implements AutoCloseable {
        private final Path file;
        private final Snapshot snapshot;
        private Staged(Path file,Snapshot snapshot){this.file=file;this.snapshot=snapshot;}
        public Snapshot snapshot(){return snapshot;}
        Path file(){return file;}
        @Override public void close(){cleanup(file);}
    }

    /** Chỉ dùng khi cổng bảo trì đã dừng mọi connection của ứng dụng. */
    public Snapshot restore(Staged incoming,PrepareRestore before,CheckRestore after)throws IOException,SQLException {
        db.requireMaintenance();
        Path directory=Files.createDirectories(db.path().getParent().resolve("maintenance-backups"));
        try(var c=db.open()){
            // Giữ khóa SQLite cho cả máy khách cũ chưa dùng lease Java.
            try(var s=c.createStatement()){
                s.execute("PRAGMA locking_mode=EXCLUSIVE");
                s.execute("BEGIN EXCLUSIVE");
                s.execute("COMMIT");
            }catch(org.sqlite.SQLiteException busy){
                if(busy.getResultCode().code==5 || busy.getResultCode().code==6)
                    throw new SQLException("SQLite file in use",DatabaseGate.BUSY,busy);
                throw busy;
            }
            Snapshot protection=backup(c,directory,"before-restore");
            before.run(protection);
            install(c,incoming.file);
            db.revoke();
            try{
                verify(c,Database.schemaVersion());
                after.run(c,protection);
            }catch(IOException | SQLException | RuntimeException failure){
                try{
                    install(c,protection.path());
                    verify(c,protection.schema());
                }catch(IOException | SQLException rollback){failure.addSuppressed(rollback);}
                throw failure;
            }
            return protection;
        }
    }

    private static void install(Connection destination,Path file)throws SQLException,IOException {
        if(!Files.isRegularFile(file))throw new IOException("Recovery source missing");
        int rc=destination.unwrap(SQLiteConnection.class).getDatabase().restore("main",file.toString(),null);
        if(rc==5 || rc==6)throw new SQLException("SQLite file in use",DatabaseGate.BUSY);
        if(rc!=0)throw DB.newSQLException(rc,"SQLite restore");
    }

    static void verify(Connection c,int expected)throws SQLException,IOException {
        if(expected<1 || expected>Database.schemaVersion() || version(c)!=expected)
            throw new Invalid("Incompatible schema version "+expected);
        try(var reference=new JDBC4Connection("jdbc:sqlite::memory:",":memory:",new Properties())){
            Database.migrate(reference,expected);
            if(!schema(c).equals(schema(reference)))throw new Invalid("SQLite schema differs from the application schema");
        }
        try(var s=c.createStatement()){
            try(var r=s.executeQuery("PRAGMA integrity_check")){
                if(!r.next() || !"ok".equals(r.getString(1)) || r.next())throw new Invalid("SQLite integrity check failed");
            }
            try(var r=s.executeQuery("PRAGMA foreign_key_check")){
                if(r.next())throw new Invalid("SQLite foreign key check failed");
            }
        }
    }

    static int version(Connection c)throws SQLException {
        try(var s=c.createStatement();var r=s.executeQuery("PRAGMA user_version")){r.next();return r.getInt(1);}
    }
    private static List<SchemaObject> schema(Connection c)throws SQLException {
        var rows=new ArrayList<SchemaObject>();
        try(var s=c.createStatement();var r=s.executeQuery("""
                SELECT type,name,tbl_name,sql FROM sqlite_schema WHERE substr(name,1,7)<>'sqlite_' ORDER BY type,name
                """)){
            while(r.next())rows.add(new SchemaObject(r.getString(1),r.getString(2),r.getString(3),r.getString(4)));
        }
        return rows;
    }

    private static Connection open(Path path,boolean readOnly)throws SQLException {
        var config=new org.sqlite.SQLiteConfig();
        config.setReadOnly(readOnly);
        config.enforceForeignKeys(true);
        config.setBusyTimeout(5000);
        return new JDBC4Connection("jdbc:sqlite:"+path,path.toString(),config.toProperties());
    }

    static Integer verifySnapshotMetadata(Path source, String hash) throws IOException {
        var metadata = readMetadata(source, hash, Files.size(source));
        return metadata == null ? null : metadata.schema();
    }

    private static Metadata readMetadata(Path source,String hash,long bytes)throws IOException{
        Path file=metadata(source);
        if(!Files.exists(file,LinkOption.NOFOLLOW_LINKS))return null;
        if(!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)||Files.size(file)>4096)throw new Invalid("Invalid backup metadata");
        try{
            var m=JSON.fromJson(Files.readString(file,StandardCharsets.UTF_8),Metadata.class);
            if(m==null || m.bytes()!=bytes || !hash.equalsIgnoreCase(m.sha256()))throw new Invalid("SHA-256 or size mismatch");
            Instant.parse(m.time());
            return m;
        }catch(RuntimeException invalid){throw new Invalid("Invalid backup metadata",invalid);}
    }
    private static Path metadata(Path file){return file.resolveSibling(file.getFileName()+".json");}
    static void header(Path file)throws IOException {
        try(var input=Files.newInputStream(file)){
            if(!Arrays.equals(HEADER,input.readNBytes(HEADER.length)))throw new Invalid("File is not a SQLite database");
        }
    }
    static String sha(Path file)throws IOException {
        MessageDigest digest;
        try{digest=MessageDigest.getInstance("SHA-256");}
        catch(NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
        try(var input=Files.newInputStream(file)){
            byte[] block=new byte[64*1024];
            for(int n;(n=input.read(block))!=-1;)digest.update(block,0,n);
        }
        return HexFormat.of().formatHex(digest.digest());
    }
    static boolean sidecars(Path file){
        return List.of("-wal","-shm","-journal").stream().anyMatch(s->Files.exists(file.resolveSibling(file.getFileName()+s)));
    }
    private static void cleanup(Path file){
        for(String suffix:List.of("-wal","-shm","-journal","")){
            delete(file.resolveSibling(file.getFileName()+suffix));
        }
        delete(file.getParent());
    }
    private static void delete(Path file){
        try{Files.deleteIfExists(file);}
        catch(IOException failure){LOG.log(Level.WARNING,"Unable to remove archive staging output",failure);}
    }
    public static void write(FileChannel file,String text)throws IOException {
        var bytes=ByteBuffer.wrap(text.getBytes(StandardCharsets.UTF_8));
        while(bytes.hasRemaining())file.write(bytes);
    }
}
