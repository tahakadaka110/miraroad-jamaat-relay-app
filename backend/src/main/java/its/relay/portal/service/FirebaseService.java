package its.relay.portal.service;

import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.WriteResult;
import com.google.cloud.firestore.WriteBatch;
import com.google.cloud.firestore.QuerySnapshot;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.cloud.firestore.DocumentReference;
import its.relay.portal.constants.FirestoreConstants;
import its.relay.portal.constants.StatusConstants;
import its.relay.portal.model.UserValidationResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;

@Service
public class FirebaseService {

    private static final Logger logger = LoggerFactory.getLogger(FirebaseService.class);

    private final Firestore firestore;

    public FirebaseService(Firestore firestore) {
        this.firestore = firestore;
    }

    /**
     * Optimized method to validate user for login with single Firestore query
     * Replaces 3 separate queries (isValidITSNumber, isUserDisabled, isUserActive)
     * Performance improvement: 4 queries → 1 query = 75% reduction
     */
    public UserValidationResult validateUserForLogin(String itsNumber) {
        try {
            DocumentSnapshot document = firestore
                    .collection(FirestoreConstants.COLLECTION_USERS)
                    .document(itsNumber)
                    .get()
                    .get();

            if (!document.exists()) {
                return new UserValidationResult(false, false, false, null);
            }

            boolean enabled = StatusConstants.ENABLED.equals(document.getString(FirestoreConstants.FIELD_ENABLED));
            boolean active = StatusConstants.ENABLED.equals(document.getString(FirestoreConstants.FIELD_ACTIVE));

            return new UserValidationResult(true, enabled, active, document);

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error validating user for login: {}", itsNumber, e);
            return new UserValidationResult(false, false, false, null);
        }
    }

    public boolean isValidITSNumber(String itsNumber) {
        try {
            ApiFuture<DocumentSnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_USERS)
                    .document(itsNumber)
                    .get();

            DocumentSnapshot document = future.get();
            return document.exists();

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error validating ITS number: {}", itsNumber, e);
            return false;
        }
    }

    public boolean isUserActive(String itsNumber) {
        try {
            DocumentSnapshot document = firestore.collection(FirestoreConstants.COLLECTION_USERS)
                    .document(itsNumber)
                    .get()
                    .get();

            return document.exists() && StatusConstants.ENABLED.equals(document.getString(FirestoreConstants.FIELD_ACTIVE));
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error checking user activity status: {}", itsNumber, e);
            return false;
        }
    }

    public void updateUserActivity(String itsNumber, boolean active) {
        try {
            Map<String, Object> updates = Map.of(
                    FirestoreConstants.FIELD_ACTIVE, active ? StatusConstants.ENABLED : StatusConstants.DISABLED,
                    FirestoreConstants.FIELD_LAST_ACTIVITY, new Date()
            );

            firestore.collection(FirestoreConstants.COLLECTION_USERS)
                    .document(itsNumber)
                    .update(updates)
                    .get();
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error updating activity status for: {}", itsNumber, e);
        }
    }



    public void saveSession(String itsNumber, String token) {
        try {
            Map<String, Object> sessionData = Map.of(
                    FirestoreConstants.FIELD_TOKEN, token,
                    FirestoreConstants.FIELD_ACTIVE, StatusConstants.ENABLED,
                    FirestoreConstants.FIELD_LAST_ACTIVITY, new Date()
            );

            ApiFuture<WriteResult> future = firestore
                    .collection(FirestoreConstants.COLLECTION_USERS)
                    .document(itsNumber)
                    .update(sessionData);

            future.get(); // Wait for completion
            logger.info("Session saved for ITS number: {}", itsNumber);

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error saving session for ITS number: {}", itsNumber, e);
            throw new RuntimeException("Failed to save session", e);
        }
    }

    public void invalidateExistingSession(String itsNumber) {
        try {
            Map<String, Object> updates = Map.of(
                    FirestoreConstants.FIELD_TOKEN, "",
                    FirestoreConstants.FIELD_ACTIVE, StatusConstants.DISABLED,
                    FirestoreConstants.FIELD_LAST_ACTIVITY, new Date()
            );

            ApiFuture<WriteResult> future = firestore
                    .collection(FirestoreConstants.COLLECTION_USERS)
                    .document(itsNumber)
                    .update(updates);

            future.get();
            logger.info("Session invalidated for ITS number: {}", itsNumber);

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error invalidating session for ITS number: {}", itsNumber, e);
            // Don't throw exception here as this is often called during logout
        }
    }

    public boolean isTokenValid(String itsNumber, String token) {
        try {
            ApiFuture<DocumentSnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_USERS)
                    .document(itsNumber)
                    .get();

            DocumentSnapshot document = future.get();

            if (document.exists()) {
                String storedToken = document.getString(FirestoreConstants.FIELD_TOKEN);
                String activeStatus = document.getString(FirestoreConstants.FIELD_ACTIVE);
                return token.equals(storedToken) && StatusConstants.ENABLED.equals(activeStatus) && !storedToken.isEmpty();
            }

            return false;

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error validating token for ITS number: {}", itsNumber, e);
            return false;
        }
    }

    public boolean isUserPresent(String itsNumber) {
        try {
            ApiFuture<DocumentSnapshot> future = firestore
                    .collection(FirestoreConstants.COLLECTION_USERS)
                    .document(itsNumber)
                    .get();

            DocumentSnapshot document = future.get();
            return document.exists();
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error checking if user exists: {}", itsNumber, e);
            return false;
        }
    }

    public void createUser(String itsNumber, String name, String phone) {
        createUser(itsNumber, name, phone, null);
    }

    public void createUser(String itsNumber, String name, String phone, List<String> groups) {
        Map<String, Object> userData = new HashMap<>();
        userData.put("itsNumber", itsNumber);
        userData.put("name", name);
        userData.put("phone", phone);
        userData.put(FirestoreConstants.FIELD_ENABLED, StatusConstants.ENABLED);
        userData.put(FirestoreConstants.FIELD_ACTIVE, StatusConstants.DISABLED);
        userData.put("groups", groups != null && !groups.isEmpty() ? groups : new ArrayList<>());
        userData.put("updatedAt", new Date());
        try {
            firestore.collection(FirestoreConstants.COLLECTION_USERS).document(itsNumber).set(userData).get();
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error creating user: {}", itsNumber, e);
            throw new RuntimeException("Failed to create user: " + itsNumber, e);
        }
    }


    public Map<String, Object> getUserStatus(String itsNumber) throws ExecutionException, InterruptedException {
        DocumentSnapshot doc = firestore.collection(FirestoreConstants.COLLECTION_USERS)
                .document(itsNumber)
                .get()
                .get();

        if (!doc.exists()) return null;

        // Extract the 'active' field with fallback to StatusConstants.DISABLED if missing
        String activeStatus = doc.getString(FirestoreConstants.FIELD_ACTIVE);
        Map<String, Object> statusMap = new HashMap<>();
        statusMap.put(FirestoreConstants.FIELD_ACTIVE, activeStatus != null ? activeStatus : StatusConstants.DISABLED);

        return statusMap;
    }


    public void resetUserStatus(String itsNumber) throws ExecutionException, InterruptedException {
        Map<String, Object> updates = new HashMap<>();
        updates.put(FirestoreConstants.FIELD_ACTIVE, StatusConstants.DISABLED);
        firestore.collection(FirestoreConstants.COLLECTION_USERS)
                .document(itsNumber)
                .update(updates)
                .get();
    }

    public void resetAllUsersStatus() throws ExecutionException, InterruptedException {
        WriteBatch batch = firestore.batch();

        // Get all users
        ApiFuture<QuerySnapshot> future = firestore.collection(FirestoreConstants.COLLECTION_USERS).get();
        List<QueryDocumentSnapshot> docs = future.get().getDocuments();

        // Batch update
        for (QueryDocumentSnapshot doc : docs) {
            DocumentReference ref = doc.getReference();
            batch.update(ref, FirestoreConstants.FIELD_ACTIVE, StatusConstants.DISABLED);
        }

        // Commit batch
        if (!docs.isEmpty()) {
            batch.commit().get();
        }
    }

    public String getCurrentLiveVideoId() {
        try {
            DocumentSnapshot doc = firestore.collection("liveStreams")
                    .document("streams")
                    .get()
                    .get();

            if (doc.exists()) {
                return doc.getString("videoId");
            }
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching live video ID", e);
        }

        return null;
    }

    public void enableUser(String itsNumber) throws ExecutionException, InterruptedException {
        Map<String, Object> updates = new HashMap<>();
        updates.put(FirestoreConstants.FIELD_ENABLED, StatusConstants.ENABLED);
        firestore.collection(FirestoreConstants.COLLECTION_USERS)
                .document(itsNumber)
                .update(updates)
                .get();
    }

    public void disableUser(String itsNumber) throws ExecutionException, InterruptedException {
        Map<String, Object> updates = new HashMap<>();
        updates.put(FirestoreConstants.FIELD_ENABLED, StatusConstants.DISABLED);
        firestore.collection(FirestoreConstants.COLLECTION_USERS)
                .document(itsNumber)
                .update(updates)
                .get();
    }

    public void enableAllUser() throws ExecutionException, InterruptedException {
        WriteBatch batch = firestore.batch();

        // Get all users
        ApiFuture<QuerySnapshot> future = firestore.collection(FirestoreConstants.COLLECTION_USERS).get();
        List<QueryDocumentSnapshot> docs = future.get().getDocuments();

        // Batch update
        for (QueryDocumentSnapshot doc : docs) {
            DocumentReference ref = doc.getReference();
            batch.update(ref, FirestoreConstants.FIELD_ENABLED, StatusConstants.ENABLED);
        }

        // Commit batch
        if (!docs.isEmpty()) {
            batch.commit().get();
        }
    }

    public void disableAllUser() throws ExecutionException, InterruptedException {
        WriteBatch batch = firestore.batch();

        // Get all users
        ApiFuture<QuerySnapshot> future = firestore.collection(FirestoreConstants.COLLECTION_USERS).get();
        List<QueryDocumentSnapshot> docs = future.get().getDocuments();

        // Batch update
        for (QueryDocumentSnapshot doc : docs) {
            DocumentReference ref = doc.getReference();
            batch.update(ref, FirestoreConstants.FIELD_ENABLED, StatusConstants.DISABLED);
        }

        // Commit batch
        if (!docs.isEmpty()) {
            batch.commit().get();
        }
    }

    public boolean isUserDisabled(String itsNumber) {
        try {
            DocumentSnapshot document = firestore.collection(FirestoreConstants.COLLECTION_USERS)
                    .document(itsNumber)
                    .get()
                    .get();

            return document.exists() && StatusConstants.DISABLED.equals(document.getString(FirestoreConstants.FIELD_ENABLED));
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error checking user enable status: {}", itsNumber, e);
            return false;
        }
    }

    public List<Map<String, Object>> getAllUsers() throws ExecutionException, InterruptedException {
        ApiFuture<QuerySnapshot> future = firestore.collection(FirestoreConstants.COLLECTION_USERS).get();
        List<QueryDocumentSnapshot> docs = future.get().getDocuments();

        List<Map<String, Object>> users = new java.util.ArrayList<>();
        for (QueryDocumentSnapshot doc : docs) {
            Map<String, Object> userData = new HashMap<>();
            userData.put("itsNumber", doc.getId());
            userData.put("name", doc.getString("name"));
            userData.put("phone", doc.getString("phone"));
            userData.put(FirestoreConstants.FIELD_ENABLED, doc.getString(FirestoreConstants.FIELD_ENABLED));
            userData.put(FirestoreConstants.FIELD_ACTIVE, doc.getString(FirestoreConstants.FIELD_ACTIVE));
            userData.put("groups", doc.get("groups"));
            userData.put("lastActivity", doc.getDate("lastActivity"));
            users.add(userData);
        }

        return users;
    }

    public Map<String, Object> getUserById(String itsNumber) throws ExecutionException, InterruptedException {
        DocumentSnapshot doc = firestore.collection(FirestoreConstants.COLLECTION_USERS)
                .document(itsNumber)
                .get()
                .get();

        if (!doc.exists()) return null;

        Map<String, Object> userData = new HashMap<>();
        userData.put("itsNumber", doc.getId());
        userData.put("name", doc.getString("name"));
        userData.put("phone", doc.getString("phone"));
        userData.put(FirestoreConstants.FIELD_ENABLED, doc.getString(FirestoreConstants.FIELD_ENABLED));
        userData.put(FirestoreConstants.FIELD_ACTIVE, doc.getString(FirestoreConstants.FIELD_ACTIVE));
        userData.put("groups", doc.get("groups"));
        userData.put("lastActivity", doc.getDate("lastActivity"));

        return userData;
    }

    public void updateUser(String itsNumber, Map<String, Object> updates) throws ExecutionException, InterruptedException {
        updates.put("updatedAt", new Date());

        firestore.collection(FirestoreConstants.COLLECTION_USERS)
                .document(itsNumber)
                .update(updates)
                .get();

        logger.info("User updated: {}", itsNumber);
    }

    public void deleteUser(String itsNumber) throws ExecutionException, InterruptedException {
        firestore.collection(FirestoreConstants.COLLECTION_USERS)
                .document(itsNumber)
                .delete()
                .get();

        logger.info("User deleted: {}", itsNumber);
    }
}