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
import java.util.Optional;

public class JdbcRentalRepository implements RentalRepository {
    private static final String SELECT = """
            SELECT r.id, r.daily_rate_cents, r.start_date, r.due_date, r.returned_on, r.late_fee_cents,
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
                return new Rental(keys.getLong(1), car, customer, car.dailyRate(), startDate, dueDate, null, null);
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    @Override
    public void update(Rental rental) {
        String sql = "UPDATE rentals SET returned_on = ?, late_fee_cents = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, rental.returnedOn().toString());
            statement.setLong(2, Money.toCents(rental.lateFee()));
            statement.setLong(3, rental.id());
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
    public List<Rental> findActive() {
        try (PreparedStatement statement =
                     connection.prepareStatement(SELECT + "WHERE r.returned_on IS NULL ORDER BY r.id")) {
            return readAll(statement);
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    @Override
    public Optional<Rental> findActiveByCarId(String carId) {
        try (PreparedStatement statement =
                     connection.prepareStatement(SELECT + "WHERE r.returned_on IS NULL AND r.car_id = ?")) {
            statement.setString(1, carId);
            return readAll(statement).stream().findFirst();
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
        String returnedOn = row.getString("returned_on");
        return new Rental(row.getLong("id"), car, customer, Money.fromCents(row.getLong("daily_rate_cents")),
                LocalDate.parse(row.getString("start_date")), LocalDate.parse(row.getString("due_date")),
                returnedOn == null ? null : LocalDate.parse(returnedOn),
                returnedOn == null ? null : Money.fromCents(row.getLong("late_fee_cents")));
    }
}
