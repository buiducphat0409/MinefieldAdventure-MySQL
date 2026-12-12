package com.minefield.view;

import com.minefield.engine.Board;
import com.minefield.engine.GameMode;
import com.minefield.service.AccountService;
import com.minefield.service.Analytics.*;
import com.minefield.service.LeaderboardService;
import com.minefield.service.StatisticsService;
import java.awt.*;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Logger;
import java.util.logging.Level;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;

/** Card cá nhân và xếp hạng. Mỗi truy vấn giữ ảnh bộ lọc và chỉ worker mới nhất được render. */
final class AnalyticsPanel extends JPanel {
    private static final long serialVersionUID=1L;
    private static final GameMode[] RANKED={GameMode.CLASSIC,GameMode.NO_GUESS,GameMode.TIME_ATTACK,
            GameMode.DAILY,GameMode.ADVENTURE};
    private static final String[] DIFFICULTIES={"BEGINNER","INTERMEDIATE","EXPERT","MASTER"};
    private final StatisticsService statistics;
    private final LeaderboardService leaderboard;
    private final AccountService.Session session;
    private final ResourceBundle words;
    private final String player;
    private final NumberFormat numbers;
    private final BiConsumer<GameMode,String> replay;
    private final JTabbedPane tabs=new JTabbedPane();
    private final JLabel status=new JLabel(" ");
    private final JComboBox<GameMode> mode, recordMode, rankMode;
    private final JComboBox<String> difficulty,rankDifficulty,range;
    private final JComboBox<Board.State> result;
    private final JComboBox<Eligibility> eligibility;
    private final JComboBox<Bucket> bucket;
    private final JTextField start=new JTextField(10), end=new JTextField(10),
            rankDate=new JTextField(10), find=new JTextField(14);
    private final JPanel summary=new JPanel(new GridLayout(0,3,8,5));
    private final Grid modes,records,ranks;
    private final List<StatisticsChart> charts;
    private final JButton details,play,recordBack,recordNext,rankBack,rankNext;
    private final JComboBox<String> criterion;
    private final JCheckBox includeUnofficial;
    private final JLabel own=new JLabel(" ");
    private final Timer debounce=new Timer(200,e->refresh());
    private List<GameRecord> gameRecords=List.of();
    private List<StageRecord> stageRecords=List.of();
    private List<Rank> standings=List.of();
    private int recordPage,rankPage;
    private boolean ready,initializing;
    private SwingWorker<?,?> worker;

    AnalyticsPanel(AccountService service,AccountService.Session session,ResourceBundle words,String player,
            BiConsumer<GameMode,String> replay,Runnable back) {
        super(new BorderLayout(8,8));
        this.session=session;
        statistics=service.statistics();
        leaderboard=service.leaderboard();
        this.words=words;
        this.player=player;
        this.replay=replay;
        numbers=NumberFormat.getNumberInstance(words.getLocale());
        numbers.setMaximumFractionDigits(3);
        setBorder(BorderFactory.createEmptyBorder(12,16,12,16));
        mode=choice(withAll(GameMode.values()),x->t("mode."+x));
        difficulty=choice(withAll(DIFFICULTIES),this::tier);
        result=choice(new Board.State[]{null,Board.State.WON,Board.State.LOST,Board.State.ABANDONED},x->t("state."+x));
        eligibility=choice(Eligibility.values(),x->t("analytics."+x));
        bucket=choice(Bucket.values(),x->t("analytics."+x));
        range=choice(new String[]{"ALL","today","seven","thirty","month","custom"},x->t("analytics."+x));
        recordMode=choice(RANKED,x->t("mode."+x));
        rankMode=choice(RANKED,x->t("mode."+x));
        rankDifficulty=choice(DIFFICULTIES,this::tier);
        criterion=choice(new String[]{"stars","best","moves"},x->t("analytics."+x));
        includeUnofficial=new JCheckBox(t("analytics.includeUnofficial"),true);
        rankDate.setText(DisplayFormat.date(statistics.today()));
        for(var dateField:List.of(start,end,rankDate)) dateField.setToolTipText(DisplayFormat.DATE_HINT);
        modes=new Grid();
        records=new Grid();
        ranks=new Grid();
        ranks.table.setDefaultRenderer(Object.class,new DefaultTableCellRenderer() {
            private static final long serialVersionUID=1L;
            @Override public Component getTableCellRendererComponent(JTable table,Object value,boolean selected,
                    boolean focus,int row,int column) {
                var label=super.getTableCellRendererComponent(table,value,selected,focus,row,column);
                var rank = standings.get(row);
                label.setFont(table.getFont().deriveFont(rank.self() ? Font.BOLD : Font.PLAIN));
                setIcon(switch (column) {
                    case 0 -> rank.place() <= 3 ? GameArt.icon("star", 18) : null;
                    case 1 -> GameArt.avatar(rank.avatar(), 24);
                    case 3 -> GameArt.icon("rank", 18);
                    default -> null;
                });
                if (column == 1) setText("");
                if (rank.self() && !selected) setForeground(GameStyle.accent(GameStyle.dusk()));
                return label;
            }
        });
        charts=java.util.stream.IntStream.range(0,9).mapToObj(i->new StatisticsChart(t("analytics.empty"),numbers)).toList();
        details=button("detail",()->openRecord(false));
        play=button("replay",()->openRecord(true));
        recordBack=button("prev",()->{recordPage--;refresh();});
        recordNext=button("next",()->{recordPage++;refresh();});
        rankBack=button("prev",()->{rankPage--;refresh();});
        rankNext=button("next",()->{rankPage++;refresh();});
        tabs.addTab(t("analytics.statistics"),dashboard());
        tabs.addTab(t("analytics.records"),recordView());
        tabs.addTab(t("analytics.leaderboard"),rankView());
        var footer=new JPanel(new FlowLayout(FlowLayout.LEADING));
        footer.add(button("back",back)); footer.add(button("analytics.refresh",this::refresh)); footer.add(status);
        add(tabs);
        add(footer,BorderLayout.SOUTH);
        debounce.setRepeats(false);
        tabs.addChangeListener(e->refresh());
        for (var input:List.of(mode,difficulty,result,eligibility,bucket,range)) input.addActionListener(e->schedule());
        recordMode.addActionListener(e->{recordPage=0;refresh();});
        includeUnofficial.addActionListener(e->{recordPage=0;refresh();});
        var rankingControls=List.of(rankMode,rankDifficulty);
        for (var control:rankingControls) control.addActionListener(e->{rankPage=0;schedule();});
        rankDate.addActionListener(e->{rankPage=0;refresh();});
        find.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e){rankPage=0;schedule();}
            @Override public void removeUpdate(DocumentEvent e){rankPage=0;schedule();}
            @Override public void changedUpdate(DocumentEvent e){rankPage=0;schedule();}
        });
        records.table.getSelectionModel().addListSelectionListener(e->recordButtons());
        start.addActionListener(e->refresh());
        end.addActionListener(e->refresh());
    }

    void start(int tab) {
        initializing=true;
        tabs.setSelectedIndex(tab);
        initializing=false;
        ready=true;
        refresh();
    }

    void stop() {
        ready=false;
        cancel();
    }

    private void schedule() {
        if (!ready || initializing) return;
        cancel();
        debounce.restart();
    }

    private void cancel() {
        debounce.stop();
        if (worker!=null) {
            worker.cancel(true);
            worker=null;
        }
    }

    private JPanel dashboard() {
        var filters=new JPanel(new GridLayout(0,1));
        var first=row();
        field(first,"mode",mode); field(first,"difficulty",difficulty); field(first,"analytics.outcome",result);
        field(first,"analytics.validity",eligibility);
        var second=row();
        field(second,"analytics.range",range); field(second,"analytics.start",start); field(second,"analytics.end",end);
        field(second,"analytics.bucket",bucket);
        filters.add(first); filters.add(second);
        var sections=new JTabbedPane();
        var numbersPanel=new JPanel(new BorderLayout(8,8));
        numbersPanel.add(summary,BorderLayout.NORTH);
        numbersPanel.add(modes.scroll);
        numbersPanel.add(new JLabel(t("analytics.accountScope")),BorderLayout.SOUTH);
        sections.addTab(t("analytics.metrics"),new JScrollPane(numbersPanel));
        String[] keys={"activity","distribution","modes","timeTrend","winTrend","recordTrend",
                "xpTrend","goldTrend","campaign"};
        for (int i=0;i<keys.length;i++) sections.addTab(t("analytics."+keys[i]),new JScrollPane(charts.get(i)));
        var panel=new JPanel(new BorderLayout(8,8));
        panel.add(filters,BorderLayout.NORTH);
        panel.add(sections);
        return panel;
    }

    private JPanel recordView() {
        var panel=new JPanel(new BorderLayout(8,8));
        var filters=row();
        field(filters,"mode",recordMode);
        field(filters,"analytics.criterion",criterion);
        filters.add(includeUnofficial);
        var tools=row();
        tools.add(details); tools.add(play); tools.add(recordBack); tools.add(recordNext);
        var header=new JPanel(new GridLayout(0,1));
        header.add(filters);
        header.add(tools);
        panel.add(header,BorderLayout.NORTH);
        panel.add(records.scroll);
        return panel;
    }

    private JPanel rankView() {
        var panel=new JPanel(new BorderLayout(8,8));
        var tools=row();
        field(tools,"mode",rankMode); field(tools,"difficulty",rankDifficulty);
        field(tools,"analytics.day",rankDate); field(tools,"progress.search",find);
        tools.add(rankBack); tools.add(rankNext);
        panel.add(tools,BorderLayout.NORTH);
        panel.add(ranks.scroll);
        var context=new JPanel(new GridLayout(0,1));
        context.add(own);
        context.add(new JLabel(t("analytics.leaderboardScope")));
        panel.add(context,BorderLayout.SOUTH);
        return panel;
    }

    private void refresh() {
        if (!ready || initializing) return;
        cancel();
        try {
            switch(tabs.getSelectedIndex()) {
                case 0 -> {
                    Filter filter=filter();
                    submit(()->statistics.dashboard(session,filter),this::displayDashboard);
                }
                case 1 -> {
                    GameMode selected=selected(recordMode);
                    criterion.setEnabled(selected==GameMode.ADVENTURE);
                    includeUnofficial.setEnabled(selected!=GameMode.ADVENTURE);
                    records.fill(new String[0],List.of());
                    recordBack.setEnabled(false); recordNext.setEnabled(false);
                    int wanted=recordPage;
                    boolean showUnofficial=includeUnofficial.isSelected();
                    if (selected==GameMode.ADVENTURE) submit(()->statistics.stages(session),this::displayStages);
                    else submit(()->statistics.records(session,selected,wanted,showUnofficial),this::displayRecords);
                }
                case 2 -> {
                    GameMode selected=selected(rankMode);
                    rankDate.setEnabled(selected==GameMode.DAILY);
                    rankDifficulty.setEnabled(selected!=GameMode.DAILY && selected!=GameMode.ADVENTURE);
                    LocalDate day=rankDate.isEnabled()?DisplayFormat.parseDate(rankDate.getText()):null;
                    if(rankDate.isEnabled() && day==null) throw new IllegalArgumentException("Missing date");
                    var filter=new Ranking(selected,rankDifficulty.isEnabled()?selected(rankDifficulty):null,
                            day,find.getText().strip(),rankPage);
                    rankBack.setEnabled(false); rankNext.setEnabled(false);
                    submit(()->leaderboard.list(session,filter),p->displayRanks(p,filter));
                }
                default -> throw new IllegalStateException();
            }
        } catch (DateTimeParseException | IllegalArgumentException invalid) {
            status.setText(t("analytics.dateRange"));
        }
    }

    private Filter filter() {
        LocalDate today=statistics.today();
        String choice=selected(range);
        boolean custom=choice.equals("custom");
        start.setEnabled(custom); end.setEnabled(custom);
        LocalDate from=switch(choice) {
            case "today" -> today;
            case "seven" -> today.minusDays(6);
            case "thirty" -> today.minusDays(29);
            case "month" -> today.withDayOfMonth(1);
            case "custom" -> parse(start.getText());
            default -> null;
        };
        LocalDate until=custom?parse(end.getText()):from==null?null:today;
        if (!custom) {
            start.setText(from==null?"":from.toString());
            end.setText(until==null?"":until.toString());
        }
        return new Filter(selected(mode),selected(difficulty),selected(result),from,until,selected(eligibility),selected(bucket));
    }

    private static LocalDate parse(String text) { return DisplayFormat.parseDate(text); }

    private <T> void submit(Callable<T> work,Consumer<T> render) {
        status.setText(t("working"));
        worker=new SwingWorker<T,Void>() {
            @Override protected T doInBackground() throws Exception { return work.call(); }
            @Override protected void done() {
                if (worker!=this || !ready || isCancelled()) return;
                worker=null;
                try {
                    status.setText(" ");
                    render.accept(get());
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException failure) {
                    if (failure.getCause() instanceof AccountService.Rejected denied) status.setText(t(denied.getMessage()));
                    else {
                        Logger.getLogger(AnalyticsPanel.class.getName()).log(Level.WARNING,"Local analytics",failure.getCause());
                        status.setText(t("dbError"));
                    }
                }
            }
        };
        worker.execute();
    }

    private void displayDashboard(Dashboard data) {
        var total=data.totals();
        var account=data.account();
        summary.removeAll();
        metric("games",total.games()); metric("won",total.wins()); metric("lost",total.losses());
        metric("abandoned",total.abandoned()); metric("active",total.active()); metric("RANKED",total.ranked());
        metric("rate",percent(total.winRate())); metric("elapsed",time(total.elapsed()));
        metric("avg",time(total.average())); metric("avgWin",time(total.averageWin()));
        metric("winStreak",streak(account.wins())); metric("dailyStreak",streak(account.daily()));
        metric("dailyWins",account.dailyWins());
        metric("popular",popular(data.modes()));
        metric("levels",account.level().level()+" · "+num(account.level().xp())+" XP");
        metric("goldBalance",account.balance()); metric("goldEarned",account.earned()); metric("goldSpent",account.spent());
        metric("achievements",account.achievements()+"/"+account.catalog());
        metric("missions",account.missions()+" / "+account.claimed());
        metric("items",account.items());
        metric("stages",data.chapters().stream().mapToInt(Chapter::stages).sum()+"/30");
        metric("stars",data.chapters().stream().mapToInt(Chapter::stars).sum()+"/90");
        metric("chapters",data.chapters().stream().filter(c->c.stages()==6).count()+"/5");
        summary.revalidate(); summary.repaint();
        modes.fill(keys("mode","difficulty","analytics.games","analytics.won","analytics.lost","analytics.abandoned","analytics.RANKED",
                "analytics.rate","analytics.avg","analytics.best","analytics.elapsed"),data.modes().stream().map(m->{
                    var n=m.totals();
                    return new Object[]{t("mode."+m.mode()),tier(m.difficulty()),n.games(),n.wins(),n.losses(),n.abandoned(),n.ranked(),
                            percent(n.winRate()),time(n.average()),time(m.bestWin()),time(n.elapsed())};
                }).toList());
        drawCharts(data);
        if (total.games()==0) status.setText(t("analytics.empty"));
    }

    private String popular(List<ModeTotals> rows) {
        var counts=new java.util.EnumMap<GameMode,Long>(GameMode.class);
        for (var row:rows) counts.merge(row.mode(),row.totals().games(),Long::sum);
        long maximum=counts.values().stream().mapToLong(Long::longValue).max().orElse(0);
        return maximum==0?"—":String.join(", ",counts.entrySet().stream().filter(e->e.getValue()==maximum)
                .map(e->t("mode."+e.getKey())).toList());
    }

    private void drawCharts(Dashboard d) {
        var activity=d.activity();
        var dates=activity.stream().map(a->DisplayFormat.date(a.date())).toList();
        chart(0,dates,false,0,"",serie("games",activity,a->a.totals().games()),
                serie("won",activity,a->a.totals().wins()),serie("lost",activity,a->a.totals().losses()));
        var outcomes=d.totals().wins()+d.totals().losses()+d.totals().abandoned()==0?List.<String>of():
                List.of(t("analytics.won"),t("analytics.lost"),t("analytics.abandoned"));
        chart(1,outcomes,false,0,"",new StatisticsChart.Series(t("analytics.games"),
                List.of(d.totals().wins(),d.totals().losses(),d.totals().abandoned())));
        var modeTotals=new java.util.EnumMap<GameMode,Long>(GameMode.class);
        for (var row:d.modes()) modeTotals.merge(row.mode(),row.totals().games(),Long::sum);
        if (!modeTotals.isEmpty()) for (var m:GameMode.values()) modeTotals.putIfAbsent(m,0L);
        chart(2,modeTotals.keySet().stream().map(v->t("mode."+v)).toList(),false,0,"",
                new StatisticsChart.Series(t("analytics.games"),List.copyOf(modeTotals.values())));
        chart(3,dates,true,0,"s",serie("avgWin",activity,a->a.totals().averageWin()==null?null:a.totals().averageWin()/1000));
        chart(4,dates,true,100,"%",serie("rate",activity,a->a.totals().winRate()));
        var trend=d.trend().size()>=2?d.trend():List.<BestPoint>of();
        chart(5,trend.stream().map(a->DisplayFormat.date(a.date())).toList(),true,0,"s",
                serie("best",trend,a->a.milliseconds()/1000.0));
        var ledger=d.ledger();
        var ledgerDates=ledger.stream().map(e->DisplayFormat.date(e.date())).toList();
        chart(6,ledgerDates,false,0,"",new StatisticsChart.Series("XP",ledger.stream().map(LedgerPoint::xp).toList()));
        chart(7,ledgerDates,false,0,"",serie("goldEarned",ledger,LedgerPoint::gold),serie("goldSpent",ledger,LedgerPoint::spent));
        var progress=d.chapters().stream().anyMatch(c->c.stages()>0)?d.chapters():List.<Chapter>of();
        chart(8,progress.stream().map(c->t("adv.world."+c.chapter())).toList(),false,0,"",
                serie("stages",progress,Chapter::stages),serie("stars",progress,Chapter::stars));
    }

    private <T> StatisticsChart.Series serie(String label,List<T> points,Function<T,? extends Number> data) {
        return new StatisticsChart.Series(t("analytics."+label),points.stream().map(data).toList());
    }

    private void chart(int position,List<String> labels,boolean line,double max,String unit,StatisticsChart.Series... series) {
        charts.get(position).display(new StatisticsChart.Data(labels,List.of(series),line,max,unit));
    }

    private void displayRecords(Page<GameRecord> page) {
        gameRecords=page.rows(); stageRecords=List.of();
        boolean daily=selected(recordMode)==GameMode.DAILY;
        String[] columns=daily?keys("mode","difficulty","analytics.challengeDay","analytics.best","analytics.finishedAt","analytics.validity")
                :keys("mode","difficulty","analytics.best","analytics.finishedAt","analytics.validity");
        records.fill(columns,page.rows().stream().map(r->{
            String modeName=t("mode."+r.mode()),difficultyName=tier(r.difficulty());
            String duration=time(r.millis()),status=recordEligibility(r.rejection());
            String finished=daily?DisplayFormat.dailyFinishedAt(r.timestamp(),r.group()):DisplayFormat.timestamp(r.timestamp());
            return daily?new Object[]{modeName,difficultyName,DisplayFormat.storedDate(r.group()),duration,finished,status}
                    :new Object[]{modeName,difficultyName,duration,finished,status};
        }).toList());
        recordBack.setEnabled(recordPage>0); recordNext.setEnabled(page.next());
        listStatus(page.rows().size(),recordPage);
        if (gameRecords.isEmpty()) status.setText(t(includeUnofficial.isSelected()
                ?"analytics.noWins":"analytics.noRankedWins"));
        recordButtons();
    }

    private String recordEligibility(String rejection) {
        if (rejection==null) return t("rankYes");
        String reason="reason."+rejection;
        return t("rankNo")+" · "+(words.containsKey(reason)?t(reason):rejection);
    }

    private void displayStages(List<StageRecord> rows) {
        gameRecords=List.of(); stageRecords=rows;
        records.fill(keys("analytics.stage","analytics.stars","analytics.best","analytics.moves"),
                rows.stream().map(r->new Object[]{r.slot()+" · "+(words.getLocale().getLanguage().equals("en")?r.nameEn():r.nameVi()),
                        r.stars(),time(r.millis()),r.moves()}).toList());
        listStatus(rows.size(),0);
        recordButtons();
    }

    private void displayRanks(RankingPage report,Ranking filter) {
        standings=report.page().rows();
        boolean adventure=filter.mode()==GameMode.ADVENTURE;
        ranks.fill(keys("analytics.place","avatar","displayName","level","mode","difficulty",
                adventure?"analytics.stars":"analytics.best",adventure?"analytics.stages":"analytics.finishedAt",
                "analytics.rankingType"),
                standings.stream().map(r->new Object[]{r.place(),r.avatar(),r.displayName(),r.level(),
                        t("mode."+filter.mode()),tier(filter.difficulty()),adventure?r.stars():time(r.millis()),
                        adventure?r.stages():DisplayFormat.timestamp(r.timestamp()),rankingType(r.rejection())}).toList());
        own.setText(t("analytics.own")+" "+(report.ownPlace()==null?"—":report.ownPlace()));
        rankBack.setEnabled(rankPage>0); rankNext.setEnabled(report.page().next());
        listStatus(standings.size(),rankPage);
    }

    private String rankingType(String rejection) {
        if (rejection==null) return t("official");
        return t("practice")+" · "+t("reason."+rejection);
    }

    private void listStatus(int size,int page) {
        status.setText(size==0?t("analytics.empty"):t("page")+" "+(page+1)+" · "+size);
    }

    private void recordButtons() {
        boolean available=records.table.getSelectedRow()>=0;
        details.setEnabled(available); play.setEnabled(available);
    }

    private void openRecord(boolean playback) {
        int row=records.table.getSelectedRow();
        if (row<0 || worker!=null) return;
        String id;
        GameMode selected=selected(recordMode);
        if (selected==GameMode.ADVENTURE) {
            var stage=stageRecords.get(row);
            id=switch(criterion.getSelectedIndex()) {
                case 0 -> stage.starsGame();
                case 1 -> stage.timeGame();
                default -> stage.movesGame();
            };
        } else id=gameRecords.get(row).id();
        if (playback) replay.accept(selected,id);
        else submit(()->statistics.detail(session,id),entry->JOptionPane.showMessageDialog(this,
                LibraryPanel.description(words,player,entry),t("detail"),JOptionPane.INFORMATION_MESSAGE));
    }

    private void metric(String key,Object value) {
        String display=value instanceof Number number?num(number):String.valueOf(value);
        var label=new JLabel(t("analytics."+key)+"  "+display);
        label.setOpaque(true);
        label.setBackground(UIManager.getColor("Table.background"));
        label.setBorder(BorderFactory.createEmptyBorder(GameStyle.SMALL, GameStyle.GAP, GameStyle.SMALL, GameStyle.GAP));
        summary.add(label);
    }

    private String t(String key){return words.getString(key);}
    private String tier(String code){return code==null?"—":t("difficulty."+code).split(" · ",2)[0];}
    private String num(Number v){return numbers.format(v);}
    private String time(Number ms){return ms==null?"—":num(ms.doubleValue()/1000)+" s";}
    private String percent(Double value){return value==null?"—":num(value)+"%";}
    private String streak(Streak value){return value.current()+" / "+value.longest();}
    private String[] keys(String... keys){return java.util.Arrays.stream(keys).map(this::t).toArray(String[]::new);}
    private static JPanel row(){return new JPanel(new FlowLayout(FlowLayout.LEADING,7,3));}
    private void field(JPanel row,String key,JComponent field){
        var label=new JLabel(t(key));
        label.setLabelFor(field);
        row.add(label);row.add(field);
    }
    private JButton button(String key,Runnable action){
        var b=new JButton(t(key));b.addActionListener(e->action.run());return b;
    }
    private <T> JComboBox<T> choice(T[] options,Function<T,String> label) {
        var box=new JComboBox<>(options);
        box.setRenderer((list,value,index,selected,focus)->new DefaultListCellRenderer().getListCellRendererComponent(
                list,value==null?t("analytics.ALL"):label.apply(value),index,selected,focus));
        return box;
    }
    private static <T> T[] withAll(T[] choices) {
        var result=java.util.Arrays.copyOf(choices,choices.length+1);
        System.arraycopy(result,0,result,1,choices.length);
        result[0]=null;
        return result;
    }
    private static <T> T selected(JComboBox<T> box){return box.getItemAt(box.getSelectedIndex());}

    private static final class Grid {
        final JTable table=new JTable();
        final JScrollPane scroll=new JScrollPane(table);
        Grid(){
            table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            table.setRowHeight(30);
            table.setFillsViewportHeight(true);
        }
        void fill(String[] columns,List<Object[]> rows){
            table.setModel(new DefaultTableModel(rows.toArray(Object[][]::new),columns) {
                private static final long serialVersionUID=1L;
                @Override public boolean isCellEditable(int row,int column){return false;}
            });
            if (table.getRowCount()>0) table.setRowSelectionInterval(0,0);
        }
    }
}
