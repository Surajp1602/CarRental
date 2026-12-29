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
        Quote quote = service.quote("C001", TODAY, 3);
        assertEquals(new BigDecimal("180.00"), quote.totalPrice());
        assertEquals(LocalDate.of(2026, 1, 13), quote.dueDate());
        assertTrue(rentals.findOpen().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 366})
    void daysOutsideTheLimitsAreRejected(int days) {
        assertThrows(InvalidInputException.class, () -> service.quote("C001", TODAY, days));
        assertThrows(InvalidInputException.class, () -> service.rent("Asha", PHONE, "C001", TODAY, days));
    }

    @Test
    void rentStoresTheRental() {
        Rental rental = service.rent("Asha", PHONE, "C001", TODAY, 3);
        assertEquals("CUS1", rental.customer().code());
        assertEquals(TODAY, rental.startDate());
        assertEquals(LocalDate.of(2026, 1, 13), rental.dueDate());
        assertEquals(new BigDecimal("180.00"), rental.basePrice());
        assertEquals(rental, rentals.findOpenByCarId("C001").get(0));
    }

    @Test
    void rentedCarCannotBeRentedAgain() {
        service.rent("Asha", PHONE, "C001", TODAY, 3);
        assertThrows(CarUnavailableException.class, () -> service.rent("Ben", "5550002222", "C001", TODAY, 1));
    }

    @Test
    void failedRentalDoesNotCreateCustomer() {
        assertThrows(CarNotFoundException.class, () -> service.rent("Asha", PHONE, "NOPE", TODAY, 3));
        assertTrue(customers.findByPhone(PHONE).isEmpty());
    }

    @Test
    void returningCustomerIsRecognisedByPhoneAndKeepsTheStoredName() {
        Rental first = service.rent("Asha", PHONE, "C001", TODAY, 1);
        Rental second = service.rent("A. Rao", "(555) 000-1111", "C002", TODAY, 1);
        assertEquals(first.customer(), second.customer());
    }

    @Test
    void carIdsIgnoreCaseAndSpaces() {
        assertEquals("C001", service.rent("Asha", PHONE, " c001 ", TODAY, 1).car().id());
        assertEquals("C001", service.returnCar("c001").car().id());
    }

    @Test
    void blankNameAndInvalidPhoneAreRejected() {
        assertThrows(InvalidInputException.class, () -> service.rent("   ", PHONE, "C001", TODAY, 1));
        assertThrows(InvalidInputException.class, () -> service.rent("Asha", "12ab", "C001", TODAY, 1));
    }

    @Test
    void returnEndsTheRentalAndFreesTheCar() {
        service.rent("Asha", PHONE, "C001", TODAY, 3);
        Rental returned = serviceOn(TODAY.plusDays(2)).returnCar("C001");
        assertEquals(TODAY.plusDays(2), returned.returnedOn());
        assertFalse(returned.isOpen());
        service.rent("Ben", "5550002222", "C001", TODAY, 1);
    }

    @Test
    void customerReturnNeedsThePhoneNumberOfTheRental() {
        service.rent("Asha", PHONE, "C001", TODAY, 3);
        assertThrows(CarNotRentedException.class, () -> service.returnCar("C001", "5550002222"));
        assertFalse(rentals.findOpenByCarId("C001").isEmpty());
        assertFalse(service.returnCar("C001", "(555) 000-1111").isOpen());
    }

    @Test
    void returningACarThatIsNotRentedFails() {
        assertThrows(CarNotRentedException.class, () -> service.returnCar("C001"));
        assertThrows(CarNotFoundException.class, () -> service.returnCar("NOPE"));
    }

    @ParameterizedTest
    @CsvSource({"0, 0.00", "3, 0.00", "4, 90.00", "5, 180.00"})
    void lateFeeIsOneAndAHalfTimesTheDailyRatePerLateDay(int daysUntilReturn, BigDecimal expectedFee) {
        service.rent("Asha", PHONE, "C001", TODAY, 3);
        assertEquals(expectedFee, serviceOn(TODAY.plusDays(daysUntilReturn)).returnCar("C001").lateFee());
    }

    @Test
    void lateFeeIsRoundedToWholeCents() {
        cars.add(new Car("C009", "Kia", "Rio", new BigDecimal("33.33")));
        service.rent("Asha", PHONE, "C009", TODAY, 1);
        assertEquals(new BigDecimal("50.00"), serviceOn(TODAY.plusDays(2)).returnCar("C009").lateFee()); // 49.995
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 366})
    void startDateOutsideTheLimitsIsRejected(int daysFromToday) {
        LocalDate start = TODAY.plusDays(daysFromToday);
        assertThrows(InvalidInputException.class, () -> service.quote("C001", start, 1));
        assertThrows(InvalidInputException.class, () -> service.rent("Asha", PHONE, "C001", start, 1));
    }

    /** The car is booked from day 10 to day 15, counted from today. */
    @ParameterizedTest
    @CsvSource({
        "5,  5,  true",  // ends the day the booking starts
        "5,  6,  false", // runs into the start
        "11, 2,  false", // inside
        "9,  10, false", // surrounds it
        "14, 3,  false", // starts on the last day
        "15, 3,  true"   // starts the day the booking is due
    })
    void bookingsCannotOverlap(int startsIn, int days, boolean allowed) {
        service.rent("Asha", PHONE, "C001", TODAY.plusDays(10), 5);
        LocalDate start = TODAY.plusDays(startsIn);
        if (allowed) {
            service.rent("Ben", "5550002222", "C001", start, days);
        } else {
            assertThrows(CarUnavailableException.class,
                    () -> service.rent("Ben", "5550002222", "C001", start, days));
        }
    }

    @Test
    void overdueCarCannotGoOutAgainUntilItIsReturned() {
        service.rent("Asha", PHONE, "C001", TODAY, 2);
        LocalDate later = TODAY.plusDays(4);
        RentalService laterService = serviceOn(later);
        assertThrows(CarUnavailableException.class, () -> laterService.rent("Ben", "5550002222", "C001", later, 1));
        laterService.returnCar("C001");
        laterService.rent("Ben", "5550002222", "C001", later, 1);
    }

    @Test
    void futureBookingCannotBeReturnedBeforeItStarts() {
        service.rent("Asha", PHONE, "C001", TODAY.plusDays(3), 2);
        assertThrows(CarNotRentedException.class, () -> service.returnCar("C001"));
        assertThrows(CarNotRentedException.class, () -> service.returnCar("C001", PHONE));
        assertEquals(TODAY.plusDays(3), serviceOn(TODAY.plusDays(3)).returnCar("C001", PHONE).returnedOn());
    }

    @Test
    void returnEndsTheEarliestStartedRental() {
        Rental second = service.rent("Ben", "5550002222", "C001", TODAY.plusDays(2), 2);
        Rental first = service.rent("Asha", PHONE, "C001", TODAY, 2);
        RentalService laterService = serviceOn(TODAY.plusDays(2));
        assertEquals(first.id(), laterService.returnCar("C001").id());
        assertEquals(List.of(second), rentals.findOpenByCarId("C001"));
    }

    @Test
    void cancellingFreesTheDatesAndKeepsTheBookingInTheHistory() {
        LocalDate start = TODAY.plusDays(5);
        service.rent("Asha", PHONE, "C001", start, 2);
        Rental cancelled = service.cancel("c001", "(555) 000-1111", start);
        assertEquals(TODAY, cancelled.cancelledOn());
        assertFalse(cancelled.isOpen());
        Rental next = service.rent("Ben", "5550002222", "C001", start, 2);
        assertEquals(List.of(cancelled, next), service.history());
    }

    @Test
    void onlyAMatchingFutureBookingCanBeCancelled() {
        LocalDate start = TODAY.plusDays(5);
        service.rent("Asha", PHONE, "C001", start, 2);
        assertThrows(BookingNotFoundException.class, () -> service.cancel("C001", "5550002222", start));
        assertThrows(BookingNotFoundException.class, () -> service.cancel("C001", PHONE, start.plusDays(1)));
        assertThrows(BookingNotFoundException.class, () -> service.cancel("C002", PHONE, start));
        assertThrows(InvalidInputException.class, () -> service.cancel("C001", PHONE, null));
        assertThrows(BookingNotFoundException.class, () -> serviceOn(start).cancel("C001", PHONE, start));
        assertEquals(1, rentals.findOpenByCarId("C001").size());
    }

    @Test
    void historyKeepsReturnedRentals() {
        service.rent("Asha", PHONE, "C001", TODAY, 1);
        Rental returned = service.returnCar("C001");
        Rental active = service.rent("Asha", PHONE, "C001", TODAY, 1);
        assertEquals(List.of(returned, active), service.history());
    }

    private RentalService serviceOn(LocalDate date) {
        Clock clock = Clock.fixed(date.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);
        return new RentalService(cars, customers, rentals, new NoOpTransactionRunner(), clock);
    }
}
