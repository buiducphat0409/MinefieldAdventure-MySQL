package com.minefield.service;

import static org.junit.jupiter.api.Assertions.*;
import com.minefield.database.Database;
import com.minefield.security.Passwords;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AccountServiceTest {
    @Test void soundPreferencesAreClampedAndSurviveIndependentProfileUpdates() throws Exception {
        var first = com.minefield.audio.AudioSettings.decode("1,0,-4,110,70");
        assertEquals(new com.minefield.audio.AudioSettings(true, false, 0, 100, 70), first);
        accounts.create("SoundOwner", password, false);
        accounts.create("SecondOwner", password, false);
        var signed = accounts.login("SoundOwner", password);
        accounts.audio(signed, first);
        accounts.motion(signed, AccountService.Motion.REDUCED);
        accounts.lightMode(signed, true);
        accounts.logout(signed);
        var reopened = new AccountService(db);
        var owner = reopened.login("SoundOwner", password);
        assertEquals(first, reopened.audio(owner));
        assertEquals(AccountService.Motion.REDUCED, reopened.motion(owner));
        assertTrue(reopened.lightMode(owner));
        assertEquals(com.minefield.audio.AudioSettings.DEFAULT, reopened.audio(reopened.login("SecondOwner", password)));
        assertThrows(AccountService.Rejected.class, () -> accounts.audio(signed, first));
    }

    @TempDir Path temp;
    Database db;
    AccountService accounts;
    char[] password = "a valid sample passphrase".toCharArray();

    @BeforeEach void setup() throws Exception {
        db = new Database(temp.resolve("accounts.db"));
        db.initialize();
        accounts = new AccountService(db);
    }

    @Test void publicRegistrationCannotSetTheAdminRole() throws Exception {
        assertTrue(accounts.needsAdmin());
        assertEquals("err.bootstrapOperator", assertThrows(AccountService.Rejected.class,
                () -> accounts.create("fake-admin", password, true)).getMessage());
        accounts.registerPlayer("Explorer", password);
        var player = accounts.login("Explorer", password);
        assertEquals("PLAYER", accounts.profile(player).role());
        assertThrows(AccountService.Rejected.class, () -> accounts.admin().actor(player));
        assertThrows(AccountService.Rejected.class, () -> accounts.admin().actor(null));
        assertTrue(accounts.needsAdmin());
        AccountFixtures.admin(db, "Operator", password);
        assertFalse(accounts.needsAdmin());
        assertEquals("ADMIN", accounts.profile(accounts.login("Operator", password)).role());
    }

    @Test void accountCredentialsAndAvatarSurviveRestart() throws Exception {
        accounts.create("River", password, false);
        assertThrows(AccountService.Rejected.class, () -> accounts.create("river", password, false));
        assertThrows(AccountService.Rejected.class, () -> accounts.login("river", "incorrect".toCharArray()));
        var session = accounts.login("RIVER", password);
        var reopened = new AccountService(db);
        var secondSession = reopened.login("river", password);
        accounts.update(session, "Người dò mìn", "forest");
        var replacement = "another correct passphrase".toCharArray();
        assertEquals("err.login", assertThrows(AccountService.Rejected.class,
                () -> accounts.changePassword(session, "bad-current".toCharArray(), replacement)).getMessage());
        assertEquals("forest", reopened.profile(secondSession).avatar());
        accounts.changePassword(session, password, replacement);
        assertThrows(AccountService.Rejected.class, () -> accounts.profile(session));
        assertThrows(AccountService.Rejected.class, () -> reopened.update(secondSession, "Old session", "ice"));
        assertThrows(AccountService.Rejected.class, () -> reopened.login("River", password));
        var profile = reopened.profile(reopened.login("river", replacement));
        assertEquals("Người dò mìn", profile.displayName());
        assertEquals("forest", profile.avatar());
        assertEquals(1, profile.level());
        assertEquals(0, profile.gold());
    }

    @Test void recoveryCodeRotatesAndCanOnlyBeUsedByThePlayerOnce() throws Exception {
        accounts.registerPlayer("Explorer",password);
        accounts.registerPlayer("Other",password);
        var signed=accounts.login("Explorer",password);
        assertThrows(AccountService.Rejected.class,()->accounts.issueRecoveryCode(signed,"wrong".toCharArray()));
        var oldCode=accounts.issueRecoveryCode(signed,password).toCharArray();
        var code=accounts.issueRecoveryCode(signed,password);
        var next="replacement for recovery".toCharArray();
        assertThrows(AccountService.Rejected.class,()->accounts.recoverPassword("Explorer",oldCode,next));
        assertThrows(AccountService.Rejected.class,()->accounts.recoverPassword("Other",code.toCharArray(),next));
        assertThrows(AccountService.Rejected.class,()->accounts.recoverPassword("Unknown",code.toCharArray(),next));
        try(var c=db.open();var q=c.createStatement();
                var row=q.executeQuery("SELECT options_json FROM user_settings WHERE user_id=1")) {
            assertTrue(row.next());
            assertFalse(row.getString(1).contains(code));
            assertTrue(row.getString(1).contains(Passwords.recoveryDigest(code)));
        }
        accounts.lightMode(signed,true);
        var reopened=new AccountService(db);
        reopened.recoverPassword("Explorer",code.toLowerCase(java.util.Locale.ROOT).toCharArray(),next);
        assertThrows(AccountService.Rejected.class,()->accounts.profile(signed));
        assertThrows(AccountService.Rejected.class,()->accounts.login("Explorer",password));
        assertThrows(AccountService.Rejected.class,()->accounts.recoverPassword("Explorer",code.toCharArray(),password));
        var renewed=accounts.login("Explorer",next);
        assertTrue(accounts.lightMode(renewed));
        var invalidated=accounts.issueRecoveryCode(renewed,next).toCharArray();
        accounts.changePassword(renewed,next,password);
        assertThrows(AccountService.Rejected.class,()->accounts.recoverPassword("Explorer",invalidated,next));
    }

    @Test void lockedAccountsAndForeignSessionsCannotWrite() throws Exception {
        accounts.create("pilot", password, false);
        var session = accounts.login("pilot", password);
        assertThrows(AccountService.Rejected.class, () -> new AccountService(db).profile(session));
        try (var c = db.open(); var sql = c.createStatement()) { sql.execute("UPDATE users SET locked=1"); }
        assertThrows(AccountService.Rejected.class, () -> accounts.login("pilot", password));
        assertThrows(AccountService.Rejected.class, () -> accounts.update(session,"Other","ice"));
        assertThrows(AccountService.Rejected.class, () -> accounts.changePassword(session,password,password));
        assertThrows(AccountService.Rejected.class, () -> accounts.profile(null));
    }

    @Test void digestsUseDifferentSaltsAndValidateInputs() throws Exception {
        String one = Passwords.encode(password);
        String two = Passwords.encode(password);
        assertNotEquals(one, two);
        assertTrue(Passwords.matches(password, one));
        assertFalse(Passwords.matches(password, "corrupt"));
        assertThrows(AccountService.Rejected.class, () -> accounts.create("ab", password, false));
        assertThrows(AccountService.Rejected.class, () -> accounts.create("abc", new char[2], false));
    }

    @Test void appearancePreservesOtherOptionsAndRequiresAnActiveSession() throws Exception {
        accounts.create("Ranger", password, false);
        var owner = accounts.login("Ranger", password);
        assertFalse(accounts.lightMode(owner));
        try (var c = db.open(); var sql = c.createStatement()) {
            sql.executeUpdate("INSERT INTO user_settings(user_id,options_json) VALUES(1,'{\"zoom\":40}')");
        }
        accounts.lightMode(owner, true);
        try (var c = db.open(); var sql = c.createStatement();
                var row = sql.executeQuery("SELECT json_extract(options_json,'$.zoom') FROM user_settings")) {
            assertTrue(row.next());
            assertEquals(40, row.getInt(1));
        }
        assertThrows(AccountService.Rejected.class, () -> new AccountService(db).lightMode(owner, false));
        accounts.logout(owner);
        assertThrows(AccountService.Rejected.class, () -> accounts.lightMode(owner, false));
        var reopened = new AccountService(db);
        assertTrue(reopened.lightMode(reopened.login("Ranger", password)));
    }

    @Test void motionPersistsIndependentlyOfAppearanceAndOtherAccounts() throws Exception {
        accounts.create("River", password, false);
        accounts.create("Trail", password, false);
        var player = accounts.login("River", password);
        var other = accounts.login("Trail", password);
        assertEquals(AccountService.Motion.FULL, accounts.motion(player));
        accounts.lightMode(player, true);
        accounts.motion(player, AccountService.Motion.REDUCED);
        assertTrue(accounts.lightMode(player));
        assertEquals(AccountService.Motion.FULL, accounts.motion(other));
        accounts.logout(player);
        assertThrows(AccountService.Rejected.class, () -> accounts.motion(player, AccountService.Motion.OFF));
        var reopened = new AccountService(db);
        var signed = reopened.login("River", password);
        assertEquals(AccountService.Motion.REDUCED, reopened.motion(signed));
        reopened.motion(signed, AccountService.Motion.OFF);
        reopened.lightMode(signed, false);
        assertEquals(AccountService.Motion.OFF, reopened.motion(signed));
    }
}
