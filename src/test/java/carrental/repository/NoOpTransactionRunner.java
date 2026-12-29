package carrental.repository;

import java.util.function.Supplier;

/** Runs the work directly; real transactions are covered by the integration tests. */
public class NoOpTransactionRunner implements TransactionRunner {
    @Override
    public <T> T inTransaction(Supplier<T> work) {
        return work.get();
    }
}
