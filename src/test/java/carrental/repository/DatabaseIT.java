package carrental.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carrental.model.Car;
import carrental.model.Customer;
import carrental.model.Rental;
import carrental.service.CarService;
import carrental.service.CarUnavailableException;
import carrental.service.RentalService;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Runs against a real SQLite file in a temporary folder. */
class DatabaseIT {
    private static final LocalDate TODAY = LocalDate.of(2026, 1, 10);

    @TempDir
    Path folder;

    private Database database;

    @BeforeEach
    void open() {
        database = openDatabase();
    }

    @AfterEach
    void close() {
        database.close();
    }

    @Test
    void firstRunCreatesTheThreeCars() {
        assertEquals(List.of(
                new Car("C001", "Toyota", "Camry", new BigDecimal("60.00")),
                new Car("C002", "Honda", "Accord", new BigDecimal("70.00")),
                new Car("C003", "Mahindra", "Thar", new BigDecimal("150.00"))), cars(database).findAll());
    }

    @Test
    void carsAreNotSeededAgainOnLaterRuns() throws SQLException {
        try (Statement statement = database.connection().createStatement()) {
            statement.executeUpdate("DELETE FROM cars");
        }
        reopen();
        assertTrue(cars(database).findAll().isEmpty());
    }

    @Test
    void rentalsSurviveARestart() {
        Rental rental = service(database).rent("Asha", "5550001111", "C001", 3);
        reopen();
        assertEquals(rental, rentals(database).findActiveByCarId("C001").orElseThrow());

        Rental returned = service(database).returnCar("C001");
        reopen();
        assertTrue(rentals(database).findActive().isEmpty());
        assertEquals(List.of(returned), rentals(database).findAll());
    }

    @Test
    void databaseRejectsASecondActiveRentalForOneCar() {
        Car car = cars(database).findById("C001").orElseThrow();
        Customer customer = new JdbcCustomerRepository(database.connection()).add("Asha", "5550001111");
        RentalRepository rentals = rentals(database);

        // Calls the repository directly, skipping the check in RentalService.
        Rental first = rentals.add(car, customer, TODAY, TODAY.plusDays(1));
        DataAccessException e = assertThrows(DataAccessException.class,
                () -> rentals.add(car, customer, TODAY, TODAY.plusDays(1)));
        assertTrue(e.getMessage().contains("UNIQUE"), e.getMessage());

        rentals.update(first.returned(TODAY, new BigDecimal("0.00")));
        rentals.add(car, customer, TODAY, TODAY.plusDays(1));
    }

    @Test
    void lateFeeIsStored() {
        Rental rental = service(database).rent("Asha", "5550001111", "C001", 1);
        rentals(database).update(rental.returned(rental.dueDate().plusDays(1), new BigDecimal("90.00")));
        reopen();
        assertEquals(new BigDecimal("90.00"), rentals(database).findAll().get(0).lateFee());
    }

    @Test
    void removedCarIsHiddenButItsHistoryRemains() {
        service(database).rent("Asha", "5550001111", "C001", 1);
        Rental returned = service(database).returnCar("C001");
        new CarService(cars(database), rentals(database), database).removeCar("C001");
        reopen();
        assertTrue(cars(database).findById("C001").isEmpty());
        assertEquals(2, cars(database).findAll().size());
        assertTrue(cars(database).wasIdUsed("C001"));
        assertEquals(List.of(returned), rentals(database).findAll());
    }

    @Test
    void failedRentalRollsBackTheNewCustomer() {
        RentalRepository failing = new JdbcRentalRepository(database.connection()) {
            @Override
            public Rental add(Car car, Customer customer, LocalDate startDate, LocalDate dueDate) {
                throw new IllegalStateException("simulated failure");
            }
        };
        CustomerRepository customers = new JdbcCustomerRepository(database.connection());
        RentalService service = new RentalService(
                cars(database), customers, failing, database, Clock.systemUTC());

        assertThrows(IllegalStateException.class, () -> service.rent("Asha", "5550001111", "C001", 3));
        assertTrue(customers.findByPhone("5550001111").isEmpty());
    }

    @Test
    void failedReturnLeavesTheRentalActive() {
        service(database).rent("Asha", "5550001111", "C001", 3);
        RentalRepository failing = new JdbcRentalRepository(database.connection()) {
            @Override
            public void update(Rental rental) {
                super.update(rental);
                throw new IllegalStateException("simulated failure after the write");
            }
        };
        RentalService service = new RentalService(cars(database),
                new JdbcCustomerRepository(database.connection()), failing, database, Clock.systemUTC());

        assertThrows(IllegalStateException.class, () -> service.returnCar("C001"));
        assertTrue(rentals(database).findActiveByCarId("C001").isPresent());
    }

    @Test
    void twoProgramsRentingTheSameCarAtOnceGiveOneRental() throws Exception {
        ExecutorService threads = Executors.newFixedThreadPool(2);
        try (Database other = openDatabase()) {
            Callable<Boolean> first = () -> tryToRent(database, "5550001111");
            Callable<Boolean> second = () -> tryToRent(other, "5550002222");
            int successes = 0;
            for (Future<Boolean> result : threads.invokeAll(List.of(first, second))) {
                successes += result.get() ? 1 : 0;
            }
            assertEquals(1, successes);
        } finally {
            threads.shutdown();
        }
    }

    private static boolean tryToRent(Database database, String phone) {
        try {
            service(database).rent("Customer", phone, "C001", 1);
            return true;
        } catch (CarUnavailableException e) {
            return false;
        }
    }

    private Database openDatabase() {
        return new Database(folder.resolve("test.db").toString());
    }

    private void reopen() {
        database.close();
        database = openDatabase();
    }

    private static CarRepository cars(Database database) {
        return new JdbcCarRepository(database.connection());
    }

    private static RentalRepository rentals(Database database) {
        return new JdbcRentalRepository(database.connection());
    }

    private static RentalService service(Database database) {
        return new RentalService(cars(database), new JdbcCustomerRepository(database.connection()),
                rentals(database), database, Clock.systemUTC());
    }
}
