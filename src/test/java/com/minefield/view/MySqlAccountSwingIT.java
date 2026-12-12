package com.minefield.view;

import com.minefield.Main;
import com.minefield.audio.AudioSettings;
import com.minefield.dao.GameDao;
import com.minefield.database.MySqlConfig;
import com.minefield.database.MySqlConnectionFactory;
import com.minefield.service.AccountService;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.time.Duration;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class MySqlAccountSwingIT {
    @Test
    void signsInShowsMySqlPreferencesAndLogsOutOnSwing() throws Exception {
        var jdbc = new MySqlConnectionFactory(MySqlConfig.load(), true);
        assertEquals("minefield_adventure_test", jdbc.schema());
        try (var c = jdbc.open(); var q = c.createStatement();
             var r = q.executeQuery("SELECT DATABASE(), CURRENT_USER(), @@port")) {
            assertTrue(r.next());
            assertEquals("minefield_adventure_test", r.getString(1));
            assertEquals("minefield_dev@127.0.0.1", r.getString(2));
            assertEquals(3306, r.getInt(3));
            assertEquals("jdbc:mysql://127.0.0.1:3306/minefield_adventure_test", c.getMetaData().getURL());
        }
        var service = new AccountService(jdbc);
        String name = "mf3a_ui_" + UUID.randomUUID().toString().substring(0, 12);
        String password = UUID.randomUUID().toString();
        service.create(name, password.toCharArray(), false);
        var sound = new AudioSettings(false, true, 55, 25, 75);
        var locale = Main.messages(Locale.forLanguageTag("vi"));
        var appearance = new java.util.concurrent.atomic.AtomicBoolean();
        JFrame frame = edt(JFrame::new);
        try {
            var session = service.login(name, password.toCharArray());
            service.language(session, "en");
            service.lightMode(session, true);
            service.motion(session, AccountService.Motion.REDUCED);
            service.audio(session, sound);
            service.logout(session);
            AccountPanel panel = edt(() -> {
                var view = new AccountPanel(service, locale, null, null, null,
                        (light, dusk, ranger, motion, audio) -> appearance.set(light && !dusk && !ranger
                                && motion == AccountService.Motion.REDUCED && sound.equals(audio)), null, null);
                frame.setContentPane(view);
                frame.pack();
                frame.setLocationByPlatform(true);
                frame.setVisible(true);
                return view;
            });
            edt(() -> {
                find(panel, JTextField.class, c -> !(c instanceof JPasswordField)).setText(name);
                find(panel, JPasswordField.class, c -> true).setText(password);
                button(panel, locale.getString("login")).doClick();
                return null;
            });
            await(() -> edt(() -> panel.session() != null && name.equals(panel.identity())
                    && button(panel, Main.messages(Locale.ENGLISH).getString("settings.language")) != null));
            assertTrue(appearance.get());
            assertNull(edt(() -> button(panel, Main.messages(Locale.ENGLISH).getString("admin.title"))));
            edt(() -> {
                button(panel, Main.messages(Locale.ENGLISH).getString("logout")).doClick();
                return null;
            });
            await(() -> edt(() -> panel.session() == null && button(panel, locale.getString("login")) != null));
        } finally {
            edt(() -> {
                if (frame.getContentPane() instanceof AccountPanel panel) panel.cancelPending();
                frame.dispose();
                return null;
            });
            try (var c = jdbc.open()) {
                try {
                    c.setAutoCommit(false);
                    for (String table : java.util.List.of("user_missions", "user_achievements", "reward_claims", "user_settings", "user_profiles"))
                        GameDao.update(c, "DELETE t FROM " + table + " t JOIN users u ON t.user_id=u.id WHERE u.username=?", name);
                    GameDao.update(c, "DELETE FROM users WHERE username=?", name);
                    c.commit();
                } catch (java.sql.SQLException error) {
                    c.rollback();
                    throw error;
                }
            }
        }
    }

    static JButton button(Container root, String text) {
        return find(root, JButton.class, b -> text.equals(b.getText()));
    }

    static <T extends Component> T find(Container root, Class<T> type, Predicate<T> test) {
        for (Component c : root.getComponents()) {
            if (type.isInstance(c) && test.test(type.cast(c))) return type.cast(c);
            if (c instanceof Container container) {
                T nested = find(container, type, test);
                if (nested != null) return nested;
            }
        }
        return null;
    }

    static <T> T edt(Callable<T> op) throws Exception {
        var future = new FutureTask<>(op);
        SwingUtilities.invokeAndWait(future);
        return future.get();
    }

    static void await(Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (!condition.call()) {
            if (System.nanoTime() >= deadline) fail("Swing did not reach the expected state");
            Thread.sleep(30);
        }
    }
}
