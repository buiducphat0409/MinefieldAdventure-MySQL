package com.minefield.service;

import com.minefield.dao.AdminDao;
import com.minefield.dao.GameDao;
import com.minefield.database.Database;
import com.minefield.database.DatabaseArchive;
import com.minefield.database.DatabaseArchive.Snapshot;
import com.minefield.service.Admin.*;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import static java.nio.file.StandardOpenOption.*;

/** Xác thực trước I/O và trước khôi phục, điều phối audit SQLite và nhật ký bảo trì độc lập. */
public final class BackupRestoreService {
    private final AccountService accounts;
    private final Database database;
    private final DatabaseArchive archive;

    BackupRestoreService(AccountService accounts){
        this.accounts=accounts;
        database=accounts.database();
        archive=new DatabaseArchive(database);
    }

    public Snapshot backup(AccountService.Session session,Path directory)throws SQLException,IOException {
        var actor=accounts.adminTransaction(session,false,AdminDao::actor);
        String event=UUID.randomUUID().toString();
        try{
            var result=archive.backup(directory);
            accounts.adminTransaction(session,true,(c,id)->{
                if(id!=actor.id())throw AdminService.rejected("err.session");
                AdminDao.audit(c,id,Action.DATABASE_BACKUP,"DATABASE:BACKUP",event,"SQLite backup",Map.of(),info(result));
                return null;
            });
            return result;
        }catch(IOException | SQLException | RuntimeException failure){
            recordFailure(event,actor,Action.DATABASE_BACKUP,null,failure);
            throw failure;
        }
    }

    public Snapshot inspect(AccountService.Session session,Path selected)throws SQLException,IOException {
        accounts.adminTransaction(session,false,AdminDao::actor);
        try(var source=archive.stage(selected)){return source.snapshot();}
    }

    /** Trả bản sao bảo vệ hiện trạng. Cả phiên của người thực hiện và phiên mở trước đó đều hết hiệu lực. */
    public Snapshot restore(AccountService.Session session,Snapshot selected,String reason)throws SQLException,IOException {
        var actor=accounts.adminTransaction(session,false,AdminDao::actor);
        String why=AdminService.reason(reason);
        if(selected==null || selected.path()==null)throw AdminService.rejected("admin.badBackup");
        String event=UUID.randomUUID().toString();
        try(var incoming=archive.stage(selected.path())){
            if(!selected.equals(incoming.snapshot()))throw AdminService.rejected("admin.backupChanged");
            return database.maintenance(()->{
                var acting=accounts.adminTransaction(session,false,AdminDao::actor);
                if(!acting.equals(actor))throw AdminService.rejected("err.session");
                return archive.restore(incoming,protection->journal(event,actor,Action.DATABASE_RESTORE,"PREPARED",
                        info(selected),info(protection)),(c,protection)->{
                    // Cùng tên Admin có thể có ID khác sau khôi phục. Nhật ký độc lập luôn giữ actor gốc.
                    try(var q=GameDao.query(c,"SELECT id FROM users WHERE username=? AND role='ADMIN'",actor.username());
                            var rows=q.executeQuery()){
                        if(rows.next())AdminDao.audit(c,rows.getLong(1),Action.DATABASE_RESTORE,"DATABASE:RESTORE",event,
                                why,info(protection),info(selected));
                    }
                    journal(event,actor,Action.DATABASE_RESTORE,Outcome.COMMITTED.name(),info(selected),info(protection));
                });
            });
        }catch(IOException | SQLException | RuntimeException failure){
            recordFailure(event,actor,Action.DATABASE_RESTORE,selected,failure);
            if(failure instanceof SQLException sql && Database.busy(sql))throw AdminService.rejected("admin.dbBusy");
            throw failure;
        }
    }

    private void recordFailure(String event,Actor actor,Action action,Snapshot selected,Exception failure){
        String result=failure instanceof AccountService.Rejected || failure instanceof DatabaseArchive.Invalid
                || failure instanceof SQLException sql && Database.busy(sql)?Outcome.DENIED.name():Outcome.FAILED.name();
        try{journal(event,actor,action,result,selected==null?Map.of():info(selected),
                Map.of("recoveryCheck",failure.getSuppressed().length>0));}
        catch(IOException logFailure){failure.addSuppressed(logFailure);}
    }
    private void journal(String event,Actor actor,Action action,String result,Map<String,?> candidate,Map<String,?> details)
            throws IOException {
        var data=Map.of("event",event,"admin",actor.username(),"adminId",actor.id(),"action",action.name(),
                "result",result,"time",Instant.now().toString(),"source",candidate,"details",details);
        synchronized(BackupRestoreService.class){
            Path path=database.path().resolveSibling("maintenance-events.jsonl");
            try(var file=FileChannel.open(path,CREATE,WRITE);var lock=file.lock()){
                file.position(file.size());
                DatabaseArchive.write(file,GameDao.JSON.toJson(data)+"\n");
                file.force(true);
            }
        }
    }
    private static Map<String,?> info(Snapshot file){
        return Map.of("name",file.path().getFileName().toString(),"schema",file.schema(),"bytes",file.bytes(),
                "sha256",file.sha256(),"time",file.time().toString());
    }
}
