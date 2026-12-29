package carrental.service;

/** The car has no rental in progress to return. */
public class CarNotRentedException extends RentalException {
    public CarNotRentedException(String message) {
        super(message);
    }
}
