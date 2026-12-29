package carrental;

import carrental.model.Car;
import carrental.repository.CarRepository;
import carrental.repository.InMemoryCarRepository;
import carrental.repository.InMemoryCustomerRepository;
import carrental.repository.InMemoryRentalRepository;
import carrental.repository.RentalRepository;
import carrental.service.CarService;
import carrental.service.RentalService;
import carrental.ui.ConsoleUi;
import java.math.BigDecimal;
import java.time.Clock;

public class Main {
    public static void main(String[] args) {
        CarRepository cars = new InMemoryCarRepository();
        cars.add(new Car("C001", "Toyota", "Camry", new BigDecimal("60.00")));
        cars.add(new Car("C002", "Honda", "Accord", new BigDecimal("70.00")));
        cars.add(new Car("C003", "Mahindra", "Thar", new BigDecimal("150.00")));
        RentalRepository rentals = new InMemoryRentalRepository();

        CarService carService = new CarService(cars, rentals);
        RentalService rentalService =
                new RentalService(cars, new InMemoryCustomerRepository(), rentals, Clock.systemDefaultZone());
        new ConsoleUi(System.in, System.out, carService, rentalService).run();
    }
}
