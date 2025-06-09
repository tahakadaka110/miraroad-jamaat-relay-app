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

    public void saveSession(String itsNumber, String token) {
        try {
            Map<String, Object> sessionData = Map.of("token", token);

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
            Map<String, Object> updates = Map.of("token", "");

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
                return token.equals(storedToken) && storedToken != null && !storedToken.isEmpty();
            }

            return false;

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error validating token for ITS number: {}", itsNumber, e);
            return false;
        }
    }
}