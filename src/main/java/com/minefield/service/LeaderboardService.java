package com.minefield.service;

import com.minefield.dao.LeaderboardDao;
import com.minefield.engine.GameMode;
import com.minefield.service.Analytics.Ranking;
import com.minefield.service.Analytics.RankingPage;
import java.sql.SQLException;

/** Quyền truy cập bảng xếp hạng cục bộ và kiểm tra nhóm có thể so sánh. */
public final class LeaderboardService {
    private final AccountService accounts;

    LeaderboardService(AccountService accounts) { this.accounts=accounts; }

    public RankingPage list(AccountService.Session session,Ranking filter) throws SQLException {
        validate(filter);
        if (filter.mode()==GameMode.NO_GUESS)
            accounts.statistics().verifyNoGuess(session,true,filter.difficulty());
        return accounts.playerTransaction(session,false,(c,owner)->LeaderboardDao.rank(c,owner,filter,StatisticsService.PAGE_SIZE,true));
    }

    RankingPage adminList(AccountService.Session session,Ranking filter)throws SQLException {
        accounts.adminTransaction(session,false,(c,actor)->{validate(filter);return null;});
        if (filter.mode()==GameMode.NO_GUESS)
            accounts.statistics().verifyNoGuessAsAdmin(session,null,filter.difficulty());
        return accounts.adminTransaction(session,false,(c,owner)->LeaderboardDao.rank(c,owner,filter,StatisticsService.PAGE_SIZE));
    }

    static void validate(Ranking filter) {
        if (filter.mode()==null || filter.search()==null || filter.page()<0)
            throw new IllegalArgumentException("Invalid ranking filter");
        switch (filter.mode()) {
            case CLASSIC, NO_GUESS, TIME_ATTACK -> {
                if (filter.difficulty()==null || !StatisticsService.DIFFICULTIES.contains(filter.difficulty()) || filter.day()!=null)
                    throw new IllegalArgumentException("Invalid ranking difficulty");
            }
            case DAILY -> {
                if (filter.day()==null || filter.difficulty()!=null)
                    throw new IllegalArgumentException("Invalid ranking date");
            }
            case ADVENTURE -> {
                if (filter.day()!=null || filter.difficulty()!=null)
                    throw new IllegalArgumentException("Invalid ranking group");
            }
            default -> throw new IllegalArgumentException("Unranked game mode");
        }
    }
}
