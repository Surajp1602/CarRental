package carrental.repository;

import java.util.function.Supplier;

public interface TransactionRunner {
    /** Runs the work so that either all of its changes are saved or, if it throws, none are. */
    <T> T inTransaction(Supplier<T> work);
}
