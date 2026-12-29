package carrental.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carrental.model.Car;
import carrental.model.Rental;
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
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class RentalServiceTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 1, 10);
    private static final String PHONE = "5550001111";

    private final InMemoryCarRepository cars = new InMemoryCarRepository();
    private final InMemoryCustomerRepository customers = new InMemoryCustomerRepository();
    private final InMemoryRentalRepository rentals = new InMemoryRentalRepository();
    private final RentalService service = serviceOn(TODAY);

    @BeforeEach
    void addCars() {
        cars.add(new Car("C001", "Toyota", "Camry", new BigDecimal("60.00")));
        cars.add(new Car("C002", "Honda", "Accord", new BigDecimal("70.00")));
    }

    @Test
    void quoteGivesPriceAndDueDateWithoutSavingAnything() {
        Quote quote = service.quote("C001", 3);
        assertEquals(new BigDecimal("180.00"), quote.totalPrice());
        assertEquals(LocalDate.of(2026, 1, 13), quote.dueDate());
        assertTrue(rentals.findActive().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 366})
    void daysOutsideTheLimitsAreRejected(int days) {
        assertThrows(InvalidInputException.class, () -> service.quote("C001", days));
        assertThrows(InvalidInputException.class, () -> service.rent("Asha", PHONE, "C001", days));
    }

    @Test
    void rentStoresTheRental() {
        Rental rental = service.rent("Asha", PHONE, "C001", 3);
        assertEquals("CUS1", rental.customer().code());
        assertEquals(TODAY, rental.startDate());
        assertEquals(LocalDate.of(2026, 1, 13), rental.dueDate());
        assertEquals(new BigDecimal("180.00"), rental.basePrice());
        assertEquals(rental, rentals.findActiveByCarId("C001").orElseThrow());
    }

    @Test
    void rentedCarCannotBeRentedAgain() {
        service.rent("Asha", PHONE, "C001", 3);
        assertThrows(CarUnavailableException.class, () -> service.rent("Ben", "5550002222", "C001", 1));
    }

    @Test
    void failedRentalDoesNotCreateCustomer() {
        assertThrows(CarNotFoundException.class, () -> service.rent("Asha", PHONE, "NOPE", 3));
        assertTrue(customers.findByPhone(PHONE).isEmpty());
    }

    @Test
    void returningCustomerIsRecognisedByPhoneAndKeepsTheStoredName() {
        Rental first = service.rent("Asha", PHONE, "C001", 1);
        Rental second = service.rent("A. Rao", "(555) 000-1111", "C002", 1);
        assertEquals(first.customer(), second.customer());
    }

    @Test
    void carIdsIgnoreCaseAndSpaces() {
        assertEquals("C001", service.rent("Asha", PHONE, " c001 ", 1).car().id());
        assertEquals("C001", service.returnCar("c001").car().id());
    }

    @Test
    void blankNameAndInvalidPhoneAreRejected() {
        assertThrows(InvalidInputException.class, () -> service.rent("   ", PHONE, "C001", 1));
        assertThrows(InvalidInputException.class, () -> service.rent("Asha", "12ab", "C001", 1));
    }

    @Test
    void returnEndsTheRentalAndFreesTheCar() {
        service.rent("Asha", PHONE, "C001", 3);
        Rental returned = serviceOn(TODAY.plusDays(2)).returnCar("C001");
        assertEquals(TODAY.plusDays(2), returned.returnedOn());
        assertFalse(returned.isActive());
        service.rent("Ben", "5550002222", "C001", 1);
    }

    @Test
    void returningACarThatIsNotRentedFails() {
        assertThrows(CarNotRentedException.class, () -> service.returnCar("C001"));
        assertThrows(CarNotFoundException.class, () -> service.returnCar("NOPE"));
    }

    @ParameterizedTest
    @CsvSource({"0, 0.00", "3, 0.00", "4, 90.00", "5, 180.00"})
    void lateFeeIsOneAndAHalfTimesTheDailyRatePerLateDay(int daysUntilReturn, BigDecimal expectedFee) {
        service.rent("Asha", PHONE, "C001", 3);
        assertEquals(expectedFee, serviceOn(TODAY.plusDays(daysUntilReturn)).returnCar("C001").lateFee());
    }

    @Test
    void lateFeeIsRoundedToWholeCents() {
        cars.add(new Car("C009", "Kia", "Rio", new BigDecimal("33.33")));
        service.rent("Asha", PHONE, "C009", 1);
        assertEquals(new BigDecimal("50.00"), serviceOn(TODAY.plusDays(2)).returnCar("C009").lateFee()); // 49.995
    }

    @Test
    void historyKeepsReturnedRentals() {
        service.rent("Asha", PHONE, "C001", 1);
        Rental returned = service.returnCar("C001");
        Rental active = service.rent("Asha", PHONE, "C001", 1);
        assertEquals(List.of(returned, active), service.history());
    }

    private RentalService serviceOn(LocalDate date) {
        Clock clock = Clock.fixed(date.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);
        return new RentalService(cars, customers, rentals, new NoOpTransactionRunner(), clock);
    }
}
