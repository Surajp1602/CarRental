import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

class Car {
    private String carId;
    private String brand;
    private String model;
    private double basePricePerDay;
    private boolean isAvailable;

    public Car(String carId, String brand, String model, double basePricePerDay) {
        this.carId = carId;
        this.brand = brand;
        this.model = model;
        this.basePricePerDay = basePricePerDay;
        this.isAvailable = true;
    }
    public String getCarId() {
        return carId;
    }

    public String getBrand() {
        return brand;
    }

    public String getModel() {
        return model;
    }

    public double calculatePrice(int rentalDays) {
        return basePricePerDay * rentalDays;
    }

    public boolean isAvailable() {
        return isAvailable;
    }

    public void rent() {
        isAvailable = false;
    }

    public void returnCar() {
        isAvailable = true;
    }
}

class Customer {
    private String customerId;
    private String name;
    private String phone;

    public Customer(String customerId, String name, String phone) {
        this.customerId = customerId;
        this.name = name;
        this.phone = phone;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getPhone() {
        return phone;
    }

    public String getName() {
        return name;
    }
}

class Rental {
    private Car car;
    private Customer customer;
    private int days;

    public Rental(Car car, Customer customer, int days) {
        this.car = car;
        this.customer = customer;
        this.days = days;
    }

    public Car getCar() {
        return car;
    }

    public Customer getCustomer() {
        return customer;
    }

    public int getDays() {
        return days;
    }
}

class CarRentalSystem {
    /** Signals that there is no more keyboard input, so the program should finish. */
    private static class EndOfInputException extends RuntimeException {
    }

    private final List<Car> cars = new ArrayList<>();
    private final List<Customer> customers = new ArrayList<>();
    private final List<Rental> rentals = new ArrayList<>();

    public void addCar(Car car) {
        cars.add(car);
    }

    /** Returns true if the car was rented, false if it was not available. */
    public boolean rentCar(Car car, Customer customer, int days) {
        if (days <= 0) {
            throw new IllegalArgumentException("Rental days must be at least 1.");
        }
        if (!car.isAvailable()) {
            return false;
        }
        car.rent();
        rentals.add(new Rental(car, customer, days));
        return true;
    }

    /** Ends the car's rental and returns it, or returns null if the car has no rental. */
    public Rental returnCar(Car car) {
        for (Rental rental : rentals) {
            if (rental.getCar() == car) {
                rentals.remove(rental);
                car.returnCar();
                return rental;
            }
        }
        return null;
    }

    public void menu() {
        Scanner scanner = new Scanner(System.in);
        try {
            boolean running = true;
            while (running) {
                System.out.println("===== Car Rental System =====");
                System.out.println("1. Rent a Car");
                System.out.println("2. Return a Car");
                System.out.println("3. Exit");

                switch (readInt(scanner, "Enter your choice: ")) {
                    case 1 -> rentMenu(scanner);
                    case 2 -> returnMenu(scanner);
                    case 3 -> running = false;
                    default -> System.out.println("Invalid choice. Please enter a valid option.");
                }
            }
        } catch (EndOfInputException e) {
            System.out.println("\nEnd of input.");
        }
        System.out.println("\nThank you for using the Car Rental System!");
    }

    private void rentMenu(Scanner scanner) {
        System.out.println("\n== Rent a Car ==\n");
        String name = readLine(scanner, "Enter your name: ");
        while (name.isBlank()) {
            System.out.println("Name cannot be blank.");
            name = readLine(scanner, "Enter your name: ");
        }
        String phone = normalisePhone(readLine(scanner, "Enter your phone number: "));
        while (!phone.matches("\\+?\\d{7,15}")) {
            System.out.println("Enter a phone number with 7 to 15 digits.");
            phone = normalisePhone(readLine(scanner, "Enter your phone number: "));
        }

        System.out.println("\nAvailable Cars:");
        for (Car car : cars) {
            if (car.isAvailable()) {
                System.out.println(car.getCarId() + " - " + car.getBrand() + " " + car.getModel());
            }
        }

        String carId = readLine(scanner, "\nEnter the car ID you want to rent: ");
        int days = readInt(scanner, "Enter the number of days for rental: ");
        while (days <= 0) {
            System.out.println("Rental days must be at least 1.");
            days = readInt(scanner, "Enter the number of days for rental: ");
        }

        Car car = findCar(carId);
        if (car == null || !car.isAvailable()) {
            System.out.println("\nInvalid car selection or car not available for rent.");
            return;
        }

        System.out.println("\n== Rental Information ==\n");
        System.out.println("Customer Name: " + name);
        System.out.println("Car: " + car.getBrand() + " " + car.getModel());
        System.out.println("Rental Days: " + days);
        System.out.printf("Total Price: $%.2f%n", car.calculatePrice(days));

        if (!readLine(scanner, "\nConfirm rental (Y/N): ").equalsIgnoreCase("Y")) {
            System.out.println("\nRental canceled.");
            return;
        }

        Customer customer = findOrCreateCustomer(name, phone);
        if (rentCar(car, customer, days)) {
            System.out.println("\nCar rented successfully.");
            System.out.println("Customer ID: " + customer.getCustomerId());
        } else {
            System.out.println("\nCar is not available for rent.");
        }
    }

    private void returnMenu(Scanner scanner) {
        System.out.println("\n== Return a Car ==\n");
        Car car = findCar(readLine(scanner, "Enter the car ID you want to return: "));
        Rental rental = car == null ? null : returnCar(car);
        if (rental == null) {
            System.out.println("Invalid car ID or car is not rented.");
        } else {
            System.out.println("Car returned successfully by " + rental.getCustomer().getName());
        }
    }

    private Car findCar(String carId) {
        for (Car car : cars) {
            if (car.getCarId().equalsIgnoreCase(carId)) {
                return car;
            }
        }
        return null;
    }

    private Customer findOrCreateCustomer(String name, String phone) {
        for (Customer customer : customers) {
            if (customer.getPhone().equals(phone)) {
                return customer;
            }
        }
        Customer customer = new Customer("CUS" + (customers.size() + 1), name, phone);
        customers.add(customer);
        return customer;
    }

    private static String normalisePhone(String phone) {
        return phone.replaceAll("[\\s()-]", "");
    }

    private static String readLine(Scanner scanner, String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            throw new EndOfInputException();
        }
        return scanner.nextLine().trim();
    }

    private static int readInt(Scanner scanner, String prompt) {
        while (true) {
            try {
                return Integer.parseInt(readLine(scanner, prompt));
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }
}

public class Main{
    public static void main(String[] args) {
        CarRentalSystem rentalSystem = new CarRentalSystem();

        Car car1 = new Car("C001", "Toyota", "Camry", 60.0); // Different base price per day for each car
        Car car2 = new Car("C002", "Honda", "Accord", 70.0);
        Car car3 = new Car("C003", "Mahindra", "Thar", 150.0);
        rentalSystem.addCar(car1);
        rentalSystem.addCar(car2);
        rentalSystem.addCar(car3);

        rentalSystem.menu();
    }

}
