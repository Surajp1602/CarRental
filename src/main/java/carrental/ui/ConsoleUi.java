package carrental.ui;

import carrental.model.Car;
import carrental.model.Rental;
import carrental.service.CarService;
import carrental.service.InvalidInputException;
import carrental.service.Quote;
import carrental.service.RentalException;
import carrental.service.RentalService;
import carrental.service.Validation;
import java.io.InputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;
import java.util.function.Function;

/** Reads commands and prints results. All decisions are made by the services. */
public class ConsoleUi {
    /** Signals that there is no more input, so the program should finish. */
    private static class EndOfInputException extends RuntimeException {
    }

    private final Scanner in;
    private final PrintStream out;
    private final CarService carService;
    private final RentalService rentalService;

    public ConsoleUi(InputStream in, PrintStream out, CarService carService, RentalService rentalService) {
        this.in = new Scanner(in);
        this.out = out;
        this.carService = carService;
        this.rentalService = rentalService;
    }

    public void run() {
        try {
            boolean running = true;
            while (running) {
                out.println();
                out.println("===== Car Rental System =====");
                out.println("1. Rent a car");
                out.println("2. Return a car");
                out.println("3. Search available cars");
                out.println("4. List all cars");
                out.println("5. Add a car");
                out.println("6. Remove a car");
                out.println("7. Rental history");
                out.println("8. Cancel a booking");
                out.println("9. Exit");
                String choice = ask("Enter your choice: ");
                try {
                    switch (choice) {
                        case "1" -> rentCar();
                        case "2" -> returnCar();
                        case "3" -> searchCars();
                        case "4" -> listCars();
                        case "5" -> addCar();
                        case "6" -> removeCar();
                        case "7" -> showHistory();
                        case "8" -> cancelBooking();
                        case "9" -> running = false;
                        default -> out.println("Invalid choice. Please enter a number from the menu.");
                    }
                } catch (RentalException e) {
                    out.println(e.getMessage());
                }
            }
        } catch (EndOfInputException e) {
            out.println();
        }
        out.println("Thank you for using the Car Rental System!");
    }

    private void rentCar() {
        String name = askUntilValid("Enter your name: ", Validation::name);
        String phone = askUntilValid("Enter your phone number: ", Validation::phone);
        LocalDate startDate = askForStartDate();
        int days = askForDays();
        List<Car> available = carService.searchAvailable(null, null, startDate, days);
        if (available.isEmpty()) {
            out.println("No cars are available for those dates.");
            return;
        }
        out.println("Available cars:");
        available.forEach(car -> out.println(describe(car)));
        String carId = askUntilValid("Enter the car ID you want to rent: ", Validation::carId);

        Quote quote = rentalService.quote(carId, startDate, days);
        out.println("Car: " + quote.car().brand() + " " + quote.car().model());
        out.println("Rental days: " + quote.days());
        out.println("Pick-up date: " + quote.startDate());
        out.println("Due date: " + quote.dueDate());
        out.println("Total price: " + money(quote.totalPrice()));
        if (!ask("Confirm rental (Y/N): ").equalsIgnoreCase("Y")) {
            out.println("Rental canceled.");
            return;
        }

        Rental rental = rentalService.rent(name, phone, carId, startDate, days);
        out.println("Car rented successfully to " + rental.customer().name()
                + " (customer ID " + rental.customer().code() + ").");
    }

    private void returnCar() {
        Rental rental = rentalService.returnCar(ask("Enter the car ID you want to return: "));
        out.println("Car returned successfully by " + rental.customer().name() + ".");
        if (rental.lateFee().signum() > 0) {
            out.println("It was due on " + rental.dueDate() + ". Late fee: " + money(rental.lateFee()));
        }
    }

    private void cancelBooking() {
        String carId = askUntilValid("Enter the car ID of the booking: ", Validation::carId);
        String phone = askUntilValid("Enter the customer's phone number: ", Validation::phone);
        LocalDate startDate = askUntilValid("Enter the pick-up date of the booking: ", ConsoleUi::parseDate);
        Rental booking = rentalService.cancel(carId, phone, startDate);
        out.println("Booking #" + booking.id() + " for " + booking.customer().name() + " was cancelled.");
    }

    private static String status(Rental rental) {
        if (rental.cancelledOn() != null) {
            return "cancelled " + rental.cancelledOn();
        }
        if (rental.returnedOn() != null) {
            return "returned " + rental.returnedOn() + ", late fee " + money(rental.lateFee());
        }
        return rental.hasStartedBy(LocalDate.now()) ? "not returned" : "booked";
    }

    private void searchCars() {
        String type = ask("Search by (B)rand or maximum (P)rice: ").toUpperCase(Locale.ROOT);
        List<Car> found;
        switch (type) {
            case "B" -> {
                String brand = askUntilValid("Brand: ", Validation::brand);
                found = carService.searchAvailable(brand, null, askForStartDate(), askForDays());
            }
            case "P" -> {
                BigDecimal price = askForPrice("Maximum daily price: ");
                found = carService.searchAvailable(null, price, askForStartDate(), askForDays());
            }
            default -> throw new InvalidInputException("Please enter B or P.");
        }
        if (found.isEmpty()) {
            out.println("No available cars match.");
        }
        found.forEach(car -> out.println(describe(car)));
    }

    private void listCars() {
        List<Car> cars = carService.allCars();
        List<Car> available = carService.availableToday();
        if (cars.isEmpty()) {
            out.println("There are no cars.");
        }
        for (Car car : cars) {
            out.println(describe(car) + (available.contains(car) ? "" : " (rented)"));
        }
    }

    private void addCar() {
        String id = askUntilValid("Car ID: ", Validation::carId);
        String brand = askUntilValid("Brand: ", Validation::brand);
        String model = askUntilValid("Model: ", Validation::model);
        BigDecimal price = askForPrice("Daily price: ");
        out.println("Added " + describe(carService.addCar(id, brand, model, price)));
    }

    private void removeCar() {
        Car car = carService.removeCar(ask("Enter the car ID you want to remove: "));
        out.println("Removed " + describe(car));
    }

    private void showHistory() {
        List<Rental> history = rentalService.history();
        if (history.isEmpty()) {
            out.println("There are no rentals yet.");
        }
        for (Rental rental : history) {
            out.println("#" + rental.id() + " " + rental.car().id() + " " + rental.car().brand() + " "
                    + rental.car().model() + " - " + rental.customer().name() + " (" + rental.customer().code() + ") - "
                    + rental.startDate() + " to " + rental.dueDate() + " - " + money(rental.basePrice())
                    + " - " + status(rental));
        }
    }

    /** An empty answer gives null, which the services treat as today. */
    private LocalDate askForStartDate() {
        return askUntilValid("Pick-up date, for example 2027-01-31 (empty for today): ",
                text -> text.isEmpty() ? null : Validation.startDate(parseDate(text), LocalDate.now()));
    }

    private int askForDays() {
        return askUntilValid("Enter the number of days: ", text -> Validation.days(parseInt(text)));
    }

    private static String describe(Car car) {
        return car.id() + " - " + car.brand() + " " + car.model() + " - " + money(car.dailyRate()) + " per day";
    }

    private BigDecimal askForPrice(String prompt) {
        return askUntilValid(prompt, text -> Validation.dailyPrice(parseDecimal(text)));
    }

    private String ask(String prompt) {
        out.print(prompt);
        if (!in.hasNextLine()) {
            throw new EndOfInputException();
        }
        return in.nextLine().trim();
    }

    /** Repeats the question until the rule accepts the answer. */
    private <T> T askUntilValid(String prompt, Function<String, T> rule) {
        while (true) {
            try {
                return rule.apply(ask(prompt));
            } catch (InvalidInputException e) {
                out.println(e.getMessage());
            }
        }
    }

    private static int parseInt(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new InvalidInputException("Please enter a whole number.");
        }
    }

    private static LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new InvalidInputException("Please enter a date like 2027-01-31.");
        }
    }

    private static BigDecimal parseDecimal(String text) {
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException e) {
            throw new InvalidInputException("Please enter a number, for example 49.99.");
        }
    }

    private static String money(BigDecimal amount) {
        return "$" + amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
