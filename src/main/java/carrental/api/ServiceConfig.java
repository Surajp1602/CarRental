package carrental.api;

import carrental.repository.CarRepository;
import carrental.repository.CustomerRepository;
import carrental.repository.Database;
import carrental.repository.JdbcCarRepository;
import carrental.repository.JdbcCustomerRepository;
import carrental.repository.JdbcRentalRepository;
import carrental.repository.RentalRepository;
import carrental.repository.TransactionRunner;
import carrental.service.CarService;
import carrental.service.RentalService;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.annotation.RequestScope;

/**
 * Connects the existing classes for the web. A SQLite connection holds one transaction at a time, so
 * requests cannot share one: every HTTP request gets its own Database, which Spring closes afterwards.
 * The services are shared, and reach the current request's repositories through Spring's proxies.
 */
@Configuration
public class ServiceConfig {
    private final String file;

    public ServiceConfig(@Value("${carrental.database}") String file) {
        this.file = file;
        new Database(file).close(); // creates the tables now, and stops the start-up if the file is unusable
    }

    @Bean
    @RequestScope
    public Database database() {
        return new Database(file);
    }

    @Bean
    @RequestScope
    public CarRepository carRepository(Database database) {
        return new JdbcCarRepository(database.connection());
    }

    @Bean
    @RequestScope
    public CustomerRepository customerRepository(Database database) {
        return new JdbcCustomerRepository(database.connection());
    }

    @Bean
    @RequestScope
    public RentalRepository rentalRepository(Database database) {
        return new JdbcRentalRepository(database.connection());
    }

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public CarService carService(CarRepository cars, RentalRepository rentals, TransactionRunner transactions,
                                 Clock clock) {
        return new CarService(cars, rentals, transactions, clock);
    }

    @Bean
    public RentalService rentalService(CarRepository cars, CustomerRepository customers, RentalRepository rentals,
                                       TransactionRunner transactions, Clock clock) {
        return new RentalService(cars, customers, rentals, transactions, clock);
    }
}
