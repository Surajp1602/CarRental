package carrental.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

/** Input rules, kept in one place: the services enforce them and the UI uses them to ask again. */
public final class Validation {
    /** A sanity limit that catches typing mistakes such as 3000 instead of 30. */
    public static final int MAX_RENTAL_DAYS = 365;

    public static final int MAX_DAYS_AHEAD = 365;
    public static final BigDecimal MAX_DAILY_PRICE = new BigDecimal("100000.00");

    private static final int MAX_TEXT_LENGTH = 100;

    private Validation() {
    }

    public static String name(String name) {
        return notBlank("Name", name);
    }

    public static String brand(String brand) {
        return notBlank("Brand", brand);
    }

    public static String model(String model) {
        return notBlank("Model", model);
    }

    public static BigDecimal dailyPrice(BigDecimal price) {
        if (price == null || price.signum() <= 0 || price.compareTo(MAX_DAILY_PRICE) > 0) {
            throw new InvalidInputException("Daily price must be more than 0 and at most " + MAX_DAILY_PRICE + ".");
        }
        if (price.stripTrailingZeros().scale() > 2) {
            throw new InvalidInputException("Daily price can have at most 2 decimal places.");
        }
        return price.setScale(2);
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

    /** Null means today. */
    public static LocalDate startDate(LocalDate startDate, LocalDate today) {
        if (startDate == null) {
            return today;
        }
        if (startDate.isBefore(today) || startDate.isAfter(today.plusDays(MAX_DAYS_AHEAD))) {
            throw new InvalidInputException(
                    "The pick-up date must be between today and " + MAX_DAYS_AHEAD + " days from now.");
        }
        return startDate;
    }

    /** Car IDs are stored in upper case, which makes lookups ignore case. */
    public static String carId(String carId) {
        return notBlank("Car ID", carId).toUpperCase(Locale.ROOT);
    }

    private static String notBlank(String field, String value) {
        if (value == null || value.isBlank()) {
            throw new InvalidInputException(field + " cannot be blank.");
        }
        if (value.trim().length() > MAX_TEXT_LENGTH) {
            throw new InvalidInputException(field + " cannot be longer than " + MAX_TEXT_LENGTH + " characters.");
        }
        return value.trim();
    }
}
