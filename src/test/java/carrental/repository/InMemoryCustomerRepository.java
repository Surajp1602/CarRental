package carrental.repository;

import carrental.model.Customer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InMemoryCustomerRepository implements CustomerRepository {
    private final List<Customer> customers = new ArrayList<>();

    @Override
    public Customer add(String name, String phone) {
        Customer customer = new Customer(customers.size() + 1, name, phone);
        customers.add(customer);
        return customer;
    }

    @Override
    public Optional<Customer> findByPhone(String phone) {
        return customers.stream().filter(c -> c.phone().equals(phone)).findFirst();
    }
}
