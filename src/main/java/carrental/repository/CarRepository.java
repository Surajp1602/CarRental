package carrental.repository;

import carrental.model.Car;
import java.util.List;
import java.util.Optional;

public interface CarRepository {
    void add(Car car);

    /** Hides the car from every other method here except wasIdUsed; past rentals still refer to it. */
    void markRemoved(String id);

    List<Car> findAll();

    Optional<Car> findById(String id);

    /** True if any car, including a removed one, has this ID. */
    boolean wasIdUsed(String id);
}
