package carrental.repository;

import carrental.model.Car;
import carrental.model.Customer;
import carrental.model.Rental;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InMemoryRentalRepository implements RentalRepository {
    private final List<Rental> rentals = new ArrayList<>();

    @Override
    public Rental add(Car car, Customer customer, LocalDate startDate, LocalDate dueDate) {
        Rental rental = new Rental(rentals.size() + 1, car, customer, car.dailyRate(), startDate, dueDate, null, null);
        rentals.add(rental);
        return rental;
    }

    @Override
    public void update(Rental rental) {
        rentals.replaceAll(existing -> existing.id() == rental.id() ? rental : existing);
    }

    @Override
    public List<Rental> findAll() {
        return List.copyOf(rentals);
    }

    @Override
    public List<Rental> findActive() {
        return rentals.stream().filter(Rental::isActive).toList();
    }

    @Override
    public Optional<Rental> findActiveByCarId(String carId) {
        return findActive().stream().filter(r -> r.car().id().equals(carId)).findFirst();
    }
}
