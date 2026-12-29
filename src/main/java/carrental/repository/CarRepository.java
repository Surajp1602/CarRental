package carrental.repository;

import carrental.model.Car;
import java.util.List;
import java.util.Optional;

public interface CarRepository {
    void add(Car car);

    List<Car> findAll();

    Optional<Car> findById(String id);
}
