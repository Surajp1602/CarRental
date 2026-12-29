package carrental.service;

import carrental.model.Car;
import java.math.BigDecimal;
import java.time.LocalDate;

/** The price shown to the customer before anything is saved. */
public record Quote(Car car, int days, LocalDate startDate, LocalDate dueDate, BigDecimal totalPrice) {
}
