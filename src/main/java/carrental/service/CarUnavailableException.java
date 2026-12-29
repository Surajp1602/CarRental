package carrental.service;

/** The car is currently rented, so it cannot be rented again or removed. */
public class CarUnavailableException extends RentalException {
    public CarUnavailableException(String message) {
        super(message);
    }
}
