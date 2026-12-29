package carrental.repository;

/** The database failed in a way the user cannot fix by entering something else. */
public class DataAccessException extends RuntimeException {
    public DataAccessException(Throwable cause) {
        super(cause.getMessage(), cause);
    }
}
