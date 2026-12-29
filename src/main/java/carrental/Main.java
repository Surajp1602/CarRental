package carrental;

import carrental.repository.CarRepository;
import carrental.repository.DataAccessException;
import carrental.repository.Database;
import carrental.repository.JdbcCarRepository;
import carrental.repository.JdbcCustomerRepository;
import carrental.repository.JdbcRentalRepository;
import carrental.repository.RentalRepository;
import carrental.service.CarService;
import carrental.service.RentalService;
import carrental.ui.ConsoleUi;
import java.time.Clock;

/** Creates the objects, connects them and starts the menu. */
public class Main {
    public static void main(String[] args) {
        String file = args.length > 0 ? args[0] : "car-rental.db";
        try (Database database = new Database(file)) {
            CarRepository cars = new JdbcCarRepository(database.connection());
            RentalRepository rentals = new JdbcRentalRepository(database.connection());

            CarService carService = new CarService(cars, rentals, database);
            RentalService rentalService = new RentalService(cars, new JdbcCustomerRepository(database.connection()),
                    rentals, database, Clock.systemDefaultZone());
            new ConsoleUi(System.in, System.out, carService, rentalService).run();
        } catch (DataAccessException e) {
            System.err.println("Database error: " + e.getMessage());
            System.exit(1);
        }
    }
}
