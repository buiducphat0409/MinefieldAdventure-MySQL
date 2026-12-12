package com.minefield.service;

import com.minefield.dao.AccountDao;
import com.minefield.database.Database;
import com.minefield.security.Passwords;

/** Dựng Admin cho fixture SQLite. Lớp này không nằm trong artifact. */
public final class AccountFixtures {
    private AccountFixtures() {}

    public static void admin(Database database, String username, char[] password) throws Exception {
        try (var connection = database.open()) {
            connection.setAutoCommit(false);
            new AccountDao().create(connection, username, Passwords.encode(password), "ADMIN");
            connection.commit();
        }
    }
}
