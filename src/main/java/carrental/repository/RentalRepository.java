package carrental.repository;

import carrental.model.Car;
import carrental.model.Customer;
import carrental.model.Rental;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RentalRepository {
    /** Stores a new active rental at the car's current rate and returns it with its generated ID. */
    Rental add(Car car, Customer customer, LocalDate startDate, LocalDate dueDate);

    /** Saves the return details of an existing rental. */
    void update(Rental rental);

    /** Every rental, active and returned, oldest first. */
    List<Rental> findAll();

    List<Rental> findActive();

    Optional<Rental> findActiveByCarId(String carId);
}
