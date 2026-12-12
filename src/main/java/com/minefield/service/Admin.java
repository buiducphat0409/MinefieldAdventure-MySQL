package com.minefield.service;

import com.minefield.adventure.AdventureEngine;
import com.minefield.dao.EconomyDao.Item;
import com.minefield.dao.GameDao.Entry;
import com.minefield.dao.ProgressionDao.Achievement;
import com.minefield.engine.GameMode;
import com.minefield.engine.GameRun;
import com.minefield.engine.PlayerLevel;
import com.minefield.service.Analytics.*;
import java.time.LocalDate;
import java.util.List;

/** Kiểu dữ liệu quản trị bất biến. Thông tin xác thực chỉ thuộc AccountService. */
public final class Admin {
    private Admin() {}

    public enum AccountState { ALL, ACTIVE, LOCKED }
    public enum UserSort { LOGIN, RECENT, XP, REGISTERED }
    public enum Moderation { ALL, ELIGIBLE, GAMEPLAY, EXCLUDED }
    public enum Action { USER_LOCK, USER_UNLOCK, USER_CREATE, USER_PROFILE_EDIT, USER_PASSWORD_RESET,
        USER_BALANCE_ADJUST, USER_INVENTORY_ADJUST, RESULT_EXCLUDE, RESULT_RESTORE,
        CHAPTER_EDIT, LEVEL_DRAFT, LEVEL_VALIDATE, LEVEL_PUBLISH, LEVEL_CREATE, LEVEL_COPY, LEVEL_ENABLE, LEVEL_DISABLE,
        ITEM_EDIT, ACHIEVEMENT_EDIT, MISSION_EDIT, CSV_EXPORT, DATABASE_BACKUP, DATABASE_RESTORE }
    public enum Outcome { COMMITTED, DENIED, FAILED }
    public record Range(LocalDate start,LocalDate end,Bucket bucket) {
        public Range {
            if (bucket==null || LocalDate.MAX.equals(end) || (start!=null && end!=null && start.isAfter(end)))
                throw new IllegalArgumentException("Invalid admin date range");
        }
        public static Range all() {return new Range(null,null,Bucket.DAY);}
    }
    public record UserFilter(String search,AccountState state,String role,UserSort sort,int page) {}
    public record ResultFilter(Long owner,GameMode mode,String difficulty,String search,Range range,
            Moderation moderation,int page) {}
    public record AuditFilter(String search,Long actor,Action action,Range range,int page) {}
    public record Actor(long id,String username,String displayName) {}
    public record User(long id,String username,String displayName,String role,long xp,long gold,boolean locked,
            String registered,String latest,String avatar) {
        public int level() {return PlayerLevel.from(xp).level();}
    }
    public record Player(User user,List<Item> inventory,List<Achievement> achievements,List<StageRecord> stages,
            List<Chapter> campaign) {}
    public record Registration(LocalDate date,long count) {}
    public record Economy(long issued,long circulating,long spent,long purchases,long itemsUsed) {}
    public record Dashboard(long players,long active,long locked,long registrations,Totals games,
            List<Registration> registrationSeries,List<Activity> activity,List<ModeTotals> modes,
            Economy economy,List<LedgerPoint> ledger,long achievements,long missions,
            long campaigns,List<Chapter> chapters) {}
    public record Result(String id,long owner,String username,String displayName,boolean locked,Entry entry,
            String stamp,String dailyDay,Integer stars,Integer moves,String gameplayReason,
            String inheritedReason,Long decision,String adminReason,boolean replayable) {
        public boolean canExclude() {return entry.status().equals("WON") && gameplayReason==null
                && inheritedReason==null && decision==null;}
    }
    public record Replay(String displayName,GameRun.Archive board,AdventureEngine.Archive adventure) {}
    public record Audit(long id,long actor,String admin, String action,String target,String subject,
            String reason,String before,String after,String time,String outcome) {}
}
