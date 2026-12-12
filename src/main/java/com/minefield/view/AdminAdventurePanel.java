package com.minefield.view;

import com.minefield.i18n.Messages;

import com.minefield.adventure.AdventureLevel;
import com.minefield.adventure.Campaign;
import com.minefield.adventure.LevelValidator;
import com.minefield.service.AccountService;
import com.minefield.service.AdminService;
import com.minefield.service.AdminCsvService.Report;
import com.minefield.service.AdventureAdminService.*;
import java.awt.*;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import javax.swing.*;

/** Quản lý bản nháp, kiểm chứng và phát hành phiên bản Adventure. */
final class AdminAdventurePanel extends AdminPanel.Tab {
    private static final long serialVersionUID=1L;
    private final Grid grid=new Grid();
    private final JTextField search=new JTextField(16);
    private final JComboBox<Integer> chapter=choices(new Integer[]{null,1,2,3,4,5},w->w+" · "+t("adv.world."+w));
    private final JComboBox<String> mode=choices(new String[]{"active","draft","history"},v->t("admin.level."+v));
    private final JComboBox<String> verification=choices(new String[]{null,"VALID","INVALID","INCONCLUSIVE","PENDING"},
            v->v.equals("PENDING")?t("admin.level.pending"):v);
    private final Pager pager=new Pager(p->{page=p;fill();});
    private List<Version> rows=List.of();
    private List<Long> filteredIds=List.of();
    private Catalog catalog;
    private int page;
    private JDialog editDialog;

    AdminAdventurePanel(AdminService service,AccountService.Session session,ResourceBundle words,Runnable denied){
        super(service,session,words,denied);
        var filters=row();
        field(filters,"progress.search",search);
        field(filters,"admin.chapter",chapter);
        filters.add(mode);
        filters.add(verification);
        var actions=row();
        actions.add(action("admin.chapter",this::editChapter));
        actions.add(action("admin.level.preview",()->editor(false)));
        actions.add(action("admin.level.save",()->editor(true)));
        actions.add(action("admin.action.LEVEL_VALIDATE",this::validateDraft));
        actions.add(action("admin.level.cancel",()->{cancel();status.setText(t("admin.level.cancelled"));}));
        actions.add(action("admin.action.LEVEL_PUBLISH",this::publish));
        actions.add(action("admin.export",()->csv(Report.ADVENTURE,filteredIds,page,true)));
        actions.add(pager);
        var independent=row();
        independent.add(action("admin.action.LEVEL_CREATE",()->editDraft(null)));
        independent.add(action("admin.action.LEVEL_COPY",this::copy));
        independent.add(action("admin.action.LEVEL_ENABLE",()->toggle(true)));
        independent.add(action("admin.action.LEVEL_DISABLE",()->toggle(false)));
        var north=new JPanel(new GridLayout(0,1));north.add(filters);north.add(actions);north.add(independent);
        add(north,BorderLayout.NORTH);add(grid.scroll);
        watch(search,this::filter);
        chapter.addActionListener(e->filter());mode.addActionListener(e->filter());
        verification.addActionListener(e->filter());
    }

    @Override void refresh(){
        query(()->service.adventure().catalog(session),value->{catalog=value;fill();});
    }

    @Override void close() {
        super.close();
        if (editDialog != null) editDialog.dispose();
    }

    private void filter(){page=0;fill();}
    private String name(AdventureLevel l){return english()?l.nameEn():l.nameVi();}
    private String verdict(Version version){
        var v=version.validation();
        if(v==null)return "PENDING";
        return v.verdict().name();
    }
    private void fill(){ fill(null); }

    private void fill(Long focus){
        if(catalog==null)return;
        var w=value(chapter);var view=value(mode);var result=value(verification);
        String needle=search.getText().strip().toLowerCase(Locale.ROOT);
        var found=catalog.versions().stream()
                .filter(v->w==null||v.level().world()==w)
                .filter(v->view.equals("history")||view.equals("active")&&v.active()||view.equals("draft")&&v.draft())
                .filter(v->result==null||result.equals(verdict(v)))
                .filter(v->(v.level().id()+" "+v.level().nameVi()+" "+v.level().nameEn()).toLowerCase(Locale.ROOT).contains(needle))
                .toList();
        int max=AdminService.PAGE_SIZE;
        filteredIds=found.stream().map(Version::rowId).toList();
        int focusedIndex = focus == null ? -1 : filteredIds.indexOf(focus);
        if (focusedIndex >= 0) page = focusedIndex / max;
        page=Math.min(page,Math.max(0,(found.size()-1)/max));
        rows=found.stream().skip((long)page*max).limit(max).toList();
        grid.fill(cols("admin.id","admin.name","admin.chapter","admin.level.group","admin.level.version","admin.level.size","mines",
                "admin.level.proof","admin.state"), rows.stream().map(v->new Object[]{v.level().id(),name(v.level()),
                    v.level().world(),t(v.independent()?"adv.independent":"campaign.map"),v.level().version(),
                    v.level().rows()+" × "+v.level().cols(),v.level().count('*'),
                    v.validation()==null?(v.draft()?t("admin.level.pending"):"—"):verdict(v),
                    t("admin.level."+(v.active()?"active":v.draft()?"draft":latestIndependent(v)?"disabled":"historic"))}).toList());
        if (focusedIndex >= 0) grid.table.setRowSelectionInterval(focusedIndex % max, focusedIndex % max);
        pager.update(page,rows.size(),(page+1)*max<found.size());
        status.setText(rows.isEmpty()?t("admin.empty"):" ");
    }
    private Version selected(){int at=grid.selected();return at<0?null:rows.get(at);}

    private void editChapter(){
        if(catalog==null)return;
        var box=new JComboBox<>(catalog.chapters().stream().map(w->{
            String name=english()?w.nameEn():w.nameVi();
            return w.id()+" · "+(name==null?t("adv.world."+w.id()):name);
        }).toArray(String[]::new));
        Integer w=value(chapter);
        if(w!=null)box.setSelectedIndex(w-1);
        if(JOptionPane.showConfirmDialog(this,box,t("admin.chapter"),JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        var current=catalog.chapters().get(box.getSelectedIndex());
        var vi=new JTextField(current.nameVi()==null?Messages.forLocale(Locale.ROOT)
                .getString("adv.world."+current.id()):current.nameVi(),26);
        var en=new JTextField(current.nameEn()==null?Messages.forLocale(Locale.ENGLISH)
                .getString("adv.world."+current.id()):current.nameEn(),26);
        var description=new JTextField(current.description(),26);
        var theme=new JTextField(current.theme()==null?t("campaign.theme."+current.id()):current.theme(),26);
        var form=new JPanel(new GridLayout(0,2,7,6));
        field(form,"admin.nameVi",vi);field(form,"admin.nameEn",en);
        field(form,"admin.description",description);field(form,"admin.theme",theme);
        field(form,"admin.order",new JLabel(Integer.toString(current.id())));
        field(form,"admin.state",new JLabel(t("admin.on")+" · 6 "+t("admin.levels")));
        if(JOptionPane.showConfirmDialog(this,form,t("admin.chapter"),JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        String why=confirm("admin.action.CHAPTER_EDIT",box.getSelectedItem().toString());
        var change=new Campaign.Chapter(current.id(),vi.getText(),en.getText(),description.getText(),theme.getText());
        if(why!=null)write(()->{service.adventure().chapter(session,current,change,why);return null;},this::refresh);
    }

    private void editor(boolean edit){
        var v=selected();
        if (v==null) return;
        if (!edit) {
            preview(v);
            return;
        }
        if (v.active() || latestIndependent(v)) {
            String id = v.level().id();
            v = catalog.versions().stream().filter(Version::draft)
                    .filter(draft -> draft.level().id().equals(id))
                    .findFirst().orElse(v);
        }
        editDraft(v);
    }

    private void editDraft(Version v){
        if(v!=null && !v.active() && !v.draft() && !latestIndependent(v)){
            status.setText(t("admin.conflict"));return;
        }
        if (!readyToWrite()) return;
        boolean creating = v == null;
        var level = creating ? newLevelTemplate() : v.level();
        var form = new AdventureLevelEditor(level, creating, !creating && v.noGuess(), words);
        var dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                t(creating ? "admin.action.LEVEL_CREATE" : "admin.level.save") + " · " + name(level),
                Dialog.ModalityType.DOCUMENT_MODAL);
        editDialog = dialog;
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        var panel = new JPanel(new BorderLayout(GameStyle.SMALL, GameStyle.SMALL));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(form);
        var footer = row();
        var reason = new JTextField(23);
        field(footer, "admin.reason", reason);
        var save = new JButton(t("admin.level.saveDraft"));
        var cancel = action("admin.level.cancelEdit", dialog::dispose);
        save.addActionListener(e -> {
            final String payload;
            try { payload = form.payload(); }
            catch (IllegalArgumentException invalid) { form.message(invalid.getMessage()); return; }
            String why = reason.getText().strip();
            if (why.isEmpty() || why.length() > 300 || why.chars().anyMatch(Character::isISOControl)) {
                form.message(t("admin.reasonRequired"));
                reason.requestFocusInWindow();
                return;
            }
            boolean noGuess = form.noGuess();
            save.setEnabled(false);
            cancel.setEnabled(false);
            dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            form.message(t("working"));
            writeResult(() -> creating ? service.adventure().create(session, payload, noGuess, why)
                    : service.adventure().save(session, v, payload, noGuess, why),
                    saved -> { dialog.dispose(); showDraft(saved); },
                    error -> {
                        form.message(error);
                        save.setEnabled(true);
                        cancel.setEnabled(true);
                        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
                    });
        });
        footer.add(save);
        footer.add(cancel);
        panel.add(footer, BorderLayout.SOUTH);
        dialog.setContentPane(panel);
        dialog.getRootPane().setDefaultButton(save);
        dialog.pack();
        var parent = dialog.getOwner();
        dialog.setSize(Math.min(820, parent.getWidth() - 20), Math.min(570, parent.getHeight() - 30));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
        editDialog = null;
    }

    private AdventureLevel newLevelTemplate() {
        var selectedChapter=value(chapter);
        return new AdventureLevel(1,availableId("new-expedition"),selectedChapter==null?1:selectedChapter,1,
                "Màn mới","New expedition",5,6,List.of("S....X","......","......","......","......"),3,1,0,0,0,
                java.util.Map.of(AdventureLevel.Goal.EXIT,1),java.util.Map.of(),java.util.Map.of(),0,"practice","Admin");
    }

    private String availableId(String base) {
        if (catalog == null) return base;
        var ids = catalog.versions().stream().map(v -> v.level().id()).collect(java.util.stream.Collectors.toSet());
        if (!ids.contains(base)) return base;
        int suffix = 2;
        while (ids.contains(base + "-" + suffix)) suffix++;
        return base + "-" + suffix;
    }

    private void showDraft(Version saved) {
        chapter.setSelectedItem(null);
        verification.setSelectedItem(null);
        mode.setSelectedItem("draft");
        search.setText(saved.level().id());
        query(() -> service.adventure().catalog(session), value -> {
            catalog = value;
            fill(saved.rowId());
            status.setText(t("admin.level.saved"));
        });
    }

    private void copy() {
        var v=selected();
        if(v==null)return;
        String sourceId = v.level().id();
        var id=new JTextField(availableId(sourceId.substring(0, Math.min(sourceId.length(), 50)) + "-copy"),24);
        var world=new JSpinner(new SpinnerNumberModel(v.level().world(),1,5,1));
        var form=new JPanel(new GridLayout(0,2,8,6));
        field(form,"admin.id",id);field(form,"admin.chapter",world);
        if(JOptionPane.showConfirmDialog(this,form,t("admin.action.LEVEL_COPY"),JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        try { world.commitEdit(); }
        catch(java.text.ParseException invalid) {status.setText(t("admin.invalid"));return;}
        String key=id.getText().strip();
        int target=(Integer)world.getValue();
        String why=confirm("admin.action.LEVEL_COPY",v.level().id()+" → "+key);
        if(why!=null)writeResult(()->service.adventure().copy(session,v,key,target,why),this::showDraft);
    }

    private boolean latestIndependent(Version version) {
        return version.independent() && version.publication()!=null && !version.draft()
                && catalog.versions().stream().noneMatch(v->v.level().id().equals(version.level().id())
                        && v.publication()!=null && v.level().version()>version.level().version());
    }

    private void toggle(boolean active) {
        var v=selected();
        if(v==null || !latestIndependent(v) || v.active()==active) {status.setText(t("admin.level.toggleUnavailable"));return;}
        String why=confirm(active?"admin.action.LEVEL_ENABLE":"admin.action.LEVEL_DISABLE",v.level().id());
        if(why!=null)write(()->{service.adventure().setActive(session,v,active,why);return null;},()->{
            mode.setSelectedItem(active?"active":"history");refresh();
        });
    }

    private void preview(Version version) {
        var level = version.level();
        var map = new AdventureLevelEditor.TileMap();
        map.load(level);
        var scroll = GameStyle.pageScroll(map);
        scroll.setPreferredSize(new Dimension(560, 270));
        var panel = new JPanel(new BorderLayout(GameStyle.SMALL, GameStyle.SMALL));
        panel.add(scroll);
        var detail = new JTextArea(t("admin.level.legend") + "\n"
                + "HP " + level.hp() + "   ·   " + t("mines") + " " + level.count('*')
                + "   ·   ★ " + level.stars());
        detail.setEditable(false);
        detail.setLineWrap(true);
        detail.setWrapStyleWord(true);
        var footer = new JPanel(new BorderLayout());
        var actions = row();
        actions.add(action("admin.level.advancedJson", () -> dialog("admin.level.advancedJson",
                new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(level))));
        if (version.validation() != null) {
            actions.add(action("admin.level.proof", () -> showProof(version.validation())));
        }
        footer.add(detail);
        footer.add(actions, BorderLayout.SOUTH);
        panel.add(footer, BorderLayout.SOUTH);
        JOptionPane.showMessageDialog(this, panel, t("admin.level.preview") + " · " + name(level),
                JOptionPane.PLAIN_MESSAGE);
    }

    private void validateDraft(){
        var v=selected();
        if(v==null||!v.draft()){status.setText(t("admin.level.draft"));return;}
        query(()->service.adventure().validate(session,v,()->Thread.currentThread().isInterrupted(),
                phase->SwingUtilities.invokeLater(()->status.setText(t("working")+" · "+phase+" / 4"))),
                proof->{showProof(proof);refresh();});
    }
    private void showProof(Validation proof){
        var out=new StringBuilder();
        for(var r:new LevelValidator.Report[]{proof.physical(),proof.stars(),proof.inference()}){
            if(r==null)continue;
            out.append(t("admin.level.phase."+r.stage())).append("   ·   ").append(r.verdict()).append("\n")
                    .append(r.visited()).append(' ').append(t("admin.level.states")).append("   ·   ")
                    .append(DisplayFormat.seconds(r.millis())).append("   ·   ").append(r.reason()).append("\n");
            for(String warning:r.warnings())out.append(warning).append("\n");
        }
        out.append(t("admin.level.engine")).append("   ·   ").append(proof.engineReplay()?"VALID":"—").append("\n")
                .append(t(proof.publishable()?"admin.level.publishable":"admin.level.blocked"));
        dialog("admin.level.proof",out.toString());
    }
    private void publish(){
        var v=selected();
        if(v==null||!v.draft()||v.validation()==null||!v.validation().publishable()){
            status.setText(t("admin.levelProof"));return;
        }
        String why=confirm("admin.action.LEVEL_PUBLISH",v.level().id()+" · v"+v.level().version());
        if(why!=null)write(()->{service.adventure().publish(session,v,why);return null;},
                ()->{mode.setSelectedItem("active");refresh();});
    }
}
