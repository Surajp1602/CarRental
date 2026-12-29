import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import org.junit.jupiter.api.Test;

class CarRentalSystemTest {

    private final Car camry = new Car("C001", "Toyota", "Camry", 60.0);
    private final Customer asha = new Customer("CUS1", "Asha", "5550001111");

    @Test
    void zeroOrNegativeDaysAreAskedForAgain() {
        String output = runConsole("1", "Asha", "5550001111", "C001", "-5", "0", "2", "Y", "3");
        assertFalse(output.contains("$-300.00"), output);
        assertTrue(output.contains("Total Price: $120.00"), output);
    }

    @Test
    void rentCarRejectsNonPositiveDays() {
        CarRentalSystem system = systemWithCamry();
        assertThrows(IllegalArgumentException.class, () -> system.rentCar(camry, asha, 0));
        assertThrows(IllegalArgumentException.class, () -> system.rentCar(camry, asha, -1));
        assertTrue(camry.isAvailable());
    }

    @Test
    void nonNumericInputDoesNotCrash() {
        String output = runConsole("abc", "1", "Asha", "5550001111", "C001", "two", "2", "Y", "3");
        assertFalse(output.contains("CRASH"), output);
        assertTrue(output.contains("Car rented successfully."), output);
    }

    @Test
    void endOfInputExitsCleanly() {
        assertFalse(runConsole().contains("CRASH"));
        assertFalse(runConsole("1", "Asha").contains("CRASH"));
    }

    @Test
    void cancelledOrInvalidRentalDoesNotCreateCustomer() {
        String output = runConsole(
                "1", "Ben", "5550002222", "NOPE", "2",
                "1", "Ben", "5550002222", "C001", "2", "N",
                "1", "Asha", "5550001111", "C001", "2", "Y", "3");
        assertTrue(output.contains("Customer ID: CUS1"), output);
        assertFalse(output.contains("CUS2") || output.contains("CUS3"), output);
    }

    @Test
    void returningCustomerIsRecognisedByPhoneNumber() {
        String output = runConsole(
                "1", "Asha", "5550001111", "C001", "2", "Y",
                "1", "Asha", "(555) 000-1111", "C002", "2", "Y", "3");
        assertEquals(2, output.split("Customer ID: CUS1", -1).length - 1, output);
        assertFalse(output.contains("CUS2"), output);
    }

    @Test
    void carIdsIgnoreCase() {
        String output = runConsole("1", "Asha", "5550001111", "c001", "2", "Y", "2", "c001", "3");
        assertTrue(output.contains("Car rented successfully."), output);
        assertTrue(output.contains("Car returned successfully by Asha"), output);
    }

    @Test
    void blankNameIsAskedForAgain() {
        String output = runConsole("1", "   ", "Asha", "5550001111", "C001", "2", "Y", "3");
        assertTrue(output.contains("Name cannot be blank."), output);
        assertTrue(output.contains("Customer Name: Asha"), output);
    }

    @Test
    void rentCarReportsWhetherItSucceeded() {
        CarRentalSystem system = systemWithCamry();
        assertTrue(system.rentCar(camry, asha, 2));
        assertFalse(system.rentCar(camry, asha, 2));
    }

    @Test
    void returnCarLeavesCarUntouchedWhenNoRentalExists() {
        CarRentalSystem system = systemWithCamry();
        camry.rent(); // unavailable, but no rental was recorded
        system.returnCar(camry);
        assertFalse(camry.isAvailable());
    }

    private CarRentalSystem systemWithCamry() {
        CarRentalSystem system = new CarRentalSystem();
        system.addCar(camry);
        return system;
    }

    /** Runs the real program with the given lines as keyboard input; a crash is recorded in the output. */
    private static String runConsole(String... lines) {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        String input = lines.length == 0 ? "" : String.join("\n", lines) + "\n";
        try {
            System.setIn(new ByteArrayInputStream(input.getBytes()));
            System.setOut(new PrintStream(captured, true));
            Main.main(new String[0]);
        } catch (RuntimeException e) {
            System.out.println("CRASH: " + e);
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
        return captured.toString();
    }
}
