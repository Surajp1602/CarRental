package carrental.repository;

import carrental.model.Car;
import carrental.model.Customer;
import carrental.model.Rental;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class InMemoryRentalRepository implements RentalRepository {
    private final List<Rental> rentals = new ArrayList<>();

    @Override
    public Rental add(Car car, Customer customer, LocalDate startDate, LocalDate dueDate) {
        Rental rental = new Rental(rentals.size() + 1, car, customer, car.dailyRate(), startDate, dueDate, null, null, null);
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
    public List<Rental> findOpen() {
        return rentals.stream().filter(Rental::isOpen).toList();
    }

    @Override
    public List<Rental> findOpenByCarId(String carId) {
        return findOpen().stream().filter(r -> r.car().id().equals(carId))
                .sorted(Comparator.comparing(Rental::startDate)).toList();
    }
}
