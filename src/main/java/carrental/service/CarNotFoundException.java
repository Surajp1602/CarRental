package carrental.service;

/** No car has the given ID. */
public class CarNotFoundException extends RentalException {
    public CarNotFoundException(String message) {
        super(message);
    }
}
