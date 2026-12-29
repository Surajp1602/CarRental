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
import java.util.stream.Stream;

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

    /** Prices a rental without saving anything. A null start date means today. */
    public Quote quote(String carId, LocalDate startDate, int days) {
        int validDays = Validation.days(days);
        LocalDate start = Validation.startDate(startDate, LocalDate.now(clock));
        LocalDate due = start.plusDays(validDays);
        Car car = findAvailableCar(carId, start, due);
        return new Quote(car, validDays, start, due,
                car.dailyRate().multiply(BigDecimal.valueOf(validDays)));
    }

    /**
     * Rents a car, now or in advance. The customer is found by phone number, or created if the number is new.
     * A null start date means today.
     */
    public Rental rent(String name, String phone, String carId, LocalDate startDate, int days) {
        String validName = Validation.name(name);
        String validPhone = Validation.phone(phone);
        int validDays = Validation.days(days);
        LocalDate start = Validation.startDate(startDate, LocalDate.now(clock));
        LocalDate due = start.plusDays(validDays);

        return transactions.inTransaction(() -> {
            Car car = findAvailableCar(carId, start, due);
            Customer customer = customers.findByPhone(validPhone)
                    .orElseGet(() -> customers.add(validName, validPhone));
            return rentals.add(car, customer, start, due);
        });
    }

    /** For staff, who have the car in front of them. Ends the car's rental, charging a late fee if today is after the due date. Early returns get no refund. */
    public Rental returnCar(String carId) {
        return transactions.inTransaction(() -> {
            Car car = findCar(carId);
            Rental rental = startedRentals(car).findFirst()
                    .orElseThrow(() -> new CarNotRentedException("Car " + car.id() + " is not rented."));
            return endToday(rental);
        });
    }

    /** For customers. The phone number must be the one the car was rented with. */
    public Rental returnCar(String carId, String phone) {
        String validPhone = Validation.phone(phone);
        return transactions.inTransaction(() -> {
            Car car = findCar(carId);
            Rental rental = startedRentals(car)
                    .filter(started -> started.customer().phone().equals(validPhone))
                    .findFirst()
                    .orElseThrow(() -> new CarNotRentedException(
                            "No rental in progress matches car " + car.id() + " and that phone number."));
            return endToday(rental);
        });
    }

    /** Cancels a booking that has not started. It stays in the history, and its dates become free again. */
    public Rental cancel(String carId, String phone, LocalDate startDate) {
        String validPhone = Validation.phone(phone);
        if (startDate == null) {
            throw new InvalidInputException("Enter the pick-up date of the booking.");
        }
        LocalDate today = LocalDate.now(clock);
        return transactions.inTransaction(() -> {
            Car car = findCar(carId);
            Rental booking = rentals.findOpenByCarId(car.id()).stream()
                    .filter(rental -> !rental.hasStartedBy(today))
                    .filter(rental -> rental.startDate().equals(startDate))
                    .filter(rental -> rental.customer().phone().equals(validPhone))
                    .findFirst()
                    .orElseThrow(() -> new BookingNotFoundException("No future booking matches car " + car.id()
                            + ", that phone number and that pick-up date."));
            Rental cancelled = booking.cancelled(today);
            rentals.update(cancelled);
            return cancelled;
        });
    }

    /** Rentals whose car should be out now, earliest first. A future booking cannot be returned. */
    private Stream<Rental> startedRentals(Car car) {
        LocalDate today = LocalDate.now(clock);
        return rentals.findOpenByCarId(car.id()).stream().filter(rental -> rental.hasStartedBy(today));
    }

    private Rental endToday(Rental rental) {
        LocalDate today = LocalDate.now(clock);
        Rental returned = rental.returned(today, lateFee(rental, today));
        rentals.update(returned);
        return returned;
    }

    /** Every rental, open, returned and cancelled, oldest first. */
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

    private Car findAvailableCar(String carId, LocalDate start, LocalDate due) {
        Car car = findCar(carId);
        LocalDate today = LocalDate.now(clock);
        if (rentals.findOpenByCarId(car.id()).stream().anyMatch(rental -> rental.blocks(start, due, today))) {
            throw new CarUnavailableException("Car " + car.id() + " is already rented for some of those dates.");
        }
        return car;
    }
}
