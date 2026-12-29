package carrental.repository;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.function.Supplier;
import org.sqlite.SQLiteConfig;

/** Owns one SQLite connection, used by one thread at a time: sets up the tables and runs transactions. */
public class Database implements TransactionRunner, AutoCloseable {
    private static final String[] VERSION_1 = {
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

    /** Advance bookings and cancellation: a car may have several open rentals, as long as their dates do not overlap. */
    private static final String[] VERSION_2 = {
        "DROP INDEX one_active_rental_per_car",
        "ALTER TABLE rentals ADD COLUMN cancelled_on TEXT",
        """
        CREATE TRIGGER no_overlapping_rentals BEFORE INSERT ON rentals
        WHEN EXISTS (
            SELECT 1 FROM rentals
            WHERE car_id = NEW.car_id AND returned_on IS NULL AND cancelled_on IS NULL
              AND start_date < NEW.due_date AND NEW.start_date < due_date
        )
        BEGIN
            SELECT RAISE(ABORT, 'overlapping rental for this car');
        END"""
    };

    /** Each entry upgrades a file by one version. Add new entries; never change a released one. */
    private static final List<String[]> UPGRADES = List.of(VERSION_1, VERSION_2);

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
            upgrade();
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

    /** Creates the tables on first run, and brings files from older releases up to date. */
    private void upgrade() {
        if (schemaVersion() == UPGRADES.size()) {
            return; // the usual case, checked first because it needs no write lock
        }
        inTransaction(() -> {
            // Read again: another connection may have just done the upgrade.
            int version = schemaVersion();
            if (version > UPGRADES.size()) {
                throw new DataAccessException("This file was made by a newer version of the program.");
            }
            try (Statement statement = connection.createStatement()) {
                for (String[] steps : UPGRADES.subList(version, UPGRADES.size())) {
                    for (String sql : steps) {
                        statement.executeUpdate(sql);
                    }
                }
                statement.executeUpdate("PRAGMA user_version = " + UPGRADES.size());
            } catch (SQLException e) {
                throw new DataAccessException(e);
            }
            return null;
        });
    }

    /** user_version is a number SQLite keeps in the file; it is 0 until we set it. */
    private int schemaVersion() {
        try (Statement statement = connection.createStatement();
             ResultSet row = statement.executeQuery("PRAGMA user_version")) {
            return row.getInt(1);
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }
}
