package carrental.service;

/** The car is rented or booked, so it cannot be rented for those dates or removed. */
public class CarUnavailableException extends RentalException {
    public CarUnavailableException(String message) {
        super(message);
    }
}
