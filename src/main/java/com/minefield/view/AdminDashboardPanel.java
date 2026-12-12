package com.minefield.view;

import com.minefield.engine.GameMode;
import com.minefield.service.AccountService;
import com.minefield.service.Admin.*;
import com.minefield.service.AdminService;
import com.minefield.service.AdminCsvService.Report;
import com.minefield.service.Analytics.Chapter;
import com.minefield.service.Analytics.LedgerPoint;
import java.awt.*;
import java.text.NumberFormat;
import java.time.format.DateTimeParseException;
import java.util.EnumMap;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Function;
import javax.swing.*;

/** Tổng hợp hệ thống và bảy biểu đồ dùng dữ liệu của AdminService. */
final class AdminDashboardPanel extends AdminPanel.Tab {
    private static final long serialVersionUID=1L;
    private final Dates dates=new Dates(true,this::schedule);
    private final JPanel metrics=new JPanel(new GridLayout(0,3,12,7));
    private final List<StatisticsChart> charts;
    private final NumberFormat numbers;

    AdminDashboardPanel(AdminService service,AccountService.Session session,ResourceBundle words,Runnable denied) {
        super(service,session,words,denied);
        numbers=NumberFormat.getNumberInstance(words.getLocale());
        numbers.setMaximumFractionDigits(2);
        var filters=row();
        filters.add(dates);filters.add(action("analytics.refresh",this::refresh));
        filters.add(action("admin.export",()->{
            try{csv(Report.DASHBOARD,dates.range(),0,false);}
            catch(DateTimeParseException|IllegalArgumentException invalid){status.setText(t("analytics.dateRange"));}
        }));
        add(filters,BorderLayout.NORTH);
        var tabs=new JTabbedPane();
        var overview=new JPanel(new BorderLayout(6,8));
        overview.add(metrics,BorderLayout.NORTH);
        var note=new JLabel(t("admin.scope"));
        overview.add(note,BorderLayout.SOUTH);
        tabs.addTab(t("analytics.metrics"),new JScrollPane(overview));
        charts=java.util.stream.IntStream.range(0,7).mapToObj(i->new StatisticsChart(t("analytics.empty"),numbers)).toList();
        String[] keys={"admin.registrations","analytics.activity","analytics.distribution","analytics.modes",
                "analytics.goldTrend","analytics.campaign","analytics.validity"};
        for(int i=0;i<keys.length;i++) tabs.addTab(t(keys[i]),new JScrollPane(charts.get(i)));
        add(tabs);
    }

    @Override void refresh(){
        cancel();
        try{
            Range period=dates.range();
            query(()->service.dashboard(session,period),this::display);
        }catch(DateTimeParseException|IllegalArgumentException error){status.setText(t("analytics.dateRange"));}
    }

    private void display(Dashboard d){
        metrics.removeAll();
        var g=d.games();
        var gold=d.economy();
        metric("admin.players",d.players());metric("admin.active",d.active());metric("admin.locked",d.locked());
        metric("admin.registrations",d.registrations());metric("analytics.games",g.games());
        metric("analytics.won",g.wins());metric("analytics.lost",g.losses());metric("analytics.abandoned",g.abandoned());
        metric("analytics.rate",g.winRate()==null?"—":numbers.format(g.winRate())+"%");
        metric("analytics.RANKED",g.ranked());metric("analytics.UNRANKED",g.games()-g.ranked());
        metric("admin.goldIssued",gold.issued());metric("admin.goldCirculating",gold.circulating());
        metric("analytics.goldSpent",gold.spent());metric("admin.purchases",gold.purchases());
        metric("analytics.items",gold.itemsUsed());metric("analytics.achievements",d.achievements());
        metric("admin.missions",d.missions());metric("admin.campaigns",d.campaigns());
        metric("analytics.stages",d.chapters().stream().mapToLong(Chapter::stages).sum());
        metric("analytics.stars",d.chapters().stream().mapToLong(Chapter::stars).sum());
        metrics.revalidate();metrics.repaint();

        var registrations=d.registrationSeries();
        chart(0,registrations.stream().map(r->DisplayFormat.date(r.date())).toList(),"",0,
                series("admin.registrations",registrations,Registration::count));
        var activities=d.activity();
        chart(1,activities.stream().map(r->DisplayFormat.date(r.date())).toList(),"",0,
                series("analytics.games",activities,a->a.totals().games()),
                series("analytics.won",activities,a->a.totals().wins()),
                series("analytics.lost",activities,a->a.totals().losses()));
        long ended=g.wins()+g.losses()+g.abandoned();
        var outcomes=ended==0?List.<String>of():List.of(t("analytics.won"),t("analytics.lost"),t("analytics.abandoned"));
        var percentages=ended==0?List.<Double>of():List.of(100.0*g.wins()/ended,100.0*g.losses()/ended,100.0*g.abandoned()/ended);
        chart(2,outcomes,"%",100,new StatisticsChart.Series(t("analytics.distribution"),percentages));
        var byMode=new EnumMap<GameMode,Long>(GameMode.class);
        d.modes().forEach(m->byMode.put(m.mode(),m.totals().games()));
        if(!byMode.isEmpty()) for(var mode:GameMode.values()) byMode.putIfAbsent(mode,0L);
        chart(3,byMode.keySet().stream().map(m->t("mode."+m)).toList(),"",0,
                new StatisticsChart.Series(t("analytics.games"),List.copyOf(byMode.values())));
        var ledger=d.ledger();
        chart(4,ledger.stream().map(r->DisplayFormat.date(r.date())).toList(),"",0,
                series("admin.goldIssued",ledger,LedgerPoint::gold),series("analytics.goldSpent",ledger,LedgerPoint::spent));
        var chapters=d.chapters().stream().anyMatch(c->c.stages()>0)?d.chapters():List.<Chapter>of();
        chart(5,chapters.stream().map(c->t("adv.world."+c.chapter())).toList(),"",0,
                series("analytics.stages",chapters,Chapter::stages),series("analytics.stars",chapters,Chapter::stars));
        chart(6,g.games()>0?List.of(t("analytics.RANKED"),t("analytics.UNRANKED")):List.of(),"",0,
                new StatisticsChart.Series(t("analytics.games"),List.of(g.ranked(),g.games()-g.ranked())));
    }

    private void metric(String key,Object value){
        var label=new JLabel(t(key)+"   "+(value instanceof Number n?numbers.format(n):value));
        label.setBorder(BorderFactory.createEmptyBorder(11,10,11,7));
        label.setBackground(UIManager.getColor("Table.background"));
        label.setOpaque(true);
        metrics.add(label);
    }

    private <T> StatisticsChart.Series series(String key,List<T> points,Function<T,? extends Number> field){
        return new StatisticsChart.Series(t(key),points.stream().map(field).toList());
    }

    private void chart(int index,List<String> labels,String unit,double maximum,StatisticsChart.Series... series){
        charts.get(index).display(new StatisticsChart.Data(labels,List.of(series),false,maximum,unit));
    }
}
