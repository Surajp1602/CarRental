package carrental.repository;

import carrental.model.Car;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public class InMemoryCarRepository implements CarRepository {
    private final Map<String, Car> cars = new TreeMap<>();

    @Override
    public void add(Car car) {
        cars.put(car.id(), car);
    }

    @Override
    public List<Car> findAll() {
        return List.copyOf(cars.values());
    }

    @Override
    public Optional<Car> findById(String id) {
        return Optional.ofNullable(cars.get(id));
    }
}
