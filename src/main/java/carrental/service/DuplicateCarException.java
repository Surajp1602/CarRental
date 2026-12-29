package carrental.service;

/** The ID for a new car is already taken. */
public class DuplicateCarException extends RentalException {
    public DuplicateCarException(String message) {
        super(message);
    }
}
