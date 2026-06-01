package its.relay.portal.util;

import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.cloud.firestore.WriteBatch;
import its.relay.portal.constants.FirestoreConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * ONE-TIME Data Cleanup Utility
 * Removes all groups from all users
 */
@Component
public class RemoveAllUserGroupsCleanup {

    private static final Logger logger = LoggerFactory.getLogger(RemoveAllUserGroupsCleanup.class);
    private final Firestore firestore;

    public RemoveAllUserGroupsCleanup(Firestore firestore) {
        this.firestore = firestore;
    }

    /**
     * Remove all groups from all users
     * This sets the "groups" field to an empty array for all user documents
     */
    public void removeAllGroupsFromAllUsers() {
        try {
            logger.info("Starting data cleanup: Removing all groups from all users...");

            // Fetch all users
            List<QueryDocumentSnapshot> userDocs = firestore.collection(FirestoreConstants.COLLECTION_USERS)
                    .get()
                    .get()
                    .getDocuments();

            if (userDocs.isEmpty()) {
                logger.info("No users found in database");
                return;
            }

            logger.info("Found {} users. Starting batch update...", userDocs.size());

            // Process in batches of 500 (Firestore limit)
            int batchSize = 500;
            int totalProcessed = 0;

            for (int i = 0; i < userDocs.size(); i += batchSize) {
                WriteBatch batch = firestore.batch();
                int batchCount = 0;

                for (int j = i; j < Math.min(i + batchSize, userDocs.size()); j++) {
                    QueryDocumentSnapshot userDoc = userDocs.get(j);
                    batch.update(userDoc.getReference(), FirestoreConstants.COLLECTION_GROUPS, new ArrayList<>());
                    batchCount++;
                }

                // Commit batch
                batch.commit().get();
                totalProcessed += batchCount;
                logger.info("Processed {} users so far...", totalProcessed);
            }

            logger.info("✅ Data cleanup completed successfully! Removed groups from {} users", totalProcessed);

        } catch (Exception e) {
            logger.error("❌ Error during data cleanup", e);
            throw new RuntimeException("Failed to remove groups from users", e);
        }
    }
}
