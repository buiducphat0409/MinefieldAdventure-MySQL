package com.minefield.database;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ReleaseGrantPolicyTest {
    static final String RUNTIME = "minefield_release_app@127.0.0.1";
    static final String RECOVERY = "minefield_release_recover@127.0.0.1";
    private static final Pattern SQL_GRANT = Pattern.compile("(?ms)^GRANT\\s+(.+?)\\s+ON\\s+(.+?)\\s+TO\\s+([^;]+);");
    @TempDir Path work;

    @Test void acceptsBothPoliciesFromTheDeploymentScripts() throws Exception {
        var runtime = grants(RUNTIME);
        var recovery = grants(RECOVERY);
        assertEquals(54, runtime.size());
        assertEquals(29, recovery.size());
        assertTrue(ReleaseGrantPolicy.matches("runtime", RUNTIME, "NONE", runtime));
        assertTrue(ReleaseGrantPolicy.matches("recovery", RECOVERY, "NONE", recovery));
        var reversed = runtime.stream().map(line -> line.replace("locked, password_hash", "password_hash, locked")).toList();
        assertTrue(ReleaseGrantPolicy.matches("runtime", RUNTIME, "NONE", reversed));
    }

    @Test void refusesMissingAndUnexpectedRightsOrRoles() throws Exception {
        for (String profile : List.of("runtime", "recovery")) {
            String identity = profile.equals("runtime") ? RUNTIME : RECOVERY;
            var valid = grants(identity);
            for (int i = 0; i < valid.size(); i++) {
                var missing = new ArrayList<>(valid);
                missing.remove(i);
                assertFalse(ReleaseGrantPolicy.matches(profile, identity, "NONE", missing));
            }
            var extra = new ArrayList<>(valid);
            extra.add("GRANT SELECT ON unrelated_schema.unrelated_table TO " + identity);
            assertFalse(ReleaseGrantPolicy.matches(profile, identity, "NONE", extra));
            var delegated = new ArrayList<>(valid);
            delegated.set(0, delegated.get(0) + " WITH GRANT OPTION");
            assertFalse(ReleaseGrantPolicy.matches(profile, identity, "NONE", delegated));
            assertFalse(ReleaseGrantPolicy.matches(profile, identity, "app_role@localhost", valid));
            assertFalse(ReleaseGrantPolicy.matches(profile, "unexpected@127.0.0.1", "NONE", valid));
        }
        var widerLock = grants(RECOVERY).stream().map(line -> line.replace("\\_", "_")).toList();
        assertFalse(ReleaseGrantPolicy.matches("recovery", RECOVERY, "NONE", widerLock));
        var widerColumns = grants(RUNTIME).stream()
                .map(line -> line.replace("(locked, password_hash)", "(locked, password_hash, role)")).toList();
        assertFalse(ReleaseGrantPolicy.matches("runtime", RUNTIME, "NONE", widerColumns));
    }

    @Test void loadingBootstrapFixtureLeavesGlobalConfigUntouched() throws Exception {
        String before = System.getProperty("minefield.mysql.config");
        Path profile = work.resolve("operator.properties");
        String config = """
                DB_HOST=127.0.0.1
                DB_PORT=%d
                DB_NAME=minefield_adventure
                DB_TEST_NAME=minefield_adventure_test
                DB_USER=minefield_dev
                DB_PASSWORD=fixture-only
                """;
        Files.writeString(profile, config.formatted(33531));
        assertTrue(AdminBootstrapIT.fixtureOperator(work).isBootstrapOperator());
        assertEquals(before, System.getProperty("minefield.mysql.config"));
        Files.writeString(profile, config.formatted(3306));
        assertThrows(IllegalArgumentException.class, () -> AdminBootstrapIT.fixtureOperator(work));
        assertEquals(before, System.getProperty("minefield.mysql.config"));
    }

    private static List<String> grants(String identity) throws Exception {
        String account = "'" + identity.replace("@", "'@'") + "'";
        var grants = new LinkedHashSet<String>();
        grants.add("GRANT USAGE ON *.* TO " + account);
        for (String name : List.of("install-11a6-release-grants.sql", "install-11a6-admin-bootstrap.sql")) {
            var statement = SQL_GRANT.matcher(Files.readString(Path.of("scripts", name)));
            while (statement.find()) {
                if (statement.group(3).contains(account))
                    grants.add(("GRANT " + statement.group(1) + " ON " + statement.group(2) + " TO " + account)
                            .replace("`", ""));
            }
        }
        return List.copyOf(grants);
    }
}
