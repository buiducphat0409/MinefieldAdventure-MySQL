package com.minefield.view;

import com.google.gson.Gson;
import com.minefield.Main;
import com.minefield.adventure.AdventureEngine;
import com.minefield.adventure.AdventureLevel.Direction;
import com.minefield.adventure.Campaign;
import com.minefield.adventure.LevelValidator;
import com.minefield.dao.AdventureDao;
import com.minefield.dao.DifficultyDao;
import com.minefield.dao.EconomyDao;
import com.minefield.database.MySqlConfig;
import com.minefield.database.MySqlConnectionFactory;
import com.minefield.database.MySqlBackupArchive;
import com.minefield.database.MySqlRecoveryRoute;
import com.minefield.engine.Board.State;
import com.minefield.service.AccountService;
import com.minefield.service.ContentAdminService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import javax.swing.*;
import java.io.IOException;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.UUID;

import static com.minefield.view.MySqlAccountSwingIT.*;
import static org.junit.jupiter.api.Assertions.*;

/** Chạy sau AdminBootstrapIT trên instance 33531 mới. Ca này chuyển route một lần. */
@EnabledIfSystemProperty(named = "minefield.release.swing.fixture", matches = ".+")
class MySqlReleaseSwingIT {
    @Test void gameFrameAndVersionedArchivesSurviveRecoveryWithReleaseGrants() throws Exception {
        var home = Path.of(System.getProperty("minefield.release.swing.fixture")).toRealPath();
        assertTrue(home.getFileName().toString().matches("10b22-release-[a-f0-9-]{36}"));
        var runtime = new MySqlConnectionFactory(MySqlConfig.loadReleaseRuntime(home), false);
        try (var c = runtime.open(); var q = c.createStatement();
             var rows = q.executeQuery("SELECT @@port, CURRENT_USER()")) {
            assertTrue(rows.next());
            assertEquals(33531, rows.getInt(1));
            assertEquals("minefield_release_app@127.0.0.1", rows.getString(2));
        }
        var route = openRoute(home);
        assertEquals(0, route.state().generation());
        var service = new AccountService(route);
        String adminName;
        try (var c = route.open(); var q = c.createStatement();
             var rows = q.executeQuery("SELECT username FROM users WHERE role='ADMIN' AND locked=0")) {
            assertTrue(rows.next());
            adminName = rows.getString(1);
            assertTrue(adminName.equals("operator-a") || adminName.equals("operator-b"));
            assertFalse(rows.next());
        }
        var admin = service.login(adminName, "bootstrap-test-only-2026".toCharArray());
        var name = "release-ui-" + UUID.randomUUID().toString().substring(0, 8);
        var password = UUID.randomUUID().toString();
        service.create(name, password.toCharArray(), false);
        var player = service.login(name, password.toCharArray());
        var english = Main.messages(Locale.ENGLISH);
        var vietnamese = Main.messages(Locale.forLanguageTag("vi"));
        service.language(admin, "vi");
        service.language(player, "en");
        withFrame(route, service, english, frame -> {
            signIn(frame, english, vietnamese, adminName, "bootstrap-test-only-2026");
            click(frame, vietnamese, "admin.title");
            await(() -> edt(() -> find(frame, AdminPanel.class, AdminPanel::isShowing) != null));
        });

        var stage = Campaign.route().get(0).level();
        var win = service.games().startAdventure(player, stage);
        for (var direction : LevelValidator.threeStars(stage, 1000, 3000, () -> false).path()) {
            assertTrue(win.game().act(AdventureEngine.Action.MOVE, direction, 0));
        }
        win.writer().save(win.game().archive());
        assertEquals(State.WON, win.game().state());
        long beforePurchase = service.profile(player).gold();
        var catalog = service.admin().content();
        var heal = catalog.shop(admin).stream().filter(item -> item.code().equals("heal")).findFirst().orElseThrow();
        service.shop().buy(player, new EconomyDao.Purchase(UUID.randomUUID(), "heal", 1, heal.edit().price()));
        var edit = heal.edit();
        catalog.editShop(admin, heal, new ContentAdminService.ShopEdit("Bình hồi phục", "Healing potion",
                "Hồi tối đa hai HP", "Restores up to two HP", edit.price(), edit.active(), 2),
                "Release archive regression");

        withFrame(route, service, vietnamese, frame -> {
            signIn(frame, vietnamese, english, name, password);
            click(frame, english, "play");
            click(frame, english, "shop.STORE");
            await(() -> edt(() -> find(frame, ShopPanel.class, ShopPanel::isShowing) != null));
            click(frame, english, "back");
            click(frame, english, "shop.INVENTORY");
            await(() -> edt(() -> find(frame, ShopPanel.class, ShopPanel::isShowing) != null));
        });
        var run = service.games().startAdventure(player, stage);
        for (var direction : new Direction[] {Direction.SOUTH, Direction.SOUTH, Direction.EAST, Direction.EAST}) {
            assertTrue(run.game().act(AdventureEngine.Action.MOVE, direction, 0));
        }
        run.writer().save(run.game().archive());
        assertEquals(2, run.game().hp());
        var request = run.writer().itemRequest(AdventureEngine.Item.HEAL, UUID.randomUUID(), -1);
        var used = run.writer().useItem(request, run.game().archive(), 0);
        var archive = used.game().archive();
        assertEquals(4, archive.format());
        assertEquals(3, used.game().hp());
        assertEquals(0, used.owned());
        assertLegacyReaderRejects(archive);
        String id = run.writer().id();
        long owner;
        int revision;
        EconomyDao.ItemUsage receipt;
        try (var c = route.open(); var q = c.prepareStatement("SELECT id FROM users WHERE username=?")) {
            q.setString(1, name);
            try (var row = q.executeQuery()) {
                assertTrue(row.next());
                owner = row.getLong(1);
            }
            receipt = EconomyDao.itemUsage(c, owner, id, request.eventId());
            revision = AdventureDao.read(c, owner, id, true).revision();
            assertNotNull(receipt);
        }
        var backups = service.admin().mysqlBackups();
        Path protectedDir = home.resolve("route/mysql-recovery-protection");
        var valid = backups.backup(admin, protectedDir);
        assertEquals("1.0.0", valid.manifest().appVersion());
        Path broken = protectedDir.resolve("broken-" + UUID.randomUUID() + ".mfmysql");
        byte[] data = Files.readAllBytes(valid.path());
        Files.write(broken, Arrays.copyOf(data, data.length / 2));
        var tampered = new MySqlBackupArchive.Snapshot(broken, valid.manifest(), Files.size(broken));
        assertThrows(IOException.class, () -> backups.restore(admin, tampered, "Reject truncated archive"));
        assertEquals(0, route.state().generation());
        assertEquals(archive, service.games().replayAdventure(player, id));
        assertEquals(1, backups.restore(admin, valid, "Release integration restore").state().generation());
        assertThrows(AccountService.Rejected.class, () -> service.profile(player));

        var reopenedRoute = openRoute(home);
        var reopened = new AccountService(reopenedRoute);
        var signed = reopened.login(name, password.toCharArray());
        assertEquals(beforePurchase - edit.price(), reopened.profile(signed).gold());
        assertEquals(archive, reopened.games().loadAdventure(signed, id).game().archive());
        assertEquals(archive, reopened.games().replayAdventure(signed, id));
        try (var c = reopenedRoute.open()) {
            assertEquals(revision, AdventureDao.read(c, owner, id, true).revision());
            assertEquals(receipt, EconomyDao.itemUsage(c, owner, id, request.eventId()));
        }
        withFrame(reopenedRoute, reopened, vietnamese, frame -> {
            signIn(frame, vietnamese, english, name, password);
            click(frame, english, "play");
            click(frame, english, "home.resume");
            await(() -> edt(() -> find(frame, AdventurePanel.class, AdventurePanel::isShowing) != null));
            click(frame, english, "home");
            click(frame, english, "history");
            await(() -> edt(() -> find(frame, JList.class, list -> list.isShowing()
                    && list.getModel().getSize() == 2) != null));
            edt(() -> {
                find(frame, JList.class, JList::isShowing).setSelectedIndex(0);
                return null;
            });
            click(frame, english, "replay");
            await(() -> edt(() -> find(frame, JLabel.class, label -> label.isShowing()
                    && english.getString("adv.readonly").equals(label.getText())) != null));
        });
        withFrame(reopenedRoute, reopened, vietnamese, frame -> {
            click(frame, vietnamese, "guest");
            var modes = edt(() -> find(frame, JComboBox.class, JComboBox::isShowing));
            assertEquals(3, edt(modes::getItemCount));
            assertNull(edt(() -> showing(frame, vietnamese, "shop.STORE")));
        });
        var newName = "after-cutover-" + UUID.randomUUID().toString().substring(0, 8);
        reopened.registerPlayer(newName, password.toCharArray());
        var newPlayer = reopened.login(newName, password.toCharArray());
        assertEquals("PLAYER", reopened.profile(newPlayer).role());
        assertThrows(AccountService.Rejected.class, () -> reopened.admin().actor(newPlayer));
        var replacement = UUID.randomUUID().toString();
        reopened.changePassword(newPlayer, password.toCharArray(), replacement.toCharArray());
        assertEquals("PLAYER", reopened.profile(reopened.login(newName, replacement.toCharArray())).role());
    }

    private static MySqlRecoveryRoute openRoute(Path home) throws Exception {
        return new MySqlRecoveryRoute(MySqlConfig.loadReleaseRuntime(home), MySqlConfig.loadReleaseRecovery(home),
                home.resolve("route"), MySqlConfig.RELEASE_INITIAL, MySqlConfig.RELEASE_CANDIDATE);
    }

    private static void assertLegacyReaderRejects(AdventureEngine.Archive archive) throws Exception {
        var old = Path.of("target/release-0.8.0-bootstrap/minefield-adventure.jar");
        try (var loader = new URLClassLoader(new java.net.URL[] {old.toUri().toURL()},
                ClassLoader.getPlatformClassLoader())) {
            Class<?> reader = loader.loadClass(AdventureEngine.class.getName());
            Class<?> type = loader.loadClass(AdventureEngine.Archive.class.getName());
            var gson = new Gson();
            String json = gson.toJson(archive);
            var decoded = gson.fromJson(json, type);
            assertInstanceOf(IllegalArgumentException.class, assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> reader.getMethod("restore", type).invoke(null, decoded)).getCause());
            assertEquals(archive, gson.fromJson(json, AdventureEngine.Archive.class));
        }
    }

    private interface FrameAction { void run(GameFrame frame) throws Exception; }

    private static void withFrame(MySqlRecoveryRoute route, AccountService service, ResourceBundle words,
                                  FrameAction action) throws Exception {
        var presets = new DifficultyDao(route.active()).presets();
        var frame = edt(() -> {
            var window = new GameFrame(presets, words, service);
            window.setVisible(true);
            return window;
        });
        try {
            action.run(frame);
        } finally {
            edt(() -> { frame.dispose(); return null; });
            assertTrue(frame.awaitStorageClosed());
        }
    }

    private static JButton showing(GameFrame frame, ResourceBundle words, String key) {
        return find(frame, JButton.class, button -> button.isShowing() && button.getText().equals(words.getString(key)));
    }

    private static void click(GameFrame frame, ResourceBundle words, String key) throws Exception {
        await(() -> edt(() -> {
            var button = showing(frame, words, key);
            if (button == null || !button.isEnabled()) return false;
            button.doClick();
            return true;
        }));
    }

    private static void signIn(GameFrame frame, ResourceBundle from, ResourceBundle to,
                               String name, String password) throws Exception {
        edt(() -> {
            find(frame, JTextField.class, field -> field.isShowing() && !(field instanceof JPasswordField)).setText(name);
            find(frame, JPasswordField.class, JPasswordField::isShowing).setText(password);
            return null;
        });
        click(frame, from, "login");
        await(() -> edt(() -> showing(frame, to, "logout") != null));
    }
}
