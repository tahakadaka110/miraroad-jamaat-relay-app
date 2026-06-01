package its.relay.portal.constants;

/**
 * Constants for error messages, success messages, and user-facing strings
 * Centralizes all message strings for consistency and easier i18n in the future
 */
public final class MessageConstants {

    private MessageConstants() {
        throw new AssertionError("Cannot instantiate constants class");
    }

    // Authentication Messages
    public static final String AUTH_INVALID_ITS = "Invalid ITS Number";
    public static final String AUTH_USER_DISABLED = "ITS Number has been disabled";
    public static final String AUTH_ALREADY_ACTIVE = "User already logged in on another device";
    public static final String AUTH_LOGIN_SUCCESS = "Login successful";
    public static final String AUTH_LOGOUT_SUCCESS = "Logged out";
    public static final String AUTH_SESSION_FAILED = "Failed to create session";
    public static final String AUTH_INVALID_TOKEN = "Invalid or expired token";
    public static final String AUTH_MISSING_HEADER = "Missing or invalid Authorization header";
    public static final String AUTH_TOKEN_VALID = "Token is valid";
    public static final String AUTH_VALIDATION_FAILED = "Token validation failed";
    public static final String AUTH_INVALID_CREDENTIALS = "Invalid credentials";

    // Admin Authentication Messages
    public static final String ADMIN_INVALID_ITS = "Invalid admin ITS number";
    public static final String ADMIN_INVALID_PASSWORD = "Invalid password";
    public static final String ADMIN_LOGIN_SUCCESS = "Admin login successful";
    public static final String ADMIN_UNAUTHORIZED = "Unauthorized access";

    // User Management Messages
    public static final String USER_CREATED = "User created successfully";
    public static final String USER_UPDATED = "User updated successfully";
    public static final String USER_DELETED = "User deleted successfully";
    public static final String USER_NOT_FOUND = "User not found";
    public static final String USER_ALREADY_EXISTS = "User with this ITS number already exists";
    public static final String USER_ENABLED = "User enabled successfully";
    public static final String USER_DISABLED = "User disabled successfully";
    public static final String USERS_ENABLED_ALL = "All users enabled successfully";
    public static final String USERS_DISABLED_ALL = "All users disabled successfully";
    public static final String USERS_BULK_CREATED = "Bulk users created successfully";
    public static final String USER_CREATION_FAILED = "Failed to create user";
    public static final String USER_UPDATE_FAILED = "Failed to update user";
    public static final String USER_DELETE_FAILED = "Failed to delete user";

    // Group Management Messages
    public static final String GROUP_CREATED = "Group created successfully";
    public static final String GROUP_UPDATED = "Group updated successfully";
    public static final String GROUP_DELETED = "Group deleted successfully";
    public static final String GROUP_NOT_FOUND = "Group not found";
    public static final String GROUP_ALREADY_EXISTS = "Group with this ID already exists";
    public static final String GROUP_CANNOT_DELETE_DEFAULT = "Cannot delete default group";
    public static final String GROUP_MEMBER_ADDED = "Member added to group successfully";
    public static final String GROUP_MEMBER_REMOVED = "Member removed from group successfully";
    public static final String GROUP_MEMBER_ALREADY_EXISTS = "User is already a member of this group";
    public static final String GROUP_CREATION_FAILED = "Failed to create group";
    public static final String GROUP_UPDATE_FAILED = "Failed to update group";
    public static final String GROUP_DELETE_FAILED = "Failed to delete group";

    // Event Management Messages
    public static final String EVENT_CREATED = "Event created successfully";
    public static final String EVENT_UPDATED = "Event updated successfully";
    public static final String EVENT_DELETED = "Event deleted successfully";
    public static final String EVENT_NOT_FOUND = "Event not found";
    public static final String EVENT_ACTIVATED = "Event activated successfully";
    public static final String EVENT_DEACTIVATED = "Event deactivated successfully";
    public static final String EVENT_ALREADY_ACTIVE = "Another event is already active";
    public static final String EVENT_INVALID_STATE = "Invalid event state transition";
    public static final String EVENT_CREATION_FAILED = "Failed to create event";
    public static final String EVENT_UPDATE_FAILED = "Failed to update event";
    public static final String EVENT_DELETE_FAILED = "Failed to delete event";
    public static final String EVENT_NO_ACTIVE = "No active event available";

    // Settings Messages
    public static final String SETTINGS_UPDATED = "Settings updated successfully";
    public static final String SETTINGS_FETCH_FAILED = "Failed to retrieve settings";
    public static final String SETTINGS_UPDATE_FAILED = "Failed to update settings";

    // Stream Messages
    public static final String STREAM_FETCH_FAILED = "Failed to fetch stream info";

    // Validation Messages
    public static final String VALIDATION_ITS_REQUIRED = "ITS number is required";
    public static final String VALIDATION_ITS_INVALID = "ITS number must be 8 digits";
    public static final String VALIDATION_NAME_REQUIRED = "Name is required";
    public static final String VALIDATION_PHONE_REQUIRED = "Phone number is required";
    public static final String VALIDATION_PHONE_INVALID = "Invalid phone number format";
    public static final String VALIDATION_PASSWORD_REQUIRED = "Password is required";
    public static final String VALIDATION_PASSWORD_TOO_SHORT = "Password must be at least 6 characters";
    public static final String VALIDATION_TITLE_REQUIRED = "Title is required";
    public static final String VALIDATION_VIDEO_ID_REQUIRED = "Video ID is required";
    public static final String VALIDATION_GROUP_ID_REQUIRED = "Group ID is required";
    public static final String VALIDATION_GROUP_NAME_REQUIRED = "Group name is required";
    public static final String VALIDATION_START_DATE_REQUIRED = "Start date is required";
    public static final String VALIDATION_END_DATE_REQUIRED = "End date is required";
    public static final String VALIDATION_INVALID_DATE_RANGE = "End date must be after start date";

    // General Messages
    public static final String INTERNAL_SERVER_ERROR = "Internal server error";
    public static final String OPERATION_SUCCESS = "Operation completed successfully";
    public static final String OPERATION_FAILED = "Operation failed";
    public static final String INVALID_REQUEST = "Invalid request";
}
