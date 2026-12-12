package com.minefield.service;

import com.minefield.adventure.AdventureEngine;
import com.minefield.dao.AccountDao;
import com.minefield.dao.AdminDao;
import com.minefield.dao.AdventureDao;
import com.minefield.dao.EconomyDao;
import com.minefield.dao.GameDao;
import com.minefield.dao.ProgressionDao;
import com.minefield.dao.StatisticsDao;
import com.minefield.engine.GameMode;
import com.minefield.engine.GameRun;
import com.minefield.service.Admin.*;
import com.minefield.service.Analytics.Page;
import com.minefield.service.Analytics.Ranking;
import com.minefield.service.Analytics.RankingPage;
import java.security.GeneralSecurityException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Mọi điểm vào quản trị kiểm ADMIN đang hoạt động trên chính transaction thực thi. */
public final class AdminService {
    public static final int PAGE_SIZE=20;
    private final AccountService accounts;
    private final AccountDao identities;

    AdminService(AccountService accounts){
        this.accounts=accounts;
        this.identities=new AccountDao(accounts.isMySql());
    }

    public AdventureAdminService adventure(){return new AdventureAdminService(accounts);}
    public ContentAdminService content(){return new ContentAdminService(accounts);}
    public DataAdminService data(){return new DataAdminService(accounts);}
    public AdminCsvService csv(){return new AdminCsvService(accounts);}
    public boolean backupRestoreAvailable(){return accounts.backupRestoreAvailable();}
    public BackupRestoreService backups(){return new BackupRestoreService(accounts);}
    public boolean mysqlRecoveryAvailable(){return accounts.recovery()!=null;}
    public MySqlRecoveryService mysqlBackups(){return new MySqlRecoveryService(accounts);}

    public LocalDate today(){return accounts.statistics().today();}

    public Actor actor(AccountService.Session session)throws SQLException {
        return accounts.adminTransaction(session,false,AdminDao::actor);
    }

    public Dashboard dashboard(AccountService.Session session,Range range)throws SQLException {
        return accounts.adminTransaction(session,false,(c,actor)->AdminDao.dashboard(c,range));
    }

    public Page<User> users(AccountService.Session session,UserFilter filter)throws SQLException {
        return accounts.adminTransaction(session,false,(c,actor)->{
            validatePage(filter.page());
            if (filter.role()!=null && !List.of("ADMIN","PLAYER").contains(filter.role()))
                throw rejected("admin.invalid");
            return Page.of(AdminDao.users(c,filter,PAGE_SIZE),PAGE_SIZE);
        });
    }

    public Player player(AccountService.Session session,long id)throws SQLException {
        return accounts.adminTransaction(session,false,(c,actor)->{
            var user=requirePlayer(c,id);
            return new Player(user,EconomyDao.items(c,id).stream().filter(i->i.owned()>0).toList(),
                    ProgressionDao.achievements(c,id),StatisticsDao.stages(c,id),StatisticsDao.chapters(c,id));
        });
    }

    public List<EconomyDao.Item> editableInventory(AccountService.Session session,long id) throws SQLException {
        return accounts.adminTransaction(session,false,(c,actor)->{
            requirePlayer(c,id);
            return EconomyDao.items(c,id);
        });
    }

    public Page<Analytics.GameRecord> records(AccountService.Session session,long id,GameMode mode,int page)throws SQLException {
        if(mode==GameMode.NO_GUESS)accounts.statistics().verifyNoGuessAsAdmin(session,id,null);
        return accounts.adminTransaction(session,false,(c,actor)->{
            requirePlayer(c,id);
            validatePage(page);
            if(!List.of(GameMode.CLASSIC,GameMode.NO_GUESS,GameMode.TIME_ATTACK,GameMode.DAILY).contains(mode))
                throw rejected("admin.invalid");
            return Page.of(StatisticsDao.personal(c,id,mode,PAGE_SIZE+1,(long)page*PAGE_SIZE),PAGE_SIZE);
        });
    }

    public Page<com.minefield.dao.ProgressionDao.Mission> missions(AccountService.Session session,long id,int page)
            throws SQLException {
        return accounts.adminTransaction(session,false,(c,actor)->{
            requirePlayer(c,id);
            validatePage(page);
            return Page.of(accounts.progression().missionHistory(c,id,PAGE_SIZE+1,(long)page*PAGE_SIZE),PAGE_SIZE);
        });
    }

    public Page<Result> history(AccountService.Session session,long id,int page)throws SQLException {
        return accounts.adminTransaction(session,false,(c,actor)->{
            requirePlayer(c,id);
            validatePage(page);
            return Page.of(AdminDao.results(c,new ResultFilter(id,null,null,"",Range.all(),Moderation.ALL,page),
                    true,PAGE_SIZE),PAGE_SIZE);
        });
    }

    public Page<Result> results(AccountService.Session session,ResultFilter filter)throws SQLException {
        if(filter.mode()==GameMode.NO_GUESS)
            accounts.statistics().verifyNoGuessAsAdmin(session,filter.owner(),filter.difficulty());
        return accounts.adminTransaction(session,false,(c,actor)->{
            validatePage(filter.page());
            return Page.of(AdminDao.results(c,filter,false,PAGE_SIZE),PAGE_SIZE);
        });
    }

    public RankingPage published(AccountService.Session session,Ranking filter)throws SQLException {
        return accounts.leaderboard().adminList(session,filter);
    }

    public Result result(AccountService.Session session,String id)throws SQLException {
        return accounts.adminTransaction(session,false,(c,actor)->requireResult(c,id));
    }

    /** Đọc journal đã kết thúc theo chủ tìm được từ UUID. Không tạo Writer hoặc phiên chơi mới. */
    public Replay replay(AccountService.Session session,String id)throws SQLException {
        return accounts.adminTransaction(session,false,(c,actor)->{
            var result=requireResult(c,id);
            if (!result.replayable()) throw rejected("admin.noReplay");
            try {
                if (result.entry().mode().equals("ADVENTURE")) {
                    var archive=AdventureDao.read(c,result.owner(),id,false).archive();
                    AdventureEngine.restore(archive);
                    return new Replay(result.displayName(),null,archive);
                }
                var archive=GameDao.read(c,result.owner(),id,false).archive();
                GameRun.restore(archive);
                return new Replay(result.displayName(),archive,null);
            } catch (RuntimeException invalid) {
                throw new SQLException("Invalid admin replay archive",invalid);
            }
        });
    }

    /** Khóa tài khoản và ghi mốc thu hồi phiên trong cùng giao dịch. */
    public void setLocked(AccountService.Session session,long id,boolean locked,String reason)throws SQLException {
        accounts.adminUserTransaction(session,id,(c,actor)->{
            String why=reason(reason);
            var user=requireUser(c,id);
            if (locked && id==actor) throw rejected("admin.selfLock");
            if (user.locked()==locked) throw rejected("admin.conflict");
            if (locked && user.role().equals("ADMIN") && AdminDao.activeAdmins(c)<=1)
                throw rejected("admin.last");
            if (!AdminDao.setLocked(c,id,locked)) throw rejected("admin.conflict");
            String subject=Long.toString(id);
            AdminDao.audit(c,actor,locked?Action.USER_LOCK:Action.USER_UNLOCK,"USER:"+subject,subject,why,
                    Map.of("locked",user.locked()),Map.of("locked",locked));
            return null;
        });
    }

    /** Tạo PLAYER qua đường đăng ký hiện có và ghi lý do trong cùng giao dịch. */
    public long createPlayer(AccountService.Session session,String login,char[] password,String why)
            throws SQLException, GeneralSecurityException {
        accounts.adminTransaction(session,false,(c,actor)->null);
        String username=AccountService.validUsername(login);
        String auditReason=reason(why);
        String digest=AccountService.newPasswordDigest(password);
        return accounts.adminTransaction(session,true,(c,actor)->{
            long id=accounts.insertPlayer(c,username,digest);
            auditUser(c,actor,id,Action.USER_CREATE,auditReason,Map.of(),
                    Map.of("username",username,"role","PLAYER"));
            return id;
        });
    }

    /** Đối chiếu hồ sơ đang hiển thị trước khi ghi để tránh ghi đè sửa đổi đồng thời. */
    public void editPlayer(AccountService.Session session,User expected,String name,String avatar,String why)
            throws SQLException {
        accounts.adminUserTransaction(session,expected.id(),(c,actor)->{
            var user=requirePlayer(c,expected.id());
            String auditReason=reason(why);
            String display=AccountService.validDisplayName(name,avatar);
            var before=Map.of("displayName",user.displayName(),"avatar",user.avatar());
            if (!before.equals(Map.of("displayName",expected.displayName(),"avatar",expected.avatar())))
                throw rejected("admin.conflict");
            var after=Map.of("displayName",display,"avatar",avatar);
            if (before.equals(after)) throw rejected("admin.conflict");
            identities.updateProfile(c,user.id(),display,avatar);
            auditUser(c,actor,user.id(),Action.USER_PROFILE_EDIT,auditReason,before,after);
            return null;
        });
    }

    /** Đổi dấu xác thực của PLAYER, do đó mọi phiên mang mật khẩu cũ mất hiệu lực. */
    public void resetPlayerPassword(AccountService.Session session,long id,char[] password,String why)
            throws SQLException, GeneralSecurityException {
        accounts.adminTransaction(session,false,(c,actor)->requirePlayer(c,id));
        String auditReason=reason(why);
        String digest=AccountService.newPasswordDigest(password);
        accounts.adminUserTransaction(session,id,(c,actor)->{
            requirePlayer(c,id);
            accounts.replacePassword(c,id,digest);
            auditUser(c,actor,id,Action.USER_PASSWORD_RESET,auditReason,Map.of(),Map.of("passwordReset",true));
            return null;
        });
    }

    /** Cộng/trừ Gold và XP trên số dư mới nhất dưới khóa owner, với audit trước và sau. */
    public void adjustPlayerBalance(AccountService.Session session,long id,long goldDelta,long xpDelta,String why)
            throws SQLException {
        accounts.adminUserTransaction(session,id,(c,actor)->{
            var user=requirePlayer(c,id);
            String auditReason=reason(why);
            if (goldDelta==0 && xpDelta==0) throw rejected("admin.conflict");
            long gold=adjusted(user.gold(),goldDelta),xp=adjusted(user.xp(),xpDelta);
            GameDao.update(c,"UPDATE user_profiles SET gold=?,xp=? WHERE user_id=?",gold,xp,id);
            auditUser(c,actor,id,Action.USER_BALANCE_ADJUST,auditReason,Map.of("gold",user.gold(),"xp",user.xp()),
                    Map.of("gold",gold,"xp",xp));
            return null;
        });
    }

    /** Sửa số lượng vật phẩm dùng được hoặc đang sở hữu, gồm tháo trang bị khi thu hồi. */
    public void adjustPlayerInventory(AccountService.Session session,long id,String code,long delta,String why)
            throws SQLException {
        accounts.adminUserTransaction(session,id,(c,actor)->{
            requirePlayer(c,id);
            String auditReason=reason(why);
            if (delta==0) throw rejected("admin.conflict");
            EconomyDao.lockCatalogItem(c,code);
            var item=EconomyDao.items(c,id).stream().filter(i->i.code().equals(code)).findFirst()
                    .orElseThrow(()->rejected("admin.missing"));
            long quantity=adjusted(item.owned(),delta);
            if (item.kind()!=EconomyDao.Kind.CONSUMABLE && quantity>1) throw rejected("admin.playerRange");
            EconomyDao.setQuantity(c,id,code,quantity);
            auditUser(c,actor,id,Action.USER_INVENTORY_ADJUST,auditReason,
                    Map.of("item",code,"quantity",item.owned(),"equipped",item.equipped()),
                    Map.of("item",code,"quantity",quantity,"equipped",quantity>0 && item.equipped()));
            return null;
        });
    }

    private static long adjusted(long current,long delta) {
        try {
            long result=Math.addExact(current,delta);
            if (result>=0) return result;
        } catch (ArithmeticException overflow) {
            throw rejected("admin.playerRange");
        }
        throw rejected("admin.playerRange");
    }

    private static void auditUser(Connection c,long actor,long id,Action action,String reason,Map<String,?> before,
            Map<String,?> after) throws SQLException {
        String subject=Long.toString(id);
        AdminDao.audit(c,actor,action,"USER:"+subject,subject,reason,before,after);
    }

    /** Chỉ loại chiến thắng hợp lệ. Dấu quản trị dẫn đến audit bất biến của chính thay đổi. */
    public void exclude(AccountService.Session session,String id,String reason)throws SQLException {
        accounts.adminTransaction(session,true,(c,actor)->{
            String why=reason(reason);
            if (!AdminDao.lockResult(c,id)) throw rejected("admin.missing");
            var result=requireResult(c,id);
            if (!result.canExclude()) throw rejected("admin.conflict");
            long audit=AdminDao.audit(c,actor,Action.RESULT_EXCLUDE,"GAME:"+id,id,why,
                    Map.of("excluded",false),Map.of("excluded",true));
            if (!AdminDao.moderation(c,id,null,audit)) throw rejected("admin.conflict");
            return null;
        });
    }

    /** Chỉ khôi phục đúng quyết định được chọn. Không sửa rank_eligible, luật gameplay hoặc sổ thưởng. */
    public void restore(AccountService.Session session,String id,long decision,String reason)throws SQLException {
        accounts.adminTransaction(session,true,(c,actor)->{
            String why=reason(reason);
            if (!AdminDao.lockResult(c,id)) throw rejected("admin.missing");
            var result=requireResult(c,id);
            if (result.decision()==null || result.decision()!=decision) throw rejected("admin.conflict");
            if (!AdminDao.moderation(c,id,decision,null)) throw rejected("admin.conflict");
            AdminDao.audit(c,actor,Action.RESULT_RESTORE,"GAME:"+id,id,why,
                    Map.of("excluded",true,"decision",decision),Map.of("excluded",false));
            return null;
        });
    }

    public List<Actor> actors(AccountService.Session session)throws SQLException {
        return accounts.adminTransaction(session,false,(c,actor)->AdminDao.actors(c));
    }

    public Page<Audit> logs(AccountService.Session session,AuditFilter filter)throws SQLException {
        return accounts.adminTransaction(session,false,(c,actor)->{
            validatePage(filter.page());
            return Page.of(AdminDao.logs(c,filter,PAGE_SIZE),PAGE_SIZE);
        });
    }

    private static User requireUser(Connection c,long id)throws SQLException {
        var found=AdminDao.user(c,id);
        if (found==null) throw rejected("admin.missing");
        return found;
    }

    private static User requirePlayer(Connection c,long id)throws SQLException {
        var user=requireUser(c,id);
        if (!"PLAYER".equals(user.role())) throw rejected("admin.playerOnly");
        return user;
    }

    private static Result requireResult(Connection c,String id)throws SQLException {
        var found=AdminDao.result(c,id);
        if (found==null) throw rejected("admin.missing");
        return found;
    }

    private static void validatePage(int page) {
        if (page<0) throw rejected("admin.invalid");
    }

    static String reason(String value) {
        String reason=value==null?"":value.strip();
        if (reason.isEmpty() || reason.length()>300 || reason.chars().anyMatch(Character::isISOControl))
            throw rejected("admin.reasonRequired");
        return reason;
    }

    static AccountService.Rejected rejected(String key) {return new AccountService.Rejected(key);}
}
