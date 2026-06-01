package its.relay.portal.constants;

/**
 * Constants for status values used throughout the application
 * Standardizes status strings to avoid inconsistencies
 */
public final class StatusConstants {

    private StatusConstants() {
        throw new AssertionError("Cannot instantiate constants class");
    }

    // Enable/Disable Status (used in Firestore as "Y"/"N")
    public static final String ENABLED = "Y";
    public static final String DISABLED = "N";

    // Active/Inactive Status
    public static final String ACTIVE = "active";
    public static final String INACTIVE = "inactive";

    // Event Status
    public static final String EVENT_STATUS_ACTIVE = "active";
    public static final String EVENT_STATUS_INACTIVE = "inactive";
    public static final String EVENT_STATUS_SCHEDULED = "scheduled";
    public static final String EVENT_STATUS_COMPLETED = "completed";

    // Group Types
    public static final String GROUP_TYPE_DEFAULT = "default";
    public static final String GROUP_TYPE_CUSTOM = "custom";
}
