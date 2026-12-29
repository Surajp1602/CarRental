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
import java.util.List;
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
                out.println("3. Exit");
                String choice = ask("Enter your choice: ");
                try {
                    switch (choice) {
                        case "1" -> rentCar();
                        case "2" -> returnCar();
                        case "3" -> running = false;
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
        List<Car> available = carService.availableCars();
        if (available.isEmpty()) {
            out.println("No cars are available.");
            return;
        }
        String name = askUntilValid("Enter your name: ", Validation::name);
        String phone = askUntilValid("Enter your phone number: ", Validation::phone);
        out.println("Available cars:");
        available.forEach(this::printCar);
        String carId = askUntilValid("Enter the car ID you want to rent: ", Validation::carId);
        int days = askUntilValid("Enter the number of days: ", text -> Validation.days(parseInt(text)));

        Quote quote = rentalService.quote(carId, days);
        out.println("Car: " + quote.car().brand() + " " + quote.car().model());
        out.println("Rental days: " + quote.days());
        out.println("Due date: " + quote.dueDate());
        out.println("Total price: " + money(quote.totalPrice()));
        if (!ask("Confirm rental (Y/N): ").equalsIgnoreCase("Y")) {
            out.println("Rental canceled.");
            return;
        }

        Rental rental = rentalService.rent(name, phone, carId, days);
        out.println("Car rented successfully to " + rental.customer().name()
                + " (customer ID " + rental.customer().code() + ").");
    }

    private void returnCar() {
        Rental rental = rentalService.returnCar(ask("Enter the car ID you want to return: "));
        out.println("Car returned successfully by " + rental.customer().name() + ".");
    }

    private void printCar(Car car) {
        out.println(car.id() + " - " + car.brand() + " " + car.model() + " - " + money(car.dailyRate()) + " per day");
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

    private static String money(BigDecimal amount) {
        return "$" + amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
