package com.minefield.service;

import java.sql.Connection;
import java.sql.SQLException;

/** Bộ kiểm thử dùng kết nối đã xác minh schema, giữ hoặc bỏ phản hồi commit ở biên JDBC. */
public final class MySqlCommitProbe implements AccountService.MySqlConnections {
    boolean armed=true;
    boolean offline;
    @FunctionalInterface interface Operation { void run() throws Exception; }
    private final AccountService.MySqlConnections factory;
    Operation beforeCommit=()->{};
    final boolean commitOnServer;
    final boolean disconnectRecovery;
    MySqlCommitProbe(AccountService.MySqlConnections factory,boolean commitOnServer, boolean disconnectRecovery) {
        this.factory=factory;
        this.commitOnServer=commitOnServer;
        this.disconnectRecovery=disconnectRecovery;
    }
    /** Dùng trong Swing IT. Chỉ rút ngắn timeout trên các socket của fixture đã kiểm danh tính. */
    public static AccountService withSocketTimeout(com.minefield.database.MySqlConnectionFactory factory) {
        return new AccountService(()->{
            var c=factory.open();
            try {
                if (!"jdbc:mysql://127.0.0.1:3306/minefield_adventure_test".equals(c.getMetaData().getURL()))
                    throw new SQLException("Unexpected test catalog");
                c.setNetworkTimeout(Runnable::run,700);
                return c;
            } catch(SQLException failure) { c.close(); throw failure; }
        },java.time.Clock.systemUTC());
    }

    public Connection open() throws SQLException {
        if (offline) throw new SQLException("Fixture offline","08006");
        Connection physical=factory.open();
        return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},(proxy,method,args)->{
            if (armed && method.getName().equals("commit") && !physical.isReadOnly()) {
                armed=false;
                beforeCommit.run();
                if (commitOnServer) physical.commit();
                physical.close();
                offline=disconnectRecovery;
                throw new SQLException("Simulated lost commit reply","08S01");
            }
            try { return method.invoke(physical,args); }
            catch (java.lang.reflect.InvocationTargetException e) { throw e.getCause(); }
        });
    }
}
