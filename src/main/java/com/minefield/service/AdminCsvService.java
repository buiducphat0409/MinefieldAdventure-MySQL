package com.minefield.service;

import com.minefield.dao.*;
import com.minefield.service.Admin.*;
import com.minefield.model.AdminHistory.HistoryFilter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;

/** Xuất danh sách trường công khai từ một snapshot đọc, ghi audit khi xuất thành công. */
public final class AdminCsvService {
    public enum Report {
        USERS("id,username,display_name,role,level,xp,gold,locked,registered_utc,latest_utc"),
        DASHBOARD("section,subject,difficulty,period_or_scope,games,wins,losses,abandoned,active,ranked,value,gold,spent"),
        LEADERBOARD("place,display_name,avatar,level,mode,difficulty,daily_day,elapsed_ms,stars,stages,finished_utc"),
        RESULTS("id,username,display_name,mode,difficulty,status,elapsed_ms,timestamp_utc,stars,moves,eligible,reason,moderation"),
        ADVENTURE("slot,id,name_vi,name_en,chapter,version,status,rows,columns,mines,hp,treasures,keys,doors,moves,seconds,vision,required,optional,stars,no_guess,validation"),
        SHOP("code,kind,name_vi,name_en,description_vi,description_en,price_gold,on_sale,purchased,used"),
        ACHIEVEMENTS("code,name_vi,name_en,group,condition,target,gold,xp,active,unlocked,claimed"),
        MISSIONS("code,name_vi,name_en,period,condition,target,gold,xp,active,in_progress,completed,claimed"),
        HISTORY("id,username,display_name,type,subject,quantity,unit_price_gold,gold_delta,xp,session,stage,period,effect,timestamp_utc,source,status"),
        AUDIT("id,actor_id,actor,action,target,subject,reason,before,after,timestamp_utc,outcome");

        private final String[] columns;
        Report(String columns){this.columns=columns.split(",");}
    }

    private final AccountService accounts;
    AdminCsvService(AccountService accounts){this.accounts=accounts;}

    /**
     * Query là bộ lọc của Report, hoặc tập ID đã lọc trong danh mục nhỏ. Tên đích phải còn trống.
     * File tạm nằm cùng thư mục đích, dữ liệu không ghi trực tiếp vào file đang tồn tại.
     */
    public long export(AccountService.Session session,Report report,Object filter,int page,boolean all,Path destination)
            throws SQLException,IOException {
        accounts.adminTransaction(session,false,(c,a)->null);
        if(report==null || page<0 || destination==null)throw AdminService.rejected("admin.invalid");
        if(report==Report.RESULTS && filter instanceof ResultFilter results
                && results.mode()==com.minefield.engine.GameMode.NO_GUESS)
            accounts.statistics().verifyNoGuessAsAdmin(session,results.owner(),results.difficulty());
        if(report==Report.LEADERBOARD) {
            if(!(filter instanceof Analytics.Ranking ranking))throw AdminService.rejected("admin.invalid");
            LeaderboardService.validate(ranking);
            if(ranking.mode()==com.minefield.engine.GameMode.NO_GUESS)
                accounts.statistics().verifyNoGuessAsAdmin(session,null,ranking.difficulty());
        }
        Path output=destination.toAbsolutePath().normalize();
        if(Files.exists(output,LinkOption.NOFOLLOW_LINKS))throw new FileAlreadyExistsException(output.toString());
        Path stage=Files.createTempFile(output.getParent(),".minefield-csv-",".tmp");
        boolean[] moved={false};
        try{
            long count=accounts.adminTransaction(session,false,(c,actor)->{
                try(var writer=Files.newBufferedWriter(stage,StandardCharsets.UTF_8)){
                    writer.write('\uFEFF');
                    line(writer,(Object[])report.columns);
                    return writeRows(writer,c,report,filter,page,all);
                }catch(IOException failure){throw new UncheckedIOException(failure);}
            });
            accounts.adminTransaction(session,true,(c,actor)->{
                try{
                    Files.move(stage,output);
                    moved[0]=true;
                }catch(IOException failure){throw new UncheckedIOException(failure);}
                AdminDao.audit(c,actor,Action.CSV_EXPORT,"REPORT:"+report.name(),report.name(),"CSV",Map.of(),
                        Map.of("scope",all?"FILTERED":"PAGE","rows",count));
                return null;
            });
            return count;
        }catch(AccountService.CommitUnknown pending){
            // Bản audit có thể đã bền vững. Giữ tệp để đối chiếu với ID audit sau khi kết nối lại.
            throw pending;
        }catch(UncheckedIOException failure){
            throw failure.getCause();
        }catch(SQLException | RuntimeException failure){
            if(moved[0]){
                try{Files.delete(output);}
                catch(IOException cleanup){failure.addSuppressed(cleanup);}
            }
            throw failure;
        }finally{Files.deleteIfExists(stage);}
    }

    private long writeRows(Writer writer,Connection c,Report report,Object filter,int page,boolean all)
            throws SQLException,IOException {
        if(EnumSet.of(Report.ADVENTURE,Report.SHOP,Report.ACHIEVEMENTS,Report.MISSIONS,Report.DASHBOARD).contains(report)){
            var values=catalog(c,report,filter);
            var rows=(all||report==Report.DASHBOARD)?values:values.stream().skip((long)page*AdminService.PAGE_SIZE)
                    .limit(AdminService.PAGE_SIZE).toList();
            for(var row:rows)line(writer,row);
            return rows.size();
        }
        if(report==Report.LEADERBOARD) {
            var ranking=(Analytics.Ranking)filter;
            int size=all?500:StatisticsService.PAGE_SIZE;
            long count=0;
            for(int index=all?0:page;;index=Math.incrementExact(index)) {
                var sorted=new Analytics.Ranking(ranking.mode(),ranking.difficulty(),ranking.day(),ranking.search(),index);
                var results=LeaderboardDao.rank(c,0,sorted,size).page();
                boolean adventure=ranking.mode()==com.minefield.engine.GameMode.ADVENTURE;
                for(var row:results.rows()) {
                    line(writer,row.place(),row.displayName(),row.avatar(),row.level(),ranking.mode(),ranking.difficulty(),
                            ranking.day(),adventure?null:row.millis(),adventure?row.stars():null,
                            adventure?row.stages():null,row.timestamp());
                    count++;
                }
                if(!all || !results.next())return count;
            }
        }
        int size=all?500:AdminService.PAGE_SIZE;
        long count=0;
        for(int index=all?0:page;;index=Math.incrementExact(index)){
            var rows=paged(c,report,filter,index,size);
            int n=Math.min(size,rows.size());
            for(int i=0;i<n;i++)line(writer,rows.get(i));
            count+=n;
            if(!all || rows.size()<=size)return count;
        }
    }

    private static List<Object[]> paged(Connection c,Report report,Object filter,int page,int size)throws SQLException {
        return switch(report){
            case USERS -> {
                var f=(UserFilter)filter;
                yield AdminDao.users(c,new UserFilter(f.search(),f.state(),f.role(),f.sort(),page),size).stream()
                    .map(u->new Object[]{u.id(),u.username(),u.displayName(),u.role(),u.level(),u.xp(),u.gold(),
                        u.locked(),u.registered(),u.latest()}).toList();
            }
            case RESULTS -> {
                var f=(ResultFilter)filter;
                yield AdminDao.results(c,new ResultFilter(f.owner(),f.mode(),f.difficulty(),f.search(),f.range(),f.moderation(),page),
                        false,size).stream().map(r->new Object[]{r.id(),r.username(),r.displayName(),r.entry().mode(),
                            r.entry().difficulty(),r.entry().status(),r.entry().elapsed(),r.stamp(),r.stars(),r.moves(),
                            r.entry().eligible(),r.entry().reason(),r.decision()}).toList();
            }
            case AUDIT -> {
                var f=(AuditFilter)filter;
                yield AdminDao.logs(c,new AuditFilter(f.search(),f.actor(),f.action(),f.range(),page),size).stream()
                        .map(a->new Object[]{a.id(),a.actor(),a.admin(),a.action(),a.target(),a.subject(),a.reason(),
                            a.before(),a.after(),a.time(),a.outcome()}).toList();
            }
            case HISTORY -> AdminHistoryDao.list(c,(HistoryFilter)filter,size+1,(long)page*size).stream()
                    .map(e->new Object[]{e.id(),e.username(),e.displayName(),e.type(),e.subject(),e.quantity(),
                            e.unitPrice(),e.gold(),e.xp(),e.session(),e.stage(),e.period(),e.effect(),e.timestamp(),
                            e.source(),e.status()}).toList();
            default -> throw AdminService.rejected("admin.invalid");
        };
    }

    private List<Object[]> catalog(Connection c,Report report,Object filter)throws SQLException {
        if(report==Report.DASHBOARD)return dashboard(AdminDao.dashboard(c,(Range)filter));
        if(!(filter instanceof Collection<?> ids))throw AdminService.rejected("admin.invalid");
        var selected=new HashSet<>(ids);
        return switch(report){
            case ADVENTURE -> AdventureAdminDao.versions(c,null).stream().filter(v->selected.contains(v.rowId()))
                    .map(v->{var l=v.level();return new Object[]{v.slot(),l.id(),l.nameVi(),l.nameEn(),l.world(),l.version(),
                        v.draft()?"DRAFT":v.active()?"PUBLISHED":"ARCHIVED",l.rows(),l.cols(),l.count('*'),l.hp(),l.count('T'),
                        l.count('K'),l.count('D'),l.moves(),l.seconds(),l.radius(),GameDao.JSON.toJson(l.required()),
                        GameDao.JSON.toJson(l.optional()),GameDao.JSON.toJson(l.stars()),v.noGuess(),
                        v.validation()==null?null:v.validation().verdict()};})
                    .toList();
            case SHOP -> ContentAdminDao.shop(c).stream().filter(i->selected.contains(i.code())).map(i->{
                var a=i.edit();
                var vi=ResourceBundle.getBundle("i18n.messages",Locale.ROOT);var en=ResourceBundle.getBundle("i18n.messages",Locale.ENGLISH);
                return new Object[]{i.code(),i.kind(),translation(a.nameVi(),vi,"shop.name."+i.code()),
                    translation(a.nameEn(),en,"shop.name."+i.code()),translation(a.descriptionVi(),vi,"shop.desc."+i.code()),
                    translation(a.descriptionEn(),en,"shop.desc."+i.code()),a.price(),a.active(),i.purchased(),i.used()};
            }).toList();
            case ACHIEVEMENTS,MISSIONS -> {
                boolean missions=report==Report.MISSIONS;
                var today=accounts.statistics().today();
                yield ContentAdminDao.templates(c,missions,today.toString(),
                        ProgressionService.periodStart(today,ProgressionDao.Period.WEEK).toString()).stream()
                    .filter(a->selected.contains(a.code()))
                    .map(a->{var e=a.edit();var r=e.rule();
                        var columns=new ArrayList<Object>(Arrays.asList(a.code(),e.name(),r.nameEn(),
                            missions?a.period():r.group(),r.metric(),r.target(),r.gold(),r.xp(),e.active()));
                        if(missions)columns.add(a.ongoing());
                        columns.add(a.completed());columns.add(a.claimed());
                        return columns.toArray();
                    }).toList();
            }
            default -> throw AdminService.rejected("admin.invalid");
        };
    }

    private static String translation(String value,ResourceBundle words,String key){
        return value!=null?value:words.containsKey(key)?words.getString(key):key;
    }

    private static List<Object[]> dashboard(Dashboard d) {
        var rows=new ArrayList<Object[]>();
        rows.add(games("TOTAL","GAMES",null,null,d.games()));
        for(var p:d.modes())rows.add(games("MODE",p.mode(),p.difficulty(),null,p.totals()));
        for(var p:d.activity())rows.add(games("ACTIVITY",null,null,p.date(),p.totals()));
        for(var p:d.registrationSeries())metric(rows,"REGISTRATIONS",p.date(),p.count(),null,null);
        for(var p:d.ledger())metric(rows,"LEDGER",p.date(),null,p.gold(),p.spent());
        for(var p:d.chapters()){
            metric(rows,"CHAPTER_STARS",p.chapter(),(long)p.stars(),null,null);
            metric(rows,"CHAPTER_STAGES",p.chapter(),(long)p.stages(),null,null);
        }
        metric(rows,"PLAYERS","CURRENT",d.players(),null,null);
        metric(rows,"ACTIVE_PLAYERS","CURRENT",d.active(),null,null);
        metric(rows,"LOCKED_PLAYERS","CURRENT",d.locked(),null,null);
        metric(rows,"ACHIEVEMENTS","CURRENT",d.achievements(),null,null);
        metric(rows,"MISSIONS","CURRENT",d.missions(),null,null);
        metric(rows,"CAMPAIGNS","CURRENT",d.campaigns(),null,null);
        metric(rows,"PURCHASES","FILTERED",d.economy().purchases(),null,null);
        metric(rows,"ITEMS_USED","FILTERED",d.economy().itemsUsed(),null,null);
        metric(rows,"GOLD_ISSUED","FILTERED",null,d.economy().issued(),d.economy().spent());
        metric(rows,"GOLD_CIRCULATING","CURRENT",null,d.economy().circulating(),null);
        return rows;
    }

    private static void metric(List<Object[]> rows,String subject,Object period,Long value,Long gold,Long spent){
        rows.add(new Object[]{"METRIC",subject,null,period,null,null,null,null,null,null,value,gold,spent});
    }
    private static Object[] games(String section,Object subject,String difficulty,Object period,Analytics.Totals total){
        return new Object[]{section,subject,difficulty,period,total.games(),total.wins(),total.losses(),
            total.abandoned(),total.active(),total.ranked(),null,null,null};
    }

    /** RFC 4180, tế bào văn bản nguy hiểm được thêm dấu nháy đơn. Số âm thật vẫn là số. */
    static void line(Writer writer,Object... fields)throws IOException {
        for(int i=0;i<fields.length;i++){
            if(i>0)writer.write(',');
            Object field=fields[i];
            if(field==null)continue;
            String value=field.toString();
            if(field instanceof String && unsafe(value)) value="'"+value;
            if(value.contains(",")||value.contains("\"")||value.contains("\r")||value.contains("\n")){
                writer.write('"');writer.write(value.replace("\"","\"\""));writer.write('"');
            }else writer.write(value);
        }
        writer.write("\r\n");
    }
    private static boolean unsafe(String value){
        if(value.isEmpty())return false;
        char initial=value.charAt(0);
        if(initial=='\t'||initial=='\r'||initial=='\n')return true;
        String probe=value.stripLeading();
        while(!probe.isEmpty() && (probe.charAt(0)=='\uFEFF' || Character.isISOControl(probe.charAt(0))))
            probe=probe.substring(1).stripLeading();
        return !probe.isEmpty() && "=+-@＝＋－＠".indexOf(probe.charAt(0))>=0;
    }
}
