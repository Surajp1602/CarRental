package carrental.service;

/** A single value, such as a name or a number of days, is not acceptable. */
public class InvalidInputException extends RentalException {
    public InvalidInputException(String message) {
        super(message);
    }
}
