package carrental.api;

import carrental.model.Car;
import carrental.model.Rental;
import carrental.service.CarService;
import carrental.service.RentalService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints for the admin. SecurityConfig blocks this whole path for everyone else. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    public record AddCarRequest(String id, String brand, String model, BigDecimal dailyRate) {
    }

    public record FleetCar(Car car, boolean availableToday) {
    }

    public record HistoryEntry(long rentalId, Car car, String customerId, String customerName, String customerPhone,
                               LocalDate startDate, LocalDate dueDate, LocalDate returnedOn,
                               BigDecimal basePrice, BigDecimal lateFee, LocalDate cancelledOn) {
        static HistoryEntry from(Rental rental) {
            return new HistoryEntry(rental.id(), rental.car(), rental.customer().code(), rental.customer().name(),
                    rental.customer().phone(), rental.startDate(), rental.dueDate(), rental.returnedOn(),
                    rental.basePrice(), rental.lateFee(), rental.cancelledOn());
        }
    }

    private final CarService carService;
    private final RentalService rentalService;

    public AdminController(CarService carService, RentalService rentalService) {
        this.carService = carService;
        this.rentalService = rentalService;
    }

    /** Lets the frontend ask whether it is logged in: 204 if so, otherwise 401. */
    @GetMapping("/session")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void session() {
    }

    @GetMapping("/cars")
    public List<FleetCar> allCars() {
        List<Car> available = carService.availableToday();
        return carService.allCars().stream().map(car -> new FleetCar(car, available.contains(car))).toList();
    }

    @PostMapping("/cars")
    @ResponseStatus(HttpStatus.CREATED)
    public Car addCar(@RequestBody AddCarRequest request) {
        return carService.addCar(request.id(), request.brand(), request.model(), request.dailyRate());
    }

    @DeleteMapping("/cars/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeCar(@PathVariable String id) {
        carService.removeCar(id);
    }

    @GetMapping("/rentals")
    public List<HistoryEntry> history() {
        return rentalService.history().stream().map(HistoryEntry::from).toList();
    }
}
