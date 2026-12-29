package carrental;

import carrental.api.ApiApplication;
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
import java.util.Arrays;

/** Starts the web API when the first argument is "web", and the console menu otherwise. */
public class Main {
    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("web")) {
            ApiApplication.main(Arrays.copyOfRange(args, 1, args.length));
        } else {
            runConsole(args);
        }
    }

    private static void runConsole(String[] args) {
        String file = args.length > 0 ? args[0] : "car-rental.db";
        try (Database database = new Database(file)) {
            CarRepository cars = new JdbcCarRepository(database.connection());
            RentalRepository rentals = new JdbcRentalRepository(database.connection());

            Clock clock = Clock.systemDefaultZone();
            CarService carService = new CarService(cars, rentals, database, clock);
            RentalService rentalService = new RentalService(cars, new JdbcCustomerRepository(database.connection()),
                    rentals, database, clock);
            new ConsoleUi(System.in, System.out, carService, rentalService).run();
        } catch (DataAccessException e) {
            System.err.println("Database error: " + e.getMessage());
            System.exit(1);
        }
    }
}
