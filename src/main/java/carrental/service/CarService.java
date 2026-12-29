package carrental.service;

import carrental.model.Car;
import carrental.repository.CarRepository;
import carrental.repository.RentalRepository;
import carrental.repository.TransactionRunner;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** The rules for the fleet of cars. */
public class CarService {
    private final CarRepository cars;
    private final RentalRepository rentals;
    private final TransactionRunner transactions;

    public CarService(CarRepository cars, RentalRepository rentals, TransactionRunner transactions) {
        this.cars = cars;
        this.rentals = rentals;
        this.transactions = transactions;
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
            if (rentals.findActiveByCarId(id).isPresent()) {
                throw new CarUnavailableException("Car " + id + " is rented and cannot be removed.");
            }
            cars.markRemoved(id);
            return car;
        });
    }

    public List<Car> allCars() {
        return cars.findAll();
    }

    /** Matches any part of the brand, ignoring case. */
    public List<Car> searchAvailableByBrand(String brand) {
        String wanted = Validation.brand(brand).toLowerCase(Locale.ROOT);
        return availableCars().stream()
                .filter(car -> car.brand().toLowerCase(Locale.ROOT).contains(wanted))
                .toList();
    }

    public List<Car> searchAvailableByMaxPrice(BigDecimal maxDailyPrice) {
        BigDecimal limit = Validation.dailyPrice(maxDailyPrice);
        return availableCars().stream().filter(car -> car.dailyRate().compareTo(limit) <= 0).toList();
    }

    /** A car is available when it has no active rental; there is no separate flag to keep in sync. */
    public List<Car> availableCars() {
        Set<String> rentedIds = rentals.findActive().stream()
                .map(rental -> rental.car().id())
                .collect(Collectors.toSet());
        return cars.findAll().stream().filter(car -> !rentedIds.contains(car.id())).toList();
    }
}
