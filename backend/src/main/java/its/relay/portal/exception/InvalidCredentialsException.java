package its.relay.portal.exception;

/**
 * Exception thrown when authentication credentials are invalid
 */
public class InvalidCredentialsException extends ServiceException {

    public InvalidCredentialsException() {
        super("Invalid credentials provided", "INVALID_CREDENTIALS");
    }

    public InvalidCredentialsException(String message) {
        super(message, "INVALID_CREDENTIALS");
    }

    public InvalidCredentialsException(String message, Throwable cause) {
        super(message, "INVALID_CREDENTIALS", cause);
    }
}
