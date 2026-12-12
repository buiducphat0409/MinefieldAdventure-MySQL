package com.minefield.view;

import com.minefield.service.AccountService;
import com.minefield.service.Admin.*;
import com.minefield.service.AdminService;
import com.minefield.service.AdminCsvService.Report;
import com.minefield.service.Analytics.Bucket;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.time.LocalDate;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/** Điều hướng Admin trong CardLayout hiện có. Mỗi tab tự quản vòng đời worker. */
final class AdminPanel extends JPanel {
    private static final long serialVersionUID=1L;
    private final JTabbedPane tabs=new JTabbedPane(JTabbedPane.TOP,JTabbedPane.SCROLL_TAB_LAYOUT);
    private final List<Tab> views;
    private Tab current;
    private boolean open;

    AdminPanel(AdminService service,AccountService.Session session,Actor actor,ResourceBundle words,
            Consumer<Replay> replay,Runnable back,Runnable logout,Runnable denied) {
        super(new BorderLayout(8,8));
        setBorder(BorderFactory.createEmptyBorder(12,16,12,16));
        var bar=new JPanel(new BorderLayout(8,4));
        String administrator=actor.displayName().equals(actor.username())?actor.displayName():
                actor.displayName()+" ("+actor.username()+")";
        var identity=GameStyle.heading(new JLabel(words.getString("admin.title")+"   ·   "+administrator,
                GameArt.icon("shield", 26), SwingConstants.LEADING), 20f);
        bar.add(identity);
        var actions=new JPanel(new FlowLayout(FlowLayout.TRAILING));
        actions.add(button(words.getString("back"),back));
        actions.add(button(words.getString("logout"),logout));
        bar.add(actions,BorderLayout.EAST);
        add(bar,BorderLayout.NORTH);
        views=List.of(new AdminDashboardPanel(service,session,words,denied),
                new AdminUsersPanel(service,session,words,denied,replay),
                new AdminResultsPanel(service,session,words,denied,replay),
                new AdminAdventurePanel(service,session,words,denied),
                new AdminContentPanel(service,session,words,denied),
                new AdminHistoryPanel(service,session,words,denied,replay),
                new AdminAuditPanel(service,session,words,denied),
                (service.backupRestoreAvailable() || service.mysqlRecoveryAvailable())?new AdminBackupPanel(service,session,words,denied,()->{
                    var window=SwingUtilities.getWindowAncestor(this);
                    logout.run();
                    if(window!=null)window.dispose();
                }):new Tab(service,session,words,denied) {
                    private static final long serialVersionUID=1L;
                    @Override void refresh(){status.setText(t("admin.mysqlMaintenance"));}
                });
        String[] labels={"dashboard","users","results","adventure","content","history","audit","maintenance"};
        String[] icons={"compass","rank","flag","forest","chest","clock","mission","lock"};
        for(int i=0;i<labels.length;i++)
            tabs.addTab(words.getString("admin."+labels[i]), GameArt.icon(icons[i], 17), views.get(i));
        tabs.addChangeListener(e->switchTab());
        add(tabs);
    }

    void start(){open=true;switchTab();}
    void stop(){open=false;if(current!=null) current.close();current=null;}
    private void switchTab(){
        if(!open) return;
        if(current!=null) current.close();
        current=views.get(tabs.getSelectedIndex());
        current.open();
    }

    static JButton button(String text,Runnable action) {
        var button=new JButton(text);
        button.addActionListener(e->action.run());
        return button;
    }

    abstract static class Tab extends JPanel {
        private static final long serialVersionUID=1L;
        final AdminService service;
        final AccountService.Session session;
        final ResourceBundle words;
        final JLabel status=new JLabel(" ");
        private final Runnable denied;
        private final Timer debounce=new Timer(220,e->refresh());
        private SwingWorker<?,?> worker;
        private boolean active,mutating;

        Tab(AdminService service,AccountService.Session session,ResourceBundle words,Runnable denied) {
            super(new BorderLayout(7,7));
            this.service=service;this.session=session;this.words=words;this.denied=denied;
            add(status,BorderLayout.SOUTH);
            debounce.setRepeats(false);
        }
        void open(){active=true;refresh();}
        void close(){active=false;cancel();}
        abstract void refresh();
        String t(String key){return words.getString(key);}
        boolean english(){return words.getLocale().getLanguage().equals("en");}
        JButton action(String key,Runnable work){return button(t(key),work);}
        <T> T value(JComboBox<T> box){return box.getItemAt(box.getSelectedIndex());}
        void schedule(){
            if(!active || mutating) return;
            cancel();
            debounce.restart();
        }
        void cancel(){
            debounce.stop();
            if (worker!=null && !mutating) {worker.cancel(true);worker=null;}
        }
        <T> void query(Callable<T> task,Consumer<T> result){ submit(task,result,false); }
        void write(Callable<Void> task,Runnable done) { submit(task,unused->done.run(),true); }
        <T> void writeResult(Callable<T> task,Consumer<T> done){submit(task,done,true);}
        <T> void writeResult(Callable<T> task,Consumer<T> done,Consumer<String> failure){
            submit(task,done,true,failure);
        }
        boolean readyToWrite(){return active && !mutating;}
        void csv(Report report,Object filter,int page,boolean pageable) {
            if(!active || mutating)return;
            int choice=0;
            if(pageable){
                Object[] options={t("admin.exportPage"),t("admin.exportAll")};
                choice=JOptionPane.showOptionDialog(this,t("admin.exportScope"),t("admin.export"),
                        JOptionPane.DEFAULT_OPTION,JOptionPane.QUESTION_MESSAGE,null,options,options[0]);
                if(choice<0)return;
            }
            boolean all=!pageable||choice==1;
            var chooser=new JFileChooser();
            chooser.setDialogTitle(t("admin.export"));
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV","csv"));
            chooser.setSelectedFile(new java.io.File("minefield-"+report.name().toLowerCase(java.util.Locale.ROOT)+".csv"));
            if(chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
            var file=chooser.getSelectedFile().toPath();
            if(Files.exists(file,LinkOption.NOFOLLOW_LINKS)){status.setText(t("admin.exportExists"));return;}
            submit(()->{
                try{return service.csv().export(session,report,filter,page,all,file);}
                catch(IOException failure){throw new AccountService.Rejected("admin.exportError");}
            },n->status.setText(t("admin.exportDone")+" · "+n),true);
        }
        private <T> void submit(Callable<T> task,Consumer<T> result,boolean write) {
            submit(task,result,write,status::setText);
        }
        private <T> void submit(Callable<T> task,Consumer<T> result,boolean write,Consumer<String> failure) {
            if (!active || mutating) return;
            cancel();
            mutating=write;
            status.setText(t("working"));
            worker=new SwingWorker<T,Void>() {
                @Override protected T doInBackground()throws Exception{return task.call();}
                @Override protected void done() {
                    if(worker!=this) return;
                    worker=null;mutating=false;
                    if (!active || isCancelled()) return;
                    try{
                        status.setText(" ");
                        result.accept(get());
                    } catch(InterruptedException ex){Thread.currentThread().interrupt();}
                    catch(ExecutionException ex){
                        if(ex.getCause() instanceof AccountService.Rejected rejected){
                            String key=rejected.getMessage();
                            if (key.equals("err.session") || key.equals("admin.denied")) denied.run();
                            else failure.accept(t(key));
                        } else {
                            Logger.getLogger(getClass().getName()).log(Level.WARNING,"Admin database operation",ex.getCause());
                            failure.accept(AccountService.CommitUnknown.message(ex.getCause(),words,"dbError"));
                        }
                    }
                }
            };
            worker.execute();
        }
        void watch(JTextField field,Runnable listener) {
            field.getDocument().addDocumentListener(new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent e){listener.run();}
                @Override public void removeUpdate(DocumentEvent e){listener.run();}
                @Override public void changedUpdate(DocumentEvent e){listener.run();}
            });
        }
        <T> JComboBox<T> choices(T[] options,Function<T,String> text) {
            var box=new JComboBox<>(options);
            box.setRenderer((list,value,index,selected,focus)->new DefaultListCellRenderer()
                    .getListCellRendererComponent(list,value==null?t("analytics.ALL"):text.apply(value),index,selected,focus));
            return box;
        }
        <T> T[] withAll(T[] options) {
            var all=java.util.Arrays.copyOf(options,options.length+1);
            System.arraycopy(options,0,all,1,options.length);
            all[0]=null;
            return all;
        }
        JPanel row(){return new JPanel(new FlowLayout(FlowLayout.LEADING,6,3));}
        void field(JPanel row,String key,JComponent field) {
            var label=new JLabel(t(key));label.setLabelFor(field);row.add(label);row.add(field);
        }
        String tier(String code){return code==null?"—":t("difficulty."+code).split(" · ",2)[0];}
        String reason(String key){return key==null?"—":words.containsKey("reason."+key)?t("reason."+key):key;}
        void dialog(String key,String text) {
            var area=new JTextArea(text,12,58);
            area.setWrapStyleWord(true);area.setLineWrap(true);area.setEditable(false);area.setCaretPosition(0);
            JOptionPane.showMessageDialog(this,new JScrollPane(area),t(key),JOptionPane.INFORMATION_MESSAGE);
        }
        String confirm(String action,String target) {
            String why=JOptionPane.showInputDialog(this,t("admin.reasonPrompt"),t(action),JOptionPane.QUESTION_MESSAGE);
            if(why==null) return null;
            why=why.strip();
            if(why.isEmpty() || why.length()>300 || why.chars().anyMatch(Character::isISOControl)){
                status.setText(t("admin.reasonRequired"));return null;
            }
            return JOptionPane.showConfirmDialog(this,t(action)+" · "+target+"\n"+why,t("admin.confirm"),
                    JOptionPane.OK_CANCEL_OPTION,JOptionPane.WARNING_MESSAGE)==JOptionPane.OK_OPTION?why:null;
        }
        final class Dates extends JPanel {
            private static final long serialVersionUID=1L;
            private final JComboBox<String> preset=choices(new String[]{"ALL","today","seven","thirty","month","custom"},
                    x->t("analytics."+x));
            private final JComboBox<Bucket> bucket=choices(Bucket.values(),x->t("analytics."+x));
            private final JTextField start=new JTextField(10),end=new JTextField(10);
            Dates(boolean group,Runnable changed){
                super(new FlowLayout(FlowLayout.LEADING,6,0));
                field(this,"analytics.range",preset);field(this,"analytics.start",start);field(this,"analytics.end",end);
                if(group) field(this,"analytics.bucket",bucket);
                start.setEnabled(false);end.setEnabled(false);
                start.setToolTipText(DisplayFormat.DATE_HINT);end.setToolTipText(DisplayFormat.DATE_HINT);
                preset.addActionListener(e->{
                    boolean custom="custom".equals(value(preset));
                    start.setEnabled(custom);end.setEnabled(custom);
                    changed.run();
                });
                bucket.addActionListener(e->changed.run());
                start.addActionListener(e->changed.run());end.addActionListener(e->changed.run());
            }
            Range range(){
                LocalDate today=service.today();
                String chosen=value(preset);
                LocalDate from=switch(chosen){
                    case "today" -> today;
                    case "seven" -> today.minusDays(6);
                    case "thirty" -> today.minusDays(29);
                    case "month" -> today.withDayOfMonth(1);
                    case "custom" -> day(start.getText());
                    default -> null;
                };
                LocalDate until="custom".equals(chosen)?day(end.getText()):from==null?null:today;
                return new Range(from,until,value(bucket));
            }
        }
        static LocalDate day(String text){return DisplayFormat.parseDate(text);}
        final class Pager extends JPanel {
            private static final long serialVersionUID=1L;
            private final JButton previous,next;
            private final JLabel label=new JLabel(" ");
            private int page;
            Pager(IntConsumer select) {
                super(new FlowLayout(FlowLayout.LEADING,5,0));
                previous=Tab.this.action("prev",()->select.accept(page-1));
                next=Tab.this.action("next",()->select.accept(page+1));
                add(previous);add(label);add(next);update(0,0,false);
            }
            void update(int page,int rows,boolean more){
                this.page=page;
                previous.setEnabled(page>0);next.setEnabled(more);
                label.setText(t("page")+" "+(page+1)+" · "+rows);
            }
        }
        final class Grid {
            final JTable table=new JTable();
            final JScrollPane scroll=new JScrollPane(table);
            Grid(){
                table.setFillsViewportHeight(true);
                table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
                table.setRowHeight(30);
                var plainText=new javax.swing.table.DefaultTableCellRenderer();
                plainText.putClientProperty("html.disable",Boolean.TRUE);
                table.setDefaultRenderer(Object.class,plainText);
            }
            void fill(String[] columns,List<Object[]> values){
                table.setModel(new DefaultTableModel(values.toArray(Object[][]::new),columns) {
                    private static final long serialVersionUID=1L;
                    @Override public boolean isCellEditable(int row,int column){return false;}
                });
                if(table.getRowCount()>0) table.setRowSelectionInterval(0,0);
            }
            int selected(){return table.getSelectedRow();}
        }
        String[] cols(String... keys){return java.util.Arrays.stream(keys).map(this::t).toArray(String[]::new);}
    }
}
