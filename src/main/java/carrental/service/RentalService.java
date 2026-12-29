package carrental.service;

import carrental.model.Car;
import carrental.model.Customer;
import carrental.model.Rental;
import carrental.repository.CarRepository;
import carrental.repository.CustomerRepository;
import carrental.repository.RentalRepository;
import carrental.repository.TransactionRunner;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

/** The rules for renting and returning cars. */
public class RentalService {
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

    public Rental returnCar(String carId) {
        return transactions.inTransaction(() -> {
            Car car = findCar(carId);
            Rental rental = rentals.findActiveByCarId(car.id())
                    .orElseThrow(() -> new CarNotRentedException("Car " + car.id() + " is not rented."));
            Rental returned = rental.returned(LocalDate.now(clock));
            rentals.update(returned);
            return returned;
        });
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
