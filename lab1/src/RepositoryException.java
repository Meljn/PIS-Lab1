import java.sql.SQLException;

final class RepositoryException extends IllegalStateException {
    private static final long serialVersionUID = 1L;
    private final boolean referenceConflict;

    RepositoryException(String message, SQLException cause) {
        super(message, cause);
        referenceConflict = "23503".equals(cause.getSQLState());
    }

    boolean referenceConflict() {
        return referenceConflict;
    }
}
