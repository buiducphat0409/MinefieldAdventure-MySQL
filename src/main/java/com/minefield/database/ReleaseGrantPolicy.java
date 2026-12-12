package com.minefield.database;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Đối chiếu quyền trực tiếp của chính kết nối SQL với danh mục triển khai 11A.6. */
final class ReleaseGrantPolicy {
    private static final Pattern GRANT = Pattern.compile("GRANT (.+?) ON (.+?) TO (.+)");
    private static final Pattern COLUMN_PERMISSION = Pattern.compile("([A-Z ]+) \\(([a-z_]+(?:\\s*,\\s*[a-z_]+)*)\\)");
    private static final String RESOURCE = "/database/mysql/release-grants.txt";
    private static final Map<String, Map<String, Set<String>>> EXPECTED = load();

    private ReleaseGrantPolicy() {}

    static boolean matches(String profile, String identity, String activeRoles, List<String> grantRows) {
        var expected = EXPECTED.get(profile);
        if (expected == null || !"NONE".equals(activeRoles)) return false;
        var observed = new HashMap<String, Set<String>>();
        for (String row : grantRows) {
            var grant = GRANT.matcher(row.replace("`", ""));
            if (!grant.matches() || !identity.equals(grant.group(3).replace("'", ""))) return false;
            try {
                if (observed.putIfAbsent(grant.group(2), permissions(grant.group(1))) != null) return false;
            } catch (IllegalArgumentException malformed) {
                return false;
            }
        }
        return expected.equals(observed);
    }

    private static Set<String> permissions(String list) {
        var permissions = new HashSet<String>();
        for (String token : list.split(",\\s*(?![^()]*\\))", -1)) {
            var columns = COLUMN_PERMISSION.matcher(token);
            if (columns.matches()) {
                var names = columns.group(2).split("\\s*,\\s*");
                Arrays.sort(names);
                if (Set.of(names).size() != names.length) throw new IllegalArgumentException();
                token = columns.group(1) + " (" + String.join(",", names) + ")";
            } else if (!token.matches("[A-Z ]+")) {
                throw new IllegalArgumentException();
            }
            if (!permissions.add(token)) throw new IllegalArgumentException();
        }
        return permissions;
    }

    private static Map<String, Map<String, Set<String>>> load() {
        var stream = ReleaseGrantPolicy.class.getResourceAsStream(RESOURCE);
        if (stream == null) throw new IllegalStateException("Missing release SQL grant policy");
        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            var result = new HashMap<String, Map<String, Set<String>>>();
            for (String line; (line = reader.readLine()) != null;) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] parts = line.split("\\|", -1);
                if (parts.length != 3 || result.computeIfAbsent(parts[0], ignored -> new HashMap<>())
                        .putIfAbsent(parts[1], permissions(parts[2])) != null)
                    throw new IllegalStateException("Invalid release SQL grant policy");
            }
            return result;
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot read release SQL grant policy", failure);
        }
    }
}
