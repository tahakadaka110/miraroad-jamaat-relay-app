package its.relay.portal.model;

import com.google.cloud.firestore.DocumentSnapshot;

/**
 * Encapsulates user validation result to reduce Firestore queries
 * Instead of 4 separate queries, we fetch user once and check all conditions
 */
public class UserValidationResult {
    private final boolean exists;
    private final boolean enabled;
    private final boolean active;
    private final DocumentSnapshot document;

    public UserValidationResult(boolean exists, boolean enabled, boolean active, DocumentSnapshot document) {
        this.exists = exists;
        this.enabled = enabled;
        this.active = active;
        this.document = document;
    }

    public boolean exists() {
        return exists;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isActive() {
        return active;
    }

    public DocumentSnapshot getDocument() {
        return document;
    }

    public boolean canLogin() {
        return exists && isEnabled() && !active;
    }
}
