package com.minefield.view;

import com.minefield.dao.ProgressionDao.Metric;
import com.minefield.adventure.AdventureEngine.Item;
import com.minefield.dao.ProgressionDao.Period;
import com.minefield.dao.ProgressionDao.Rule;
import com.minefield.service.AccountService;
import com.minefield.service.Admin.*;
import com.minefield.service.Admin.Action;
import com.minefield.service.AdminService;
import com.minefield.service.AdminCsvService.Report;
import com.minefield.service.ContentAdminService;
import com.minefield.service.ContentAdminService.*;
import java.awt.*;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import javax.swing.*;

/** Danh mục Shop, thành tích và mẫu nhiệm vụ dùng biểu mẫu có kiểu và audit. */
final class AdminContentPanel extends AdminPanel.Tab {
    private static final long serialVersionUID=1L;
    static final String[] GROUPS={"SKILL","CHALLENGE","CAMPAIGN","EXPLORATION","ECONOMY","GROWTH"};
    private final Grid grid=new Grid();
    private final JTextField search=new JTextField(16);
    private final JComboBox<String> section=choices(new String[]{"shop","achievements","templates"},s->t("admin."+s));
    private final JComboBox<String> filter=choices(new String[]{},this::category);
    private final Pager pager=new Pager(p->{page=p;fill();});
    private final JButton addMission;
    private List<ShopEntry> shop=List.of();
    private List<Template> templates=List.of();
    private List<?> displayed=List.of();
    private List<String> filteredIds=List.of();
    private int page;

    AdminContentPanel(AdminService service,AccountService.Session session,ResourceBundle words,Runnable denied) {
        super(service,session,words,denied);
        var filters=row();
        filters.add(section);field(filters,"progress.search",search);filters.add(filter);
        var actions=row();
        actions.add(action("admin.edit",this::edit));actions.add(action("detail",this::details));
        actions.add(action("admin.itemHistory",this::history));
        addMission=action("admin.newMission",()->templateForm(null));
        actions.add(addMission);
        actions.add(action("admin.export",()->csv(shop()?Report.SHOP:missions()?Report.MISSIONS:Report.ACHIEVEMENTS,
                filteredIds,page,true)));
        actions.add(pager);
        var north=new JPanel(new GridLayout(0,1));north.add(filters);north.add(actions);
        add(north,BorderLayout.NORTH);add(grid.scroll);
        section.addActionListener(e->selectSection());filter.addActionListener(e->filter());watch(search,this::filter);
        selectSection();
    }

    private boolean shop(){return "shop".equals(value(section));}
    private boolean missions(){return "templates".equals(value(section));}
    private void selectSection(){
        addMission.setVisible(missions());
        displayed=List.of();
        grid.fill(new String[0],List.of());
        shop=List.of();templates=List.of();
        filter.setModel(new DefaultComboBoxModel<>(withAll(shop()?new String[]{"CONSUMABLE","OUTFIT","THEME"}:
                missions()?new String[]{"DAY","WEEK"}:GROUPS)));
        page=0;refresh();
    }
    @Override void refresh(){
        if(shop())query(()->service.content().shop(session),rows->{shop=rows;fill();});
        else {
            boolean mission=missions();
            query(()->service.content().templates(session,mission),rows->{templates=rows;fill();});
        }
    }
    private String category(String key){
        return shop()?t("shop.kind."+key):missions()?t("admin.period."+key):t("progress.group."+key);
    }
    private void filter(){page=0;fill();}
    private boolean matches(String text,String category){
        var chosen=value(filter);
        return (chosen==null||chosen.equals(category)) && text.toLowerCase(Locale.ROOT).contains(search.getText().strip().toLowerCase(Locale.ROOT));
    }
    private String localized(ShopEntry item){
        var e=item.edit();
        String edited=english()?e.nameEn():e.nameVi();
        return edited==null?t("shop.name."+item.code()):edited;
    }
    private String state(boolean active){return t(active?"admin.on":"admin.off");}
    private <T> List<T> page(List<T> found){
        int max=AdminService.PAGE_SIZE;
        page=Math.min(page,Math.max(0,(found.size()-1)/max));
        var rows=found.stream().skip((long)page*max).limit(max).toList();
        pager.update(page,rows.size(),(page+1)*max<found.size());
        return rows;
    }
    private void fill(){
        if(shop()){
            var matches=shop.stream().filter(i->matches(i.code()+" "+localized(i),i.kind().name())).toList();
            filteredIds=matches.stream().map(ShopEntry::code).toList();
            var result=page(matches);
            displayed=result;
            grid.fill(cols("admin.id","admin.name","admin.kind","admin.priceLabel","admin.state","admin.purchased","admin.used"),
                    result.stream().map(i->new Object[]{i.code(),localized(i),category(i.kind().name()),i.edit().price(),
                        state(i.edit().active()),i.purchased(),i.used()}).toList());
        } else {
            var matches=templates.stream().filter(i->matches(i.code()+" "+i.edit().name()+" "+i.edit().rule().nameEn(),
                    i.period()==null?i.edit().rule().group():i.period().name())).toList();
            filteredIds=matches.stream().map(Template::code).toList();
            var result=page(matches);
            displayed=result;
            grid.fill(cols("admin.id","admin.name","admin.kind","admin.metric","admin.goal","shop.gold","progress.xp",
                    "admin.state","admin.ongoing","admin.completed","admin.claimed"),
                    result.stream().map(i->{var edit=i.edit();var r=edit.rule();
                        return new Object[]{i.code(),english()?r.nameEn():edit.name(),
                            category(i.period()==null?r.group():i.period().name()),r.metric().name(),r.target(),
                            r.gold(),r.xp(),state(edit.active()),i.period()==null?null:i.ongoing(),i.completed(),i.claimed()};
                    }).toList());
        }
        status.setText(displayed.isEmpty()?t("admin.empty"):" ");
    }
    private Object selected(){int row=grid.selected();return row<0||row>=displayed.size()?null:displayed.get(row);}
    private void edit(){
        if(selected() instanceof ShopEntry item)shopForm(item);
        else if(selected() instanceof Template template)templateForm(template);
    }
    private void details(){
        if(selected() instanceof ShopEntry i){
            var e=i.edit();
            dialog("detail",i.code()+" · "+localized(i)+"\n"+(english()?
                    itemText(i,"desc",e.descriptionEn(),Locale.ENGLISH):itemText(i,"desc",e.descriptionVi(),Locale.ROOT)));
        } else if(selected() instanceof Template i){
            var r=i.edit().rule();
            dialog("detail",i.code()+" · "+i.edit().name()+" / "+r.nameEn()+"\n"+r.description()+"\n"+r.descriptionEn()
                    +"\n"+r.metric()+" · "+r.target()+" · "+r.gold()+" Gold · "+r.xp()+" XP");
        }
    }
    private String itemText(ShopEntry item,String key,String edited,Locale locale){
        return edited!=null?edited:ResourceBundle.getBundle("i18n.messages",locale).getString("shop."+key+"."+item.code());
    }
    private void history(){
        if(!(selected() instanceof ShopEntry item))return;
        var filter=new AuditFilter("ITEM:"+item.code(),null,Action.ITEM_EDIT,Range.all(),0);
        query(()->service.logs(session,filter),logs->dialog("admin.itemHistory",logs.rows().isEmpty()?t("admin.empty"):
                String.join("\n\n",logs.rows().stream().map(a->DisplayFormat.timestamp(a.time())+" · "+a.admin()+" · "+a.reason()
                    +"\n"+a.before()+"\n"+a.after()).toList())));
    }
    private void shopForm(ShopEntry item){
        var e=item.edit();
        var vi=input(itemText(item,"name",e.nameVi(),Locale.ROOT));var en=input(itemText(item,"name",e.nameEn(),Locale.ENGLISH));
        var dv=input(itemText(item,"desc",e.descriptionVi(),Locale.ROOT));var de=input(itemText(item,"desc",e.descriptionEn(),Locale.ENGLISH));
        var price=input(Long.toString(e.price()));
        var active=new JCheckBox(t("admin.on"),e.active());
        var form=new JPanel(new GridLayout(0,2,8,6));
        field(form,"admin.nameVi",vi);field(form,"admin.nameEn",en);
        field(form,"admin.descVi",dv);field(form,"admin.descEn",de);
        field(form,"admin.priceLabel",price);field(form,"admin.state",active);
        var effect = Item.byCode(item.code()).map(kind -> {
            var amount=new JSpinner(new SpinnerNumberModel(e.effectAmount().intValue(),1,kind.maximum(),1));
            field(form,"admin.effect."+kind.name(),amount);
            return amount;
        }).orElse(null);
        if(!accept(form,"admin.action.ITEM_EDIT"))return;
        try {
            if (effect!=null) effect.commitEdit();
            var change=new ShopEdit(vi.getText(),en.getText(),dv.getText(),de.getText(),Long.parseLong(price.getText().strip()),
                    active.isSelected(),effect==null?null:(Integer)effect.getValue());
            String why=confirm("admin.action.ITEM_EDIT",item.code());
            if(why!=null)write(()->{service.content().editShop(session,item,change,why);return null;},this::refresh);
        } catch(NumberFormatException invalid){status.setText(t("admin.price"));}
          catch(java.text.ParseException invalid){status.setText(t("admin.itemEffect"));}
    }
    private void templateForm(Template item){
        boolean create=item==null;
        var current=create?null:item.edit();
        var r=create?null:current.rule();
        var period=choices(Period.values(),p->t("admin.period."+p.name()));
        var code=input(create?"":item.code());var vi=input(create?"":current.name());var en=input(create?"":r.nameEn());
        var dv=input(create?"":r.description());var de=input(create?"":r.descriptionEn());
        var target=input(create?"1":Integer.toString(r.target()));
        var gold=input(create?"10":Integer.toString(r.gold()));var xp=input(create?"20":Integer.toString(r.xp()));
        var metric=choices(ContentAdminService.metrics(create?Period.DAY:item.period(),create?null:r.metric())
                .toArray(Metric[]::new),Metric::name);
        if(!create)metric.setSelectedItem(r.metric());
        var active=new JCheckBox(t("admin.on"),create||current.active());
        var form=new JPanel(new GridLayout(0,2,8,6));
        if(create){field(form,"admin.id",code);field(form,"admin.kind",period);}
        field(form,"admin.nameVi",vi);field(form,"admin.nameEn",en);
        field(form,"admin.descVi",dv);field(form,"admin.descEn",de);field(form,"admin.metric",metric);
        field(form,"admin.goal",target);field(form,"shop.gold",gold);field(form,"progress.xp",xp);
        field(form,"admin.state",active);
        String action=missions()?"admin.action.MISSION_EDIT":"admin.action.ACHIEVEMENT_EDIT";
        if(!accept(form,action))return;
        try {
            var change=new TemplateEdit(vi.getText(),new Rule(value(metric),Integer.parseInt(target.getText().strip()),
                    create?null:r.group(),en.getText(),dv.getText(),de.getText(),Integer.parseInt(gold.getText().strip()),
                    Integer.parseInt(xp.getText().strip())),active.isSelected());
            String key=code.getText().strip(),why=confirm(action,key);
            var cycle=value(period);
            if(why!=null)write(()->{
                if(create)service.content().createMission(session,key,cycle,change,why);
                else service.content().editTemplate(session,item,change,why);
                return null;
            },this::refresh);
        } catch(IllegalArgumentException invalid){status.setText(t("admin.rule"));}
    }
    private boolean accept(JPanel form,String key){
        return JOptionPane.showConfirmDialog(this,form,t(key),JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)
                ==JOptionPane.OK_OPTION;
    }
    private static JTextField input(String value){return new JTextField(value,24);}
}
