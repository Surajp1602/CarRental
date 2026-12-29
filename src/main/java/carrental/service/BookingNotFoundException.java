package carrental.service;

/** No future booking matches the details given. */
public class BookingNotFoundException extends RentalException {
    public BookingNotFoundException(String message) {
        super(message);
    }
}
