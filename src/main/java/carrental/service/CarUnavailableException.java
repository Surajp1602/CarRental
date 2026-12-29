package carrental.service;

/** The car is currently rented. */
public class CarUnavailableException extends RentalException {
    public CarUnavailableException(String message) {
        super(message);
    }
}
