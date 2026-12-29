package carrental.api;

import carrental.model.Car;
import carrental.model.Rental;
import carrental.service.CarService;
import carrental.service.Quote;
import carrental.service.RentalService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints anyone can use. Responses never include a stored name or phone number. */
@RestController
@RequestMapping("/api")
public class RentalController {
    public record QuoteResponse(Car car, int days, LocalDate startDate, LocalDate dueDate, BigDecimal totalPrice) {
        static QuoteResponse from(Quote quote) {
            return new QuoteResponse(quote.car(), quote.days(), quote.startDate(), quote.dueDate(),
                    quote.totalPrice());
        }
    }

    public record RentRequest(String name, String phone, String carId, LocalDate startDate, Integer days) {
    }

    public record RentResponse(long rentalId, String customerId, Car car, LocalDate startDate, LocalDate dueDate,
                               BigDecimal totalPrice) {
        static RentResponse from(Rental rental) {
            return new RentResponse(rental.id(), rental.customer().code(), rental.car(), rental.startDate(),
                    rental.dueDate(), rental.basePrice());
        }
    }

    public record ReturnRequest(String carId, String phone) {
    }

    public record ReturnResponse(long rentalId, Car car, LocalDate dueDate, LocalDate returnedOn,
                                 BigDecimal lateFee) {
        static ReturnResponse from(Rental rental) {
            return new ReturnResponse(rental.id(), rental.car(), rental.dueDate(), rental.returnedOn(),
                    rental.lateFee());
        }
    }

    public record CancelRequest(String carId, String phone, LocalDate startDate) {
    }

    public record CancelResponse(long rentalId, Car car, LocalDate startDate, LocalDate dueDate,
                                 LocalDate cancelledOn) {
        static CancelResponse from(Rental rental) {
            return new CancelResponse(rental.id(), rental.car(), rental.startDate(), rental.dueDate(),
                    rental.cancelledOn());
        }
    }

    private final CarService carService;
    private final RentalService rentalService;

    public RentalController(CarService carService, RentalService rentalService) {
        this.carService = carService;
        this.rentalService = rentalService;
    }

    /** Without dates, this finds cars that are free today. */
    @GetMapping("/cars")
    public List<Car> availableCars(@RequestParam(required = false) String brand,
                                   @RequestParam(required = false) BigDecimal maxPrice,
                                   @RequestParam(required = false) LocalDate startDate,
                                   @RequestParam(defaultValue = "1") int days) {
        // An empty search box means "any brand".
        return carService.searchAvailable(brand == null || brand.isBlank() ? null : brand, maxPrice, startDate, days);
    }

    @GetMapping("/cars/{id}/quote")
    public QuoteResponse quote(@PathVariable String id, @RequestParam(required = false) LocalDate startDate,
                               @RequestParam int days) {
        return QuoteResponse.from(rentalService.quote(id, startDate, days));
    }

    @PostMapping("/rentals")
    @ResponseStatus(HttpStatus.CREATED)
    public RentResponse rent(@RequestBody RentRequest request) {
        int days = request.days() == null ? 0 : request.days(); // the service rejects 0 with a clear message
        return RentResponse.from(rentalService.rent(
                request.name(), request.phone(), request.carId(), request.startDate(), days));
    }

    @PostMapping("/returns")
    public ReturnResponse returnCar(@RequestBody ReturnRequest request) {
        return ReturnResponse.from(rentalService.returnCar(request.carId(), request.phone()));
    }

    @PostMapping("/cancellations")
    public CancelResponse cancel(@RequestBody CancelRequest request) {
        return CancelResponse.from(rentalService.cancel(request.carId(), request.phone(), request.startDate()));
    }
}
