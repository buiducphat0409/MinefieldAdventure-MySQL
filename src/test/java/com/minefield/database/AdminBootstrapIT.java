package com.minefield.database;

import com.minefield.dao.DifficultyDao;
import com.minefield.engine.Board;
import com.minefield.engine.GameMode;
import com.minefield.engine.GameRun;
import com.minefield.service.AccountService;
import com.minefield.service.Admin;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** Hai JVM và ba danh tính thật trên instance cô lập. Không chạy với cổng phát hành. */
@EnabledIfSystemProperty(named = "minefield.bootstrap.it", matches = "true")
class AdminBootstrapIT {
    private static final int FIXTURE_PORT = 33531;
    private static final char[] PASSWORD = "bootstrap-test-only-2026".toCharArray();
    @TempDir Path work;

    @Test
    @EnabledIfSystemProperty(named = "minefield.demo.feedback.it", matches = "true")
    void recoveryAndBoardRewardsWorkWithReleaseRuntimeGrants() throws Exception {
        var profiles=Path.of(System.getProperty("minefield.bootstrap.fixture")).toRealPath();
        var runtime=new MySqlConnectionFactory(fixtureEndpoint(MySqlConfig.loadReleaseRuntime(profiles)),false);
        requireFixture(runtime,"minefield_release_app@127.0.0.1",MySqlConfig.RELEASE_INITIAL);
        runtime.verifyReleaseAccountGrants();
        var accounts=new AccountService(runtime);
        String username="demo-"+java.util.UUID.randomUUID().toString().substring(0,8);
        accounts.registerPlayer(username,PASSWORD.clone());
        var original=accounts.login(username,PASSWORD.clone());
        var code=accounts.issueRecoveryCode(original,PASSWORD.clone());
        var password="demo-recovered-test-only".toCharArray();
        var ready=new java.util.concurrent.CyclicBarrier(2);
        java.util.concurrent.Callable<Boolean> recover=()->{
            ready.await(10,TimeUnit.SECONDS);
            try {
                accounts.recoverPassword(username,code.toCharArray(),password.clone());
                return true;
            } catch (AccountService.Rejected denied) {
                assertEquals("err.recovery",denied.getMessage());
                return false;
            }
        };
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var first=pool.submit(recover);
            var second=pool.submit(recover);
            assertNotEquals(first.get(20,TimeUnit.SECONDS),second.get(20,TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        assertThrows(AccountService.Rejected.class,()->accounts.profile(original));
        assertThrows(AccountService.Rejected.class,()->accounts.recoverPassword(username,code.toCharArray(),PASSWORD.clone()));
        var player=accounts.login(username,password);
        var games=accounts.games();
        var preset=new DifficultyDao(runtime).presets().get("BEGINNER");
        var classic=new GameRun(GameMode.CLASSIC,"BEGINNER",new Board(preset.withSeed(142)),false,null,0);
        classic.disqualify("HELP");
        solveBoard(classic);
        var writer=games.writer(player,classic);
        var half=writer.save(classic.archive());
        assertEquals(30,half.gold());
        assertEquals(30,half.xp());
        assertNull(writer.save(classic.archive()));
        assertEquals("HELP",accounts.statistics().records(player,GameMode.CLASSIC,0,true).rows().get(0).rejection());
        assertTrue(accounts.statistics().records(player,GameMode.CLASSIC,0).rows().isEmpty());
        var classicRank=new com.minefield.service.Analytics.Ranking(GameMode.CLASSIC,"BEGINNER",null,"",0);
        assertTrue(accounts.leaderboard().list(player,classicRank).page().rows().stream()
                .anyMatch(r->r.self() && "HELP".equals(r.rejection())));
        for(var mode:List.of(GameMode.CUSTOM,GameMode.TRAINING,GameMode.NO_GUESS)) {
            var run=new GameRun(mode,"BEGINNER",new Board(preset.withSeed(142)),false,null,0);
            assertTrue(run.execute(GameRun.Command.OPEN,0,0));
            assertTrue(run.execute(GameRun.Command.HINT,-1,-1));
            solveBoard(run);
            var reward=games.writer(player,run).save(run.archive());
            assertEquals(mode==GameMode.NO_GUESS?40:30,reward.gold());
            assertEquals(mode==GameMode.NO_GUESS?45:30,reward.xp());
        }
        var clock=java.time.Clock.fixed(java.time.Instant.parse("2026-12-04T08:00:00Z"),java.time.ZoneOffset.UTC);
        for(int attempt=0;attempt<3;attempt++) {
            var daily=games.daily(player,clock,preset);
            solveBoard(daily.game());
            var result=daily.writer().save(daily.game().archive());
            if(result==null) result=daily.writer().progression();
            assertEquals(attempt==0?120:attempt==1?60:0,result.gold());
            assertEquals(attempt==0?145:attempt==1?72:0,result.xp());
        }
        var official=accounts.statistics().records(player,GameMode.DAILY,0).rows();
        assertEquals(1,official.size());
        assertNull(official.get(0).rejection());
        assertEquals(2,accounts.statistics().records(player,GameMode.DAILY,0,true).rows().size());
        assertEquals(1,games.streak(player,clock));
        var tomorrow=java.time.Clock.offset(clock,java.time.Duration.ofDays(1));
        var assisted=games.daily(player,tomorrow,new DifficultyDao(runtime).presets().get("INTERMEDIATE"));
        long beforeFee=accounts.shop().balance(player);
        assisted.writer().enableDailyAutoSolve();
        assisted.writer().enableDailyAutoSolve();
        assertEquals(beforeFee-100,accounts.shop().balance(player));
        assertTrue(assisted.game().execute(GameRun.Command.HINT,-1,-1));
        solveBoard(assisted.game());
        var reward=assisted.writer().save(assisted.game().archive());
        assertEquals(12,reward.gold());
        assertEquals(14,reward.xp());
        assertEquals(beforeFee-88,accounts.shop().balance(player));
        assertEquals(100,accounts.statistics().dashboard(player,com.minefield.service.Analytics.Filter.all()).account().spent());
        var dailyRank=new com.minefield.service.Analytics.Ranking(GameMode.DAILY,null,
                java.time.LocalDate.parse(assisted.game().header().day()),"",0);
        assertEquals("HELP",accounts.leaderboard().list(player,dailyRank).page().rows().get(0).rejection());
    }

    private static void solveBoard(GameRun run) {
        if(run.board().state()==Board.State.READY) run.execute(GameRun.Command.OPEN,0,0);
        var config=run.board().config();
        var mines=java.util.BitSet.valueOf(java.util.Base64.getDecoder().decode(run.board().snapshot().layout()));
        for(int cell=0;cell<config.rows()*config.cols();cell++) {
            if(!mines.get(cell)) run.execute(GameRun.Command.OPEN,cell/config.cols(),cell%config.cols());
        }
        assertEquals(Board.State.WON,run.board().state());
    }

    @Test
    @EnabledIfSystemProperty(named = "minefield.admin.management.it", matches = "true")
    void adminManagesPlayersWithReleaseRuntimeGrants() throws Exception {
        var profiles=Path.of(System.getProperty("minefield.bootstrap.fixture")).toRealPath();
        var runtime=new MySqlConnectionFactory(fixtureEndpoint(MySqlConfig.loadReleaseRuntime(profiles)),false);
        requireFixture(runtime,"minefield_release_app@127.0.0.1",MySqlConfig.RELEASE_INITIAL);
        runtime.verifyReleaseAccountGrants();
        AccountService.bootstrapFirstAdmin(fixtureOperator(profiles),"fixture-admin",PASSWORD.clone());
        var accounts=new AccountService(runtime);
        var session=accounts.login("fixture-admin",PASSWORD.clone());
        var admin=accounts.admin();
        assertNull(accounts.profileSnapshot(session).progress());
        assertEquals("err.playerOnly",assertThrows(AccountService.Rejected.class,
                ()->accounts.games().daily(session,java.time.Clock.systemUTC(),
                        new DifficultyDao(runtime).presets().get("BEGINNER"))).getMessage());
        assertEquals("err.playerOnly",assertThrows(AccountService.Rejected.class,
                ()->accounts.shop().balance(session)).getMessage());
        long id=admin.createPlayer(session,"fixture-player",PASSWORD.clone(),"Create demo player");
        var player=accounts.login("fixture-player",PASSWORD.clone());
        var user=admin.player(session,id).user();
        assertEquals("PLAYER",user.role());
        var players=new Admin.UserFilter("",Admin.AccountState.ALL,"PLAYER",Admin.UserSort.LOGIN,0);
        assertEquals(List.of(id),admin.users(session,players).rows().stream().map(Admin.User::id).toList());
        assertThrows(AccountService.Rejected.class,()->admin.createPlayer(session,"fixture-player",PASSWORD.clone(),"Duplicate"));
        assertThrows(AccountService.Rejected.class,()->admin.createPlayer(player,"fixture-denied",PASSWORD.clone(),"Not admin"));
        assertThrows(AccountService.Rejected.class,()->admin.adjustPlayerBalance(player,id,1,1,"Not admin"));
        assertThrows(AccountService.Rejected.class,()->admin.adjustPlayerBalance(session,admin.actor(session).id(),1,1,"Not a player"));
        admin.editPlayer(session,user,"Người chơi thử","forest","Set display profile");
        assertThrows(AccountService.Rejected.class,()->admin.editPlayer(session,user,"Old form","ice","Stale"));
        assertEquals("Người chơi thử",accounts.profile(player).displayName());
        assertEquals("forest",accounts.profile(player).avatar());
        admin.adjustPlayerBalance(session,id,500,120,"Demo setup");
        admin.adjustPlayerBalance(session,id,-25,-20,"Correct amounts");
        assertThrows(AccountService.Rejected.class,()->admin.adjustPlayerBalance(session,id,1,-101,"Insufficient XP"));
        assertThrows(AccountService.Rejected.class,()->admin.adjustPlayerBalance(session,id,Long.MAX_VALUE,0,"Overflow"));
        assertEquals(475,accounts.profile(player).gold());
        assertEquals(100,accounts.profile(player).xp());
        assertEquals(2,admin.player(session,id).user().level());
        assertTrue(admin.editableInventory(session,id).stream().anyMatch(i->i.code().equals("heal")));
        admin.adjustPlayerInventory(session,id,"heal",3,"Demo inventory");
        admin.adjustPlayerInventory(session,id,"heal",-1,"Correct inventory");
        assertThrows(AccountService.Rejected.class,()->admin.adjustPlayerInventory(session,id,"heal",-3,"Insufficient stock"));
        assertEquals(2,admin.player(session,id).inventory().get(0).owned());
        char[] next="changed-for-test-only".toCharArray();
        admin.resetPlayerPassword(session,id,next,"Demo password reset");
        assertThrows(AccountService.Rejected.class,()->accounts.profile(player));
        assertThrows(AccountService.Rejected.class,()->accounts.login("fixture-player",PASSWORD.clone()));
        assertEquals(475,accounts.profile(accounts.login("fixture-player",next)).gold());
        var actions=admin.logs(session,new Admin.AuditFilter("",null,null,Admin.Range.all(),0)).rows();
        assertEquals(List.of("USER_PASSWORD_RESET","USER_INVENTORY_ADJUST","USER_INVENTORY_ADJUST",
                "USER_BALANCE_ADJUST","USER_BALANCE_ADJUST","USER_PROFILE_EDIT","USER_CREATE"),
                actions.stream().map(Admin.Audit::action).toList());
        assertTrue(actions.stream().allMatch(a->a.target().equals("USER:"+id)));
        assertEquals("{\"passwordReset\":true}",actions.get(0).after());
    }

    @Test
    @EnabledIfSystemProperty(named = "minefield.adventure.editor.it", matches = "true")
    void adventureDraftEditorUsesReleaseRuntimeGrants() throws Exception {
        var profiles = Path.of(System.getProperty("minefield.bootstrap.fixture")).toRealPath();
        var runtime = new MySqlConnectionFactory(fixtureEndpoint(MySqlConfig.loadReleaseRuntime(profiles)), false);
        requireFixture(runtime, "minefield_release_app@127.0.0.1", MySqlConfig.RELEASE_INITIAL);
        runtime.verifyReleaseAccountGrants();
        AccountService.bootstrapFirstAdmin(fixtureOperator(profiles), "fixture-admin", PASSWORD.clone());
        var accounts = new AccountService(runtime);
        var session = accounts.login("fixture-admin", PASSWORD.clone());
        var admin = accounts.admin();
        var editor = admin.adventure();
        var payload = com.minefield.dao.GameDao.JSON.toJsonTree(
                new com.minefield.adventure.AdventureLevel(1, "forest", 1, 1, "Màn thử", "Fixture level", 2, 3,
                        List.of("S..", "X.."), 3, 1, 0, 0, 0,
                        java.util.Map.of(com.minefield.adventure.AdventureLevel.Goal.EXIT, 1),
                        java.util.Map.of(), java.util.Map.of(), 0, "practice", "Fixture")).getAsJsonObject();
        assertEquals("admin.level.idTaken", assertThrows(AccountService.Rejected.class,
                () -> editor.create(session, payload.toString(), false, "Duplicate Campaign ID")).getMessage());
        payload.addProperty("id", "fixture-editor");
        var draft = editor.create(session, payload.toString(), false, "Create from the tile map");
        assertTrue(draft.draft());
        payload.addProperty("world", 2);
        assertEquals("admin.level.fixedFields", assertThrows(AccountService.Rejected.class,
                () -> editor.save(session, draft, payload.toString(), false, "Reject chapter change")).getMessage());
        payload.addProperty("world", 1);
        payload.addProperty("nameEn", "Edited fixture level");
        var saved = editor.save(session, draft, payload.toString(), false, "Update draft");
        assertEquals(draft.rowId(), saved.rowId());
        assertEquals(List.of("S..", "X.."), saved.level().tiles());
        assertTrue(editor.validate(session, saved, () -> false, phase -> {}).publishable());
        var checked = editor.catalog(session).versions().stream()
                .filter(v -> v.rowId() == saved.rowId()).findFirst().orElseThrow();
        editor.publish(session, checked, "Publish validated layout");
        var catalog = editor.catalog(session);
        assertEquals(30, catalog.versions().stream().filter(v -> v.active() && !v.independent()).count());
        assertTrue(catalog.versions().stream().anyMatch(v -> v.rowId() == saved.rowId() && v.active() && v.independent()));
        var log = admin.logs(session, new Admin.AuditFilter("fixture-editor", null, null, Admin.Range.all(), 0)).rows();
        assertEquals(List.of("LEVEL_PUBLISH", "LEVEL_VALIDATE", "LEVEL_DRAFT", "LEVEL_CREATE"),
                log.stream().map(Admin.Audit::action).toList());
    }

    @Test void verifiesReadOnlyGrantPolicyOnEquivalentReleaseFixture() throws Exception {
        var profiles = Path.of(System.getProperty("minefield.bootstrap.fixture")).toRealPath();
        var runtime = new MySqlConnectionFactory(fixtureEndpoint(MySqlConfig.loadReleaseRuntime(profiles)), false);
        var recovery = MySqlConnectionFactory.recovery(fixtureEndpoint(MySqlConfig.loadReleaseRecovery(profiles)),
                MySqlConfig.RELEASE_CANDIDATE);
        requireFixture(runtime, "minefield_release_app@127.0.0.1", MySqlConfig.RELEASE_INITIAL);
        requireFixture(recovery, "minefield_release_recover@127.0.0.1", MySqlConfig.RELEASE_CANDIDATE);
        assertGrantCount(runtime, 54);
        assertGrantCount(recovery, 29);
        runtime.verifyReleaseAccountGrants();
        recovery.verifyReleaseAccountGrants();
    }

    @Test void verifiesTlsIdentityAndRejectsAnUntrustedCertificate() throws Exception {
        var profiles = Path.of(System.getProperty("minefield.bootstrap.fixture")).toRealPath();
        var untrusted = profiles.resolve("untrusted");
        for (var home : List.of(profiles, untrusted)) {
            var runtime = fixtureEndpoint(MySqlConfig.loadReleaseRuntime(home));
            var recovery = fixtureEndpoint(MySqlConfig.loadReleaseRecovery(home));
            assertEquals("VERIFY_IDENTITY", runtime.tls);
            assertEquals("VERIFY_IDENTITY", recovery.tls);
            for (var factory : List.of(new MySqlConnectionFactory(runtime, false),
                    MySqlConnectionFactory.recovery(recovery, MySqlConfig.RELEASE_CANDIDATE))) {
                if (home.equals(untrusted)) {
                    var error = assertThrows(SQLException.class, factory::open);
                    assertTrue(error.getSQLState().startsWith("08"), error.getMessage());
                } else {
                    try (var connection = factory.open(); var query = connection.createStatement();
                            var row = query.executeQuery("SHOW SESSION STATUS LIKE 'Ssl_cipher'")) {
                        assertTrue(row.next());
                        assertFalse(row.getString(2).isBlank());
                    }
                }
            }
        }
    }

    @Test void effectiveSqlRightsMatchRuntimeAndRecoveryBoundaries() throws Exception {
        var profiles = Path.of(System.getProperty("minefield.bootstrap.fixture")).toRealPath();
        var runtime = fixtureEndpoint(MySqlConfig.loadReleaseRuntime(profiles));
        var recoveryConfig = fixtureEndpoint(MySqlConfig.loadReleaseRecovery(profiles));
        var app = new MySqlConnectionFactory(runtime, false);
        var candidate = MySqlConnectionFactory.recovery(runtime, MySqlConfig.RELEASE_CANDIDATE);
        var recovery = MySqlConnectionFactory.recovery(recoveryConfig, MySqlConfig.RELEASE_CANDIDATE);
        for (var factory : List.of(app, candidate)) {
            requireFixture(factory, "minefield_release_app@127.0.0.1", factory.schema());
            try (var c = factory.open(); var s = c.createStatement()) {
                c.setAutoCommit(false);
                String username = "procedure-" + java.util.UUID.randomUUID().toString().substring(0, 8);
                try {
                    try (var call = c.prepareStatement("CALL minefield_adventure_deploy.register_release_player(?, ?, ?)")) {
                        call.setString(1, factory.schema());
                        call.setString(2, username);
                        call.setString(3, "isolated-fixture-digest");
                        try (var row = call.executeQuery()) { assertTrue(row.next()); }
                    }
                    try (var query = c.prepareStatement("SELECT role, locked FROM users WHERE username=?")) {
                        query.setString(1, username);
                        try (var row = query.executeQuery()) {
                            assertTrue(row.next());
                            assertEquals("PLAYER", row.getString(1));
                            assertFalse(row.getBoolean(2));
                        }
                    }
                    try (var update = c.prepareStatement("UPDATE users SET locked=1, password_hash=? WHERE username=?")) {
                        update.setString(1, "isolated-fixture-new-digest");
                        update.setString(2, username);
                        assertEquals(1, update.executeUpdate());
                    }
                    assertEquals("45000", assertThrows(SQLException.class,
                            () -> s.execute("CALL minefield_adventure_deploy.register_release_player('invalid_catalog', 'unused', 'fixture')"))
                            .getSQLState());
                    assertDenied(s, "INSERT INTO users(username,password_hash,role) VALUES('unused','fixture','PLAYER')", 1142);
                    assertDenied(s, "UPDATE users SET role=role WHERE id=-1", 1143);
                } finally { c.rollback(); }
            }
        }
        requireFixture(recovery, "minefield_release_recover@127.0.0.1", MySqlConfig.RELEASE_CANDIDATE);
        try (var c = recovery.open(); var s = c.createStatement()) {
            s.execute("LOCK TABLES users READ");
            try (var row = s.executeQuery("SELECT COUNT(*) FROM users")) { assertTrue(row.next()); }
            finally { s.execute("UNLOCK TABLES"); }
            c.setAutoCommit(false);
            try {
                assertEquals(1, s.executeUpdate("INSERT INTO users(username,password_hash,role) VALUES('archive-probe','fixture','PLAYER')"));
                assertDenied(s, "SELECT id FROM minefield_adventure.users", 1142);
                assertDenied(s, "UPDATE users SET role=role WHERE id=-1", 1142);
                assertDenied(s, "CALL minefield_adventure_deploy.register_release_player('minefield_adventure', 'unused', 'fixture')", 1370);
            } finally { c.rollback(); }
        }
    }

    @Test void onlyOperatorBootstrapsAndBothJvmsCreateOneCompleteAdmin() throws Exception {
        var profiles = Path.of(System.getProperty("minefield.bootstrap.fixture")).toRealPath();
        var operator = fixtureOperator(profiles);
        var runtime = fixtureEndpoint(MySqlConfig.loadReleaseRuntime(profiles));
        var recoveryConfig = fixtureEndpoint(MySqlConfig.loadReleaseRecovery(profiles));
        var app = new MySqlConnectionFactory(runtime, false);
        var candidate = MySqlConnectionFactory.recovery(runtime, MySqlConfig.RELEASE_CANDIDATE);
        var recovery = MySqlConnectionFactory.recovery(recoveryConfig, MySqlConfig.RELEASE_CANDIDATE);
        requireFixture(operator, "minefield_dev@127.0.0.1", MySqlConfig.RELEASE_INITIAL);
        requireFixture(app, "minefield_release_app@127.0.0.1", MySqlConfig.RELEASE_INITIAL);
        requireFixture(candidate, "minefield_release_app@127.0.0.1", MySqlConfig.RELEASE_CANDIDATE);
        requireFixture(recovery, "minefield_release_recover@127.0.0.1", MySqlConfig.RELEASE_CANDIDATE);
        app.verifyReleaseAccountGrants();
        recovery.verifyReleaseAccountGrants();
        var accounts = new AccountService(app);
        assertTrue(accounts.needsAdmin());
        assertEquals("err.bootstrapOperator", assertThrows(AccountService.Rejected.class,
                () -> accounts.create("public-admin", PASSWORD, true)).getMessage());
        for (var limited : List.of(app, candidate, recovery))
            assertEquals("err.bootstrapOperator", assertThrows(AccountService.Rejected.class,
                    () -> AccountService.bootstrapFirstAdmin(limited, "untrusted-admin", PASSWORD)).getMessage());

        var children = new ArrayList<Process>();
        try {
            for (String name : List.of("operator-a", "operator-b")) {
                var java = Path.of(System.getProperty("java.home"), "bin", "java");
                var classpath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
                children.add(new ProcessBuilder(java.toString(), "-cp", classpath, BootstrapWorker.class.getName(),
                        profiles.toString(), work.toString(), name).redirectErrorStream(true)
                        .redirectOutput(work.resolve(name + ".log").toFile()).start());
            }
            awaitChildren();
            Files.createFile(work.resolve("start"));
            for (var child : children) {
                assertTrue(child.waitFor(25, TimeUnit.SECONDS));
                assertEquals(0, child.exitValue());
            }
        } finally {
            for (var child : children) if (child.isAlive()) child.destroyForcibly();
        }
        var first = Files.readString(work.resolve("operator-a.log")).strip();
        var second = Files.readString(work.resolve("operator-b.log")).strip();
        assertEquals(Set.of("created", "err.bootstrap"), Set.of(first, second));
        assertEquals(1, scalar(operator, "SELECT COUNT(*) FROM users WHERE role='ADMIN'"));
        assertEquals(1, scalar(operator, """
                SELECT COUNT(*) FROM users u JOIN user_profiles p ON p.user_id=u.id
                JOIN user_settings s ON s.user_id=u.id
                WHERE u.role='ADMIN' AND u.password_hash LIKE 'v1:600000:%'
                """));
        var admin = accounts.login(first.equals("created") ? "operator-a" : "operator-b", PASSWORD);
        assertEquals("ADMIN", accounts.profile(admin).role());
        assertEquals("err.bootstrap", assertThrows(AccountService.Rejected.class,
                () -> AccountService.bootstrapFirstAdmin(operator, "late-admin", PASSWORD)).getMessage());

        app.verifyReleaseAccountGrants();
        candidate.verifyReleaseAccountGrants();
        // MySqlReleaseSwingIT checks registration on the candidate after the restore.
        accounts.registerPlayer("release-player", PASSWORD);
        var player = accounts.login("release-player", PASSWORD);
        assertEquals("PLAYER", accounts.profile(player).role());
        assertThrows(AccountService.Rejected.class, () -> accounts.admin().actor(player));
        assertThrows(AccountService.Rejected.class, () -> accounts.admin().actor(null));
        char[] replacement = "replacement-test-2026".toCharArray();
        accounts.changePassword(player, PASSWORD, replacement);
        assertEquals("PLAYER", accounts.profile(accounts.login("release-player", replacement)).role());
        long user = scalar(operator, "SELECT id FROM users WHERE username='release-player'");
        accounts.admin().setLocked(admin, user, true, "Isolated bootstrap integration test");
        assertThrows(AccountService.Rejected.class,
                () -> accounts.login("release-player", "replacement-test-2026".toCharArray()));
    }

    static MySqlConnectionFactory fixtureOperator(Path profiles) throws Exception {
        var properties = new java.util.Properties();
        try (var reader = Files.newBufferedReader(profiles.resolve("operator.properties"))) {
            properties.load(reader);
        }
        var config = fixtureEndpoint(MySqlConfig.from(properties));
        if (!config.schema.equals(MySqlConfig.RELEASE_INITIAL) || !config.user.equals("minefield_dev"))
            throw new IllegalArgumentException("Expected the isolated bootstrap operator fixture");
        return new MySqlConnectionFactory(config, false);
    }

    private static MySqlConfig fixtureEndpoint(MySqlConfig config) {
        if (config.port != FIXTURE_PORT || !config.host.equals("127.0.0.1"))
            throw new IllegalArgumentException("Expected MySQL fixture at 127.0.0.1:33531");
        return config;
    }

    private void awaitChildren() throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        while (!Files.exists(work.resolve("operator-a.ready")) || !Files.exists(work.resolve("operator-b.ready"))) {
            if (System.nanoTime() >= deadline) fail("Bootstrap JVMs did not reach the barrier");
            Thread.sleep(25);
        }
    }

    private static long scalar(MySqlConnectionFactory factory, String query) throws SQLException {
        try (var c = factory.open(); var statement = c.createStatement(); var row = statement.executeQuery(query)) {
            assertTrue(row.next());
            return row.getLong(1);
        }
    }

    private static void requireFixture(MySqlConnectionFactory factory, String user, String catalog) throws SQLException {
        try (var c = factory.open(); var s = c.createStatement();
                var row = s.executeQuery("SELECT @@port, CURRENT_USER(), DATABASE()")) {
            assertTrue(row.next());
            assertEquals(FIXTURE_PORT, row.getInt(1));
            assertEquals(user, row.getString(2));
            assertEquals(catalog, row.getString(3));
        }
    }

    private static void assertGrantCount(MySqlConnectionFactory factory, int expected) throws SQLException {
        try (var c = factory.open(); var query = c.createStatement(); ResultSet rows = query.executeQuery("SHOW GRANTS")) {
            int count = 0;
            while (rows.next()) count++;
            assertEquals(expected, count);
        }
    }

    private static void assertDenied(Statement query, String sql, int code) {
        var error = assertThrows(SQLException.class, () -> query.execute(sql));
        assertEquals("42000", error.getSQLState());
        assertEquals(code, error.getErrorCode());
    }


    public static final class BootstrapWorker {
        public static void main(String[] args) throws Exception {
            var profiles = Path.of(args[0]);
            var shared = Path.of(args[1]);
            String login = args[2];
            var factory = fixtureOperator(profiles);
            requireFixture(factory, "minefield_dev@127.0.0.1", MySqlConfig.RELEASE_INITIAL);
            Files.createFile(shared.resolve(login + ".ready"));
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
            while (!Files.exists(shared.resolve("start"))) {
                if (System.nanoTime() >= deadline) throw new IllegalStateException("Bootstrap barrier timed out");
                Thread.sleep(25);
            }
            try {
                AccountService.bootstrapFirstAdmin(factory, login, PASSWORD);
                System.out.println("created");
            } catch (AccountService.Rejected denied) {
                System.out.println(denied.getMessage());
            }
        }
    }
}
