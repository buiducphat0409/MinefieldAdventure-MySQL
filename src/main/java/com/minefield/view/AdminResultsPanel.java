package com.minefield.view;

import com.minefield.engine.GameMode;
import com.minefield.service.AccountService;
import com.minefield.service.Admin.*;
import com.minefield.service.AdminService;
import com.minefield.service.AdminCsvService.Report;
import com.minefield.service.Analytics.Ranking;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import javax.swing.*;

/** Quản lý phiên theo UUID và xem bảng công bố bằng dịch vụ 9A. */
final class AdminResultsPanel extends AdminPanel.Tab {
    private static final long serialVersionUID=1L;
    private final Consumer<Replay> playback;
    private final JComboBox<GameMode> modes=choices(new GameMode[]{null,GameMode.CLASSIC,GameMode.NO_GUESS,
            GameMode.TIME_ATTACK,GameMode.DAILY,GameMode.ADVENTURE},x->t("mode."+x));
    private final JComboBox<String> tiers=choices(new String[]{null,"BEGINNER","INTERMEDIATE","EXPERT","MASTER"},this::tier);
    private final JComboBox<Moderation> states=choices(Moderation.values(),x->t(x==Moderation.ALL?"analytics.ALL":"admin."+x));
    private final JTextField search=new JTextField(14);
    private final Dates dates=new Dates(false,this::newFilter);
    private final Grid grid=new Grid();
    private final Pager pager;
    private final JButton details,replay,exclude,restore,published;
    private int page;
    private List<Result> rows=List.of();

    AdminResultsPanel(AdminService service,AccountService.Session session,ResourceBundle words,Runnable denied,
            Consumer<Replay> playback){
        super(service,session,words,denied);
        this.playback=playback;
        details=action("detail",this::details);
        replay=action("replay",this::replay);
        exclude=action("admin.exclude",()->moderate(true));
        restore=action("admin.restore",()->moderate(false));
        published=action("admin.published",()->publish(0,null));
        pager=new Pager(next->{page=next;refresh();});
        var filters=new JPanel(new GridLayout(0,1,4,3));
        var selectors=row();
        field(selectors,"mode",modes);field(selectors,"difficulty",tiers);
        field(selectors,"progress.state",states);field(selectors,"progress.search",search);
        filters.add(selectors);
        var range=row();range.add(dates);range.add(action("analytics.refresh",this::refresh));filters.add(range);
        add(filters,BorderLayout.NORTH);
        var content=new JPanel(new BorderLayout());
        content.add(grid.scroll);
        var bar=row();bar.add(pager);bar.add(details);bar.add(replay);bar.add(exclude);bar.add(restore);bar.add(published);
        bar.add(action("admin.export",()->{
            try{csv(Report.RESULTS,filter(),page,true);}
            catch(DateTimeParseException|IllegalArgumentException invalid){status.setText(t("analytics.dateRange"));}
        }));
        content.add(bar,BorderLayout.SOUTH);
        add(content);
        modes.addActionListener(e->newFilter());tiers.addActionListener(e->newFilter());states.addActionListener(e->newFilter());
        watch(search,this::newFilter);
        grid.table.getSelectionModel().addListSelectionListener(e->selection());
        selection();
    }

    private void newFilter(){page=0;schedule();}

    @Override void refresh(){
        cancel();
        try {
            var filter=filter();
            query(()->service.results(session,filter),p->{
                rows=p.rows();
                grid.fill(cols("admin.id","displayName","mode","difficulty","analytics.outcome","analytics.best",
                        "analytics.timestamp","analytics.validity"),rows.stream().map(r->new Object[]{r.id(),r.displayName(),
                        t("mode."+r.entry().mode()),tier(r.entry().difficulty()),t("state."+r.entry().status()),
                        r.entry().mode().equals("ADVENTURE")?r.stars()+" ★":DisplayFormat.seconds(r.entry().elapsed()),DisplayFormat.timestamp(r.stamp()),
                        r.entry().eligible()?t("rankYes"):reason(r.entry().reason())}).toList());
                pager.update(page,rows.size(),p.next());selection();
                if(rows.isEmpty())status.setText(t("analytics.empty"));
            });
        } catch(DateTimeParseException|IllegalArgumentException ex){status.setText(t("analytics.dateRange"));}
    }
    private ResultFilter filter(){
        return new ResultFilter(null,value(modes),value(tiers),search.getText().strip(),dates.range(),value(states),page);
    }

    private void selection(){
        var current=selected();
        details.setEnabled(current!=null);
        replay.setEnabled(current!=null && current.replayable());
        exclude.setEnabled(current!=null && current.canExclude());
        restore.setEnabled(current!=null && current.decision()!=null);
    }

    private Result selected(){
        int row=grid.selected();
        return row<0 || row>=rows.size()?null:rows.get(row);
    }

    private void details(){
        var result=selected();
        if(result!=null)query(()->service.result(session,result.id()),r->dialog("detail",text(this,r)));
    }

    static String text(AdminPanel.Tab tab,Result result){
        return LibraryPanel.description(tab.words,result.displayName(),result.entry())+
                "\n"+tab.t("admin.gameplayReason")+"  "+tab.reason(result.gameplayReason())+
                "\n"+tab.t("admin.adminReason")+"  "+(result.adminReason()!=null?result.adminReason():
                        result.inheritedReason()==null?"—":result.inheritedReason())+
                "\n"+tab.t("analytics.day")+"  "+DisplayFormat.storedDate(result.dailyDay())+
                "\n"+tab.t("analytics.stars")+"  "+(result.stars()==null?"—":result.stars())+
                "\n"+tab.t("analytics.moves")+"  "+(result.moves()==null?"—":result.moves());
    }

    private void replay(){
        var result=selected();
        if(result!=null && result.replayable())query(()->service.replay(session,result.id()),playback);
    }

    private void moderate(boolean disable){
        var result=selected();
        if(result==null || (disable?!result.canExclude():result.decision()==null))return;
        String why=confirm(disable?"admin.exclude":"admin.restore",result.id());
        if(why==null)return;
        write(()->{
            if(disable)service.exclude(session,result.id(),why);
            else service.restore(session,result.id(),result.decision(),why);
            return null;
        },this::refresh);
    }

    private void publish(int page,LocalDate requested){
        GameMode mode=value(modes)==null?GameMode.CLASSIC:value(modes);
        LocalDate date=requested;
        if(mode==GameMode.DAILY && date==null){
            var selected=selected();
            String fallback=selected!=null && selected.dailyDay()!=null?DisplayFormat.storedDate(selected.dailyDay()):DisplayFormat.date(service.today());
            String response=JOptionPane.showInputDialog(this,t("analytics.day")+" · "+DisplayFormat.DATE_HINT,fallback);
            if(response==null)return;
            try{date=DisplayFormat.parseDate(response);if(date==null)return;}
            catch(DateTimeParseException invalid){status.setText(t("analytics.dateRange"));return;}
        }
        String tier=mode==GameMode.DAILY || mode==GameMode.ADVENTURE?null:value(tiers)==null?"BEGINNER":value(tiers);
        var filter=new Ranking(mode,tier,date,search.getText().strip(),page);
        query(()->service.published(session,filter),result->{
            var view=new Grid();
            view.fill(cols("analytics.place","displayName","level","analytics.best","analytics.stages"),result.page().rows().stream()
                    .map(r->new Object[]{r.place(),r.displayName(),r.level(),mode==GameMode.ADVENTURE?r.stars()+" ★":DisplayFormat.seconds(r.millis()),
                            mode==GameMode.ADVENTURE?r.stages():"—"}).toList());
            var options=new java.util.ArrayList<String>();
            if(page>0)options.add(t("prev"));
            if(result.page().next())options.add(t("next"));
            options.add(t("admin.export"));
            options.add(t("back"));
            int selected=JOptionPane.showOptionDialog(this,view.scroll,t("admin.published")+" · "+t("mode."+mode)+
                    " · "+t("page")+" "+(page+1),JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,options.toArray(),t("back"));
            if(selected>=0 && options.get(selected).equals(t("prev")))publish(page-1,filter.day());
            else if(selected>=0 && options.get(selected).equals(t("next")))publish(page+1,filter.day());
            else if(selected>=0 && options.get(selected).equals(t("admin.export")))
                csv(Report.LEADERBOARD,filter,page,true);
            else refresh();
        });
    }
}
