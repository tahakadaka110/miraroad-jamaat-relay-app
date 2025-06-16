package its.relay.portal.service;

import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.WriteResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.Date;
import java.util.HashMap;



@Service
public class FirebaseService {

    private static final Logger logger = LoggerFactory.getLogger(FirebaseService.class);
    private static final String USERS_COLLECTION = "users";

    private final Firestore firestore;

    public FirebaseService(Firestore firestore) {
        this.firestore = firestore;
    }

    public boolean isValidITSNumber(String itsNumber) {
        try {
            ApiFuture<DocumentSnapshot> future = firestore
                    .collection(USERS_COLLECTION)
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
            DocumentSnapshot document = firestore.collection(USERS_COLLECTION)
                    .document(itsNumber)
                    .get()
                    .get();

            return document.exists() && "Y".equals(document.getString("active"));
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error checking user activity status: {}", itsNumber, e);
            return false;
        }
    }

    public void updateUserActivity(String itsNumber, boolean active) {
        try {
            Map<String, Object> updates = Map.of(
                    "active", active ? "Y" : "N",
                    "lastActivity", new Date()
            );

            firestore.collection(USERS_COLLECTION)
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
                    "token", token,
                    "active", "Y",
                    "lastActivity", new Date()
            );

            ApiFuture<WriteResult> future = firestore
                    .collection(USERS_COLLECTION)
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
                    "token", "",
                    "active", "N",
                    "lastActivity", new Date()
            );

            ApiFuture<WriteResult> future = firestore
                    .collection(USERS_COLLECTION)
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
                    .collection(USERS_COLLECTION)
                    .document(itsNumber)
                    .get();

            DocumentSnapshot document = future.get();

            if (document.exists()) {
                String storedToken = document.getString("token");
                String activeStatus = document.getString("active");
                return token.equals(storedToken) && "Y".equals(activeStatus) && storedToken != null && !storedToken.isEmpty();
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
                    .collection(USERS_COLLECTION)
                    .document(itsNumber)
                    .get();

            DocumentSnapshot document = future.get();
            return document.exists();
        } catch (Exception e) {
            e.printStackTrace();
            return false; // Or throw a custom exception if preferred
        }
    }

    public void createUser(String itsNumber) {
        try {
            Map<String, Object> userData = new HashMap<>();
            userData.put("itsNumber", itsNumber);
            //userData.put("createdAt", FieldValue.serverTimestamp());
            userData.put("active", "N");

            firestore.collection("users").document(itsNumber).set(userData).get();
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to create user: " + e.getMessage());
        }
    }
}