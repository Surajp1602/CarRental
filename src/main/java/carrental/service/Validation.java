package carrental.service;

import java.util.Locale;

/** Input rules, kept in one place: the services enforce them and the UI uses them to ask again. */
public final class Validation {
    /** A sanity limit that catches typing mistakes such as 3000 instead of 30. */
    public static final int MAX_RENTAL_DAYS = 365;

    private Validation() {
    }

    public static String name(String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidInputException("Name cannot be blank.");
        }
        return name.trim();
    }

    /** Removes spaces, dashes and brackets, so one number always looks the same. */
    public static String phone(String phone) {
        String cleaned = phone == null ? "" : phone.replaceAll("[\\s()-]", "");
        if (!cleaned.matches("\\+?\\d{7,15}")) {
            throw new InvalidInputException("Enter a phone number with 7 to 15 digits.");
        }
        return cleaned;
    }

    public static int days(int days) {
        if (days < 1 || days > MAX_RENTAL_DAYS) {
            throw new InvalidInputException("Rental days must be between 1 and " + MAX_RENTAL_DAYS + ".");
        }
        return days;
    }

    /** Car IDs are stored in upper case, which makes lookups ignore case. */
    public static String carId(String carId) {
        if (carId == null || carId.isBlank()) {
            throw new InvalidInputException("Car ID cannot be blank.");
        }
        return carId.trim().toUpperCase(Locale.ROOT);
    }
}
