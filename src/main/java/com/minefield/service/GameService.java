package com.minefield.service;

import com.minefield.dao.GameDao;
import com.minefield.dao.AdventureDao;
import com.minefield.dao.CampaignDao;
import com.minefield.dao.EconomyDao;
import com.minefield.dao.ProgressionDao;
import com.minefield.dao.ProgressionDao.Achievement;
import com.minefield.dao.StatisticsDao;
import com.minefield.adventure.AdventureEngine.Item;
import com.minefield.adventure.AdventureEngine.ItemRequest;
import com.minefield.adventure.*;
import com.minefield.engine.*;
import com.minefield.engine.modes.Challenges;
import java.time.*;
import java.sql.*;
import java.util.List;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/**
 * Giao dịch phiên ván. Chỉ tài khoản còn hoạt động được đọc và ghi ván của
 * chính mình.
 */
public final class GameService {
    private final AccountService accounts;
    GameService(AccountService accounts) {
        this.accounts = accounts;
    }

    /** Ghi tuần tự theo revision. So tiền tố đã commit để phát hiện snapshot thuộc nhánh khác. */
    public final class AdventureWriter {
        private final AccountService.Session session;
        private final String id;
        private final AdventureLevel level;
        private final boolean campaign;
        public boolean campaign(){ return campaign; }
        private int revision;
        private List<AdventureEngine.Turn> committed;
        private volatile ProgressionService.Change progression;
        private AdventureWriter(AccountService.Session session,String id,AdventureEngine.Archive archive,int revision,boolean campaign) {
            this.session=session; this.id=id; this.level=archive.level(); this.revision=revision; this.campaign=campaign;
            committed=archive.turns();
        }
        public synchronized Campaign.Completion save(AdventureEngine.Archive archive) throws SQLException {
            var turns=archive.turns();
            if (!level.equals(archive.level()) || turns.size()<committed.size()
                    || !committed.equals(turns.subList(0,committed.size()))) throw new SQLException("Adventure journal diverged");
            if (turns.subList(committed.size(), turns.size()).stream().anyMatch(
                    turn -> turn.action()==AdventureEngine.Action.USE_ITEM || turn.itemUse()!=null))
                throw new SQLException("Item use must be committed with inventory");
            boolean victory=campaign && archive.snapshot().state()==Board.State.WON;
            AdventureEngine.Result won=null;
            try {
                if (accounts.isMySql() || victory) {
                    var verified=AdventureEngine.restore(archive);
                    if (victory) won=verified.result();
                }
            } catch (RuntimeException invalid) {
                throw new SQLException("Invalid Adventure archive","22000",invalid);
            }
            final var winningResult=won;
            var saved=accounts.confirmedPlayerWrite(session,id,(c,owner)->{
                boolean wasTerminal = ProgressionDao.terminal(c, owner, id);
                if (accounts.isMySql() && wasTerminal) {
                    var previous = AdventureDao.read(c, owner, id, false);
                    if (!previous.archive().equals(archive))
                        throw new SQLException("Stale Adventure revision", "40001");
                    return new AdventureSave(previous.revision(),
                            new AdventureFinish(CampaignDao.receipt(c, owner, id), null));
                }
                boolean played=archive.snapshot().state()==Board.State.WON || archive.snapshot().state()==Board.State.LOST;
                boolean firstResult=played && !wasTerminal;
                AdventureDao.write(c,owner,id,archive,revision,committed.size());
                AdventureFinish result = winningResult!=null ? finish(c,owner,winningResult,firstResult)
                        : firstResult ? new AdventureFinish(null,accounts.progression().noReward(c,owner)) : null;
                return new AdventureSave(revision + 1, result);
            },(c,owner,result)->{
                var stored=AdventureDao.read(c,owner,id,false);
                return stored.revision()==result.revision() && stored.archive().equals(archive);
            });
            revision=saved.revision();
            committed=turns;
            var receipt=saved.finish();
            if (receipt!=null && receipt.progression()!=null) progression=receipt.progression();
            return receipt==null ? null : receipt.completion();
        }
        private AdventureFinish finish(Connection c, long owner, AdventureEngine.Result won, boolean firstResult)
                throws SQLException {
            var completion = CampaignDao.finish(c, owner, id, level, won);
            long gold = firstResult ? ShopService.adventureVictory(c, owner, completion) : 0;
            return new AdventureFinish(completion,
                    accounts.progression().adventureResult(c,owner,completion,gold,firstResult));
        }

        public ProgressionService.Change progression() { return progression; }

        public long itemQuantity(Item item) throws SQLException {
            String code = item.code();
            return accounts.playerTransaction(session,false,(c,owner)->EconomyDao.quantity(c,owner,code));
        }

        /** Ảnh lượng sở hữu cho toàn bộ thanh vật phẩm Adventure. */
        public Map<Item,Long> itemQuantities() throws SQLException {
            return accounts.playerTransaction(session,false,(c,owner)->{
                var quantities=new EnumMap<Item,Long>(Item.class);
                for(var item:Item.values()) quantities.put(item,EconomyDao.quantity(c,owner,item.code()));
                return Map.copyOf(quantities);
            });
        }

        public synchronized ItemRequest itemRequest(Item item, UUID eventId, int cell) {
            return new ItemRequest(UUID.fromString(id), eventId, item, cell, revision);
        }

        /**
         * Phục hồi Engine độc lập từ archive đã commit rồi chạy thử lệnh. Chỉ trả Engine mới sau COMMIT.
         * Journal của giao diện phải đã lưu qua hàng đợi trước khi gửi yêu cầu.
         */
        public synchronized ItemUsed useItem(ItemRequest request, AdventureEngine.Archive current, long at)
                throws SQLException {
            if (!id.equals(request.sessionId().toString())) throw rejected("adv.item.stale");
            String code = request.item().code();
            var updated = accounts.confirmedPlayerWrite(session,request.eventId().toString(),(c,owner)->{
                var saved = AdventureDao.read(c,owner,id,false);
                var prior = EconomyDao.itemUsage(c,owner,id,request.eventId());
                var game = restoreAdventure(saved);
                if (prior!=null) {
                    if (!request.equals(prior.request()) || !saved.archive().turns().contains(prior.turn()))
                        throw rejected("adv.item.duplicate");
                    return new ItemCommit(new ItemUsed(game,EconomyDao.quantity(c,owner,code),null,List.of()),
                            saved.revision(),null);
                }
                if (saved.revision()!=revision || request.expectedRevision()!=revision
                        || !current.level().equals(level) || !current.turns().equals(saved.archive().turns()))
                    throw rejected("adv.item.stale");
                if (game.state()!=Board.State.PLAYING) throw rejected("adv.item.state");
                if (request.item()==Item.HEAL && game.hp()==level.hp()) throw rejected("adv.item.full");
                EconomyDao.lockCatalogItem(c,code);
                var effect=EconomyDao.itemEffect(c,request.item());
                var use = new AdventureEngine.ItemUse(request.eventId(), request.item(), request.cell(),
                        effect.revision()==1?null:effect);
                if (!game.useItem(use,at)) throw rejected("adv.item.invalid");
                if (!EconomyDao.consumeOne(c,owner,code)) throw rejected("adv.item.empty");
                var usage = new EconomyDao.ItemUsage(request,game.lastTurn());
                if (!EconomyDao.recordUsage(c,owner,id,code,usage)) throw rejected("adv.item.duplicate");
                AdventureDao.write(c,owner,id,game.archive(),revision,committed.size());
                var finish = campaign && game.state()==Board.State.WON ? finish(c,owner,game.result(),true) : null;
                var unlocked = finish == null ? accounts.progression().economyChanged(c,owner) : List.<Achievement>of();
                return new ItemCommit(new ItemUsed(game,EconomyDao.quantity(c,owner,code),
                        finish==null ? null : finish.completion(), unlocked), revision+1, finish);
            },(c,owner,result)->{
                var usage=EconomyDao.itemUsage(c,owner,id,request.eventId());
                var stored=AdventureDao.read(c,owner,id,false);
                return usage!=null && request.equals(usage.request()) && stored.revision()==result.revision()
                        && stored.archive().equals(result.result().game().archive());
            });
            revision=updated.revision();
            committed=updated.result().game().archive().turns();
            if (updated.finish()!=null) progression=updated.finish().progression();
            return updated.result();
        }

        public String id() { return id; }
    }


    private static AccountService.Rejected rejected(String key) { return new AccountService.Rejected(key); }

    private record AdventureSave(int revision, AdventureFinish finish) {}
    private record AdventureFinish(Campaign.Completion completion, ProgressionService.Change progression) {}
    private record ItemCommit(ItemUsed result, int revision, AdventureFinish finish) {}
    public record ItemUsed(AdventureEngine game, long owned, Campaign.Completion completion,
            List<Achievement> unlocked) {}
    public record AdventureOpened(AdventureEngine game, AdventureWriter writer) {}
    public List<Campaign.Progress> campaign(AccountService.Session session) throws SQLException {
        return accounts.playerTransaction(session,true,(c,owner)->{
            var route=CampaignDao.prepare(c,owner);
            return CampaignDao.list(c,owner,route);
        });
    }
    public AdventureOpened startAdventure(AccountService.Session session,AdventureLevel level) throws SQLException {
        return startAdventure(session,level,true);
    }

    public List<AdventureLevel> independentAdventure(AccountService.Session session) throws SQLException {
        return accounts.playerTransaction(session,false,(c,owner)->CampaignDao.independent(c));
    }

    public AdventureOpened startIndependentAdventure(AccountService.Session session,AdventureLevel level) throws SQLException {
        return startAdventure(session,level,false);
    }

    private AdventureOpened startAdventure(AccountService.Session session,AdventureLevel level,boolean campaign) throws SQLException {
        var run=new AdventureEngine(level);
        var archive=run.archive();
        var id=java.util.UUID.randomUUID().toString();
        accounts.confirmedPlayerWrite(session,id,(c,owner)->{
            if(campaign) {
                var route=CampaignDao.prepare(c,owner);
                if(route.stream().noneMatch(s->s.level().equals(level))) throw new SQLException("Unknown campaign layout");
            } else if (!CampaignDao.isIndependentActive(c,level)) throw rejected("adv.independentUnavailable");
            AdventureDao.write(c,owner,id,archive,0,0);
            if(campaign) CampaignDao.begin(c,owner,id,level);
            return null;
        },(c,owner,unused)->{
            var stored=AdventureDao.read(c,owner,id,false);
            return stored.revision()==1 && stored.campaign()==campaign && stored.archive().equals(archive);
        });
        return new AdventureOpened(run,new AdventureWriter(session,id,archive,1,campaign));
    }
    public AdventureOpened loadAdventure(AccountService.Session session,String id) throws SQLException {
        var data=accounts.playerTransaction(session,true,(c,owner)->{
            var loaded=AdventureDao.read(c,owner,id,true);
            if(loaded.linked()){
                CampaignDao.prepare(c,owner);
                CampaignDao.requireUnlocked(c,owner,loaded.archive().level());
            }
            return loaded;
        });
        var game=restoreAdventure(data);
        return new AdventureOpened(game,new AdventureWriter(session,id,data.archive(),data.revision(),data.campaign()));
    }
    public AdventureEngine.Archive replayAdventure(AccountService.Session session,String id) throws SQLException {
        var data=accounts.playerTransaction(session,false,(c,owner)->AdventureDao.read(c,owner,id,false));
        restoreAdventure(data);
        return data.archive();
    }
    private static AdventureEngine restoreAdventure(AdventureDao.Loaded data) throws SQLException {
        try { return AdventureEngine.restore(data.archive()); }
        catch(RuntimeException ex) { throw new SQLException("Invalid Adventure replay",ex); }
    }
    public void discardAdventure(AccountService.Session session,String id) throws SQLException {
        accounts.playerTransaction(session,true,(c,owner)->{
            var data=AdventureDao.read(c,owner,id,true);
            var run=restoreAdventure(data);
            run.act(AdventureEngine.Action.ABANDON,null,run.elapsed());
            AdventureDao.write(c,owner,id,run.archive(),data.revision(),data.archive().turns().size());
            return null;
        });
    }

    /** Writer của bàn cổ điển, chỉ tăng revision sau commit. */
    public final class Writer {
        private final AccountService.Session session;
        private final String id;
        private int revision, written;
        private volatile ProgressionService.Change progression;
        private volatile GameDao.Entry result;
        private Writer(AccountService.Session session, String id, int revision, int written) {
            this.session = session;
            this.id = id;
            this.revision = revision;
            this.written = written;
        }

        /** Mở tự giải một lần cho ván Daily đang chơi, với biên nhận để xác minh commit bị mất phản hồi. */
        public void enableDailyAutoSolve() throws SQLException {
            accounts.confirmedPlayerWrite(session,id,(c,owner)->{
                try(var q=GameDao.query(c,"SELECT 1 FROM game_sessions WHERE id=? AND user_id=? "
                        +"AND mode='DAILY' AND status='PLAYING'",id,owner);var rows=q.executeQuery()){
                    if(!rows.next()) throw new AccountService.Rejected("daily.autoUnavailable");
                }
                if(!EconomyDao.chargeDailyAuto(c,owner,id)) throw new AccountService.Rejected("daily.autoInsufficient");
                return true;
            },(c,owner,unused)->EconomyDao.dailyAutoPaid(c,owner,id));
        }

        public static int dailyAutoCost() { return EconomyDao.DAILY_AUTO_COST; }
        public synchronized ProgressionService.Change save(GameRun.Archive a) throws SQLException {
            if (!id.equals(a.header().id()) || a.moves().size() < written)
                throw new SQLException("Invalid revision");
            if (accounts.isMySql()) {
                // Dùng cùng phép kiểm như Load, trước khi giữ khóa owner hoặc thay slot hợp lệ.
                try { GameRun.restore(a); }
                catch (RuntimeException invalid) { throw new SQLException("Invalid game archive","22000",invalid); }
            }
            var saved = accounts.confirmedPlayerWrite(session, id, (c, owner) -> {
                boolean terminal = GameDao.terminal(a.current().state());
                boolean wasTerminal = terminal && ProgressionDao.terminal(c, owner, id);
                if (wasTerminal && accounts.isMySql()) {
                    var previous = GameDao.read(c, owner, id, false);
                    if (!previous.archive().equals(a)) throw new SQLException("Stale game revision", "40001");
                    return new BoardSave(previous.revision(), null, GameDao.detail(c, owner, id));
                }
                boolean firstResult = terminal && !wasTerminal;
                boolean paidAuto = firstResult && a.current().state()==Board.State.WON
                        && a.header().mode()==GameMode.DAILY && EconomyDao.dailyAutoPaid(c,owner,id);
                if(paidAuto && a.rankReason()==null)
                    throw new AccountService.Rejected("daily.autoUnavailable");
                int next = GameDao.write(c, owner, a, revision, written, !a.header().mode().timedCompetition(), false);
                long gold = firstResult ? ShopService.boardVictory(c, owner, a, accounts.statistics().today(), paidAuto) : 0;
                var change = accounts.progression().boardResult(c, owner, a, gold, firstResult, paidAuto);
                return new BoardSave(next, change, terminal ? GameDao.detail(c, owner, id) : null);
            },(c,owner,result)->{
                var stored=GameDao.read(c,owner,id,false);
                return stored.revision()==result.revision() && stored.archive().equals(a);
            });
            revision = saved.revision();
            written = a.moves().size();
            if (saved.progression()!=null) progression=saved.progression();
            result = saved.result();
            return saved.progression();
        }
        public ProgressionService.Change progression() { return progression; }

        /** Eligibility đã xác nhận cùng lần lưu; dùng cùng nguồn dữ liệu với Lịch sử. */
        public GameDao.Entry result() { return result; }
    }
    private record BoardSave(int revision, ProgressionService.Change progression, GameDao.Entry result) {}
    public record Opened(GameRun game, Writer writer) {
    }

    /**
     * Khép ván thi khi tiến trình sở hữu đã kết thúc, kể cả khi hệ điều hành tái sử
     * dụng PID.
     */
    public int recoverInterrupted(AccountService.Session session) throws SQLException {
        return accounts.playerTransaction(session, true, (c, owner) -> {
            var stopped = new java.util.ArrayList<String>();
            try (var q = GameDao.query(c, """
                    SELECT id,json_extract(initial_json,'$.processId'),json_extract(initial_json,'$.processStart')
                    FROM game_sessions WHERE user_id=? AND mode IN ('DAILY','TIME_ATTACK') AND ended_at IS NULL
                    """, owner); var rows = q.executeQuery()) {
                while (rows.next()) {
                    long pid = rows.getLong(2), stamp = rows.getLong(3);
                    var process = pid > 0 ? ProcessHandle.of(pid) : java.util.Optional.<ProcessHandle>empty();
                    if (process.isEmpty() || stamp != 0 && GameDao.processStart(process.get()) != stamp)
                        stopped.add(rows.getString(1));
                }
            }
            for (String id : stopped) {
                var data = GameDao.read(c, owner, id, false);
                var game = GameRun.restore(data.archive());
                game.execute(GameRun.Command.ABANDON, -1, -1);
                GameDao.write(c, owner, game.archive(), data.revision(), data.archive().moves().size(), false,
                        false);
            }
            return stopped.size();
        });
    }

    /** Chiếm lượt thi đầu tại thời điểm bắt đầu, trong cùng transaction tạo ván. */
    public Opened daily(AccountService.Session session, Clock clock, BoardConfig preset) throws SQLException {
        var candidate = Challenges.daily(clock, preset);
        return accounts.confirmedPlayerWrite(session,"daily:"+candidate.day(),(c,owner)->{
            String conflict = accounts.isMySql() ? "ON DUPLICATE KEY UPDATE day=day" : "ON CONFLICT(day) DO NOTHING";
            GameDao.update(c, """
                    INSERT INTO daily_challenges(day,difficulty,config_json,seed,start_cell,generator_version)
                    VALUES(?,?,?,?,?,1) %s
                    """.formatted(conflict), candidate.day(), candidate.difficulty(), GameDao.JSON.toJson(candidate.config()),
                    candidate.config().seed(), candidate.start());
            BoardConfig config;
            int start;
            String difficulty;
            try (var q = GameDao.query(c,
                    "SELECT config_json,start_cell,generator_version,difficulty,seed FROM daily_challenges WHERE day=?",
                    candidate.day()); var row = q.executeQuery()) {
                if (!row.next() || row.getInt(3) != 1)
                    throw new SQLException("Unsupported daily version");
                config = GameDao.JSON.fromJson(row.getString(1), BoardConfig.class);
                start = row.getInt(2);
                difficulty = row.getString(4);
                if (config.seed() != row.getLong(5))
                    throw new SQLException("Invalid daily configuration");
            }
            boolean official;
            try (var q = GameDao.query(c,
                    "SELECT 1 FROM game_sessions WHERE user_id=? AND daily_day=? AND official_attempt=1", owner,
                    candidate.day()); var row = q.executeQuery()) {
                official = !row.next();
            }
            var run = new GameRun(GameMode.DAILY, difficulty, new Board(config), false, candidate.day(), 0);
            if (!official)
                run.disqualify("DAILY_PRACTICE");
            run.execute(GameRun.Command.OPEN, start / config.cols(), start % config.cols());
            var archive=run.archive();
            int revision = GameDao.write(c, owner, archive, 0, 0, false, official);
            var writer = new Writer(session, run.header().id(), revision, run.size());
            long gold = ShopService.boardVictory(c, owner, archive, accounts.statistics().today(),false);
            writer.progression = accounts.progression().boardResult(c, owner, archive, gold, true,false);
            if (GameDao.terminal(archive.current().state())) writer.result = GameDao.detail(c, owner, archive.header().id());
            return new Opened(run, writer);
        },(c,owner,result)->{
            var archive=result.game().archive();
            var saved=GameDao.read(c,owner,archive.header().id(),false);
            return saved.revision()==result.writer().revision && archive.equals(saved.archive());
        });
    }

    /**
     * Chuỗi ngày thắng chính thức còn hợp lệ sau kiểm duyệt, tính đến hôm nay hoặc hôm qua.
     */
    public int streak(AccountService.Session session, Clock clock) throws SQLException {
        LocalDate today = LocalDate.now(clock.withZone(Challenges.ZONE));
        return accounts.playerTransaction(session, false, (c, owner) ->
                Math.toIntExact(StatisticsDao.dailyResults(c, owner, today).streak().current()));
    }

    public Writer writer(AccountService.Session session, GameRun run) {
        if (session == null || run.header().mode() == GameMode.DAILY)
            throw new AccountService.Rejected("err.session");
        return new Writer(session, run.header().id(), 0, 0);
    }

    public Opened load(AccountService.Session session, String id) throws SQLException {
        var data = accounts.playerTransaction(session, false, (c, owner) -> GameDao.read(c, owner, id, true));
        if (data.archive().header().mode().timedCompetition())
            throw new SQLException("Competition cannot resume");
        try {
            var run = GameRun.restore(data.archive());
            return new Opened(run, new Writer(session, id, data.revision(), run.size()));
        } catch (RuntimeException corrupt) {
            throw new SQLException("Invalid game data", corrupt);
        }
    }

    public GameRun.Archive replay(AccountService.Session session, String id) throws SQLException {
        var data = accounts.playerTransaction(session, false, (c, owner) -> GameDao.read(c, owner, id, false));
        try {
            GameRun.restore(data.archive());
        } catch (RuntimeException corrupt) {
            throw new SQLException("Invalid replay", corrupt);
        }
        return data.archive();
    }

    public List<GameDao.Entry> list(AccountService.Session session, boolean slots, String text, String mode,
            String state, int page) throws SQLException {
        if (page < 0)
            throw new IllegalArgumentException();
        return accounts.playerTransaction(session, false, (c, owner) -> GameDao.list(c, owner, slots, text, mode, state, page));
    }

    public GameDao.Entry detail(AccountService.Session session,String id) throws SQLException {
        return accounts.statistics().detail(session,id);
    }

    public Analytics.Page<GameDao.Entry> history(AccountService.Session session,boolean slots,GameDao.HistoryFilter filter,int page)
            throws SQLException {
        if (page<0) throw new IllegalArgumentException();
        return accounts.playerTransaction(session,false,(c,owner)->Analytics.Page.of(GameDao.list(c,owner,slots,filter,page,21),20));
    }

    /** Xóa slot nhưng vẫn giữ lịch sử và ghi kết thúc bỏ cuộc có thể phát lại. */
    public void discard(AccountService.Session session, String id) throws SQLException {
        accounts.playerTransaction(session, true, (c, owner) -> {
            var saved = GameDao.read(c, owner, id, true);
            var run = GameRun.restore(saved.archive());
            run.execute(GameRun.Command.ABANDON, -1, -1);
            GameDao.write(c, owner, run.archive(), saved.revision(), saved.archive().moves().size(), false, false);
            return null;
        });
    }
}
