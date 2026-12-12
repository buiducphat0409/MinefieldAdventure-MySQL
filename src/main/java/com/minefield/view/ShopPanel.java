package com.minefield.view;

import com.minefield.dao.EconomyDao.Entry;
import com.minefield.dao.EconomyDao;
import com.minefield.dao.EconomyDao.Item;
import com.minefield.dao.EconomyDao.Kind;
import com.minefield.dao.EconomyDao.Purchase;
import com.minefield.service.AccountService;
import com.minefield.service.ShopService;
import java.awt.*;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.UUID;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Card dùng ảnh chụp từ Service để hiển thị cửa hàng, túi đồ và sổ Gold. */
final class ShopPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    enum Section { STORE, INVENTORY, LEDGER }

    private final GameFrame frame;
    private final ResourceBundle words;
    private final ShopService shop;
    private final AccountService.Session session;
    private final CardLayout views = new CardLayout();
    private final JPanel body = new JPanel(views);
    private final JLabel gold = new JLabel(), status = new JLabel(" "), pageLabel = new JLabel();
    private final DefaultListModel<Item> items = new DefaultListModel<>();
    private final JList<Item> list = new JList<>(items);
    private final DefaultListModel<String> events = new DefaultListModel<>();
    private final JTextField search = new JTextField(18);
    private final JComboBox<String> kinds = new JComboBox<>();
    private final JTextArea details = new JTextArea(4,24);
    private final JLabel itemTitle = new JLabel(" ");
    private final JSpinner quantity = new JSpinner(new SpinnerNumberModel(1,1,ShopService.MAX_QUANTITY,1));
    private final JButton buy, equip, previous, next;
    private ShopService.Overview overview;
    private ShopService.Ledger ledger;
    private Section section;
    private int page;
    private boolean busy;
    private Purchase pendingOrder;

    ShopPanel(GameFrame frame, ResourceBundle words, ShopService shop, AccountService.Session session, Runnable back) {
        super(new BorderLayout(10,10));
        this.frame=frame;
        this.words=words;
        this.shop=shop;
        this.session=session;
        setBorder(BorderFactory.createEmptyBorder(16,20,16,20));
        var nav=new JPanel(new FlowLayout(FlowLayout.LEADING));
        nav.add(button("back",back));
        for (var tab:Section.values()) nav.add(button("shop."+tab,()->open(tab)));
        nav.add(gold);
        gold.setIcon(GameArt.icon("coin", 22));
        add(nav,BorderLayout.NORTH);
        buy=button("shop.buy",this::confirm);
        GameStyle.primary(buy);
        equip=button("shop.equip",this::equipSelected);
        previous=button("prev",()->fetchLedger(page-1));
        next=button("next",()->fetchLedger(page+1));
        body.add(itemView(),"items");
        body.add(ledgerView(),"ledger");
        add(body);
        add(status,BorderLayout.SOUTH);
    }

    private JPanel itemView() {
        var panel=new JPanel(new BorderLayout(8,8));
        var filters=new JPanel(new FlowLayout(FlowLayout.LEADING));
        var searchLabel=new JLabel(t("shop.search"));
        searchLabel.setLabelFor(search);
        filters.add(searchLabel);
        filters.add(search);
        var type=new JLabel(t("shop.type"));
        type.setLabelFor(kinds);
        filters.add(type);
        kinds.addItem(t("shop.all"));
        for (Kind kind:Kind.values()) kinds.addItem(t("shop.kind."+kind));
        filters.add(kinds);
        panel.add(filters,BorderLayout.NORTH);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFixedCellHeight(54);
        list.setCellRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID=1L;
            @Override public Component getListCellRendererComponent(JList<?> source,Object value,int index,
                    boolean selected,boolean focus) {
                super.getListCellRendererComponent(source,value,index,selected,focus);
                if(value instanceof Item i){
                    setIcon(GameArt.item(i.code(), 34));
                    setIconTextGap(GameStyle.GAP);
                    setBorder(BorderFactory.createEmptyBorder(4, GameStyle.GAP, 4, GameStyle.GAP));
                    String meta = t("shop.kind." + i.kind()) + " · " + t("shop.owned") + " " + i.owned()
                            + (section == Section.STORE ? " · " + (i.active() ? i.price() + " " + t("shop.gold")
                                    : t("shop.offSale")) : "")
                            + (i.equipped() ? " · " + t("shop.equipped") : "");
                    setText("<html><b>" + html(i.localizedName(words)) + "</b><br>" + html(meta) + "</html>");
                    setToolTipText(i.localizedDescription(words));
                }
                return this;
            }
        });
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setFont(list.getFont());
        var controls=new JPanel(new FlowLayout(FlowLayout.LEADING));
        var amount=new JLabel(t("shop.quantity"));
        amount.setLabelFor(quantity);
        controls.add(amount);
        controls.add(quantity);
        controls.add(buy);
        var summary=new JPanel(new BorderLayout(GameStyle.GAP, GameStyle.GAP));
        GameStyle.card(summary);
        summary.add(GameStyle.heading(itemTitle, 17f), BorderLayout.NORTH);
        summary.add(GameStyle.pageScroll(details));
        var actions=new JPanel(new BorderLayout());
        actions.add(controls,BorderLayout.CENTER);
        var equipment=new JPanel(new FlowLayout(FlowLayout.LEADING));
        equipment.add(equip);
        actions.add(equipment,BorderLayout.SOUTH);
        summary.add(actions,BorderLayout.SOUTH);
        var split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(list), summary);
        split.setResizeWeight(0.53);
        panel.add(split);
        list.addListSelectionListener(e->refreshSelection());
        kinds.addActionListener(e->filter());
        search.getDocument().addDocumentListener(new DocumentListener(){
            @Override public void insertUpdate(DocumentEvent e){filter();}
            @Override public void removeUpdate(DocumentEvent e){filter();}
            @Override public void changedUpdate(DocumentEvent e){filter();}
        });
        return panel;
    }

    private JPanel ledgerView() {
        var panel=new JPanel(new BorderLayout());
        panel.add(new JScrollPane(new JList<>(events)));
        var controls=new JPanel(new FlowLayout(FlowLayout.LEADING));
        controls.add(previous);
        controls.add(pageLabel);
        controls.add(next);
        panel.add(controls,BorderLayout.SOUTH);
        return panel;
    }

    void open(Section tab) {
        if (busy) return;
        section=tab;
        status.setText(" ");
        if (section==Section.LEDGER) {
            views.show(body,"ledger");
            fetchLedger(0);
        } else {
            views.show(body,"items");
            quantity.getParent().setVisible(section==Section.STORE);
            if (overview==null)
                request(()->shop.overview(session),this::applyOverview);
            else
                filter();
        }
    }

    private void equipSelected(){
        var item=list.getSelectedValue();
        if (busy || section!=Section.INVENTORY || item==null || item.kind()==Kind.CONSUMABLE) return;
        boolean equipItem=!item.equipped();
        request(()->shop.equip(session,item.code(),equipItem),view->{
            applyOverview(view);
            status.setText(t(equipItem?"shop.equipDone":"shop.unequipDone")
                    + ProgressionPanel.achievementNotice(words,view.unlocked()));
        });
    }

    private void confirm() {
        var item=list.getSelectedValue();
        if (busy || section!=Section.STORE) return;
        if (pendingOrder!=null) {
            submit(pendingOrder);
            return;
        }
        if (item==null) return;
        try { quantity.commitEdit(); }
        catch (java.text.ParseException invalid) { status.setText(t("shop.invalid")); return; }
        int count=(int)quantity.getValue();
        if (item.kind()!=Kind.CONSUMABLE && count!=1) {
            status.setText(t("shop.decorLimit"));
            return;
        }
        var order=new Purchase(UUID.randomUUID(),item.code(),count,item.price());
        long total;
        try { total=order.cost(); }
        catch (ArithmeticException overflow) {status.setText(t("shop.invalid")); return;}
        String prompt=format("shop.confirm",count,item.localizedName(words),total);
        if(JOptionPane.showConfirmDialog(this,prompt,t("shop.STORE"),JOptionPane.OK_CANCEL_OPTION)
                !=JOptionPane.OK_OPTION) return;
        submit(order);
    }

    private void submit(Purchase order) {
        pendingOrder=order;
        request(()->shop.buy(session,order),updated->{
            pendingOrder=null;
            applyOverview(updated);
            status.setText(t("shop.purchased") + ProgressionPanel.achievementNotice(words,updated.unlocked()));
            frame.sound(com.minefield.audio.AudioManager.Effect.UI);
            frame.announce(null, updated.unlocked(), null, false);
        });
    }

    private void fetchLedger(int requestedPage) {
        request(()->shop.history(session,requestedPage),result->{
            page=requestedPage;
            ledger=result;
            gold.setText(t("shop.gold")+" "+result.gold());
            events.clear();
            for(var entry:result.entries()) events.addElement(entryText(entry));
            if(events.isEmpty()) events.addElement(t("shop.noEvents"));
            pageLabel.setText(t("page")+" "+(requestedPage+1));
        });
    }

    private String entryText(Entry entry) {
        String label;
        if(entry.reward()){
            String event=entry.id();
            label=EconomyDao.dailyAutoFee(event)?t("shop.dailyAutoFee"):
                    event.startsWith("adventure:")?t("shop.winAdventure"):
                    event.startsWith("daily:")?t("shop.winDaily"):
                    event.startsWith("daily-practice:")?t("progress.source.daily-practice"):
                    event.startsWith("practice:")?t("progress.source.practice"):
                    event.startsWith("achievement:")?t("progress.source.achievement"):
                    event.startsWith("mission:")?t("progress.source.mission"):t("shop.reward");
        }else label=t("shop.purchase")+" "+name(entry.code(),entry.itemName())+" × "+entry.quantity();
        return DisplayFormat.timestamp(entry.createdAt())+"   ·   "+label+"   ·   "+(entry.goldDelta()>0?"+":"")+entry.goldDelta()
                +" "+t("shop.gold")+"   ·   "+entry.id();
    }

    private <T> void request(java.util.concurrent.Callable<T> operation, Consumer<T> done) {
        busy=true;
        status.setText(t("working"));
        refreshSelection();
        frame.task(operation,result->{
            if(!isShowing()) return;
            busy=false;
            status.setText(" ");
            done.accept(result);
            refreshSelection();
        },failure->{
            if(!isShowing()) return;
            busy=false;
            if (failure instanceof AccountService.Rejected && section==Section.STORE) pendingOrder=null;
            String key=failure instanceof AccountService.Rejected rejected?rejected.getMessage():"dbError";
            String message=AccountService.CommitUnknown.message(failure,words,key);
            if(key.equals("shop.changed") || key.equals("shop.unavailable")) {
                request(()->shop.overview(session),updated->{applyOverview(updated);status.setText(message);});
            }else status.setText(message);
            refreshSelection();
        });
    }

    private void applyOverview(ShopService.Overview result){
        overview=result;
        frame.applyAppearance(result);
        gold.setForeground(GameStyle.gold());
        gold.setText(t("shop.gold")+" "+result.gold());
        filter();
    }

    private void filter(){
        if(overview==null || section==Section.LEDGER) return;
        var selected=list.getSelectedValue();
        int kind=kinds.getSelectedIndex()-1;
        String query=search.getText().strip().toLowerCase(Locale.ROOT);
        items.clear();
        for(var item:overview.items()){
            if(section==Section.INVENTORY && item.owned()==0) continue;
            if(kind>=0 && item.kind().ordinal()!=kind) continue;
            if((item.localizedName(words)+" "+item.localizedDescription(words)).toLowerCase(Locale.ROOT).contains(query))
                items.addElement(item);
        }
        if(selected!=null) {
            for(int i=0;i<items.size();i++) if(items.get(i).code().equals(selected.code())) list.setSelectedIndex(i);
        }
        if(list.isSelectionEmpty() && !items.isEmpty()) list.setSelectedIndex(0);
        refreshSelection();
    }

    private void refreshSelection(){
        var item=list.getSelectedValue();
        boolean selling=section==Section.STORE && item!=null && item.active();
        boolean cosmetic=section==Section.INVENTORY && item!=null && item.kind()!=Kind.CONSUMABLE;
        equip.getParent().setVisible(cosmetic);
        equip.setEnabled(!busy && cosmetic);
        equip.setText(t(cosmetic && item.equipped()?"shop.unequip":"shop.equip"));
        boolean reconcile=pendingOrder!=null && section==Section.STORE;
        buy.setText(t(reconcile?"shop.reconcile":"shop.buy"));
        buy.setEnabled(!busy && (reconcile || selling && (item.kind()==Kind.CONSUMABLE || item.owned()==0)));
        quantity.setEnabled(buy.isEnabled() && !reconcile);
        previous.setEnabled(!busy && page>0);
        next.setEnabled(!busy && ledger!=null && ledger.hasNext());
        if(section==Section.LEDGER) return;
        itemTitle.setIcon(item == null ? null : GameArt.item(item.code(), 48));
        itemTitle.setText(item == null ? t("shop.empty") : item.localizedName(words));
        details.setText(item==null?t("shop.empty"):item.localizedName(words)+" · "+t("shop.kind."+item.kind())
                +" · "+t("shop.owned")+" "+item.owned()
                +(selling?" · "+item.price()+" "+t("shop.gold")
                        : section == Section.STORE ? " · " + t("shop.offSale") : "")
                +"\n"+item.localizedDescription(words)+"\n"+condition(item));
        details.setCaretPosition(0);
    }

    private JButton button(String key,Runnable action){
        var control=new JButton(t(key));
        control.addActionListener(e->action.run());
        return control;
    }
    private String t(String key){return words.getString(key);}
    private String format(String key,Object... values){return new MessageFormat(t(key),words.getLocale()).format(values);}
    private String name(String code,String fallback){
        String key="shop.name."+code;
        return words.containsKey(key)?t(key):fallback;
    }

    private String condition(Item item) {
        String key=item.kind()==Kind.CONSUMABLE?"shop.condition."+item.code():"shop.cosmeticReady";
        return words.containsKey(key)?t(key):"";
    }

    private static String html(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
