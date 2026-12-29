package carrental.repository;

import carrental.model.Car;
import carrental.model.Customer;
import carrental.model.Rental;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class JdbcRentalRepository implements RentalRepository {
    private static final String SELECT = """
            SELECT r.id, r.daily_rate_cents, r.start_date, r.due_date, r.returned_on, r.late_fee_cents, r.cancelled_on,
                   c.id AS car_id, c.brand, c.model, c.daily_rate_cents AS car_rate_cents,
                   u.id AS customer_id, u.name, u.phone
            FROM rentals r
            JOIN cars c ON c.id = r.car_id
            JOIN customers u ON u.id = r.customer_id
            """;

    private final Connection connection;

    public JdbcRentalRepository(Connection connection) {
        this.connection = connection;
    }

    @Override
    public Rental add(Car car, Customer customer, LocalDate startDate, LocalDate dueDate) {
        String sql = """
                INSERT INTO rentals (car_id, customer_id, daily_rate_cents, start_date, due_date)
                VALUES (?, ?, ?, ?, ?)""";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, car.id());
            statement.setLong(2, customer.id());
            statement.setLong(3, Money.toCents(car.dailyRate()));
            statement.setString(4, startDate.toString());
            statement.setString(5, dueDate.toString());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return new Rental(keys.getLong(1), car, customer, car.dailyRate(), startDate, dueDate, null, null, null);
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    @Override
    public void update(Rental rental) {
        String sql = "UPDATE rentals SET returned_on = ?, late_fee_cents = ?, cancelled_on = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, toText(rental.returnedOn()));
            statement.setObject(2, rental.lateFee() == null ? null : Money.toCents(rental.lateFee()));
            statement.setString(3, toText(rental.cancelledOn()));
            statement.setLong(4, rental.id());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    @Override
    public List<Rental> findAll() {
        try (PreparedStatement statement = connection.prepareStatement(SELECT + "ORDER BY r.id")) {
            return readAll(statement);
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    @Override
    public List<Rental> findOpen() {
        try (PreparedStatement statement =
                     connection.prepareStatement(SELECT + "WHERE r.returned_on IS NULL AND r.cancelled_on IS NULL ORDER BY r.id")) {
            return readAll(statement);
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    @Override
    public List<Rental> findOpenByCarId(String carId) {
        try (PreparedStatement statement =
                     connection.prepareStatement(SELECT + "WHERE r.returned_on IS NULL AND r.cancelled_on IS NULL AND r.car_id = ? ORDER BY r.start_date")) {
            statement.setString(1, carId);
            return readAll(statement);
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    private static List<Rental> readAll(PreparedStatement statement) throws SQLException {
        try (ResultSet rows = statement.executeQuery()) {
            List<Rental> rentals = new ArrayList<>();
            while (rows.next()) {
                rentals.add(toRental(rows));
            }
            return rentals;
        }
    }

    private static Rental toRental(ResultSet row) throws SQLException {
        Car car = new Car(row.getString("car_id"), row.getString("brand"), row.getString("model"),
                Money.fromCents(row.getLong("car_rate_cents")));
        Customer customer = new Customer(row.getLong("customer_id"), row.getString("name"), row.getString("phone"));
        LocalDate returnedOn = toDate(row.getString("returned_on"));
        return new Rental(row.getLong("id"), car, customer, Money.fromCents(row.getLong("daily_rate_cents")),
                LocalDate.parse(row.getString("start_date")), LocalDate.parse(row.getString("due_date")),
                returnedOn,
                returnedOn == null ? null : Money.fromCents(row.getLong("late_fee_cents")),
                toDate(row.getString("cancelled_on")));
    }

    private static String toText(LocalDate date) {
        return date == null ? null : date.toString();
    }

    private static LocalDate toDate(String text) {
        return text == null ? null : LocalDate.parse(text);
    }
}
