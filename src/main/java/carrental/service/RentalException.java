package carrental.service;

/** An operation the business rules do not allow. The message is safe to show to the user. */
public class RentalException extends RuntimeException {
    public RentalException(String message) {
        super(message);
    }
}
