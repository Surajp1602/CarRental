package carrental.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import carrental.model.Car;
import carrental.repository.InMemoryCarRepository;
import carrental.repository.InMemoryCustomerRepository;
import carrental.repository.InMemoryRentalRepository;
import carrental.repository.NoOpTransactionRunner;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CarServiceTest {
    private final InMemoryCarRepository cars = new InMemoryCarRepository();
    private final InMemoryRentalRepository rentals = new InMemoryRentalRepository();
    private final CarService service = new CarService(cars, rentals, new NoOpTransactionRunner());
    private final RentalService rentalService = new RentalService(
            cars, new InMemoryCustomerRepository(), rentals, new NoOpTransactionRunner(), Clock.systemUTC());

    private Car camry;
    private Car accord;

    @BeforeEach
    void addCars() {
        camry = service.addCar("c001", "Toyota", "Camry", new BigDecimal("60"));
        accord = service.addCar("C002", "Honda", "Accord", new BigDecimal("70.00"));
    }

    @Test
    void addCarStoresIdInUpperCaseAndPriceInCents() {
        assertEquals(new Car("C001", "Toyota", "Camry", new BigDecimal("60.00")), camry);
        assertEquals(List.of(camry, accord), service.allCars());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "0", "10.005", "100000.01"})
    void invalidPricesAreRejected(BigDecimal price) {
        assertThrows(InvalidInputException.class, () -> service.addCar("C003", "Kia", "Rio", price));
    }

    @Test
    void blankDetailsAreRejected() {
        assertThrows(InvalidInputException.class, () -> service.addCar(" ", "Kia", "Rio", BigDecimal.TEN));
        assertThrows(InvalidInputException.class, () -> service.addCar("C003", " ", "Rio", BigDecimal.TEN));
        assertThrows(InvalidInputException.class, () -> service.addCar("C003", "Kia", " ", BigDecimal.TEN));
    }

    @Test
    void carIdCannotBeReusedEvenAfterRemoval() {
        assertThrows(DuplicateCarException.class, () -> service.addCar("C001", "Kia", "Rio", BigDecimal.TEN));
        service.removeCar("C001");
        assertThrows(DuplicateCarException.class, () -> service.addCar("C001", "Kia", "Rio", BigDecimal.TEN));
    }

    @Test
    void rentedCarIsNotAvailableAndCannotBeRemoved() {
        rentalService.rent("Asha", "5550001111", "C001", 1);
        assertEquals(List.of(accord), service.availableCars());
        assertThrows(CarUnavailableException.class, () -> service.removeCar("C001"));

        rentalService.returnCar("C001");
        service.removeCar("c001");
        assertEquals(List.of(accord), service.allCars());
        assertEquals(1, rentalService.history().size());
    }

    @Test
    void removingAnUnknownCarFails() {
        assertThrows(CarNotFoundException.class, () -> service.removeCar("NOPE"));
    }

    @Test
    void searchByBrandIgnoresCaseAndSkipsRentedCars() {
        assertEquals(List.of(camry), service.searchAvailableByBrand("toy"));
        rentalService.rent("Asha", "5550001111", "C001", 1);
        assertEquals(List.of(), service.searchAvailableByBrand("toy"));
    }

    @Test
    void searchByMaximumPriceIncludesTheLimit() {
        assertEquals(List.of(camry), service.searchAvailableByMaxPrice(new BigDecimal("60")));
        assertEquals(List.of(camry, accord), service.searchAvailableByMaxPrice(new BigDecimal("70")));
    }
}
