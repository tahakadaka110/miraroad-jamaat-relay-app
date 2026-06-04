package its.relay.portal.service;

import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.*;
import its.relay.portal.constants.FirestoreConstants;
import its.relay.portal.dto.RegistrationRequestDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

@Service
public class RegistrationRequestService {

    private static final Logger logger = LoggerFactory.getLogger(RegistrationRequestService.class);

    private final Firestore firestore;
    private final AdminFirebaseService adminFirebaseService;
    private final FirebaseService firebaseService;

    @Value("${features.registration.enabled:false}")
    private boolean registrationEnabled;

    public RegistrationRequestService(Firestore firestore, AdminFirebaseService adminFirebaseService, FirebaseService firebaseService) {
        this.firestore = firestore;
        this.adminFirebaseService = adminFirebaseService;
        this.firebaseService = firebaseService;
    }

    /**
     * Check if registration feature is enabled
     * Controlled by application.properties: features.registration.enabled
     */
    public boolean isRegistrationEnabled() {
        return registrationEnabled;
    }

    /**
     * Create a new registration request
     */
    public String createRegistrationRequest(String itsNumber, String name, String phone, String reason) throws ExecutionException, InterruptedException {
        // Check if user already exists
        if (firebaseService.isUserPresent(itsNumber)) {
            throw new IllegalArgumentException("User with this ITS number already exists");
        }

        // Check if there's already a pending request for this ITS number
        QuerySnapshot existingRequests = firestore
                .collection(FirestoreConstants.COLLECTION_REGISTRATION_REQUESTS)
                .whereEqualTo(FirestoreConstants.FIELD_ITS_NUMBER, itsNumber)
                .whereEqualTo(FirestoreConstants.FIELD_STATUS, "pending")
                .get()
                .get();

        if (!existingRequests.isEmpty()) {
            throw new IllegalArgumentException("A pending registration request already exists for this ITS number");
        }

        // Generate unique request ID
        String requestId = UUID.randomUUID().toString();

        // Create registration request document
        Map<String, Object> requestData = new HashMap<>();
        requestData.put(FirestoreConstants.FIELD_ITS_NUMBER, itsNumber);
        requestData.put(FirestoreConstants.FIELD_NAME, name);
        requestData.put(FirestoreConstants.FIELD_PHONE, phone);
        requestData.put(FirestoreConstants.FIELD_REASON, reason);
        requestData.put(FirestoreConstants.FIELD_STATUS, "pending");
        requestData.put(FirestoreConstants.FIELD_REQUESTED_AT, new Date());

        ApiFuture<WriteResult> future = firestore
                .collection(FirestoreConstants.COLLECTION_REGISTRATION_REQUESTS)
                .document(requestId)
                .set(requestData);

        future.get();
        logger.info("Registration request created: {} for ITS: {}", requestId, itsNumber);

        return requestId;
    }

    /**
     * Get all registration requests (optionally filter by status)
     */
    public List<RegistrationRequestDTO> getRegistrationRequests(String status) throws ExecutionException, InterruptedException {
        Query query = firestore.collection(FirestoreConstants.COLLECTION_REGISTRATION_REQUESTS);

        if (status != null && !status.isEmpty()) {
            query = query.whereEqualTo(FirestoreConstants.FIELD_STATUS, status);
        }

        query = query.orderBy(FirestoreConstants.FIELD_REQUESTED_AT, Query.Direction.DESCENDING);

        QuerySnapshot querySnapshot = query.get().get();
        List<RegistrationRequestDTO> requests = new ArrayList<>();

        for (QueryDocumentSnapshot document : querySnapshot) {
            requests.add(documentToDTO(document));
        }

        return requests;
    }

    /**
     * Get pending registration requests count
     */
    public int getPendingRequestsCount() throws ExecutionException, InterruptedException {
        QuerySnapshot querySnapshot = firestore
                .collection(FirestoreConstants.COLLECTION_REGISTRATION_REQUESTS)
                .whereEqualTo(FirestoreConstants.FIELD_STATUS, "pending")
                .get()
                .get();

        return querySnapshot.size();
    }

    /**
     * Approve a registration request
     */
    public void approveRequest(String requestId, String adminItsNumber) throws ExecutionException, InterruptedException {
        // Get the request
        DocumentSnapshot requestDoc = firestore
                .collection(FirestoreConstants.COLLECTION_REGISTRATION_REQUESTS)
                .document(requestId)
                .get()
                .get();

        if (!requestDoc.exists()) {
            throw new IllegalArgumentException("Registration request not found");
        }

        String status = requestDoc.getString(FirestoreConstants.FIELD_STATUS);
        if (!"pending".equals(status)) {
            throw new IllegalStateException("Only pending requests can be approved");
        }

        String itsNumber = requestDoc.getString(FirestoreConstants.FIELD_ITS_NUMBER);
        String name = requestDoc.getString(FirestoreConstants.FIELD_NAME);
        String phone = requestDoc.getString(FirestoreConstants.FIELD_PHONE);

        // Create the user
        firebaseService.createUser(itsNumber, name, phone);

        // Update request status
        Map<String, Object> updates = new HashMap<>();
        updates.put(FirestoreConstants.FIELD_STATUS, "approved");
        updates.put(FirestoreConstants.FIELD_REVIEWED_AT, new Date());
        updates.put(FirestoreConstants.FIELD_REVIEWED_BY, adminItsNumber);

        firestore
                .collection(FirestoreConstants.COLLECTION_REGISTRATION_REQUESTS)
                .document(requestId)
                .update(updates)
                .get();

        logger.info("Registration request {} approved by admin {}", requestId, adminItsNumber);
    }

    /**
     * Reject a registration request
     */
    public void rejectRequest(String requestId, String adminItsNumber, String rejectionReason) throws ExecutionException, InterruptedException {
        // Get the request
        DocumentSnapshot requestDoc = firestore
                .collection(FirestoreConstants.COLLECTION_REGISTRATION_REQUESTS)
                .document(requestId)
                .get()
                .get();

        if (!requestDoc.exists()) {
            throw new IllegalArgumentException("Registration request not found");
        }

        String status = requestDoc.getString(FirestoreConstants.FIELD_STATUS);
        if (!"pending".equals(status)) {
            throw new IllegalStateException("Only pending requests can be rejected");
        }

        // Update request status
        Map<String, Object> updates = new HashMap<>();
        updates.put(FirestoreConstants.FIELD_STATUS, "rejected");
        updates.put(FirestoreConstants.FIELD_REVIEWED_AT, new Date());
        updates.put(FirestoreConstants.FIELD_REVIEWED_BY, adminItsNumber);
        if (rejectionReason != null && !rejectionReason.isEmpty()) {
            updates.put(FirestoreConstants.FIELD_REJECTION_REASON, rejectionReason);
        }

        firestore
                .collection(FirestoreConstants.COLLECTION_REGISTRATION_REQUESTS)
                .document(requestId)
                .update(updates)
                .get();

        logger.info("Registration request {} rejected by admin {}", requestId, adminItsNumber);
    }

    /**
     * Convert Firestore document to DTO
     */
    private RegistrationRequestDTO documentToDTO(DocumentSnapshot document) {
        RegistrationRequestDTO dto = new RegistrationRequestDTO();
        dto.setRequestId(document.getId());
        dto.setItsNumber(document.getString(FirestoreConstants.FIELD_ITS_NUMBER));
        dto.setName(document.getString(FirestoreConstants.FIELD_NAME));
        dto.setPhone(document.getString(FirestoreConstants.FIELD_PHONE));
        dto.setReason(document.getString(FirestoreConstants.FIELD_REASON));
        dto.setStatus(document.getString(FirestoreConstants.FIELD_STATUS));
        dto.setRequestedAt(document.getDate(FirestoreConstants.FIELD_REQUESTED_AT));
        dto.setReviewedAt(document.getDate(FirestoreConstants.FIELD_REVIEWED_AT));
        dto.setReviewedBy(document.getString(FirestoreConstants.FIELD_REVIEWED_BY));
        dto.setRejectionReason(document.getString(FirestoreConstants.FIELD_REJECTION_REASON));
        return dto;
    }
}
