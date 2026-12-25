package com.eventsphere.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Function;

// EventSphere project (TYBCA) - database helper class.
// All DAO classes call getConnection() to talk to PostgreSQL.
// A HikariCP pool is used so connections are reused instead of
// opening a new one for every query, which keeps the site fast.
public class DBUtil {
    public record DbSettings(String url, String user, String password) {}

    private static volatile HikariDataSource DATA_SOURCE;

    public static DbSettings resolveSettings(Function<String, String> env) {
        String profile = setting(env, "EVENTSPHERE_APP_PROFILE", "DEV");
        boolean isProd = "PROD".equalsIgnoreCase(profile);
        String url = setting(env, "EVENTSPHERE_DB_URL", "jdbc:postgresql://localhost:5432/eventsphere");
        String user = setting(env, "EVENTSPHERE_DB_USER", "postgres");
        String password = env.apply("EVENTSPHERE_DB_PASSWORD");
        if (password == null || password.isBlank()) {
            if (isProd) {
                throw new IllegalStateException("EVENTSPHERE_DB_PASSWORD must be configured when EVENTSPHERE_APP_PROFILE=PROD");
            }
            password = "root";
        }
        return new DbSettings(url, user, password);
    }

    private static HikariDataSource dataSource() throws SQLException {
        HikariDataSource ds = DATA_SOURCE;
        if (ds == null || ds.isClosed()) {
            synchronized (DBUtil.class) {
                ds = DATA_SOURCE;
                if (ds == null || ds.isClosed()) {
                    try {
                        DbSettings settings = resolveSettings(System::getenv);
                        HikariConfig config = new HikariConfig();
                        config.setJdbcUrl(settings.url());
                        config.setUsername(settings.user());
                        config.setPassword(settings.password());
                        config.setDriverClassName("org.postgresql.Driver");
                        config.setMaximumPoolSize(10);
                        config.setMinimumIdle(2);
                        config.setConnectionTimeout(10000);
                        config.setIdleTimeout(300000);
                        config.setMaxLifetime(900000);
                        config.setPoolName("eventsphere-pool");
                        ds = new HikariDataSource(config);
                    } catch (RuntimeException e) {
                        throw new SQLException("Could not initialize database pool", e);
                    }
                    DATA_SOURCE = ds;
                }
            }
        }
        return ds;
    }

    public static Connection getConnection() throws SQLException {
        return dataSource().getConnection();
    }

    private static String setting(Function<String, String> env, String name, String defaultValue) {
        String value = env.apply(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    public static void shutdown() {
        HikariDataSource ds = DATA_SOURCE;
        DATA_SOURCE = null;
        if (ds != null && !ds.isClosed()) {
            ds.close();
        }
    }

    public static void closeConnection(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {

            }
        }
    }
}
