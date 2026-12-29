package carrental.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * One rental of one car. The daily rate is copied from the car so that a rental's
 * price can never change afterwards. returnedOn and lateFee are null while the car is still out.
 */
public record Rental(long id, Car car, Customer customer, BigDecimal dailyRate,
                     LocalDate startDate, LocalDate dueDate, LocalDate returnedOn,
                     BigDecimal lateFee) {

    public boolean isActive() {
        return returnedOn == null;
    }

    public BigDecimal basePrice() {
        return dailyRate.multiply(BigDecimal.valueOf(ChronoUnit.DAYS.between(startDate, dueDate)));
    }

    public Rental returned(LocalDate date, BigDecimal fee) {
        return new Rental(id, car, customer, dailyRate, startDate, dueDate, date, fee);
    }
}
