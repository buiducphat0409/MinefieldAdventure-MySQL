package com.minefield.database;

import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import static java.nio.file.StandardOpenOption.*;

/** Mỗi file SQLite có một cổng trong JVM và khóa chia sẻ giữa các tiến trình. */
final class DatabaseGate {
    static final String BUSY="MINEFIELD_BUSY";
    private static final Map<Path,WeakReference<DatabaseGate>> GATES=new WeakHashMap<>();
    private final Path file;
    private final ReentrantLock initialization = new ReentrantLock();
    private FileChannel channel;
    private FileLock shared;
    private int connections,processes;
    private Thread maintenance;
    private volatile long generation;

    private DatabaseGate(Path file){this.file=file;}
    static synchronized DatabaseGate forFile(Path file){
        var ref=GATES.get(file);
        var gate=ref==null?null:ref.get();
        if(gate==null){
            GATES.remove(file);
            gate=new DatabaseGate(file);
            GATES.put(file,new WeakReference<>(gate));
        }
        return gate;
    }
    long generation(){return generation;}

    /** Bảo vệ cả mở tệp lần đầu trên Windows, trước khi SQLite có thể lấy khóa SQL. */
    <T> T initialize(Database.Maintenance<T> work) throws IOException, SQLException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        try {
            if (!initialization.tryLock(5, TimeUnit.SECONDS)) throw busy();
            try {
                acquire(false);
                try (var admission = awaitInitialization(deadline)) {
                    return work.run();
                } finally {
                    release(false);
                }
            } finally {
                initialization.unlock();
            }
        } catch (InterruptedException stop) {
            Thread.currentThread().interrupt();
            var failure = busy();
            failure.initCause(stop);
            throw failure;
        }
    }

    private FileLock awaitInitialization(long deadline) throws IOException, SQLException, InterruptedException {
        // Byte 2 tuần tự hóa startup giữa các JVM. Lease giữ kênh mở và chặn maintenance.
        FileLock lock;
        while ((lock = channel.tryLock(2, 1, false)) == null) {
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0) throw busy();
            TimeUnit.NANOSECONDS.sleep(Math.min(remaining, TimeUnit.MILLISECONDS.toNanos(20)));
        }
        return lock;
    }

    synchronized void revoke(){
        if(maintenance!=Thread.currentThread())throw new IllegalStateException("Maintenance required");
        generation++;
    }
    synchronized void acquire(boolean process)throws SQLException {
        Thread thread=Thread.currentThread();
        if(maintenance!=null && maintenance!=thread)throw busy();
        try{
            if(maintenance==null && shared==null){
                ensureChannel();
                shared=channel.tryLock(0,1,true);
                if(shared==null)throw busy();
            }
            if(process)processes++;else connections++;
        }catch(IOException | SQLException failure){
            try{closeIdle();}catch(IOException cleanup){failure.addSuppressed(cleanup);}
            if(failure instanceof SQLException sql)throw sql;
            throw new SQLException("Cannot acquire database lease",failure);
        }
    }
    synchronized void release(boolean process)throws SQLException {
        if(process)processes--;else connections--;
        notifyAll();
        try{closeIdle();}catch(IOException failure){throw new SQLException("Cannot release database lease",failure);}
    }

    <T> T exclusive(Database.Maintenance<T> work)throws SQLException,IOException {
        synchronized(this){
            if(maintenance!=null)throw busy();
            maintenance=Thread.currentThread();
        }
        FileLock admission=null,exclusive=null;
        try{
            synchronized(this){
                long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(6);
                while(connections!=0){
                    long remaining=until-System.nanoTime();
                    if(remaining<=0)throw busy();
                    try{TimeUnit.NANOSECONDS.timedWait(this,remaining);}
                    catch(InterruptedException stop){Thread.currentThread().interrupt();throw busy();}
                }
                ensureChannel();
                admission=channel.tryLock(1,1,false);
                if(admission==null)throw busy();
                if(shared!=null){shared.close();shared=null;}
                exclusive=channel.tryLock(0,1,false);
                if(exclusive==null)throw busy();
            }
            return work.run();
        }finally{
            synchronized(this){
                try{
                    if(exclusive!=null)exclusive.close();
                    if(processes!=0 && shared==null){
                        shared=channel.tryLock(0,1,true);
                        if(shared==null)throw busy();
                    }
                }finally{
                    try{if(admission!=null)admission.close();}
                    finally{maintenance=null;notifyAll();closeIdle();}
                }
            }
        }
    }
    synchronized boolean owner(){return maintenance==Thread.currentThread();}

    private void ensureChannel()throws IOException {
        if(channel==null)channel=FileChannel.open(file.resolveSibling(file.getFileName()+".lck"),CREATE,READ,WRITE);
    }
    private void closeIdle()throws IOException {
        if(maintenance!=null || connections!=0 || processes!=0)return;
        if(shared!=null){shared.close();shared=null;}
        if(channel!=null){channel.close();channel=null;}
    }
    private static SQLException busy(){return new SQLException("Database is in use or already in maintenance",BUSY);}
}
