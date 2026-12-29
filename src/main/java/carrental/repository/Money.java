package carrental.repository;

import java.math.BigDecimal;

/** SQLite has no exact decimal type, so money is stored as a whole number of cents. */
final class Money {
    private Money() {
    }

    static long toCents(BigDecimal amount) {
        return amount.movePointRight(2).longValueExact();
    }

    static BigDecimal fromCents(long cents) {
        return BigDecimal.valueOf(cents, 2);
    }
}
