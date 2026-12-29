package carrental.repository;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.function.Supplier;
import org.sqlite.SQLiteConfig;

/** Owns the single SQLite connection: creates the tables on first run and runs transactions. */
public class Database implements TransactionRunner, AutoCloseable {
    private static final String[] SCHEMA = {
        """
        CREATE TABLE cars (
            id               TEXT PRIMARY KEY,
            brand            TEXT NOT NULL,
            model            TEXT NOT NULL,
            daily_rate_cents INTEGER NOT NULL CHECK (daily_rate_cents > 0),
            removed          INTEGER NOT NULL DEFAULT 0
        )""",
        """
        CREATE TABLE customers (
            id    INTEGER PRIMARY KEY,
            name  TEXT NOT NULL,
            phone TEXT NOT NULL UNIQUE
        )""",
        """
        CREATE TABLE rentals (
            id               INTEGER PRIMARY KEY,
            car_id           TEXT NOT NULL REFERENCES cars (id),
            customer_id      INTEGER NOT NULL REFERENCES customers (id),
            daily_rate_cents INTEGER NOT NULL CHECK (daily_rate_cents > 0),
            start_date       TEXT NOT NULL,
            due_date         TEXT NOT NULL,
            returned_on      TEXT,
            late_fee_cents   INTEGER
        )""",
        // Only unreturned rentals are in this index, so a car can have many past rentals but one active one.
        "CREATE UNIQUE INDEX one_active_rental_per_car ON rentals (car_id) WHERE returned_on IS NULL",
        """
        INSERT INTO cars (id, brand, model, daily_rate_cents) VALUES
            ('C001', 'Toyota', 'Camry', 6000),
            ('C002', 'Honda', 'Accord', 7000),
            ('C003', 'Mahindra', 'Thar', 15000)"""
    };

    private final Connection connection;

    public Database(String file) {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true); // SQLite leaves foreign keys off by default
        config.setBusyTimeout(5000);
        // Take the write lock when a transaction starts, so nothing can change between its checks and its writes.
        config.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);
        try {
            connection = config.createConnection("jdbc:sqlite:" + file);
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
        try {
            createTablesOnFirstRun();
        } catch (RuntimeException e) {
            close();
            throw e;
        }
    }

    public Connection connection() {
        return connection;
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        try {
            connection.setAutoCommit(false);
            boolean committed = false;
            try {
                T result = work.get();
                connection.commit();
                committed = true;
                return result;
            } finally {
                if (!committed) {
                    connection.rollback();
                }
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    /** user_version is a number SQLite keeps in the file; it is 0 until we set it. */
    private void createTablesOnFirstRun() {
        inTransaction(() -> {
            try (Statement statement = connection.createStatement()) {
                int version;
                try (ResultSet row = statement.executeQuery("PRAGMA user_version")) {
                    version = row.getInt(1);
                }
                if (version == 0) {
                    for (String sql : SCHEMA) {
                        statement.executeUpdate(sql);
                    }
                    statement.executeUpdate("PRAGMA user_version = 1");
                }
                return null;
            } catch (SQLException e) {
                throw new DataAccessException(e);
            }
        });
    }
}
