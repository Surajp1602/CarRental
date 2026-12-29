package carrental.service;

import carrental.model.Car;
import carrental.repository.CarRepository;
import carrental.repository.RentalRepository;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** The rules for the fleet of cars. */
public class CarService {
    private final CarRepository cars;
    private final RentalRepository rentals;

    public CarService(CarRepository cars, RentalRepository rentals) {
        this.cars = cars;
        this.rentals = rentals;
    }

    /** A car is available when it has no active rental; there is no separate flag to keep in sync. */
    public List<Car> availableCars() {
        Set<String> rentedIds = rentals.findActive().stream()
                .map(rental -> rental.car().id())
                .collect(Collectors.toSet());
        return cars.findAll().stream().filter(car -> !rentedIds.contains(car.id())).toList();
    }
}
