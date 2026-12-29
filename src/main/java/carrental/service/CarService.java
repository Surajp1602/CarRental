package carrental.service;

import carrental.model.Car;
import carrental.repository.CarRepository;
import carrental.repository.RentalRepository;
import carrental.repository.TransactionRunner;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** The rules for the fleet of cars. */
public class CarService {
    private final CarRepository cars;
    private final RentalRepository rentals;
    private final TransactionRunner transactions;
    private final Clock clock;

    public CarService(CarRepository cars, RentalRepository rentals, TransactionRunner transactions, Clock clock) {
        this.cars = cars;
        this.rentals = rentals;
        this.transactions = transactions;
        this.clock = clock;
    }

    public Car addCar(String id, String brand, String model, BigDecimal dailyPrice) {
        Car car = new Car(Validation.carId(id), Validation.brand(brand), Validation.model(model),
                Validation.dailyPrice(dailyPrice));
        return transactions.inTransaction(() -> {
            if (cars.wasIdUsed(car.id())) {
                throw new DuplicateCarException("Car ID " + car.id() + " is or was used by another car.");
            }
            cars.add(car);
            return car;
        });
    }

    /** Takes a car out of the fleet. Its past rentals stay in the history. */
    public Car removeCar(String carId) {
        String id = Validation.carId(carId);
        return transactions.inTransaction(() -> {
            Car car = cars.findById(id)
                    .orElseThrow(() -> new CarNotFoundException("There is no car with ID " + id + "."));
            if (!rentals.findOpenByCarId(id).isEmpty()) {
                throw new CarUnavailableException("Car " + id + " is rented or booked and cannot be removed.");
            }
            cars.markRemoved(id);
            return car;
        });
    }

    public List<Car> allCars() {
        return cars.findAll();
    }

    /**
     * Finds cars that are free for the whole period, by any part of the brand, ignoring case, and by price.
     * A null brand or price means "any", and a null start date means today.
     */
    public List<Car> searchAvailable(String brand, BigDecimal maxDailyPrice, LocalDate startDate, int days) {
        String wanted = brand == null ? "" : Validation.brand(brand).toLowerCase(Locale.ROOT);
        BigDecimal limit = maxDailyPrice == null ? Validation.MAX_DAILY_PRICE : Validation.dailyPrice(maxDailyPrice);
        return availableCars(startDate, days).stream()
                .filter(car -> car.brand().toLowerCase(Locale.ROOT).contains(wanted))
                .filter(car -> car.dailyRate().compareTo(limit) <= 0)
                .toList();
    }

    public List<Car> availableToday() {
        return availableCars(null, 1);
    }

    /** Availability is worked out from the rentals; there is no separate flag to keep in sync. */
    private List<Car> availableCars(LocalDate startDate, int days) {
        LocalDate today = LocalDate.now(clock);
        LocalDate start = Validation.startDate(startDate, today);
        LocalDate due = start.plusDays(Validation.days(days));
        Set<String> rentedIds = rentals.findOpen().stream()
                .filter(rental -> rental.blocks(start, due, today))
                .map(rental -> rental.car().id())
                .collect(Collectors.toSet());
        return cars.findAll().stream().filter(car -> !rentedIds.contains(car.id())).toList();
    }
}
