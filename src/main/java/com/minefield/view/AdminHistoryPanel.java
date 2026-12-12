package com.minefield.view;

import com.minefield.service.AccountService;
import com.minefield.service.Admin.Replay;
import com.minefield.service.AdminCsvService.Report;
import com.minefield.service.AdminService;
import com.minefield.model.AdminHistory.*;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.DateTimeException;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import javax.swing.*;

/** Sổ giao dịch, tác dụng đã ghi và lịch sử thưởng cùng bộ lọc. */
final class AdminHistoryPanel extends AdminPanel.Tab {
    private static final long serialVersionUID=1L;
    private final Grid grid=new Grid();
    private final JTextField search=new JTextField(13),subject=new JTextField(10);
    private final JComboBox<History> section=choices(History.values(),h->t("admin.history."+h.name()));
    private final JComboBox<String> type=choices(new String[]{null},v->t("admin.event."+v));
    private final JCheckBox oldest=new JCheckBox();
    private final Dates dates=new Dates(false,this::changed);
    private final Pager pager=new Pager(p->{page=p;refresh();});
    private final JButton replay;
    private int page;
    private List<Event> displayed=List.of();

    AdminHistoryPanel(AdminService service,AccountService.Session session,ResourceBundle words,Runnable denied,Consumer<Replay> playback){
        super(service,session,words,denied);
        var bar=row();bar.add(section);field(bar,"progress.search",search);
        field(bar,"admin.kind",type);field(bar,"admin.subjectCode",subject);
        oldest.setText(t("admin.oldest"));bar.add(oldest);
        var dateBar=row();dateBar.add(dates);dateBar.add(action("analytics.refresh",this::refresh));
        var commands=row();commands.add(pager);commands.add(action("detail",this::detail));
        commands.add(action("admin.export",this::export));
        replay=action("replay",()->{
            var row=selected();
            if(row!=null && row.session()!=null)query(()->service.replay(session,row.session()),playback);
        });
        commands.add(replay);
        var all=new JPanel(new GridLayout(0,1));all.add(bar);all.add(dateBar);all.add(commands);
        add(all,BorderLayout.NORTH);add(grid.scroll);
        grid.table.getSelectionModel().addListSelectionListener(e->enableReplay());
        watch(search,this::changed);watch(subject,this::changed);
        type.addActionListener(e->changed());oldest.addActionListener(e->changed());
        section.addActionListener(e->selectSection());selectSection();
    }
    private void selectSection(){
        type.setModel(new DefaultComboBoxModel<>(withAll(switch(value(section)){
            case TRANSACTIONS -> new String[]{"PURCHASE"};
            case USAGE -> new String[]{"USE"};
            case REWARDS -> new String[]{"ACHIEVEMENT","MISSION","WIN","DAILY","ADVENTURE","XP"};
        })));
        grid.fill(new String[0],List.of());displayed=List.of();enableReplay();changed();
    }
    private void changed(){page=0;schedule();}
    private HistoryFilter filter(){
        String code=subject.getText().strip();
        var range=dates.range();
        return new HistoryFilter(value(section),search.getText().strip(),value(type),code.isEmpty()?null:code,
                range.start(),range.end(),oldest.isSelected(),page);
    }
    @Override void refresh(){
        try{
            var f=filter();query(()->service.data().history(session,f),found->{
                displayed=found.rows();
                String[] columns=switch(f.kind()){
                    case TRANSACTIONS -> cols("admin.id","username","admin.kind","admin.subjectCode","admin.quantity",
                            "admin.priceLabel","admin.goldDelta","analytics.timestamp");
                    case USAGE -> cols("admin.id","username","admin.subjectCode","admin.quantity","admin.session",
                            "admin.adventure","analytics.timestamp");
                    case REWARDS -> cols("admin.id","username","admin.kind","admin.subjectCode","shop.gold","progress.xp",
                            "admin.periodLabel","analytics.timestamp");
                };
                grid.fill(columns,displayed.stream().map(a->switch(f.kind()){
                    case TRANSACTIONS -> new Object[]{a.id(),a.username(),event(a.type()),a.subject(),a.quantity(),
                            a.unitPrice(),a.gold(),DisplayFormat.timestamp(a.timestamp())};
                    case USAGE -> new Object[]{a.id(),a.username(),a.subject(),a.quantity(),a.session(),a.stage(),DisplayFormat.timestamp(a.timestamp())};
                    case REWARDS -> new Object[]{a.id(),a.username(),event(a.type()),a.subject(),a.gold(),a.xp(),DisplayFormat.storedDate(a.period()),DisplayFormat.timestamp(a.timestamp())};
                }).toList());
                pager.update(page,displayed.size(),found.next());enableReplay();
                if(displayed.isEmpty())status.setText(t("admin.empty"));
            });
        }catch(DateTimeException|IllegalArgumentException invalid){status.setText(t("analytics.dateRange"));}
    }
    private String event(String type){return words.containsKey("admin.event."+type)?t("admin.event."+type):type;}
    private void export(){
        try{csv(Report.HISTORY,filter(),page,true);}
        catch(DateTimeException|IllegalArgumentException invalid){status.setText(t("analytics.dateRange"));}
    }
    private Event selected(){int at=grid.selected();return at<0||at>=displayed.size()?null:displayed.get(at);}
    private void enableReplay(){var a=selected();replay.setEnabled(a!=null&&a.session()!=null);}
    private void detail(){
        var a=selected();
        if(a==null)return;
        var out=new StringBuilder();
        add(out,"admin.id",a.id());add(out,"username",a.username());add(out,"displayName",a.displayName());
        add(out,"admin.kind",event(a.type()));add(out,"admin.source",event(a.source()));add(out,"admin.state",event(a.status()));
        add(out,"admin.subjectCode",a.subject());add(out,"admin.quantity",a.quantity());add(out,"admin.priceLabel",a.unitPrice());
        add(out,"admin.goldDelta",a.gold());add(out,"progress.xp",a.xp());if(a.period()!=null)add(out,"admin.periodLabel",DisplayFormat.storedDate(a.period()));
        add(out,"admin.session",a.session());add(out,"admin.adventure",a.stage());add(out,"analytics.timestamp",DisplayFormat.timestamp(a.timestamp()));
        add(out,"admin.effect",a.effect());
        dialog("detail",out.toString());
    }
    private void add(StringBuilder out,String key,Object value){
        if(value!=null)out.append(t(key)).append("  ").append(value).append('\n');
    }
}
