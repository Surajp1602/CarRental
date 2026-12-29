package carrental.service;

import carrental.model.Car;
import carrental.model.Customer;
import carrental.model.Rental;
import carrental.repository.CarRepository;
import carrental.repository.CustomerRepository;
import carrental.repository.RentalRepository;
import carrental.repository.TransactionRunner;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** The rules for renting and returning cars. */
public class RentalService {
    /** Each late day costs this many times the daily rate. */
    private static final BigDecimal LATE_FEE_MULTIPLIER = new BigDecimal("1.5");

    private final CarRepository cars;
    private final CustomerRepository customers;
    private final RentalRepository rentals;
    private final TransactionRunner transactions;
    private final Clock clock;

    public RentalService(CarRepository cars, CustomerRepository customers, RentalRepository rentals,
                         TransactionRunner transactions, Clock clock) {
        this.cars = cars;
        this.customers = customers;
        this.rentals = rentals;
        this.transactions = transactions;
        this.clock = clock;
    }

    /** Prices a rental without saving anything. */
    public Quote quote(String carId, int days) {
        int validDays = Validation.days(days);
        Car car = findAvailableCar(carId);
        return new Quote(car, validDays, LocalDate.now(clock).plusDays(validDays),
                car.dailyRate().multiply(BigDecimal.valueOf(validDays)));
    }

    /** Rents a car. The customer is found by phone number, or created if the number is new. */
    public Rental rent(String name, String phone, String carId, int days) {
        String validName = Validation.name(name);
        String validPhone = Validation.phone(phone);
        int validDays = Validation.days(days);
        LocalDate today = LocalDate.now(clock);

        return transactions.inTransaction(() -> {
            Car car = findAvailableCar(carId);
            Customer customer = customers.findByPhone(validPhone)
                    .orElseGet(() -> customers.add(validName, validPhone));
            return rentals.add(car, customer, today, today.plusDays(validDays));
        });
    }

    /** Ends the car's rental, charging a late fee if today is after the due date. Early returns get no refund. */
    public Rental returnCar(String carId) {
        return transactions.inTransaction(() -> {
            Car car = findCar(carId);
            Rental rental = rentals.findActiveByCarId(car.id())
                    .orElseThrow(() -> new CarNotRentedException("Car " + car.id() + " is not rented."));
            LocalDate today = LocalDate.now(clock);
            Rental returned = rental.returned(today, lateFee(rental, today));
            rentals.update(returned);
            return returned;
        });
    }

    /** Every rental, active and returned, oldest first. */
    public List<Rental> history() {
        return rentals.findAll();
    }

    private static BigDecimal lateFee(Rental rental, LocalDate returnedOn) {
        long daysLate = Math.max(0, ChronoUnit.DAYS.between(rental.dueDate(), returnedOn));
        return rental.dailyRate().multiply(LATE_FEE_MULTIPLIER).multiply(BigDecimal.valueOf(daysLate))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private Car findCar(String carId) {
        String id = Validation.carId(carId);
        return cars.findById(id).orElseThrow(() -> new CarNotFoundException("There is no car with ID " + id + "."));
    }

    private Car findAvailableCar(String carId) {
        Car car = findCar(carId);
        if (rentals.findActiveByCarId(car.id()).isPresent()) {
            throw new CarUnavailableException("Car " + car.id() + " is already rented.");
        }
        return car;
    }
}
