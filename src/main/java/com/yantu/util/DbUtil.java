package com.yantu.util;

import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;

public final class DbUtil {
    private static volatile HikariDataSource dataSource;

    private DbUtil() {
    }

    public static void initialize(HikariDataSource hikariDataSource) {
        if (hikariDataSource == null) {
            throw new IllegalArgumentException("dataSource must not be null");
        }
        dataSource = hikariDataSource;
    }

    public static DataSource getDataSource() {
        HikariDataSource current = dataSource;
        if (current == null) {
            throw new IllegalStateException("DataSource has not been initialized");
        }
        return current;
    }

    public static Connection getConnection() throws SQLException {
        return getDataSource().getConnection();
    }

    public static void shutdown() {
        HikariDataSource current = dataSource;
        if (current != null) {
            current.close();
            dataSource = null;
        }
    }
}
