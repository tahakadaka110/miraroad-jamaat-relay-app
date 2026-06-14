package its.relay.portal.service;

import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.cloud.firestore.QuerySnapshot;
import com.google.cloud.firestore.WriteResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import its.relay.portal.constants.FirestoreConstants;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.concurrent.ExecutionException;

@Service
public class AdminFirebaseService {

    private static final Logger logger = LoggerFactory.getLogger(AdminFirebaseService.class);

    private final Firestore firestore;
    private final PasswordEncoder passwordEncoder;

    @Value("${superadmin.its.number}")
    private String superAdminItsNumber;

    @Value("${superadmin.password}")
    private String superAdminPassword;

    public AdminFirebaseService(Firestore firestore) {
        this.firestore = firestore;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    public boolean isValidAdmin(String itsNumber) {
        // Check if it's the super admin
        if (superAdminItsNumber.equals(itsNumber)) {
            return true;
        }

        try {
            ApiFuture<DocumentSnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_ADMINS)
                    .document(itsNumber)
                    .get();

            DocumentSnapshot document = future.get();

            return document.exists() && Boolean.TRUE.equals(document.getBoolean("admin"));
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error validating admin ITS number: {}", itsNumber, e);
            return false;
        }
    }

    /**
     * Validate admin password using BCrypt
     * SECURITY: Passwords are hashed using BCrypt, never stored in plain text
     * Super admin credentials are validated from application.properties
     */
    public boolean validateAdminPassword(String itsNumber, String password) {
        // Check if it's the super admin
        if (superAdminItsNumber.equals(itsNumber)) {
            return superAdminPassword.equals(password);
        }

        try {
            ApiFuture<DocumentSnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_ADMINS)
                    .document(itsNumber)
                    .get();

            DocumentSnapshot document = future.get();

            if (document.exists()) {
                String passwordHash = document.getString("passwordHash");

                if (passwordHash == null || passwordHash.isEmpty()) {
                    logger.warn("Admin {} has no password hash set", itsNumber);
                    return false;
                }

                return passwordEncoder.matches(password, passwordHash);
            }
            return false;

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error validating admin password: {}", itsNumber, e);
            return false;
        }
    }

    public boolean isAdminActive(String itsNumber) {
        try {
            DocumentSnapshot document = firestore.collection(FirestoreConstants.COLLECTION_ADMINS)
                    .document(itsNumber)
                    .get()
                    .get();

            return document.exists() && "Y".equals(document.getString("active"));
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error checking admin activity status: {}", itsNumber, e);
            return false;
        }
    }

    public void saveAdminSession(String itsNumber, String token) {
        // Super admin doesn't need session in Firestore
        if (superAdminItsNumber.equals(itsNumber)) {
            logger.info("Super admin session created (in-memory only)");
            return;
        }

        try {
            Map<String, Object> sessionData = new HashMap<>();
            sessionData.put("token", token);
            sessionData.put("active", "Y");
            sessionData.put("lastActivity", new Date());
            sessionData.put("lastLogin", new Date());

            ApiFuture<WriteResult> future = firestore
                    .collection(FirestoreConstants.COLLECTION_ADMINS)
                    .document(itsNumber)
                    .update(sessionData);

            future.get(); // Wait for completion
            logger.info("Admin session saved for ITS number: {}", itsNumber);

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error saving admin session for ITS number: {}", itsNumber, e);
            throw new RuntimeException("Failed to save admin session", e);
        }
    }

    public boolean isAdminTokenValid(String itsNumber, String token) {
        try {
            ApiFuture<DocumentSnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_ADMINS)
                    .document(itsNumber)
                    .get();

            DocumentSnapshot document = future.get();

            if (document.exists()) {
                String storedToken = document.getString("token");
                String activeStatus = document.getString("active");
                return token.equals(storedToken) && "Y".equals(activeStatus) &&
                        storedToken != null && !storedToken.isEmpty();
            }

            return false;

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error validating admin token for ITS number: {}", itsNumber, e);
            return false;
        }
    }

    public void invalidateAdminSession(String itsNumber) {
        try {
            Map<String, Object> updates = new HashMap<>();
            updates.put("token", "");
            updates.put("active", "N");
            updates.put("lastActivity", new Date());

            ApiFuture<WriteResult> future = firestore
                    .collection(FirestoreConstants.COLLECTION_ADMINS)
                    .document(itsNumber)
                    .update(updates);

            future.get();
            logger.info("Admin session invalidated for ITS number: {}", itsNumber);

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error invalidating admin session for ITS number: {}", itsNumber, e);
            // Don't throw exception here as this is often called during logout
        }
    }

    public Map<String, Object> getAdminProfile(String itsNumber) {
        // Return super admin profile
        if (superAdminItsNumber.equals(itsNumber)) {
            Map<String, Object> profile = new HashMap<>();
            profile.put("itsNumber", itsNumber);
            profile.put("name", "Super Administrator");
            profile.put("role", "Super Admin");
            profile.put("email", "superadmin@relay.portal");
            return profile;
        }

        try {
            ApiFuture<DocumentSnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_ADMINS)
                    .document(itsNumber)
                    .get();

            DocumentSnapshot document = future.get();
            Map<String, Object> profile = new HashMap<>();

            if (document.exists()) {
                profile.put("itsNumber", itsNumber);
                profile.put("name", document.getString("name"));
                profile.put("email", document.getString("email"));
                profile.put("role", document.getString("role"));
                profile.put("lastLogin", document.getDate("lastLogin"));
                profile.put("createdAt", document.getDate("createdAt"));
                // Don't include sensitive data like password or token
            } else {
                // Return basic profile if document doesn't exist
                profile.put("itsNumber", itsNumber);
                profile.put("name", "Admin User");
                profile.put("role", "Administrator");
            }

            return profile;

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching admin profile for ITS number: {}", itsNumber, e);
            // Return basic profile on error
            Map<String, Object> basicProfile = new HashMap<>();
            basicProfile.put("itsNumber", itsNumber);
            basicProfile.put("name", "Admin User");
            basicProfile.put("role", "Administrator");
            return basicProfile;
        }
    }

    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();

        try {
            // Get total users count
            ApiFuture<QuerySnapshot> usersQuery = firestore.collection(FirestoreConstants.COLLECTION_USERS).get();
            QuerySnapshot usersSnapshot = usersQuery.get();
            int totalUsers = usersSnapshot.size();

            // Get active users count (logged in users)
            int activeUsers = 0;
            int todayLogins = 0;
            int enabledUsers = 0;
            int disabledUsers = 0;
            Date today = new Date();
            long todayStart = today.getTime() - (today.getTime() % (24 * 60 * 60 * 1000));

            for (QueryDocumentSnapshot document : usersSnapshot) {
                String active = document.getString("active");
                if ("Y".equals(active)) {
                    activeUsers++;
                }

                // Count today's logins
                Date lastActivity = document.getDate("lastActivity");
                if (lastActivity != null && lastActivity.getTime() >= todayStart) {
                    todayLogins++;
                }

                String enabled = document.getString("enable");
                if ("Y".equals(enabled)) {
                    enabledUsers++;
                }
                else if ("N".equals(enabled)) {
                    disabledUsers++;
                }
            }

            // Get today's event login stats
            Map<String, Long> todayEventLogins = getTodayEventLoginStats();

            // Set stats
            stats.put("totalUsers", totalUsers);
            stats.put("activeUsers", activeUsers);
            stats.put("todayLogins", todayLogins);
            stats.put("enabledUsers", enabledUsers);
            stats.put("disabledUsers", disabledUsers);
            stats.put("todayEventLogins", todayEventLogins);


        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching dashboard stats", e);
            // Return default stats on error
            stats.put("totalUsers", 0);
            stats.put("activeUsers", 0);
            stats.put("todayLogins", 0);
            stats.put("totalAdmins", 0);
            stats.put("systemStatus", "Error");
            stats.put("todayEventLogins", new HashMap<>());
        }

        return stats;
    }

    /**
     * Create admin with BCrypt password hashing
     * SECURITY: Password is hashed before storage
     */
    public void createAdmin(String itsNumber, String name, String email, String password) {
        try {
            logger.info("Creating admin - ITS: {}, Name: {}, Password provided: {}",
                itsNumber, name, (password != null && !password.isEmpty()));

            Map<String, Object> adminData = new HashMap<>();
            adminData.put("itsNumber", itsNumber);
            adminData.put("name", name != null ? name : "");

            // Hash password using BCrypt before storing
            if (password != null && !password.isEmpty()) {
                String passwordHash = passwordEncoder.encode(password);
                adminData.put("passwordHash", passwordHash);
                logger.info("Admin {} created with secure password hash", itsNumber);
            } else {
                logger.warn("Admin {} created without password - they will need to set one", itsNumber);
            }

            adminData.put("role", "Administrator");
            adminData.put("active", "Y");  // Set active to Y by default
            adminData.put("createdAt", new Date());
            adminData.put("admin", true);

            firestore.collection(FirestoreConstants.COLLECTION_ADMINS).document(itsNumber).set(adminData).get();
            logger.info("Admin created successfully: {}", itsNumber);

        } catch (Exception e) {
            logger.error("Error creating admin: {}", itsNumber, e);
            throw new RuntimeException("Failed to create admin: " + e.getMessage());
        }
    }

    public boolean isAdminPresent(String itsNumber) {
        try {
            ApiFuture<DocumentSnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_ADMINS)
                    .document(itsNumber)
                    .get();

            DocumentSnapshot document = future.get();
            return document.exists();
        } catch (Exception e) {
            logger.error("Error checking admin presence: {}", itsNumber, e);
            return false;
        }
    }

    /**
     * Save Jamaat Settings to Firestore
     */
    public void saveJamaatSettings(String name, String phone, String email, String logoBase64) {
        try {
            // Generate document ID from jamaat name (lowercase with underscores)
            String jamaatId = name.toLowerCase().trim().replaceAll("\\s+", "_");

            Map<String, Object> settingsData = new HashMap<>();
            settingsData.put("jamaatId", jamaatId);
            settingsData.put("name", name);
            settingsData.put("phone", phone != null ? phone : "");
            settingsData.put("email", email != null ? email : "");
            settingsData.put("logoBase64", logoBase64 != null ? logoBase64 : "");
            settingsData.put("updatedAt", new Date());

            ApiFuture<WriteResult> future = firestore
                    .collection(FirestoreConstants.COLLECTION_JAMAAT_SETTINGS)
                    .document(jamaatId)
                    .set(settingsData);

            future.get();
            logger.info("Jamaat settings saved successfully with ID: {}", jamaatId);
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error saving jamaat settings", e);
            throw new RuntimeException("Failed to save jamaat settings", e);
        }
    }

    /**
     * Get Jamaat Settings from Firestore
     * Returns the first jamaat found (for single jamaat setup)
     */
    public Map<String, Object> getJamaatSettings() {
        try {
            // Get all jamaats from settings collection
            ApiFuture<QuerySnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_JAMAAT_SETTINGS)
                    .limit(1)
                    .get();

            QuerySnapshot querySnapshot = future.get();

            if (!querySnapshot.isEmpty()) {
                // Return the first jamaat settings
                DocumentSnapshot document = querySnapshot.getDocuments().get(0);
                return document.getData();
            } else {
                // Return empty map if no jamaat exists
                return new HashMap<>();
            }
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error getting jamaat settings", e);
            throw new RuntimeException("Failed to get jamaat settings", e);
        }
    }

    /**
     * Get all users with their groups for reporting
     */
    public List<Map<String, Object>> getAllUsersWithGroups() {
        try {
            ApiFuture<QuerySnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_USERS)
                    .get();

            QuerySnapshot querySnapshot = future.get();
            List<Map<String, Object>> users = new ArrayList<>();

            for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                Map<String, Object> userData = doc.getData();
                if (userData != null) {
                    // Ensure itsNumber is always populated (use document ID if field is missing)
                    if (!userData.containsKey("itsNumber") || userData.get("itsNumber") == null) {
                        userData.put("itsNumber", doc.getId());
                    }
                    users.add(userData);
                }
            }

            logger.info("Fetched {} total users for report", users.size());
            return users;
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching all users with groups", e);
            throw new RuntimeException("Failed to fetch users", e);
        }
    }

    /**
     * Get enabled users for reporting
     */
    public List<Map<String, Object>> getEnabledUsers() {
        try {
            ApiFuture<QuerySnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_USERS)
                    .whereEqualTo("enable", "Y")
                    .get();

            QuerySnapshot querySnapshot = future.get();
            List<Map<String, Object>> users = new ArrayList<>();

            for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                Map<String, Object> userData = doc.getData();
                if (userData != null) {
                    // Ensure itsNumber is always populated (use document ID if field is missing)
                    if (!userData.containsKey("itsNumber") || userData.get("itsNumber") == null) {
                        userData.put("itsNumber", doc.getId());
                    }
                    users.add(userData);
                }
            }

            logger.info("Fetched {} enabled users for report", users.size());
            return users;
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching enabled users", e);
            throw new RuntimeException("Failed to fetch enabled users", e);
        }
    }

    /**
     * Get disabled users for reporting
     */
    public List<Map<String, Object>> getDisabledUsers() {
        try {
            ApiFuture<QuerySnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_USERS)
                    .whereEqualTo("enable", "N")
                    .get();

            QuerySnapshot querySnapshot = future.get();
            List<Map<String, Object>> users = new ArrayList<>();

            for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                Map<String, Object> userData = doc.getData();
                if (userData != null) {
                    // Ensure itsNumber is always populated (use document ID if field is missing)
                    if (!userData.containsKey("itsNumber") || userData.get("itsNumber") == null) {
                        userData.put("itsNumber", doc.getId());
                    }
                    users.add(userData);
                }
            }

            logger.info("Fetched {} disabled users for report", users.size());
            return users;
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching disabled users", e);
            throw new RuntimeException("Failed to fetch disabled users", e);
        }
    }

    /**
     * Get active users (users who are currently logged in) for reporting
     */
    public List<Map<String, Object>> getActiveUsers() {
        try {
            ApiFuture<QuerySnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_USERS)
                    .whereEqualTo("active", "Y")
                    .get();

            QuerySnapshot querySnapshot = future.get();
            List<Map<String, Object>> users = new ArrayList<>();

            for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                Map<String, Object> userData = doc.getData();
                if (userData != null) {
                    // Ensure itsNumber is always populated (use document ID if field is missing)
                    if (!userData.containsKey("itsNumber") || userData.get("itsNumber") == null) {
                        userData.put("itsNumber", doc.getId());
                    }
                    users.add(userData);
                }
            }

            logger.info("Fetched {} active users for report", users.size());
            return users;
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching active users", e);
            throw new RuntimeException("Failed to fetch active users", e);
        }
    }

    /**
     * Get event-based login data for a specific event (all time)
     * Returns one record per unique user (most recent login)
     */
    public List<Map<String, Object>> getEventLoginData(String eventId) {
        try {
            ApiFuture<QuerySnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_EVENT_USER_LOGINS)
                    .whereEqualTo("eventId", eventId)
                    .get();

            QuerySnapshot querySnapshot = future.get();

            // Use a map to keep only the most recent login per user
            Map<String, Map<String, Object>> uniqueUserLogins = new HashMap<>();

            for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                Map<String, Object> loginData = doc.getData();
                if (loginData != null) {
                    String itsNumber = (String) loginData.get("itsNumber");

                    if (itsNumber != null) {
                        // Keep only the most recent login for each user
                        if (!uniqueUserLogins.containsKey(itsNumber)) {
                            uniqueUserLogins.put(itsNumber, loginData);
                        } else {
                            // Compare loginTime and keep the more recent one
                            Object currentLoginTime = uniqueUserLogins.get(itsNumber).get("loginTime");
                            Object newLoginTime = loginData.get("loginTime");

                            if (isMoreRecent(newLoginTime, currentLoginTime)) {
                                uniqueUserLogins.put(itsNumber, loginData);
                            }
                        }
                    }
                }
            }

            logger.info("Fetched {} unique user logins for event: {}", uniqueUserLogins.size(), eventId);
            return new ArrayList<>(uniqueUserLogins.values());
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching event login data for event: {}", eventId, e);
            throw new RuntimeException("Failed to fetch event login data", e);
        }
    }

    /**
     * Helper method to compare two timestamps
     */
    private boolean isMoreRecent(Object newTime, Object currentTime) {
        if (newTime == null) return false;
        if (currentTime == null) return true;

        try {
            long newTimestamp = getTimestampMillis(newTime);
            long currentTimestamp = getTimestampMillis(currentTime);
            return newTimestamp > currentTimestamp;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Helper method to get timestamp in milliseconds from various date types
     */
    private long getTimestampMillis(Object timeObj) {
        if (timeObj instanceof com.google.cloud.Timestamp) {
            return ((com.google.cloud.Timestamp) timeObj).toDate().getTime();
        } else if (timeObj instanceof Date) {
            return ((Date) timeObj).getTime();
        }
        return 0;
    }

    /**
     * Get today's login count per event for dashboard stats
     */
    public Map<String, Long> getTodayEventLoginStats() {
        try {
            // Get today's date string (YYYY-MM-DD format)
            java.util.Calendar cal = java.util.Calendar.getInstance();
            String dateStr = String.format("%d-%02d-%02d",
                    cal.get(java.util.Calendar.YEAR),
                    cal.get(java.util.Calendar.MONTH) + 1,
                    cal.get(java.util.Calendar.DAY_OF_MONTH));

            ApiFuture<QuerySnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_EVENT_USER_LOGINS)
                    .whereEqualTo("date", dateStr)
                    .get();

            QuerySnapshot querySnapshot = future.get();

            // Group by eventId and count unique users
            // Since we use composite keys (eventId_itsNumber_date), each document = 1 unique user
            Map<String, Long> eventLoginCounts = new HashMap<>();
            for (QueryDocumentSnapshot document : querySnapshot.getDocuments()) {
                String eventId = document.getString("eventId");
                if (eventId != null) {
                    eventLoginCounts.put(eventId, eventLoginCounts.getOrDefault(eventId, 0L) + 1);
                }
            }

            return eventLoginCounts;
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching today's event login stats", e);
            throw new RuntimeException("Failed to fetch today's login stats", e);
        }
    }

    /**
     * Get today's event-based login data for a specific event
     */
    public List<Map<String, Object>> getTodayEventLoginData(String eventId) {
        try {
            // Get today's date string (YYYY-MM-DD format)
            java.util.Calendar cal = java.util.Calendar.getInstance();
            String dateStr = String.format("%d-%02d-%02d",
                    cal.get(java.util.Calendar.YEAR),
                    cal.get(java.util.Calendar.MONTH) + 1,
                    cal.get(java.util.Calendar.DAY_OF_MONTH));

            ApiFuture<QuerySnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_EVENT_USER_LOGINS)
                    .whereEqualTo("eventId", eventId)
                    .whereEqualTo("date", dateStr)
                    .get();

            QuerySnapshot querySnapshot = future.get();
            return querySnapshot.getDocuments().stream()
                    .map(DocumentSnapshot::getData)
                    .toList();
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching today's event login data for event: {}", eventId, e);
            throw new RuntimeException("Failed to fetch today's event login data", e);
        }
    }

    /**
     * Track event login - record when a user accesses an event
     */
    public void trackEventLogin(String eventId, String itsNumber) {
        try {
            // Get user details for the login record
            ApiFuture<DocumentSnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_USERS)
                    .document(itsNumber)
                    .get();

            DocumentSnapshot userDoc = future.get();
            String userName = userDoc.exists() && userDoc.getString("name") != null ? userDoc.getString("name") : "Unknown";
            String userPhone = userDoc.exists() && userDoc.getString("phone") != null ? userDoc.getString("phone") : "";

            // Get today's date string (YYYY-MM-DD format)
            java.util.Calendar cal = java.util.Calendar.getInstance();
            String dateStr = String.format("%d-%02d-%02d",
                    cal.get(java.util.Calendar.YEAR),
                    cal.get(java.util.Calendar.MONTH) + 1,
                    cal.get(java.util.Calendar.DAY_OF_MONTH));

            // Create composite document ID: eventId_itsNumber_date
            // This ensures one record per user per event per day
            String docId = String.format("%s_%s_%s", eventId, itsNumber, dateStr);

            // Create event login record
            Map<String, Object> loginData = new HashMap<>();
            loginData.put("eventId", eventId);
            loginData.put("itsNumber", itsNumber);
            loginData.put("userName", userName);
            loginData.put("phone", userPhone);
            loginData.put("loginTime", new Date());
            loginData.put("date", dateStr);

            // Save to event_user_logins collection with composite key
            // If user logs in multiple times same day, this will update existing record
            firestore.collection(FirestoreConstants.COLLECTION_EVENT_USER_LOGINS)
                    .document(docId)
                    .set(loginData);

            logger.info("Event login tracked: user={}, event={}, date={}", itsNumber, eventId, dateStr);
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error tracking event login for user: {} on event: {}", itsNumber, eventId, e);
            throw new RuntimeException("Failed to track event login", e);
        }
    }

}
