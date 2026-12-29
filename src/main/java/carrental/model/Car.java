package carrental.model;

import java.math.BigDecimal;

public record Car(String id, String brand, String model, BigDecimal dailyRate) {
}
