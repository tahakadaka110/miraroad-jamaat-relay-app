package its.relay.portal.constants;

/**
 * Constants for Firestore collection and field names
 * Centralizes all database-related string constants to avoid magic strings
 */
public final class FirestoreConstants {

    private FirestoreConstants() {
        throw new AssertionError("Cannot instantiate constants class");
    }

    // Collection Names
    public static final String COLLECTION_USERS = "users";
    public static final String COLLECTION_GROUPS = "groups";
    public static final String COLLECTION_EVENTS = "events";
    public static final String COLLECTION_ADMINS = "admins";
    public static final String COLLECTION_LIVE_STREAMS = "liveStreams";
    public static final String COLLECTION_JAMAAT_SETTINGS = "settings";
    public static final String COLLECTION_REGISTRATION_REQUESTS = "registration_requests";
    public static final String COLLECTION_EVENT_USER_LOGINS = "event_user_logins";

    // User Fields
    public static final String FIELD_ITS_NUMBER = "itsNumber";
    public static final String FIELD_NAME = "name";
    public static final String FIELD_PHONE = "phone";
    public static final String FIELD_ENABLED = "enable";
    public static final String FIELD_ACTIVE = "active";
    public static final String FIELD_TOKEN = "token";
    public static final String FIELD_GROUPS = "groups";
    public static final String FIELD_LAST_ACTIVITY = "lastActivity";
    public static final String FIELD_UPDATED_AT = "updatedAt";
    public static final String FIELD_CREATED_AT = "createdAt";

    // Group Fields
    public static final String FIELD_GROUP_ID = "groupId";
    public static final String FIELD_DESCRIPTION = "description";
    public static final String FIELD_TYPE = "type";
    public static final String FIELD_IS_DEFAULT = "isDefault";
    public static final String FIELD_CREATED_BY = "createdBy";
    public static final String FIELD_MEMBER_COUNT = "memberCount";

    // Event Fields
    public static final String FIELD_EVENT_ID = "eventId";
    public static final String FIELD_TITLE = "title";
    public static final String FIELD_VIDEO_ID = "videoId";
    public static final String FIELD_STATUS = "status";
    public static final String FIELD_START_DATE_TIME = "startDateTime";
    public static final String FIELD_END_DATE_TIME = "endDateTime";
    public static final String FIELD_IS_RESTRICTED = "isRestricted";
    public static final String FIELD_ALLOWED_GROUPS = "allowedGroups";

    // Admin Fields
    public static final String FIELD_PASSWORD_HASH = "passwordHash";

    // Settings Fields
    public static final String FIELD_LOGO_BASE64 = "logoBase64";
    public static final String FIELD_SETTINGS = "settings";

    // Registration Request Fields
    public static final String FIELD_REASON = "reason";
    public static final String FIELD_REQUESTED_AT = "requestedAt";
    public static final String FIELD_REVIEWED_AT = "reviewedAt";
    public static final String FIELD_REVIEWED_BY = "reviewedBy";
    public static final String FIELD_REJECTION_REASON = "rejectionReason";

    // Document IDs
    public static final String DOC_JAMAAT_SETTINGS = "jamaat";
    public static final String DOC_LIVE_STREAMS = "streams";
}
