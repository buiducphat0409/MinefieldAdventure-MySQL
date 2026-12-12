package com.minefield.view;

import com.minefield.service.AccountService;
import com.minefield.service.Admin.*;
import com.minefield.service.Admin.Action;
import com.minefield.service.AdminService;
import com.minefield.service.AdminCsvService.Report;
import java.awt.*;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.ResourceBundle;
import javax.swing.*;

/** Nhật ký phân trang. Mọi điều khiển đều đọc, kể cả màn xem dữ liệu trước/sau. */
final class AdminAuditPanel extends AdminPanel.Tab {
    private static final long serialVersionUID=1L;
    private final JTextField search=new JTextField(16);
    private final JComboBox<Actor> actors=choices(new Actor[]{null},Actor::username);
    private final JComboBox<Action> actions=choices(withAll(Action.values()),x->t("admin.action."+x));
    private final Dates dates=new Dates(false,this::newFilter);
    private final Grid grid=new Grid();
    private final Pager pager;
    private final JButton details;
    private int page;
    private boolean actorLoaded,loadingActors;
    private List<Audit> rows=List.of();

    AdminAuditPanel(AdminService service,AccountService.Session session,ResourceBundle words,Runnable denied) {
        super(service,session,words,denied);
        var filters=new JPanel(new GridLayout(0,1,4,3));
        var fields=row();
        field(fields,"progress.search",search);field(fields,"admin.actor",actors);field(fields,"admin.action",actions);
        filters.add(fields);
        var range=row();range.add(dates);range.add(action("analytics.refresh",this::refresh));filters.add(range);
        add(filters,BorderLayout.NORTH);
        var content=new JPanel(new BorderLayout());
        content.add(grid.scroll);
        var commands=row();
        pager=new Pager(next->{page=next;refresh();});
        details=action("detail",this::details);
        details.setEnabled(false);
        commands.add(pager);commands.add(details);
        commands.add(action("admin.export",()->{
            try{csv(Report.AUDIT,filter(),page,true);}
            catch(DateTimeParseException|IllegalArgumentException invalid){status.setText(t("analytics.dateRange"));}
        }));
        content.add(commands,BorderLayout.SOUTH);
        add(content);
        watch(search,this::newFilter);
        actions.addActionListener(e->newFilter());
        actors.addActionListener(e->{if(!loadingActors)newFilter();});
        grid.table.getSelectionModel().addListSelectionListener(e->details.setEnabled(grid.selected()>=0));
    }

    private void newFilter(){page=0;schedule();}
    @Override void refresh(){
        cancel();
        if(!actorLoaded){
            query(()->service.actors(session),items->{
                loadingActors=true;
                for(var actor:items)actors.addItem(actor);
                actorLoaded=true;loadingActors=false;
                refresh();
            });
            return;
        }
        try {
            var filter=filter();
            query(()->service.logs(session,filter),p->{
                rows=p.rows();
                grid.fill(cols("admin.id","admin.actor","admin.action","admin.target","admin.reason","analytics.timestamp",
                        "analytics.outcome"),rows.stream().map(a->new Object[]{a.id(),a.admin(),actionLabel(a.action()),
                        a.target(),a.reason(),DisplayFormat.timestamp(a.time()),t("admin.outcome."+a.outcome())}).toList());
                pager.update(page,rows.size(),p.next());
                if(rows.isEmpty())status.setText(t("analytics.empty"));
            });
        }catch(DateTimeParseException|IllegalArgumentException invalid){status.setText(t("analytics.dateRange"));}
    }
    private AuditFilter filter(){
        var actor=value(actors);
        return new AuditFilter(search.getText().strip(),actor==null?null:actor.id(),value(actions),dates.range(),page);
    }
    private String actionLabel(String value){
        String key="admin.action."+value;
        return words.containsKey(key)?t(key):value;
    }
    private void details(){
        int index=grid.selected();
        if(index<0 || index>=rows.size())return;
        var a=rows.get(index);
        dialog("detail",t("admin.id")+"  "+a.id()+"\n"+t("admin.actor")+"  "+a.admin()+"\n"+
                t("admin.action")+"  "+actionLabel(a.action())+"\n"+t("admin.target")+"  "+a.target()+"\n"+
                t("admin.reason")+"  "+a.reason()+"\n"+t("admin.before")+"  "+a.before()+"\n"+
                t("admin.after")+"  "+a.after()+"\n"+t("analytics.timestamp")+"  "+DisplayFormat.timestamp(a.time())+"\n"+t("admin.outcome."+a.outcome()));
    }
}
