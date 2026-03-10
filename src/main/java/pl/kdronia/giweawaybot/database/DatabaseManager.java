package pl.kdronia.giweawaybot.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseManager {

    private static final Logger LOGGER = LoggerFactory.getLogger(DatabaseManager.class);
    private static DatabaseManager instance;
    private final HikariDataSource dataSource;

    private DatabaseManager(String jdbcUrl, String user, String password) {
        HikariConfig config = new HikariConfig();

        config.setJdbcUrl(jdbcUrl);
        config.setUsername(user);
        config.setPassword(password);
        config.setDriverClassName("org.postgresql.Driver");

        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(30_000);
        config.setIdleTimeout(600_000);
        config.setMaxLifetime(1_800_000);
        config.setPoolName("GiveawayBotPool");

        config.setKeepaliveTime(60_000);
        config.setConnectionTestQuery("SELECT 1");

        this.dataSource = new HikariDataSource(config);
        LOGGER.info("HikariCP pool initialized successfully");
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            throw new IllegalStateException("DatabaseManager not initialized! Call init() first.");
        }
        return instance;
    }

    public static synchronized void init(String jdbcUrl, String user, String password) {
        if (instance != null) {
            LOGGER.warn("DatabaseManager already initialized, skipping");
            return;
        }
        instance = new DatabaseManager(jdbcUrl, user, password);
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            LOGGER.info("HikariCP pool closed");
        }
    }
}