package carrental.repository;

import carrental.model.Customer;
import java.util.Optional;

public interface CustomerRepository {
    /** Stores a new customer and returns it with its generated ID. */
    Customer add(String name, String phone);

    Optional<Customer> findByPhone(String phone);
}
