package com.minefield.service;

import com.minefield.adventure.Campaign;
import com.minefield.dao.EconomyDao;
import com.minefield.dao.EconomyDao.Entry;
import com.minefield.dao.EconomyDao.Item;
import com.minefield.dao.EconomyDao.Kind;
import com.minefield.dao.EconomyDao.Purchase;
import com.minefield.dao.ProgressionDao.Achievement;
import com.minefield.engine.Board;
import com.minefield.engine.GameRun;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** Cửa hàng và sổ Gold của tài khoản đang hoạt động. */
public final class ShopService {
    public static final int MAX_QUANTITY = 99;
    public static final int PAGE_SIZE = 25;

    public record Overview(long gold, List<Item> items, List<Achievement> unlocked) {
        public Overview(long gold, List<Item> items) { this(gold, items, List.of()); }
    }
    public record Ledger(long gold, List<Entry> entries, boolean hasNext) {}

    private final AccountService accounts;

    ShopService(AccountService accounts) { this.accounts = accounts; }

    public long balance(AccountService.Session session) throws SQLException {
        return accounts.playerTransaction(session,false,EconomyDao::balance);
    }

    public Overview overview(AccountService.Session session) throws SQLException {
        return accounts.playerTransaction(session,false,(c,owner)->overview(c,owner));
    }

    static Overview overview(Connection c, long owner) throws SQLException {
        return new Overview(EconomyDao.balance(c,owner),EconomyDao.items(c,owner));
    }

    /** UUID cùng nội dung có thể gửi lại. UUID đã dùng với nội dung khác bị từ chối. */
    public Overview buy(AccountService.Session session, Purchase request) throws SQLException {
        return accounts.confirmedPlayerWrite(session,request==null?"":String.valueOf(request.id()),(c,owner)->{
            if (request==null || request.id()==null || request.code()==null || request.quantity()<1
                    || request.quantity()>MAX_QUANTITY || request.unitPrice()<0)
                throw reject("shop.invalid");
            var prior = EconomyDao.previous(c,owner,request.id());
            if (prior!=null) {
                if (!prior.equals(request)) throw reject("shop.duplicate");
                return overview(c,owner);
            }
            EconomyDao.lockCatalogItem(c, request.code());
            var catalog = EconomyDao.items(c,owner);
            var item = catalog.stream().filter(i->i.code().equals(request.code()) && i.active()).findFirst()
                    .orElseThrow(()->reject("shop.unavailable"));
            if (item.price()!=request.unitPrice()) throw reject("shop.changed");
            if (item.kind()!=Kind.CONSUMABLE && (item.owned()>0 || request.quantity()!=1))
                throw reject("shop.decorLimit");
            long cost;
            try { cost = request.cost(); }
            catch (ArithmeticException overflow) { throw reject("shop.invalid"); }
            if (!EconomyDao.debit(c,owner,cost)) throw reject("shop.insufficient");
            if (!EconomyDao.recordPurchase(c,owner,request)) throw reject("shop.duplicate");
            var unlocked = accounts.progression().economyChanged(c,owner);
            return new Overview(EconomyDao.balance(c,owner), EconomyDao.items(c,owner), unlocked);
        },(c,owner,result)->request.equals(EconomyDao.previous(c,owner,request.id())));
    }

    /** Chọn một trang trí đã sở hữu theo vị trí OUTFIT hoặc THEME. */
    public Overview equip(AccountService.Session session,String code,boolean equip) throws SQLException {
        return accounts.playerTransaction(session,true,(c,owner)->{
            var item=EconomyDao.items(c,owner).stream()
                    .filter(i->i.code().equals(code) && i.owned()>0 && i.kind()!=Kind.CONSUMABLE)
                    .findFirst().orElseThrow(()->reject("shop.equipDenied"));
            if (item.equipped()==equip) return overview(c,owner);
            EconomyDao.equipment(c,owner,item,equip);
            var unlocked = accounts.progression().economyChanged(c,owner);
            return new Overview(EconomyDao.balance(c,owner), EconomyDao.items(c,owner), unlocked);
        });
    }

    public Ledger history(AccountService.Session session, int page) throws SQLException {
        if (page<0) throw new IllegalArgumentException("Negative page");
        return accounts.playerTransaction(session,false,(c,owner)->{
            var entries = EconomyDao.history(c,owner,PAGE_SIZE+1,(long)page*PAGE_SIZE);
            return new Ledger(EconomyDao.balance(c,owner), entries.stream().limit(PAGE_SIZE).toList(),
                    entries.size()>PAGE_SIZE);
        });
    }

    private static AccountService.Rejected reject(String key) { return new AccountService.Rejected(key); }

    static boolean halfReward(GameRun.Archive archive) {
        return switch (archive.header().mode()) {
            case CLASSIC, NO_GUESS -> "HELP".equals(archive.rankReason());
            case DAILY -> "HELP".equals(archive.rankReason()) || "DAILY_PRACTICE".equals(archive.rankReason());
            case CUSTOM, TRAINING -> {
                if (!"PRACTICE".equals(archive.rankReason())) yield false;
                boolean hint=false;
                for (var move:archive.moves()) {
                    if (move.kind()==GameRun.Command.UNDO || move.kind()==GameRun.Command.REDO) yield false;
                    if (move.kind()==GameRun.Command.HINT) hint=true;
                }
                yield hint;
            }
            default -> false;
        };
    }

    /** Hệ thống chỉ trao Gold khi bản ghi thắng thật và nguồn thưởng khớp điều kiện của phiên. */
    static long boardVictory(Connection c, long owner, GameRun.Archive archive, java.time.LocalDate today,
            boolean paidAuto) throws SQLException {
        boolean half = halfReward(archive);
        if (archive.current().state() != Board.State.WON || (archive.rankReason() != null && !half)) {
            return 0;
        }
        var header=archive.header();
        long gold=switch (header.mode()) {
            case CLASSIC, CUSTOM, TRAINING -> 60;
            case NO_GUESS, TIME_ATTACK -> 80;
            case DAILY -> 120;
            default -> 0;
        };
        if (paidAuto) gold /= 10;
        else if (half) gold /= 2;
        if (gold == 0 || !EconomyDao.eligibleVictory(c, owner, header.id(), half)) {
            return 0;
        }
        GameRun.restore(archive);
        // Dù có nhiều phiên luyện cùng ngày, chỉ phiên thắng đầu tiên ghi được biên nhận luyện.
        String event=switch (header.mode()) {
            case DAILY -> (half?"daily-practice:":"daily:")+header.day();
            case CUSTOM, TRAINING -> "practice:"+header.mode().name()+":"+today;
            default -> "win:"+header.mode().name()+":"+header.id();
        };
        return EconomyDao.grant(c,owner,event,gold,0) ? gold : 0;
    }

    static long adventureVictory(Connection c, long owner, Campaign.Completion result) throws SQLException {
        long gold=(result.firstWin()?80:0)+20L*result.gainedStars();
        if (gold>0 && EconomyDao.eligibleVictory(c,owner,result.sessionId()))
            return EconomyDao.grant(c,owner,"adventure:"+result.slot()+":"+result.sessionId(),gold,0) ? gold : 0;
        return 0;
    }
}
