package com.minefield.view;

import com.minefield.adventure.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import javax.swing.*;

/** Bản đồ năm chương và sáu vị trí trong từng chương, đọc dữ liệu tiến trình từ service. */
final class CampaignPanel extends JPanel {
    private static final long serialVersionUID=1L;
    private final List<Campaign.Progress> route;
    private final ResourceBundle words;
    private final JComboBox<String> world=new JComboBox<>();
    private final DefaultListModel<String> entries=new DefaultListModel<>();
    private final JList<String> slots=new JList<>(entries);
    private final JButton play, resume;
    private final JLabel record=new JLabel(" ");
    private final JTextArea details=new JTextArea(4,30);
    private final JLabel chapter=new JLabel();
    private final JProgressBar chapterProgress = new JProgressBar(0, 6);
    private final int currentSlot;
    private final MapView map=new MapView();
    CampaignPanel(List<Campaign.Progress> route,ResourceBundle words,Consumer<AdventureLevel> start,
            Consumer<String> load,Runnable independent,Runnable back) {
        super(new BorderLayout(10,10));
        this.route=route; this.words=words;
        setBorder(BorderFactory.createEmptyBorder(16,20,16,20));
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        int stars=route.stream().mapToInt(Campaign.Progress::stars).sum();
        long wins=route.stream().filter(p->p.wins()>0).count();
        var title=GameStyle.heading(new JLabel(t("campaign.map") + "    " + wins + " / " + route.size()
                + "    ★ " + stars + " / " + route.size()*3,
                GameArt.icon("compass", 30), SwingConstants.LEADING), 24f);
        header.add(title);
        header.add(Box.createVerticalStrut(GameStyle.SMALL));
        var total = new JProgressBar(0, route.size());
        total.setValue((int) wins);
        total.setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
        header.add(total);
        header.add(Box.createVerticalStrut(GameStyle.SMALL));
        var upcoming=route.stream().filter(p->p.unlocked() && p.wins()==0).findFirst();
        currentSlot = upcoming.map(p -> p.stage().slot()).orElse(0);
        header.add(new JLabel(upcoming.map(p->t("campaign.next")+" "+p.stage().slot()+" · "+name(p.stage().level()))
                .orElseGet(()->t("campaign.finale"))));
        for(int w=1;w<=5;w++){
            var info=route.get((w-1)*6).chapter();
            String name=words.getLocale().getLanguage().equals("en")?info.nameEn():info.nameVi();
            world.addItem(name==null?t("adv.world."+w):name);
        }
        var select=new JPanel(new FlowLayout(FlowLayout.LEFT));
        var label=new JLabel(t("adv.select"));label.setLabelFor(world);select.add(label);select.add(world);select.add(chapter);
        select.add(chapterProgress);
        header.add(select);
        for (Component child : header.getComponents())
            if (child instanceof JComponent component) component.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(header,BorderLayout.NORTH);
        JPanel center=new JPanel(new BorderLayout(6,6));center.add(map,BorderLayout.NORTH);
        slots.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        slots.setFixedCellHeight(31);
        var briefing=new JPanel(new BorderLayout(GameStyle.SMALL, GameStyle.SMALL));
        GameStyle.card(briefing);
        details.setEditable(false);details.setLineWrap(true);details.setWrapStyleWord(true);
        details.setFont(record.getFont());details.setOpaque(false);
        briefing.add(record,BorderLayout.NORTH);
        briefing.add(GameStyle.pageScroll(details));
        var split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(slots), briefing);
        split.setResizeWeight(0.53);
        center.add(split);
        add(center);
        JPanel buttons=new JPanel(new FlowLayout(FlowLayout.LEFT));
        play=button("start",()->start.accept(selected().stage().level()));
        resume=button("resume",()->load.accept(selected().savedSession()));
        buttons.add(button("back",back));buttons.add(play);buttons.add(resume);
        buttons.add(button("adv.independent",independent));
        buttons.add(button("campaign.continue",()->{
            var p=route.stream().filter(x->x.unlocked() && x.savedSession()!=null).findFirst()
                    .orElseGet(()->route.stream().filter(x->x.unlocked() && x.wins()==0).findFirst()
                            .orElse(route.get(route.size()-1)));
            if(p.savedSession()!=null) load.accept(p.savedSession()); else start.accept(p.stage().level());
        }));
        add(buttons,BorderLayout.SOUTH);
        world.addActionListener(e->refreshWorld());
        slots.addListSelectionListener(e->refreshSelection());
        refreshWorld();
        var focus=upcoming.orElse(route.get(route.size()-1)).stage();
        world.setSelectedIndex(focus.level().world()-1);
        slots.setSelectedIndex((focus.slot()-1)%6);
    }
    private String t(String key){return words.getString(key);}
    private JButton button(String key,Runnable action){
        var b=new JButton(t(key));b.addActionListener(e->action.run());return b;
    }
    private Campaign.Progress at(int slot){return route.stream().filter(p->p.stage().slot()==slot).findFirst().orElse(null);}
    private Campaign.Progress selected(){return slots.getSelectedIndex()<0?null:at(world.getSelectedIndex()*6+slots.getSelectedIndex()+1);}
    private String name(AdventureLevel l){return "en".equals(words.getLocale().getLanguage())?l.nameEn():l.nameVi();}
    private String goals(java.util.Map<AdventureLevel.Goal,Integer> rules){
        return rules.entrySet().stream().sorted(java.util.Map.Entry.comparingByKey())
                .map(e->t("adv.goal."+e.getKey())+" "+e.getValue()).collect(java.util.stream.Collectors.joining(", "));
    }
    private void refreshWorld(){
        entries.clear();
        int w=world.getSelectedIndex()+1;
        long won=route.stream().filter(p->p.stage().level().world()==w && p.wins()>0).count();
        var info=route.get((w-1)*6).chapter();
        int chapterStars = route.stream().filter(p -> p.stage().level().world() == w)
                .mapToInt(Campaign.Progress::stars).sum();
        chapter.setText((info.theme()==null?t("campaign.theme."+w):info.theme())+"    ★ "+chapterStars+"/18");
        chapter.setToolTipText(info.description());
        chapterProgress.setValue((int) won);
        chapterProgress.setStringPainted(true);
        chapterProgress.setString(won + "/6");
        for(var p:route){
            if(p.stage().level().world()!=w) continue;
            String line=name(p.stage().level())+"    ·    "+t(p.unlocked()?(p.wins()>0?"campaign.done":"campaign.open"):"campaign.locked")
                    +"    "+p.stars()+"/3 ★";
            entries.addElement(p.stage().slot()+"     "+line);
        }
        slots.setSelectedIndex(0);map.repaint();refreshSelection();
    }
    private void refreshSelection(){
        map.repaint();
        var p=selected();
        play.setEnabled(p!=null && p.unlocked()); resume.setEnabled(p!=null && p.unlocked() && p.savedSession()!=null);
        record.setText(p==null?" ":t("campaign.best")+"   "+(p.bestMs()==null?"—":DisplayFormat.seconds(p.bestMs())+" · "+p.bestMoves()+" "+t("adv.moves"))
                +"     "+t("campaign.runs")+" "+p.attempts()+" / "+p.wins());
        if(p==null){details.setText(""); return;}
        var l=p.stage().level();
        String unlimited="∞";
        details.setText(t("campaign.brief."+l.id())+"   ·   "+t("campaign.difficulty")+" "+t("campaign.grade."+l.world())
                +"\nHP "+l.hp()+"   ·   "+t("adv.moves")+" "+(l.moves()==0?unlimited:l.moves())+"   ·   "
                +t("adv.goal.SECONDS")+" "+(l.seconds()==0?unlimited:l.seconds())+"   ·   "+t("campaign.radius")+" "
                +(l.radius()==0?unlimited:l.radius())+"\n★ "+t("adv.required")+" · "+goals(l.required())
                +"\n★★ "+t("adv.optional")+" · "+goals(l.optional())+"    ★★★ "+t("campaign.plus")+" "+goals(l.stars()));
        details.setCaretPosition(0);
    }
    private final class MapView extends JPanel {
        private static final long serialVersionUID=1L;
        private static final int CHAPTER_BOTTOM = 103;
        MapView(){
            setPreferredSize(new Dimension(320,154));
            addMouseListener(new MouseAdapter(){@Override public void mousePressed(MouseEvent e){
                if (e.getY() < CHAPTER_BOTTOM)
                    world.setSelectedIndex(Math.max(0, Math.min(4, e.getX() * 5 / Math.max(1, getWidth()))));
                else
                    slots.setSelectedIndex(Math.max(0, Math.min(5, e.getX() * 6 / Math.max(1, getWidth()))));
            }});
        }
        @Override protected void paintComponent(Graphics graphics){
            super.paintComponent(graphics);var g=(Graphics2D)graphics.create();
            try{
                g.setColor(GameStyle.color(0x202f45, 0xe2ebf3));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g.setFont(getFont().deriveFont(Font.BOLD, 12f));
                chapters(g);
                stages(g);
            } finally {g.dispose();}
        }

        private void chapters(Graphics2D g) {
            int width = getWidth() / 5, artWidth = Math.min(132, width - 10);
            g.setColor(GameStyle.muted());
            g.fillRect(width / 2, 37, width * 4, 2);
            for (int i = 0; i < 5; i++) {
                int center = width * i + width / 2, left = center - artWidth / 2;
                int first = i * 6 + 1;
                var progress = at(first);
                long completed = route.subList(first - 1, first + 5).stream().filter(p -> p.wins() > 0).count();
                GameArt.landscape(g, i + 1, left, 6, artWidth, 64);
                if (!progress.unlocked()) {
                    g.setColor(new Color(15, 24, 45, 125));
                    g.fillRect(left, 6, artWidth, 64);
                    GameArt.symbol(g, "lock", center - 10, 25, 20);
                }
                if (world.getSelectedIndex() == i) {
                    g.setColor(GameStyle.accent(false));
                    g.drawRect(left - 2, 4, artWidth + 3, 67);
                }
                g.setColor(GameStyle.color(0xecf3fa, 0x162a40));
                String state = !progress.unlocked() ? "campaign.locked" : completed == 6 ? "campaign.done" : "campaign.open";
                centerText(g, (i + 1) + " · " + t(state), center, 88);
            }
        }

        private void stages(Graphics2D g) {
            int width = getWidth() / 6;
            g.setColor(GameStyle.muted());
            g.fillRect(width / 2, 120, width * 5, 2);
            for (int i = 0; i < 6; i++) {
                var progress = at(world.getSelectedIndex() * 6 + i + 1);
                int center = width * i + width / 2, slot = progress.stage().slot();
                boolean selected = slots.getSelectedIndex() == i;
                g.setColor(selected || slot == currentSlot ? GameStyle.accent(false)
                        : GameStyle.color(0x41546c, 0xffffff));
                g.fillRoundRect(center - 26, 106, 52, 26, 10, 10);
                GameArt.symbol(g, progress.unlocked() ? progress.wins() > 0 ? "star" : "flag" : "lock",
                        center - 19, 110, 17);
                g.setColor(selected || slot == currentSlot ? GameStyle.color(0x15273b, 0xffffff)
                        : GameStyle.color(0xecf3fa, 0x162a40));
                centerText(g, Integer.toString(slot), center + 10, 123);
                g.setColor(GameStyle.color(0xecf3fa, 0x162a40));
                centerText(g, "★ " + progress.stars() + "/3", center, 149);
            }
        }

        private void centerText(Graphics2D g, String text, int x, int y) {
            g.drawString(text, x - g.getFontMetrics().stringWidth(text) / 2, y);
        }
    }
}
