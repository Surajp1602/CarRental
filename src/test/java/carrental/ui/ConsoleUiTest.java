package carrental.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import carrental.model.Car;
import carrental.repository.InMemoryCarRepository;
import carrental.repository.InMemoryCustomerRepository;
import carrental.repository.InMemoryRentalRepository;
import carrental.repository.NoOpTransactionRunner;
import carrental.service.CarService;
import carrental.service.RentalService;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConsoleUiTest {
    private final InMemoryCarRepository cars = new InMemoryCarRepository();
    private final InMemoryCustomerRepository customers = new InMemoryCustomerRepository();
    private final InMemoryRentalRepository rentals = new InMemoryRentalRepository();
    private final Car camry = new Car("C001", "Toyota", "Camry", new BigDecimal("60.00"));

    @BeforeEach
    void addCar() {
        cars.add(camry);
    }

    @Test
    void rentAndReturnACar() {
        String output = run("1", "Asha", "5550001111", "", "2", "c001", "Y", "2", "c001", "9");
        assertTrue(output.contains("Total price: $120.00"), output);
        assertTrue(output.contains("Car rented successfully to Asha (customer ID CUS1)."), output);
        assertTrue(output.contains("Car returned successfully by Asha."), output);
    }

    @Test
    void invalidAnswersAreAskedForAgain() {
        String output = run("abc", "1", "   ", "Asha", "12", "5550001111",
                "tomorrow", "2000-01-01", "", "two", "-5", "0", "2", "C001", "Y", "9");
        assertTrue(output.contains("Invalid choice."), output);
        assertTrue(output.contains("Name cannot be blank."), output);
        assertTrue(output.contains("Enter a phone number"), output);
        assertTrue(output.contains("Please enter a whole number."), output);
        assertTrue(output.contains("Please enter a date like"), output);
        assertTrue(output.contains("The pick-up date must be between"), output);
        assertEquals(2, count(output, "Rental days must be between"), output);
        assertTrue(output.contains("Car rented successfully"), output);
    }

    @Test
    void lateReturnShowsTheFee() {
        LocalDate dueDate = LocalDate.now().minusDays(2);
        rentals.add(camry, customers.add("Asha", "5550001111"), dueDate.minusDays(1), dueDate);
        String output = run("2", "C001", "9");
        assertTrue(output.contains("It was due on " + dueDate + ". Late fee: $180.00"), output);
    }

    @Test
    void endOfInputExitsCleanly() {
        assertTrue(run().contains("Thank you"));
        assertTrue(run("1", "Asha").contains("Thank you"));
    }

    @Test
    void cancelledOrInvalidRentalDoesNotCreateCustomer() {
        String output = run(
                "1", "Ben", "5550002222", "", "2", "NOPE",
                "1", "Ben", "5550002222", "", "2", "C001", "N",
                "1", "Asha", "5550001111", "", "2", "C001", "Y", "9");
        assertTrue(output.contains("There is no car with ID NOPE."), output);
        assertTrue(output.contains("Rental canceled."), output);
        assertTrue(output.contains("Asha (customer ID CUS1)"), output);
    }

    @Test
    void failedReturnShowsAnErrorAndNoSuccessMessage() {
        String output = run("2", "C001", "9");
        assertTrue(output.contains("Car C001 is not rented."), output);
        assertFalse(output.contains("successfully"), output);
    }

    @Test
    void addSearchListAndRemoveCars() {
        String output = run(
                "5", "v1", "Volvo", "EX30", "cheap", "0", "45.5",
                "3", "b", "vol", "", "1",
                "3", "P", "50", "", "1",
                "3", "x",
                "1", "Asha", "5550001111", "", "2", "C001", "Y",
                "4",
                "6", "c001",
                "6", "v1",
                "7", "9");
        assertTrue(output.contains("Please enter a number, for example 49.99."), output);
        assertTrue(output.contains("Daily price must be more than 0"), output);
        assertTrue(output.contains("Added V1 - Volvo EX30 - $45.50 per day"), output);
        assertTrue(output.contains("Please enter B or P."), output);
        assertTrue(output.contains("C001 - Toyota Camry - $60.00 per day (rented)"), output);
        assertTrue(output.contains("Car C001 is rented or booked and cannot be removed."), output);
        assertTrue(output.contains("Removed V1"), output);
        assertTrue(output.contains("#1 C001 Toyota Camry - Asha (CUS1)"), output);
        assertTrue(output.contains("$120.00 - not returned"), output);
    }

    @Test
    void futureBookingCanBeCancelled() {
        String date = LocalDate.now().plusDays(5).toString();
        String output = run("1", "Asha", "5550001111", date, "2", "C001", "Y", "7",
                "8", "c001", "555-000-1111", date, "7", "9");
        assertTrue(output.contains("$120.00 - booked"), output);
        assertTrue(output.contains("Booking #1 for Asha was cancelled."), output);
        assertTrue(output.contains("$120.00 - cancelled " + LocalDate.now()), output);
    }

    private static int count(String text, String part) {
        return text.split(part, -1).length - 1;
    }

    private String run(String... lines) {
        RentalService rentalService = new RentalService(
                cars, customers, rentals, new NoOpTransactionRunner(), Clock.systemDefaultZone());

        String input = lines.length == 0 ? "" : String.join("\n", lines) + "\n";
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        new ConsoleUi(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(output, true, StandardCharsets.UTF_8),
                new CarService(cars, rentals, new NoOpTransactionRunner(), Clock.systemDefaultZone()), rentalService).run();
        return output.toString(StandardCharsets.UTF_8);
    }
}
