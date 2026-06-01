package its.relay.portal.constants;

/**
 * Constants for validation rules, limits, and constraints
 * Centralizes validation logic parameters
 */
public final class ValidationConstants {

    private ValidationConstants() {
        throw new AssertionError("Cannot instantiate constants class");
    }

    // ITS Number Validation
    public static final int ITS_NUMBER_LENGTH = 8;
    public static final String ITS_NUMBER_PATTERN = "^[0-9]{8}$";

    // Phone Number Validation
    public static final int PHONE_MIN_LENGTH = 10;
    public static final int PHONE_MAX_LENGTH = 15;
    public static final String PHONE_PATTERN = "^[0-9]{10,15}$";

    // Name Validation
    public static final int NAME_MIN_LENGTH = 1;
    public static final int NAME_MAX_LENGTH = 100;

    // Password Validation (Admin)
    public static final int PASSWORD_MIN_LENGTH = 6;
    public static final int PASSWORD_MAX_LENGTH = 100;

    // Event Validation
    public static final int EVENT_TITLE_MIN_LENGTH = 1;
    public static final int EVENT_TITLE_MAX_LENGTH = 200;
    public static final int EVENT_DESCRIPTION_MAX_LENGTH = 1000;
    public static final int VIDEO_ID_MIN_LENGTH = 1;
    public static final int VIDEO_ID_MAX_LENGTH = 100;

    // Group Validation
    public static final int GROUP_NAME_MIN_LENGTH = 1;
    public static final int GROUP_NAME_MAX_LENGTH = 100;
    public static final int GROUP_DESCRIPTION_MAX_LENGTH = 500;
    public static final int GROUP_ID_MIN_LENGTH = 1;
    public static final int GROUP_ID_MAX_LENGTH = 50;

    // JWT Validation
    public static final int JWT_SECRET_MIN_LENGTH = 32;

    // Bulk Operations
    public static final int BULK_CREATE_MAX_USERS = 1000;
    public static final int BATCH_OPERATION_MAX_SIZE = 500;

    // Pagination
    public static final int DEFAULT_PAGE_SIZE = 50;
    public static final int MAX_PAGE_SIZE = 500;
}
