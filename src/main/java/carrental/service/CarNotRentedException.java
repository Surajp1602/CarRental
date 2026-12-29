package carrental.service;

/** The car has no active rental to return. */
public class CarNotRentedException extends RentalException {
    public CarNotRentedException(String message) {
        super(message);
    }
}
