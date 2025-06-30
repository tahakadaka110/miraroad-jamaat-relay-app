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
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.concurrent.ExecutionException;

@Service
public class AdminFirebaseService {

    private static final Logger logger = LoggerFactory.getLogger(AdminFirebaseService.class);
    private static final String ADMINS_COLLECTION = "admins";
    private static final String USERS_COLLECTION = "users";

    @Value("${admin.default.password:admin123}")
    private String defaultAdminPassword;

    private final Firestore firestore;

    public AdminFirebaseService(Firestore firestore) {
        this.firestore = firestore;
    }

    public boolean isValidAdmin(String itsNumber) {
        try {
            ApiFuture<DocumentSnapshot> future = firestore
                    .collection(ADMINS_COLLECTION)
                    .document(itsNumber)
                    .get();

            DocumentSnapshot document = future.get();

            return document.exists() && Boolean.TRUE.equals(document.getBoolean("admin"));
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error validating admin ITS number: {}", itsNumber, e);
            return false;
        }
    }

    public boolean validateAdminPassword(String itsNumber, String password) {
        try {
            ApiFuture<DocumentSnapshot> future = firestore
                    .collection(ADMINS_COLLECTION)
                    .document(itsNumber)
                    .get();

            DocumentSnapshot document = future.get();

            if (document.exists()) {
                String storedPassword = document.getString("password");
                // If no password is set, use default password
                if (storedPassword == null || storedPassword.isEmpty()) {
                    storedPassword = defaultAdminPassword;
                }
                return password.equals(storedPassword);
            }
            return false;

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error validating admin password: {}", itsNumber, e);
            return false;
        }
    }

    public boolean isAdminActive(String itsNumber) {
        try {
            DocumentSnapshot document = firestore.collection(ADMINS_COLLECTION)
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
        try {
            Map<String, Object> sessionData = new HashMap<>();
            sessionData.put("token", token);
            sessionData.put("active", "Y");
            sessionData.put("lastActivity", new Date());
            sessionData.put("lastLogin", new Date());

            ApiFuture<WriteResult> future = firestore
                    .collection(ADMINS_COLLECTION)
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
                    .collection(ADMINS_COLLECTION)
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
                    .collection(ADMINS_COLLECTION)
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
        try {
            ApiFuture<DocumentSnapshot> future = firestore
                    .collection(ADMINS_COLLECTION)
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
            ApiFuture<QuerySnapshot> usersQuery = firestore.collection(USERS_COLLECTION).get();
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

            // Set stats
            stats.put("totalUsers", totalUsers);
            stats.put("activeUsers", activeUsers);
            stats.put("todayLogins", todayLogins);
            stats.put("enabledUsers", enabledUsers);
            stats.put("disabledUsers", disabledUsers);


        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching dashboard stats", e);
            // Return default stats on error
            stats.put("totalUsers", 0);
            stats.put("activeUsers", 0);
            stats.put("todayLogins", 0);
            stats.put("totalAdmins", 0);
            stats.put("systemStatus", "Error");
        }

        return stats;
    }

    public void createAdmin(String itsNumber, String name, String email, String password) {
        try {
            Map<String, Object> adminData = new HashMap<>();
            adminData.put("itsNumber", itsNumber);
            /*adminData.put("name", name);
            adminData.put("email", email);
            adminData.put("password", password != null ? password : defaultAdminPassword);*/
            adminData.put("role", "Administrator");
            adminData.put("active", "N");
            adminData.put("createdAt", new Date());
            adminData.put("admin",true);

            firestore.collection(ADMINS_COLLECTION).document(itsNumber).set(adminData).get();
            logger.info("Admin created successfully: {}", itsNumber);

        } catch (Exception e) {
            logger.error("Error creating admin: {}", itsNumber, e);
            throw new RuntimeException("Failed to create admin: " + e.getMessage());
        }
    }

    public boolean isAdminPresent(String itsNumber) {
        try {
            ApiFuture<DocumentSnapshot> future = firestore
                    .collection(ADMINS_COLLECTION)
                    .document(itsNumber)
                    .get();

            DocumentSnapshot document = future.get();
            return document.exists();
        } catch (Exception e) {
            logger.error("Error checking admin presence: {}", itsNumber, e);
            return false;
        }
    }
}