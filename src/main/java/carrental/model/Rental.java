package carrental.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * One rental of one car, which may start in the future. The daily rate is copied from the car so that a rental's
 * price can never change afterwards. returnedOn and lateFee are null until the car is returned,
 * and cancelledOn is null unless the booking was cancelled before it started.
 */
public record Rental(long id, Car car, Customer customer, BigDecimal dailyRate,
                     LocalDate startDate, LocalDate dueDate, LocalDate returnedOn,
                     BigDecimal lateFee, LocalDate cancelledOn) {

    /** True until the car is returned or the booking cancelled, including before the rental starts. */
    public boolean isOpen() {
        return returnedOn == null && cancelledOn == null;
    }

    public boolean hasStartedBy(LocalDate date) {
        return !startDate.isAfter(date);
    }

    /**
     * True if this rental stops the car being rented from start to due. One rental may start on the day
     * another is due, but a car that is not back yet cannot go out again today, even if it is overdue.
     */
    public boolean blocks(LocalDate start, LocalDate due, LocalDate today) {
        LocalDate freeFrom = dueDate.isAfter(today) ? dueDate : today.plusDays(1);
        return isOpen() && startDate.isBefore(due) && start.isBefore(freeFrom);
    }

    public BigDecimal basePrice() {
        return dailyRate.multiply(BigDecimal.valueOf(ChronoUnit.DAYS.between(startDate, dueDate)));
    }

    public Rental returned(LocalDate date, BigDecimal fee) {
        return new Rental(id, car, customer, dailyRate, startDate, dueDate, date, fee, null);
    }

    public Rental cancelled(LocalDate date) {
        return new Rental(id, car, customer, dailyRate, startDate, dueDate, null, null, date);
    }
}
