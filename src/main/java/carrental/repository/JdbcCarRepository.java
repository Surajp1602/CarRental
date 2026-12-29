package carrental.repository;

import carrental.model.Car;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcCarRepository implements CarRepository {
    private final Connection connection;

    public JdbcCarRepository(Connection connection) {
        this.connection = connection;
    }

    @Override
    public void add(Car car) {
        String sql = "INSERT INTO cars (id, brand, model, daily_rate_cents) VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, car.id());
            statement.setString(2, car.brand());
            statement.setString(3, car.model());
            statement.setLong(4, Money.toCents(car.dailyRate()));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    @Override
    public List<Car> findAll() {
        String sql = "SELECT id, brand, model, daily_rate_cents FROM cars ORDER BY id";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            List<Car> cars = new ArrayList<>();
            while (rows.next()) {
                cars.add(toCar(rows));
            }
            return cars;
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    @Override
    public Optional<Car> findById(String id) {
        String sql = "SELECT id, brand, model, daily_rate_cents FROM cars WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(toCar(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    private static Car toCar(ResultSet row) throws SQLException {
        return new Car(row.getString("id"), row.getString("brand"), row.getString("model"),
                Money.fromCents(row.getLong("daily_rate_cents")));
    }
}
