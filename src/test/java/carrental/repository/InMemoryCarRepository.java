package carrental.repository;

import carrental.model.Car;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

public class InMemoryCarRepository implements CarRepository {
    private final Map<String, Car> cars = new TreeMap<>();
    private final Set<String> removedIds = new HashSet<>();

    @Override
    public void add(Car car) {
        cars.put(car.id(), car);
    }

    @Override
    public void markRemoved(String id) {
        cars.remove(id);
        removedIds.add(id);
    }

    @Override
    public boolean wasIdUsed(String id) {
        return cars.containsKey(id) || removedIds.contains(id);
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
