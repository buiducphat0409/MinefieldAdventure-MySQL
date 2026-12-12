package com.minefield.database;

import com.minefield.dao.GameDao;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class DatabaseArchiveTest {
    @TempDir Path temp;

    @Test void backsUpFreshDatabaseAndMigratesVerifiedV007Copy()throws Exception{
        var db=new Database(temp.resolve("fresh.db"));db.initialize();
        var archives=new DatabaseArchive(db);
        var backup=archives.backup(temp);
        assertEquals(Database.schemaVersion(),backup.schema());
        try(var staged=archives.stage(backup.path())){assertEquals(backup,staged.snapshot());}
        var legacy=new Database(temp.resolve("v007.db"));
        try(var c=legacy.open()){Database.migrate(c,7);}
        try(var staged=archives.stage(legacy.path())){
            assertEquals(7,staged.snapshot().schema());
            assertFalse(staged.snapshot().checksumVerified());
            db.maintenance(()->archives.restore(staged,protection->{},(c,protection)->{}));
        }
        assertEquals(7,scalar(legacy,"PRAGMA user_version"));
        assertEquals(Database.schemaVersion(),scalar(db,"PRAGMA user_version"));
    }

    @Test void failureAfterInstallRestoresProtectedSnapshotWhileOperationsAreStopped()throws Exception {
        var db=new Database(temp.resolve("recovery.db"));db.initialize();
        var archive=new DatabaseArchive(db);
        var before=archive.backup(temp);
        try(var c=db.open()){GameDao.update(c,"UPDATE shop_items SET price=777 WHERE item_code='shield'");}
        try(var incoming=archive.stage(before.path())){
            var executor=Executors.newSingleThreadExecutor();
            try{
                var failure=assertThrows(IOException.class,()->db.maintenance(()->archive.restore(incoming,
                        protection->assertTrue(Files.exists(protection.path())),(c,protection)->{
                    try(var q=c.createStatement();var r=q.executeQuery("SELECT price FROM shop_items WHERE item_code='shield'")){
                        assertTrue(r.next());assertNotEquals(777,r.getInt(1));
                    }
                    var refused=executor.submit(()->{
                        try(var unavailable=db.open()){return false;}
                        catch(SQLException blocked){return Database.busy(blocked);}
                    });
                    try{assertTrue(refused.get(2,TimeUnit.SECONDS));}
                    catch(InterruptedException stop){Thread.currentThread().interrupt();throw new IOException(stop);}
                    catch(ExecutionException|TimeoutException problem){throw new IOException(problem);}
                    throw new IOException("deliberate post-install verification failure");
                })));
                assertEquals("deliberate post-install verification failure",failure.getMessage());
                assertEquals(0,failure.getSuppressed().length);
            }finally{executor.shutdownNow();}
        }
        assertEquals(777,scalar(db,"SELECT price FROM shop_items WHERE item_code='shield'"));
        assertEquals(1,db.generation());
    }

    @Test void waitsForActiveConnectionAndRejectsAnotherPinnedProcess()throws Exception {
        var db=new Database(temp.resolve("shared.db"));db.initialize();
        var pool=Executors.newSingleThreadExecutor();
        var ready=new CountDownLatch(1);
        try{
            Future<Integer> restored;
            try(var lease=db.open()){
                restored=pool.submit(()->{
                    ready.countDown();
                    return db.maintenance(()->17);
                });
                assertTrue(ready.await(2,TimeUnit.SECONDS));
                assertThrows(TimeoutException.class,()->restored.get(200,TimeUnit.MILLISECONDS));
            }
            assertEquals(17,restored.get(3,TimeUnit.SECONDS));
        }finally{pool.shutdownNow();}
        Path signal=temp.resolve("ready"),stop=temp.resolve("stop");
        var child=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),
                "-cp",System.getProperty("java.class.path"),HoldLease.class.getName(),db.path().toString(),
                signal.toString(),stop.toString()).redirectErrorStream(true).start();
        try{
            long expires=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
            while(!Files.exists(signal)&&child.isAlive()&&System.nanoTime()<expires)Thread.sleep(30);
            assertTrue(Files.exists(signal));
            assertTrue(Database.busy(assertThrows(SQLException.class,()->db.maintenance(()->17))));
            assertEquals(Database.schemaVersion(),scalar(db,"PRAGMA user_version"));
        }finally{
            Files.writeString(stop,"stop");
            if(!child.waitFor(8,TimeUnit.SECONDS))child.destroyForcibly();
        }
        assertEquals(17,db.maintenance(()->17));
    }

    private static int scalar(Database db,String sql)throws Exception{
        try(var c=db.open();var q=c.createStatement();var r=q.executeQuery(sql)){assertTrue(r.next());return r.getInt(1);}
    }

    public static final class HoldLease {
        public static void main(String[] args)throws Exception{
            try(var pin=new Database(Path.of(args[0])).pin()){
                Files.writeString(Path.of(args[1]),"ready");
                long expires=System.nanoTime()+TimeUnit.SECONDS.toNanos(20);
                while(!Files.exists(Path.of(args[2]))&&System.nanoTime()<expires)Thread.sleep(50);
            }
        }
    }
}
