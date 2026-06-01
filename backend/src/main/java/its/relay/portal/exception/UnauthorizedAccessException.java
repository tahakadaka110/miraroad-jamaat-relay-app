package its.relay.portal.exception;

/**
 * Exception thrown when a user attempts to access a resource without proper authorization
 */
public class UnauthorizedAccessException extends ServiceException {

    public UnauthorizedAccessException() {
        super("Unauthorized access", "UNAUTHORIZED");
    }

    public UnauthorizedAccessException(String message) {
        super(message, "UNAUTHORIZED");
    }

    public UnauthorizedAccessException(String message, Throwable cause) {
        super(message, "UNAUTHORIZED", cause);
    }
}
