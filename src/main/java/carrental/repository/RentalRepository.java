package carrental.repository;

import carrental.model.Car;
import carrental.model.Customer;
import carrental.model.Rental;
import java.time.LocalDate;
import java.util.List;

public interface RentalRepository {
    /** Stores a new rental at the car's current rate and returns it with its generated ID. */
    Rental add(Car car, Customer customer, LocalDate startDate, LocalDate dueDate);

    /** Saves the return or cancellation details of an existing rental. */
    void update(Rental rental);

    /** Every rental, open, returned and cancelled, oldest first. */
    List<Rental> findAll();

    /** Rentals that are neither returned nor cancelled, including future ones. */
    List<Rental> findOpen();

    /** The car's open rentals, earliest start first. */
    List<Rental> findOpenByCarId(String carId);
}
