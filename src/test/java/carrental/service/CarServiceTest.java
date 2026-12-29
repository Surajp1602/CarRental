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
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CarServiceTest {
    private final InMemoryCarRepository cars = new InMemoryCarRepository();
    private final InMemoryRentalRepository rentals = new InMemoryRentalRepository();
    private final CarService service = new CarService(
            cars, rentals, new NoOpTransactionRunner(), Clock.systemUTC());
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
        rentalService.rent("Asha", "5550001111", "C001", null, 1);
        assertEquals(List.of(accord), service.availableToday());
        assertThrows(CarUnavailableException.class, () -> service.removeCar("C001"));

        rentalService.returnCar("C001");
        service.removeCar("c001");
        assertEquals(List.of(accord), service.allCars());
        assertEquals(1, rentalService.history().size());
    }

    @Test
    void futureBookingOnlyHidesTheCarForOverlappingDates() {
        LocalDate start = LocalDate.now(ZoneOffset.UTC).plusDays(10);
        rentalService.rent("Asha", "5550001111", "C001", start, 5);
        assertEquals(List.of(camry, accord), service.availableToday());
        assertEquals(List.of(camry, accord), service.searchAvailable(null, null, start.minusDays(3), 3));
        assertEquals(List.of(accord), service.searchAvailable(null, null, start.minusDays(3), 4));
        assertEquals(List.of(accord), service.searchAvailable(null, null, start.plusDays(4), 1));
        assertEquals(List.of(camry, accord), service.searchAvailable(null, null, start.plusDays(5), 1));
        assertThrows(CarUnavailableException.class, () -> service.removeCar("C001"));
    }

    @Test
    void removingAnUnknownCarFails() {
        assertThrows(CarNotFoundException.class, () -> service.removeCar("NOPE"));
    }

    @Test
    void searchByBrandIgnoresCaseAndSkipsRentedCars() {
        assertEquals(List.of(camry), service.searchAvailable("toy", null, null, 1));
        rentalService.rent("Asha", "5550001111", "C001", null, 1);
        assertEquals(List.of(), service.searchAvailable("toy", null, null, 1));
    }

    @Test
    void searchCanCombineBrandAndPrice() {
        assertEquals(List.of(accord), service.searchAvailable("honda", new BigDecimal("70"), null, 1));
        assertEquals(List.of(), service.searchAvailable("honda", new BigDecimal("69.99"), null, 1));
        assertEquals(List.of(camry, accord), service.searchAvailable(null, null, null, 1));
    }

    @Test
    void overlongTextIsRejected() {
        assertThrows(InvalidInputException.class,
                () -> service.addCar("C003", "K".repeat(101), "Rio", BigDecimal.TEN));
    }

    @Test
    void searchByMaximumPriceIncludesTheLimit() {
        assertEquals(List.of(camry), service.searchAvailable(null, new BigDecimal("60"), null, 1));
        assertEquals(List.of(camry, accord), service.searchAvailable(null, new BigDecimal("70"), null, 1));
    }
}
