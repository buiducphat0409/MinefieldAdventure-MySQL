package com.minefield.view;

import com.minefield.audio.AudioSettings;

import com.minefield.model.PlayerProfile;
import com.minefield.i18n.Messages;
import com.minefield.service.AccountService;
import com.minefield.service.AccountService.Motion;
import com.minefield.service.AccountService.Session;
import com.minefield.service.ProgressionService;
import java.awt.*;
import java.util.Arrays;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.*;

/** Điều khiển biểu mẫu tài khoản và hồ sơ. JDBC và PBKDF2 luôn thực thi ngoài EDT. */
public final class AccountPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final AccountService service;
    private final ResourceBundle signInWords;
    private ResourceBundle words;
    private java.util.function.Consumer<ResourceBundle> localeChanged = ignored -> {};

    void onLocaleChanged(java.util.function.Consumer<ResourceBundle> callback) { localeChanged=callback; }
    private java.util.function.Consumer<com.minefield.model.ControlSettings> controlsChanged = ignored -> {};
    void onControlsChanged(java.util.function.Consumer<com.minefield.model.ControlSettings> callback) { controlsChanged=callback; }
    private final Runnable play;
    private final java.util.function.IntConsumer analytics;
    private final Runnable admin;
    private final Appearance appearance;
    private final Runnable motionSettings;
    private final Runnable audioSettings;
    private final boolean defaultLight = GameStyle.light();
    private final JPanel form = new JPanel();
    private final JLabel message = new JLabel(" ");
    private Session session;
    private PlayerProfile profile;
    private ProgressionService.Overview progress;
    private boolean busy;
    private SwingWorker<?, ?> worker;

    @FunctionalInterface
    interface Appearance { void apply(boolean light, boolean dusk, boolean ranger, Motion motion, AudioSettings sound); }

    void cancelPending() {
        if (worker != null) worker.cancel(true);
    }

    public AccountPanel(AccountService service, ResourceBundle words, Runnable play,
            java.util.function.IntConsumer analytics, Runnable admin, Appearance appearance, Runnable motionSettings,
            Runnable audioSettings) {
        super(new BorderLayout());
        this.service = service;
        this.signInWords = words;
        this.words = words;
        this.play = play;
        this.analytics = analytics;
        this.admin=admin;
        this.appearance = appearance;
        this.motionSettings = motionSettings;
        this.audioSettings = audioSettings;
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        GameStyle.card(form);
        var center = new JPanel(new GridBagLayout());
        center.setBorder(BorderFactory.createEmptyBorder(GameStyle.INSET, GameStyle.INSET,
                GameStyle.INSET, GameStyle.INSET));
        center.add(form);
        add(GameStyle.pageScroll(center));
        signIn();
    }

    public Session session() { return session; }

    boolean isAdministrator() { return profile!=null && "ADMIN".equals(profile.role()); }

    public String identity() { return profile == null ? t("guest") : profile.displayName(); }

    Icon avatar(int size) { return GameArt.avatar(profile == null ? "default" : profile.avatar(), size); }

    /** Kiểm tra lại quyền trong DB khi bắt đầu ván tài khoản. Ván khách chỉ dùng RAM. */
    public void enterGame(Runnable action) {
        if (session == null) action.run();
        else job(() -> service.playerProfile(session), current -> { profile = current; action.run(); });
    }

    /** Nạp lại hồ sơ khi người chơi trở về từ ván hoặc cửa hàng. */
    void refreshProfile() {
        if (getParent().getLayout() instanceof CardLayout cards) cards.show(getParent(),"account");
        var signed=session;
        if (signed!=null) job(()->service.profileSnapshot(signed),this::showProfile);
    }

    private String t(String key) { return words.getString(key); }

    private JLabel begin(String title) {
        form.removeAll();
        JLabel heading = GameStyle.heading(new JLabel(title), 28f);
        heading.setIcon(avatar(36));
        heading.setIconTextGap(GameStyle.GAP);
        form.add(heading);
        form.add(Box.createVerticalStrut(12));
        message.setText(" ");
        return heading;
    }

    private void finish() {
        form.add(Box.createVerticalStrut(6));
        form.add(message);
        revalidate();
        repaint();
    }

    private void input(JPanel host, String name, JComponent field) {
        JLabel label = new JLabel(t(name));
        label.setLabelFor(field);
        host.add(label);
        host.add(field);
        host.add(Box.createVerticalStrut(GameStyle.SMALL));
    }

    private JButton actionButton(String label,Runnable task) {
        JButton button = new JButton(t(label));
        GameStyle.primary(button);
        button.addActionListener(e -> {
            if (!busy) task.run();
        });
        return button;
    }

    private void action(String label, Runnable task) {
        JButton button=actionButton(label,task);
        Dimension size = new Dimension(220, 44);
        button.setPreferredSize(size);
        button.setMinimumSize(size);
        button.setMaximumSize(size);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);

        form.add(button);
        form.add(Box.createVerticalStrut(GameStyle.SMALL));
    }

    private void signIn() {
        session = null;
        words = signInWords;
        localeChanged.accept(words);
        controlsChanged.accept(com.minefield.model.ControlSettings.DEFAULT);
        profile = null;
        progress = null;
        begin("Minefield Adventure").setIcon(GameArt.logo(48));
        form.add(new JLabel("", GameArt.expedition(), SwingConstants.LEADING));
        form.add(Box.createVerticalStrut(GameStyle.GAP));
        var user = new JTextField(22);
        var password = new JPasswordField(22);
        input(form, "username", user);
        input(form, "password", password);
        action("login", () -> {
            String name = user.getText();
            char[] value = password.getPassword();
            password.setText("");
            job(() -> {
                try { return service.login(name, value); }
                finally { Arrays.fill(value, '\0'); }
            }, signed -> {
                session = signed;
                job(() -> service.profileSnapshot(signed), this::showProfile);
            });
        });
        action("register", this::enroll);
        action("recovery.forgot", () -> recoveryForm(user.getText()));
        action("guest", play);
        finish();
    }

    private void enroll() {
        begin(t("register"));
        var user = new JTextField(22);
        var password = new JPasswordField(22);
        var confirm = new JPasswordField(22);
        input(form, "username", user);
        input(form, "passwordNew", password);
        input(form, "confirmPassword", confirm);
        action("create", () -> {
            String name = user.getText();
            char[] value = password.getPassword();
            char[] confirmation = confirm.getPassword();
            boolean matches = Arrays.equals(value, confirmation);
            Arrays.fill(confirmation, '\0');
            if (!matches) {
                Arrays.fill(value, '\0');
                message.setText(t("err.confirm"));
                return;
            }
            password.setText("");
            confirm.setText("");
            job(() -> {
                try { service.registerPlayer(name, value); return null; }
                finally { Arrays.fill(value, '\0'); }
            }, registered -> {
                signIn();
                message.setText(t("created"));
            });
        });
        action("back", this::signIn);
        finish();
    }

    private void showProfile(AccountService.ProfileSnapshot data) {
        progress = data.progress();
        words=data.language()==null?signInWords:Messages.forLocale(java.util.Locale.forLanguageTag(data.language()));
        localeChanged.accept(words);
        controlsChanged.accept(data.controls());
        appearance.apply(data.light(), data.dusk(), data.ranger(), data.motion(), data.sound());
        showProfile(data.profile());
    }

    private void showProfile(PlayerProfile current) {
        profile = current;
        begin(current.displayName());
        form.add(new JLabel(current.username() + "   ·   " + t("admin.role."+current.role())));
        if (progress != null) {
            form.add(new JLabel(t("shop.gold") + " " + current.gold() + "     XP " + progress.level().xp() + "     "
                    + ProgressionPanel.title(words, progress.level()), GameArt.level(progress.level(), 22), SwingConstants.LEADING));
            var xp = new JProgressBar(0, 100);
            ProgressionPanel.fillXp(xp, progress.level(), words);
            form.add(xp);
            form.add(new JLabel(ProgressionPanel.overviewSummary(words, progress)));
            String recent = ProgressionPanel.recent(words, progress);
            if (!recent.isEmpty()) form.add(new JLabel(t("progress.unlocked") + " " + recent));
        }
        var display = new JTextField(current.displayName(), 20);
        var avatar = new JComboBox<>(new String[]{"default","forest","ice","lava"});
        avatar.setSelectedItem(current.avatar());
        var emblem = new JLabel();
        Runnable updateEmblem = () -> emblem.setIcon(GameArt.avatar((String) avatar.getSelectedItem(), 28));
        updateEmblem.run();
        avatar.addActionListener(e -> updateEmblem.run());
        input(form, "displayName", display);
        var avatarLabel = new JLabel(t("avatar"));
        avatarLabel.setLabelFor(avatar);
        var avatarRow = new JPanel(new BorderLayout(GameStyle.GAP, 0));
        avatarRow.setOpaque(false);
        avatarRow.add(avatar, BorderLayout.CENTER);
        avatarRow.add(emblem, BorderLayout.LINE_END);
        avatarRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, avatarRow.getPreferredSize().height));
        form.add(avatarLabel);
        form.add(avatarRow);
        form.add(Box.createVerticalStrut(GameStyle.SMALL));
        var actions=new JPanel(new GridLayout(0,2,GameStyle.SMALL,GameStyle.SMALL));
        actions.setOpaque(false);
        if (isAdministrator()) actions.add(actionButton("admin.title",admin));
        actions.add(actionButton("saveProfile", () -> {
            String name = display.getText();
            String selected = (String) avatar.getSelectedItem();
            job(() -> { service.update(session, name, selected); return service.profileSnapshot(session); },
                    updated -> { showProfile(updated); message.setText(t("saved")); });
        }));
        actions.add(actionButton("changePassword",this::passwordForm));
        if (!isAdministrator()) {
            actions.add(actionButton("recovery.code",this::recoveryCodeForm));
            actions.add(actionButton("analytics.statistics",()->analytics.accept(0)));
            actions.add(actionButton("analytics.records",()->analytics.accept(1)));
            actions.add(actionButton("play",()->enterGame(play)));
        }
        actions.add(actionButton("settings.language",this::changeLanguage));
        actions.add(actionButton("settings.appearance",this::changeAppearance));
        if (motionSettings!=null) actions.add(actionButton("settings.motion",motionSettings));
        if (audioSettings!=null) actions.add(actionButton("settings.sound",audioSettings));
        actions.add(actionButton("logout",this::logout));
        Dimension size=actions.getPreferredSize();
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE,size.height));
        form.add(actions);
        for (Component component:form.getComponents()) {
            if (component instanceof JComponent control) control.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        finish();
    }

    private void changeLanguage() {
        String[] options = {"Tiếng Việt", "English"};
        int selected = JOptionPane.showOptionDialog(this, t("settings.language"), t("settings.language"),
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options,
                options["en".equals(words.getLocale().getLanguage()) ? 1 : 0]);
        if (selected < 0) return;
        var signed = session;
        job(() -> {
            service.language(signed, selected == 0 ? "vi" : "en");
            return service.profileSnapshot(signed);
        }, this::showProfile);
    }

    private void changeAppearance() {
        String[] options = {t("settings.light"), t("settings.dark")};
        int selected = JOptionPane.showOptionDialog(this, t("settings.appearance"), t("settings.appearance"),
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options,
                options[GameStyle.light() ? 0 : 1]);
        if (selected < 0) return;
        var signed = session;
        job(() -> {
            service.lightMode(signed, selected == 0);
            return service.profileSnapshot(signed);
        }, updated -> {
            showProfile(updated);
            message.setText(t("saved"));
        });
    }

    private void passwordForm() {
        begin(t("changePassword"));
        var oldField = new JPasswordField(22);
        var newField = new JPasswordField(22);
        var repeatField = new JPasswordField(22);
        input(form, "oldPassword", oldField);
        input(form, "passwordNew", newField);
        input(form, "confirmPassword", repeatField);
        action("changePassword", () -> {
            char[] oldValue = oldField.getPassword();
            char[] newValue = newField.getPassword();
            char[] repeat = repeatField.getPassword();
            boolean matches = Arrays.equals(newValue, repeat);
            Arrays.fill(repeat, '\0');
            if (!matches) {
                Arrays.fill(oldValue, '\0');
                Arrays.fill(newValue, '\0');
                message.setText(t("err.confirm"));
                return;
            }
            oldField.setText("");
            newField.setText("");
            repeatField.setText("");
            var signed = session;
            job(() -> {
                try { service.changePassword(signed, oldValue, newValue); return null; }
                finally { Arrays.fill(oldValue, '\0'); Arrays.fill(newValue, '\0'); }
            }, unused -> { logout(); message.setText(t("passwordChangedSignIn")); });
        });
        action("back", () -> showProfile(profile));
        finish();
    }

    public void logout() {
        service.logout(session);
        appearance.apply(defaultLight, false, false, Motion.FULL, null);
        signIn();
    }

    private void recoveryCodeForm() {
        begin(t("recovery.code"));
        form.add(new JLabel(t("recovery.issueHint")));
        var password=new JPasswordField(22);
        input(form,"oldPassword",password);
        action("recovery.generate",()->{
            char[] value=password.getPassword();
            password.setText("");
            var signed=session;
            job(()->{
                try { return service.issueRecoveryCode(signed,value); }
                finally { Arrays.fill(value,'\0'); }
            },this::showRecoveryCode);
        });
        action("back",()->showProfile(profile));
        finish();
    }

    private void showRecoveryCode(String code) {
        var field=new JTextField(code,40);
        field.setEditable(false);
        field.setFont(new Font(Font.MONOSPACED,Font.PLAIN,field.getFont().getSize()));
        field.selectAll();
        JOptionPane.showMessageDialog(this,new Object[]{t("recovery.keepCode"),field},t("recovery.code"),
                JOptionPane.INFORMATION_MESSAGE);
        field.setText("");
        showProfile(profile);
    }

    private void recoveryForm(String username) {
        begin(t("recovery.forgot"));
        form.add(new JLabel(t("recovery.enterHint")));
        var user=new JTextField(username,22);
        var code=new JPasswordField(22);
        var password=new JPasswordField(22);
        var confirmation=new JPasswordField(22);
        input(form,"username",user);
        input(form,"recovery.code",code);
        input(form,"passwordNew",password);
        input(form,"confirmPassword",confirmation);
        action("recovery.reset",()->{
            char[] value=password.getPassword(),repeat=confirmation.getPassword();
            boolean matches=Arrays.equals(value,repeat);
            Arrays.fill(repeat,'\0');
            if (!matches) {
                Arrays.fill(value,'\0');
                message.setText(t("err.confirm"));
                return;
            }
            String login=user.getText();
            char[] secret=code.getPassword();
            code.setText("");password.setText("");confirmation.setText("");
            job(()->{
                try { service.recoverPassword(login,secret,value); return null; }
                finally { Arrays.fill(secret,'\0'); Arrays.fill(value,'\0'); }
            },unused->{signIn();message.setText(t("passwordChangedSignIn"));});
        });
        action("back",this::signIn);
        finish();
    }

    void expired() {
        cancelPending();
        logout();
        message.setText(t("err.session"));
    }

    private <T> void job(Callable<T> operation, Consumer<T> success) {
        if (busy) return;
        busy = true;
        message.setText(t("working"));
        setEnabledTree(form, false);
        worker = new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return operation.call(); }
            @Override protected void done() {
                busy = false;
                setEnabledTree(form, true);
                worker = null;
                if (isCancelled() || !isDisplayable()) return;
                try {
                    message.setText(" ");
                    success.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    message.setText(t("err.retry"));
                } catch (ExecutionException e) {
                    if (e.getCause() instanceof AccountService.Rejected rejected) {
                        if (rejected.getMessage().equals("err.session")) logout();
                        message.setText(t(rejected.getMessage()));
                    } else {
                        Logger.getLogger(AccountPanel.class.getName()).log(Level.WARNING, "Account operation failed", e.getCause());
                        message.setText(AccountService.CommitUnknown.message(e.getCause(),words,databaseMessage(e.getCause())));
                    }
                    // Khi lỗi từ card chọn bàn, đưa người chơi về đúng biểu mẫu đang chứa thông báo.
                    if (getParent() != null && getParent().getLayout() instanceof CardLayout cards) {
                        cards.show(getParent(), "account");
                    }
                }
            }
        };
        worker.execute();
    }

    private String databaseMessage(Throwable cause) {
        if (service.backupRestoreAvailable() || !(cause instanceof java.sql.SQLException sql)) return "dbError";
        String state = sql.getSQLState();
        return switch (sql.getErrorCode()) {
            case 1044, 1045 -> "err.mysql.access";
            case 1049 -> "err.mysql.schema";
            case 1205, 1213 -> "err.mysql.busy";
            default -> state != null && state.startsWith("08") ? "err.mysql.connection"
                    : "HYT00".equals(state) || "HYT01".equals(state) ? "err.mysql.busy" : "dbError";
        };
    }

    private static void setEnabledTree(Container parent, boolean enabled) {
        for (Component child : parent.getComponents()) {
            child.setEnabled(enabled);
            if (child instanceof Container nested) setEnabledTree(nested, enabled);
        }
    }
}
