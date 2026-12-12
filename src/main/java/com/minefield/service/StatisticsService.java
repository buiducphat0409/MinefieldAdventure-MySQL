package com.minefield.service;

import com.minefield.dao.StatisticsDao;
import com.minefield.dao.StatisticsDao.Proof;
import com.minefield.dao.GameDao;
import com.minefield.engine.BoardConfig;
import com.minefield.engine.GameMode;
import com.minefield.engine.modes.Challenges;
import com.minefield.service.Analytics.*;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;

/** Báo cáo cá nhân theo phiên xác thực và múi giờ của thử thách ngày. */
public final class StatisticsService {
    public static final int PAGE_SIZE=20;
    static final Set<String> DIFFICULTIES=Set.of("BEGINNER","INTERMEDIATE","EXPERT","MASTER");
    private final AccountService accounts;
    private final Clock clock;
    private final NoGuessProof noGuessProof;

    @FunctionalInterface
    interface NoGuessProof {
        Challenges.Verdict prove(BoardConfig board, int first, long deadline, BooleanSupplier cancel);
    }

    StatisticsService(AccountService accounts,Clock clock) {
        this(accounts, clock, Challenges::prove);
    }

    StatisticsService(AccountService accounts, Clock clock, NoGuessProof noGuessProof) {
        this.accounts=accounts;
        this.clock=clock.withZone(Challenges.ZONE);
        this.noGuessProof=noGuessProof;
    }

    public LocalDate today() { return LocalDate.now(clock); }

    public Dashboard dashboard(AccountService.Session session,Filter filter) throws SQLException {
        verifyNoGuess(session,false,null);
        return accounts.playerTransaction(session,false,(c,owner)->StatisticsDao.dashboard(c,owner,filter,today()));
    }

    public Page<GameRecord> records(AccountService.Session session,GameMode mode,int page) throws SQLException {
        return records(session,mode,page,false);
    }

    public Page<GameRecord> records(AccountService.Session session,GameMode mode,int page,boolean includeUnofficial)
            throws SQLException {
        if (page<0 || (mode!=GameMode.CLASSIC && mode!=GameMode.NO_GUESS && mode!=GameMode.TIME_ATTACK
                && mode!=GameMode.DAILY)) throw new IllegalArgumentException("Invalid records group");
        if (mode==GameMode.NO_GUESS) verifyNoGuess(session,false,null);
        return accounts.playerTransaction(session,false,(c,owner)->Page.of(
                StatisticsDao.personal(c,owner,mode,PAGE_SIZE+1,(long)page*PAGE_SIZE,includeUnofficial),PAGE_SIZE));
    }

    public java.util.List<StageRecord> stages(AccountService.Session session) throws SQLException {
        return accounts.playerTransaction(session,false,StatisticsDao::stages);
    }

    public GameDao.Entry detail(AccountService.Session session,String id) throws SQLException {
        var entry=accounts.playerTransaction(session,false,(c,owner)->GameDao.detail(c,owner,id));
        if (!"NO_GUESS_UNVERIFIED".equals(entry.reason())) return entry;
        verifyNoGuess(session,false,entry.difficulty());
        return accounts.playerTransaction(session,false,(c,owner)->GameDao.detail(c,owner,id));
    }

    /** Chạy solver ngoài khóa ghi. Chỉ lưu dấu xác thực cho UUID còn chờ kiểm chứng. */
    void verifyNoGuess(AccountService.Session session,boolean allPlayers,String difficulty) throws SQLException {
        verifyNoGuess(session,allPlayers,null,difficulty,false);
    }

    void verifyNoGuessAsAdmin(AccountService.Session session,Long target,String difficulty)throws SQLException {
        verifyNoGuess(session,target==null,target,difficulty,true);
    }

    private void verifyNoGuess(AccountService.Session session,boolean allPlayers,Long target,String difficulty,
            boolean adminOnly)throws SQLException {
        String after="";
        while (!Thread.currentThread().isInterrupted()) {
            String cursor=after;
            AccountService.AccountWork<java.util.List<StatisticsDao.Candidate>> read=(c,owner)->
                    StatisticsDao.pending(c,allPlayers?null:target==null?owner:target,difficulty,cursor);
            var batch=adminOnly?accounts.adminTransaction(session,false,read):accounts.playerTransaction(session,false,read);
            if (batch.isEmpty()) return;
            after=batch.get(batch.size()-1).id();
            var proofs=new ArrayList<Proof>();
            for (var candidate:batch) {
                if (Thread.currentThread().isInterrupted()) throw new CancellationException();
                long deadline=System.nanoTime()+3_000_000_000L;
                var verdict=noGuessProof.prove(candidate.board(),candidate.first(),deadline,Thread.currentThread()::isInterrupted);
                if (verdict != Challenges.Verdict.INCONCLUSIVE)
                    proofs.add(new Proof(candidate.id(),verdict == Challenges.Verdict.VERIFIED));
            }
            if (!proofs.isEmpty()) {
                if (Thread.currentThread().isInterrupted()) throw new CancellationException();
                AccountService.AccountWork<Void> save=(c,owner)->{StatisticsDao.saveProofs(c,proofs);return null;};
                if(adminOnly)accounts.adminTransaction(session,true,save);
                else accounts.playerTransaction(session,true,save);
            }
        }
        throw new CancellationException();
    }
}
