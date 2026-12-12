package com.minefield.view;

import com.minefield.engine.GameMode;
import com.minefield.dao.EconomyDao.Item;
import com.minefield.service.AccountService;
import com.minefield.service.Admin.*;
import com.minefield.service.AdminService;
import com.minefield.service.AdminCsvService.Report;
import com.minefield.service.Analytics.Chapter;
import java.awt.*;
import java.util.Arrays;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import javax.swing.*;

/** Danh sách và thao tác quản trị tài khoản người chơi. */
final class AdminUsersPanel extends AdminPanel.Tab {
    private static final long serialVersionUID=1L;
    private final Consumer<Replay> replay;
    private final CardLayout layout=new CardLayout();
    private final JPanel cards=new JPanel(layout);
    private final JTextField search=new JTextField(15);
    private final JComboBox<AccountState> state=choices(AccountState.values(),x->t(x==AccountState.ALL?"analytics.ALL":"admin."+x));
    private final JComboBox<UserSort> order=choices(UserSort.values(),x->t("admin.sort."+x));
    private final Grid users=new Grid(), inventory=new Grid(), achievements=new Grid(), missions=new Grid(),
            history=new Grid(), records=new Grid(), campaign=new Grid(), stages=new Grid();
    private final JTextArea profile=new JTextArea();
    private final JTabbedPane detailTabs=new JTabbedPane();
    private final JComboBox<GameMode> recordMode=choices(new GameMode[]{GameMode.CLASSIC,GameMode.NO_GUESS,
            GameMode.TIME_ATTACK,GameMode.DAILY},x->t("mode."+x));
    private final JButton details,lock,unlock,gameDetails,gameReplay,edit,reset,balance,stock;
    private final Pager userPager,missionPager,historyPager,recordPager;
    private List<User> current=List.of();
    private List<Result> games=List.of();
    private int userPage,missionPage,historyPage,recordPage;
    private Long target;
    private Player displayed;

    AdminUsersPanel(AdminService service,AccountService.Session session,ResourceBundle words,Runnable denied,
            Consumer<Replay> replay){
        super(service,session,words,denied);
        this.replay=replay;
        details=action("detail",this::openPlayer);
        lock=action("admin.lock",()->changeLock(true));
        unlock=action("admin.unlock",()->changeLock(false));
        gameDetails=action("detail",this::gameDetails);
        gameReplay=action("replay",this::gameReplay);
        edit=action("admin.action.USER_PROFILE_EDIT",this::editPlayer);
        reset=action("admin.action.USER_PASSWORD_RESET",()->passwordDialog(displayed.user()));
        balance=action("admin.action.USER_BALANCE_ADJUST",this::adjustBalance);
        stock=action("admin.action.USER_INVENTORY_ADJUST",this::adjustInventory);
        userPager=new Pager(p->{userPage=p;refresh();});
        missionPager=new Pager(p->{missionPage=p;refreshDetail();});
        historyPager=new Pager(p->{historyPage=p;refreshDetail();});
        recordPager=new Pager(p->{recordPage=p;refreshDetail();});
        cards.add(listView(),"list");
        cards.add(playerDetails(),"detail");
        add(cards,BorderLayout.CENTER);
        users.table.getSelectionModel().addListSelectionListener(e->selection());
        history.table.getSelectionModel().addListSelectionListener(e->gameSelection());
        detailTabs.addChangeListener(e->{if(target!=null) refreshDetail();});
        recordMode.addActionListener(e->{recordPage=0;if(target!=null) refreshDetail();});
        watch(search,this::newFilter);
        state.addActionListener(e->newFilter());order.addActionListener(e->newFilter());
        selection();gameSelection();
    }

    private JPanel listView(){
        var panel=new JPanel(new BorderLayout(7,7));
        var bar=row();
        field(bar,"progress.search",search);field(bar,"progress.state",state);
        field(bar,"admin.order",order);
        bar.add(action("analytics.refresh",this::refresh));
        bar.add(action("admin.action.USER_CREATE",()->passwordDialog(null)));
        panel.add(bar,BorderLayout.NORTH);
        panel.add(users.scroll);
        var bottom=row();bottom.add(userPager);bottom.add(details);bottom.add(lock);bottom.add(unlock);
        bottom.add(action("admin.export",()->csv(Report.USERS,filter(),userPage,true)));
        panel.add(bottom,BorderLayout.SOUTH);
        return panel;
    }

    private JPanel playerDetails(){
        var panel=new JPanel(new BorderLayout(6,6));
        var bar=row();
        bar.add(action("back",()->{target=null;displayed=null;layout.show(cards,"list");refresh();}));
        bar.add(action("analytics.refresh",this::refresh));
        bar.add(edit);bar.add(reset);bar.add(balance);bar.add(stock);
        panel.add(bar,BorderLayout.NORTH);
        profile.setEditable(false);
        profile.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));
        detailTabs.addTab(t("account"),new JScrollPane(profile));
        detailTabs.addTab(t("shop.INVENTORY"),inventory.scroll);
        detailTabs.addTab(t("progress.achievements"),achievements.scroll);
        detailTabs.addTab(t("progress.missionHistory"),view(missions,missionPager));
        var historyActions=row();
        historyActions.add(historyPager);historyActions.add(gameDetails);historyActions.add(gameReplay);
        detailTabs.addTab(t("history"),view(history,historyActions));
        var recordActions=row();
        field(recordActions,"mode",recordMode);recordActions.add(recordPager);
        detailTabs.addTab(t("analytics.records"),view(records,recordActions));
        var adventure=new JPanel(new GridLayout(2,1,4,4));
        adventure.add(campaign.scroll);adventure.add(stages.scroll);
        detailTabs.addTab(t("analytics.campaign"),adventure);
        panel.add(detailTabs);
        return panel;
    }

    private static JPanel view(Grid grid,JComponent actions){
        var panel=new JPanel(new BorderLayout());
        panel.add(grid.scroll);panel.add(actions,BorderLayout.SOUTH);
        return panel;
    }

    private void newFilter(){userPage=0;schedule();}

    @Override void refresh(){
        if(target!=null){loadPlayer(target);return;}
        var filter=filter();
        query(()->service.users(session,filter),page->{
            current=page.rows();
            users.fill(cols("admin.id","username","displayName","level","progress.xp","shop.gold",
                    "progress.state","admin.joined","admin.lastPlayed"),current.stream().map(u->new Object[]{u.id(),
                    u.username(),u.displayName(),u.level(),u.xp(),u.gold(),state(u.locked()),
                    DisplayFormat.timestamp(u.registered()),DisplayFormat.timestamp(u.latest())}).toList());
            userPager.update(userPage,current.size(),page.next());
            selection();
            if(current.isEmpty())status.setText(t("analytics.empty"));
        });
    }
    private UserFilter filter(){
        return new UserFilter(search.getText().strip(),value(state),"PLAYER",value(order),userPage);
    }

    private User selected(){
        int row=users.selected();
        return row<0 || row>=current.size()?null:current.get(row);
    }

    private void selection(){
        var u=selected();
        details.setEnabled(u!=null);
        lock.setEnabled(u!=null && !u.locked());unlock.setEnabled(u!=null && u.locked());
    }

    private void changeLock(boolean locked){
        var user=selected();
        if(user==null) return;
        String why=confirm(locked?"admin.lock":"admin.unlock",user.username());
        if(why==null)return;
        write(()->{service.setLocked(session,user.id(),locked,why);return null;},this::refresh);
    }

    private void openPlayer(){
        var user=selected();
        if(user==null)return;
        showPlayer(user.id());
    }

    private void showPlayer(long id){
        target=id;
        displayed=null;
        missionPage=historyPage=recordPage=0;
        detailTabs.setSelectedIndex(0);
        loadPlayer(id);
    }

    private void loadPlayer(long id){
        query(()->service.player(session,id),p->{
            displayed=p;
            var u=p.user();
            boolean editable="PLAYER".equals(u.role());
            edit.setEnabled(editable);reset.setEnabled(editable);balance.setEnabled(editable);
            stock.setEnabled(editable);
            profile.setText(t("username")+"  "+u.username()+"\n"+t("displayName")+"  "+u.displayName()+
                    "\n"+t("admin.role")+"  "+role(u.role())+"\n"+t("progress.state")+"  "+state(u.locked())+"\n"+
                    t("level")+"  "+u.level()+"\nXP  "+u.xp()+"\n"+t("shop.gold")+"  "+u.gold()+"\n"+
                    t("analytics.stars")+"  "+p.campaign().stream().mapToInt(Chapter::stars).sum());
            inventory.fill(cols("progress.name","admin.quantity","admin.equipped"),p.inventory().stream().map(i->{
                return new Object[]{i.localizedName(words),i.owned(),i.equipped()?t("admin.yes"):"—"};
            }).toList());
            achievements.fill(cols("progress.name","progress.measure","progress.unlockedAt","progress.state"),
                    p.achievements().stream().map(a->new Object[]{english()?a.rule().nameEn():a.name(),
                            a.progress()+"/"+a.rule().target(),DisplayFormat.timestamp(a.unlockedAt()),
                            t(a.claimed()?"progress.state.CLAIMED":a.unlockedAt()==null?"progress.state.LOCKED":"progress.state.COMPLETE")
                    }).toList());
            campaign.fill(cols("analytics.chapters","analytics.stages","analytics.stars"),p.campaign().stream()
                    .map(c->new Object[]{t("adv.world."+c.chapter()),c.stages(),c.stars()}).toList());
            stages.fill(cols("analytics.stage","analytics.stars","analytics.best","analytics.moves"),p.stages().stream()
                    .map(c->new Object[]{english()?c.nameEn():c.nameVi(),c.stars(),DisplayFormat.seconds(c.millis()),c.moves()}).toList());
            layout.show(cards,"detail");
            refreshDetail();
        });
    }

    private void passwordDialog(User user){
        if(!readyToWrite()) return;
        boolean create=user==null;
        String action=create?"admin.action.USER_CREATE":"admin.action.USER_PASSWORD_RESET";
        var login=new JTextField(create?"":user.username(),22);
        login.setEditable(create);
        var password=new JPasswordField(22);
        var confirmation=new JPasswordField(22);
        var why=new JTextField(22);
        var form=form("username",login,"passwordNew",password,"confirmPassword",confirmation,"admin.reason",why);
        if(!acceptForm(action,form)){
            password.setText("");confirmation.setText("");
            return;
        }
        char[] secret=password.getPassword(),repeat=confirmation.getPassword();
        password.setText("");confirmation.setText("");
        boolean matches=Arrays.equals(secret,repeat);
        Arrays.fill(repeat,'\0');
        if(!matches){
            Arrays.fill(secret,'\0');status.setText(t("err.confirm"));return;
        }
        String username=login.getText(),reason=why.getText();
        writeResult(()->{
            try{
                if(create) return service.createPlayer(session,username,secret,reason);
                service.resetPlayerPassword(session,user.id(),secret,reason);
                return user.id();
            }finally{
                Arrays.fill(secret,'\0');
            }
        },id->{
            if(create) showPlayer(id);
            else status.setText(t("admin.playerSaved"));
        });
    }

    private void editPlayer(){
        if(!readyToWrite()) return;
        var user=displayed.user();
        var name=new JTextField(user.displayName(),22);
        var avatar=new JComboBox<>(new String[]{"default","forest","ice","lava"});
        avatar.setSelectedItem(user.avatar());
        var why=new JTextField(22);
        if(!acceptForm("admin.action.USER_PROFILE_EDIT",form("displayName",name,"avatar",avatar,"admin.reason",why)))
            return;
        String display=name.getText(),icon=value(avatar),reason=why.getText();
        write(()->{service.editPlayer(session,user,display,icon,reason);return null;},this::refresh);
    }

    private void adjustBalance(){
        if(!readyToWrite()) return;
        var user=displayed.user();
        var gold=new JTextField("0",18);
        var xp=new JTextField("0",18);
        var why=new JTextField(22);
        var form=form("admin.goldDelta",gold,"admin.xpDelta",xp,"admin.reason",why);
        form.add(new JLabel(t("shop.gold")+" "+user.gold()+"   ·   XP "+user.xp()));
        form.add(new JLabel(t("admin.deltaHint")));
        if(!acceptForm("admin.action.USER_BALANCE_ADJUST",form)) return;
        try{
            long goldDelta=Long.parseLong(gold.getText().strip()),xpDelta=Long.parseLong(xp.getText().strip());
            String reason=why.getText();
            write(()->{service.adjustPlayerBalance(session,user.id(),goldDelta,xpDelta,reason);return null;},this::refresh);
        }catch(NumberFormatException invalid){
            status.setText(t("admin.playerRange"));
        }
    }

    private void adjustInventory(){
        if(!readyToWrite()) return;
        long id=displayed.user().id();
        query(()->service.editableInventory(session,id),items->inventoryDialog(id,items));
    }

    private void inventoryDialog(long id,List<Item> items){
        if(items.isEmpty()){status.setText(t("analytics.empty"));return;}
        var item=choices(items.toArray(Item[]::new),i->i.localizedName(words)+" ("+i.owned()+")");
        var quantity=new JTextField("1",18);
        var why=new JTextField(22);
        var form=form("progress.name",item,"admin.quantityDelta",quantity,"admin.reason",why);
        form.add(new JLabel(t("admin.deltaHint")));
        if(!acceptForm("admin.action.USER_INVENTORY_ADJUST",form)) return;
        try{
            String code=value(item).code(),reason=why.getText();
            long delta=Long.parseLong(quantity.getText().strip());
            write(()->{service.adjustPlayerInventory(session,id,code,delta,reason);return null;},this::refresh);
        }catch(NumberFormatException invalid){
            status.setText(t("admin.playerRange"));
        }
    }

    private JPanel form(Object... entries){
        var fields=new JPanel(new GridLayout(0,1,0,5));
        for(int i=0;i<entries.length;i+=2){
            JComponent input=(JComponent)entries[i+1];
            var label=new JLabel(t((String)entries[i]));
            label.setLabelFor(input);
            fields.add(label);fields.add(input);
        }
        return fields;
    }

    private boolean acceptForm(String action,JPanel fields){
        return JOptionPane.showConfirmDialog(this,fields,t(action),JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION && readyToWrite();
    }

    private void refreshDetail(){
        if(target==null)return;
        long id=target;
        cancel();
        switch(detailTabs.getSelectedIndex()){
            case 3 -> {
                int page=missionPage;
                query(()->service.missions(session,id,page),items->{
                    missions.fill(cols("progress.name","progress.measure","analytics.start","progress.state"),
                            items.rows().stream().map(m->new Object[]{ProgressionPanel.name(words,m),
                                    m.progress()+"/"+m.rule().target(),DisplayFormat.date(m.start()),t("progress.state."+m.state())}).toList());
                    missionPager.update(page,items.rows().size(),items.next());
                });
            }
            case 4 -> {
                int page=historyPage;
                query(()->service.history(session,id,page),items->{
                    games=items.rows();
                    history.fill(cols("admin.id","mode","difficulty","analytics.outcome","analytics.timestamp","analytics.validity"),
                            games.stream().map(r->new Object[]{r.id(),t("mode."+r.entry().mode()),tier(r.entry().difficulty()),
                                    t("state."+r.entry().status()),DisplayFormat.timestamp(r.stamp()),r.entry().eligible()?t("rankYes"):reason(r.entry().reason())}).toList());
                    historyPager.update(page,games.size(),items.next());
                    gameSelection();
                });
            }
            case 5 -> {
                int page=recordPage;
                var mode=value(recordMode);
                query(()->service.records(session,id,mode,page),items->{
                    records.fill(cols("admin.id","difficulty","analytics.day","analytics.best","analytics.timestamp"),
                            items.rows().stream().map(r->new Object[]{r.id(),tier(r.difficulty()),
                                    DisplayFormat.storedDate(r.group()),DisplayFormat.seconds(r.millis()),DisplayFormat.timestamp(r.timestamp())}).toList());
                    recordPager.update(page,items.rows().size(),items.next());
                });
            }
            default -> {}
        }
    }

    private Result selectedGame(){
        int row=history.selected();
        return row<0 || row>=games.size()?null:games.get(row);
    }
    private void gameSelection(){
        var result=selectedGame();
        gameDetails.setEnabled(result!=null);gameReplay.setEnabled(result!=null && result.replayable());
    }
    private void gameDetails(){
        var result=selectedGame();
        if(result!=null)query(()->service.result(session,result.id()),r->dialog("detail",AdminResultsPanel.text(this,r)));
    }
    private void gameReplay(){
        var result=selectedGame();
        if(result!=null && result.replayable())query(()->service.replay(session,result.id()),replay);
    }
    private String role(String code){return t("admin.role."+code);}
    private String state(boolean locked){return t(locked?"admin.LOCKED":"admin.ACTIVE");}
}
