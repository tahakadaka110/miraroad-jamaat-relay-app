package its.relay.portal.service;

import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.*;
import its.relay.portal.constants.FirestoreConstants;
import its.relay.portal.constants.StatusConstants;
import its.relay.portal.model.Event;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

@Service
public class EventService {

    private static final Logger logger = LoggerFactory.getLogger(EventService.class);

    private final Firestore firestore;
    private final GroupService groupService;

    public EventService(Firestore firestore, GroupService groupService) {
        this.firestore = firestore;
        this.groupService = groupService;
    }

    /**
     * Create a new event
     */
    public String createEvent(Event event, String adminItsNumber) {
        try {
            // Generate event ID from event title (lowercase with underscores)
            String eventId = event.getTitle().toLowerCase().trim().replaceAll("\\s+", "_");

            // Check if event with this ID already exists
            DocumentSnapshot existingDoc = firestore.collection(FirestoreConstants.COLLECTION_EVENTS)
                    .document(eventId)
                    .get()
                    .get();

            if (existingDoc.exists()) {
                throw new IllegalArgumentException("Event with title '" + event.getTitle() + "' already exists");
            }

            // Validate: if status is active, deactivate all other events first
            if (StatusConstants.EVENT_STATUS_ACTIVE.equals(event.getStatus())) {
                deactivateAllEvents();
            }

            // Set metadata
            Date now = new Date();
            event.setCreatedAt(now);
            event.setUpdatedAt(now);
            event.setCreatedBy(adminItsNumber);

            // Create event document
            Map<String, Object> eventData = new HashMap<>();
            eventData.put("title", event.getTitle());
            eventData.put("videoId", event.getVideoId());
            eventData.put("description", event.getDescription() != null ? event.getDescription() : "");
            eventData.put("status", event.getStatus());
            eventData.put("createdAt", event.getCreatedAt());
            eventData.put("updatedAt", event.getUpdatedAt());
            eventData.put("createdBy", event.getCreatedBy());
            eventData.put("allowedGroups", event.getAllowedGroups() != null ? event.getAllowedGroups() : new ArrayList<>());
            eventData.put("logoBase64", event.getLogoBase64() != null ? event.getLogoBase64() : "");

            // Add to Firestore with custom event ID
            ApiFuture<WriteResult> future = firestore.collection(FirestoreConstants.COLLECTION_EVENTS)
                    .document(eventId)
                    .set(eventData);
            future.get();

            // If status is active, update liveStreams
            if (StatusConstants.EVENT_STATUS_ACTIVE.equals(event.getStatus())) {
                updateLiveStream(event.getVideoId());
            }

            logger.info("Event created: {} with ID: {}", event.getTitle(), eventId);
            return eventId;

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error creating event", e);
            throw new RuntimeException("Failed to create event", e);
        }
    }

    /**
     * Get all events, ordered by createdAt descending
     */
    public List<Event> getAllEvents() {
        try {
            ApiFuture<QuerySnapshot> future = firestore.collection(FirestoreConstants.COLLECTION_EVENTS)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .get();

            QuerySnapshot querySnapshot = future.get();
            List<Event> events = new ArrayList<>();

            for (QueryDocumentSnapshot document : querySnapshot) {
                Event event = documentToEvent(document);
                events.add(event);
            }

            return events;

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching all events", e);
            throw new RuntimeException("Failed to fetch events", e);
        }
    }

    /**
     * Get the currently active event for a specific user (with group access control)
     */
    public Event getActiveEventForUser(String itsNumber) {
        try {
            // Get active event
            Event activeEvent = getActiveEvent();

            if (activeEvent == null) {
                logger.info("No active event found");
                return null;
            }

            logger.info("Active event found: {} (ID: {})", activeEvent.getTitle(), activeEvent.getEventId());
            logger.info("Event allowedGroups: {}", activeEvent.getAllowedGroups());

            // Check if event has allowed groups
            if (activeEvent.getAllowedGroups() == null || activeEvent.getAllowedGroups().isEmpty()) {
                logger.info("Event has no group restrictions - returning to all users");
                return activeEvent;  // No restrictions, return to all users
            }

            // Get user's groups (returns empty list if user not found or has no groups)
            List<String> userGroups = groupService.getUserGroups(itsNumber);
            logger.info("User {} has groups: {}", itsNumber, userGroups);

            // If user has no groups, deny access to restricted events
            if (userGroups == null || userGroups.isEmpty()) {
                logger.info("User {} has no groups - denying access to restricted event", itsNumber);
                return null;
            }

            // Check if user has ANY allowed group (OR logic)
            boolean hasAccess = userGroups.stream()
                    .anyMatch(activeEvent.getAllowedGroups()::contains);

            logger.info("User {} access granted: {}", itsNumber, hasAccess);

            return hasAccess ? activeEvent : null;

        } catch (Exception e) {
            logger.error("Error fetching active event for user: {}", itsNumber, e);
            return null;
        }
    }

    /**
     * Get the currently active event
     */
    public Event getActiveEvent() {
        try {
            ApiFuture<QuerySnapshot> future = firestore.collection(FirestoreConstants.COLLECTION_EVENTS)
                    .whereEqualTo("status", StatusConstants.EVENT_STATUS_ACTIVE)
                    .limit(1)
                    .get();

            QuerySnapshot querySnapshot = future.get();

            if (querySnapshot.isEmpty()) {
                return null;
            }

            QueryDocumentSnapshot document = querySnapshot.getDocuments().get(0);
            return documentToEvent(document);

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching active event", e);
            return null;
        }
    }

    /**
     * Get single event by ID
     */
    public Event getEventById(String eventId) {
        try {
            ApiFuture<DocumentSnapshot> future = firestore.collection(FirestoreConstants.COLLECTION_EVENTS)
                    .document(eventId)
                    .get();

            DocumentSnapshot document = future.get();

            if (!document.exists()) {
                logger.warn("Event not found: {}", eventId);
                return null;
            }

            return documentToEvent(document);

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fetching event: {}", eventId, e);
            throw new RuntimeException("Failed to fetch event", e);
        }
    }

    /**
     * Update existing event
     */
    public void updateEvent(String eventId, Event event) {
        try {
            // Check if event exists
            Event existingEvent = getEventById(eventId);
            if (existingEvent == null) {
                throw new IllegalArgumentException("Event not found: " + eventId);
            }

            // If changing status to active, deactivate all other events
            if (StatusConstants.EVENT_STATUS_ACTIVE.equals(event.getStatus()) && !StatusConstants.EVENT_STATUS_ACTIVE.equals(existingEvent.getStatus())) {
                deactivateAllOtherEvents(eventId);
            }

            // Prepare update data
            Map<String, Object> updates = new HashMap<>();
            updates.put("title", event.getTitle());
            updates.put("videoId", event.getVideoId());
            updates.put("description", event.getDescription() != null ? event.getDescription() : "");
            updates.put("status", event.getStatus());
            updates.put("updatedAt", new Date());
            updates.put("allowedGroups", event.getAllowedGroups() != null ? event.getAllowedGroups() : new ArrayList<>());
            updates.put("logoBase64", event.getLogoBase64() != null ? event.getLogoBase64() : "");

            // Update in Firestore
            ApiFuture<WriteResult> future = firestore.collection(FirestoreConstants.COLLECTION_EVENTS)
                    .document(eventId)
                    .update(updates);

            future.get();

            // If status is now active, update liveStreams
            if (StatusConstants.EVENT_STATUS_ACTIVE.equals(event.getStatus())) {
                updateLiveStream(event.getVideoId());
            } else if (StatusConstants.EVENT_STATUS_ACTIVE.equals(existingEvent.getStatus())) {
                // If deactivating, clear liveStreams
                updateLiveStream("");
            }

            logger.info("Event updated: {}", eventId);

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error updating event: {}", eventId, e);
            throw new RuntimeException("Failed to update event", e);
        }
    }

    /**
     * Delete event
     */
    public void deleteEvent(String eventId) {
        try {
            // Check if event is active
            Event event = getEventById(eventId);
            if (event == null) {
                throw new IllegalArgumentException("Event not found: " + eventId);
            }

            if (StatusConstants.EVENT_STATUS_ACTIVE.equals(event.getStatus())) {
                throw new IllegalStateException("Cannot delete active event. Deactivate it first.");
            }

            // Delete from Firestore
            ApiFuture<WriteResult> future = firestore.collection(FirestoreConstants.COLLECTION_EVENTS)
                    .document(eventId)
                    .delete();

            future.get();
            logger.info("Event deleted: {}", eventId);

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error deleting event: {}", eventId, e);
            throw new RuntimeException("Failed to delete event", e);
        }
    }

    /**
     * Activate event (sets status to StatusConstants.EVENT_STATUS_ACTIVE)
     */
    public void activateEvent(String eventId) {
        try {
            // Deactivate all other events first
            deactivateAllOtherEvents(eventId);

            // Activate this event
            Map<String, Object> updates = new HashMap<>();
            updates.put("status", StatusConstants.EVENT_STATUS_ACTIVE);
            updates.put("updatedAt", new Date());

            ApiFuture<WriteResult> future = firestore.collection(FirestoreConstants.COLLECTION_EVENTS)
                    .document(eventId)
                    .update(updates);

            future.get();

            // Update liveStreams
            Event event = getEventById(eventId);
            if (event != null) {
                updateLiveStream(event.getVideoId());
            }

            logger.info("Event activated: {}", eventId);

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error activating event: {}", eventId, e);
            throw new RuntimeException("Failed to activate event", e);
        }
    }

    /**
     * Deactivate event (sets status to StatusConstants.EVENT_STATUS_INACTIVE)
     */
    public void deactivateEvent(String eventId) {
        try {
            Map<String, Object> updates = new HashMap<>();
            updates.put("status", StatusConstants.EVENT_STATUS_INACTIVE);
            updates.put("updatedAt", new Date());

            ApiFuture<WriteResult> future = firestore.collection(FirestoreConstants.COLLECTION_EVENTS)
                    .document(eventId)
                    .update(updates);

            future.get();

            // Clear liveStreams
            updateLiveStream("");

            logger.info("Event deactivated: {}", eventId);

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error deactivating event: {}", eventId, e);
            throw new RuntimeException("Failed to deactivate event", e);
        }
    }

    /**
     * Fix event isRestricted flag based on allowedGroups
     */
    public void fixEventRestrictedFlag(String eventId) {
        try {
            Event event = getEventById(eventId);
            if (event == null) {
                throw new IllegalArgumentException("Event not found: " + eventId);
            }

            boolean shouldBeRestricted = event.getAllowedGroups() != null && !event.getAllowedGroups().isEmpty();

            Map<String, Object> updates = new HashMap<>();
            updates.put("isRestricted", shouldBeRestricted);
            updates.put("updatedAt", new Date());

            ApiFuture<WriteResult> future = firestore.collection(FirestoreConstants.COLLECTION_EVENTS)
                    .document(eventId)
                    .update(updates);

            future.get();

            logger.info("Event {} isRestricted flag fixed to: {}", eventId, shouldBeRestricted);

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error fixing event restricted flag: {}", eventId, e);
            throw new RuntimeException("Failed to fix event restricted flag", e);
        }
    }

    /**
     * Helper: Check if any active event exists
     */
    private boolean hasActiveEvent() {
        try {
            ApiFuture<QuerySnapshot> future = firestore.collection(FirestoreConstants.COLLECTION_EVENTS)
                    .whereEqualTo("status", StatusConstants.EVENT_STATUS_ACTIVE)
                    .get();

            QuerySnapshot querySnapshot = future.get();
            return !querySnapshot.isEmpty();

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error checking for active event", e);
            return false;
        }
    }

    /**
     * Helper: Deactivate all events
     */
    private void deactivateAllEvents() {
        try {
            ApiFuture<QuerySnapshot> future = firestore.collection(FirestoreConstants.COLLECTION_EVENTS)
                    .whereEqualTo("status", StatusConstants.EVENT_STATUS_ACTIVE)
                    .get();

            QuerySnapshot querySnapshot = future.get();

            for (QueryDocumentSnapshot doc : querySnapshot) {
                doc.getReference().update("status", StatusConstants.EVENT_STATUS_INACTIVE, "updatedAt", new Date());
                logger.info("Deactivated event: {}", doc.getId());
            }

            // Clear liveStreams
            if (!querySnapshot.isEmpty()) {
                updateLiveStream("");
            }

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error deactivating all events", e);
        }
    }

    /**
     * Helper: Deactivate all other events except the specified one
     */
    private void deactivateAllOtherEvents(String exceptEventId) {
        try {
            ApiFuture<QuerySnapshot> future = firestore.collection(FirestoreConstants.COLLECTION_EVENTS)
                    .whereEqualTo("status", StatusConstants.EVENT_STATUS_ACTIVE)
                    .get();

            QuerySnapshot querySnapshot = future.get();

            for (QueryDocumentSnapshot doc : querySnapshot) {
                if (!doc.getId().equals(exceptEventId)) {
                    doc.getReference().update("status", StatusConstants.EVENT_STATUS_INACTIVE, "updatedAt", new Date());
                    logger.info("Deactivated event: {}", doc.getId());
                }
            }

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error deactivating other events", e);
        }
    }

    /**
     * Helper: Update liveStreams collection for backward compatibility
     */
    private void updateLiveStream(String videoId) {
        try {
            Map<String, Object> streamData = new HashMap<>();
            streamData.put("videoId", videoId);

            ApiFuture<WriteResult> future = firestore.collection(FirestoreConstants.COLLECTION_LIVE_STREAMS)
                    .document(FirestoreConstants.DOC_LIVE_STREAMS)
                    .set(streamData);

            future.get();
            logger.info("Updated liveStreams with videoId: {}", videoId);

        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error updating liveStreams", e);
        }
    }

    /**
     * Helper: Convert Firestore document to Event object
     */
    private Event documentToEvent(DocumentSnapshot document) {
        Event event = new Event();
        event.setEventId(document.getId());
        event.setTitle(document.getString("title"));
        event.setVideoId(document.getString("videoId"));
        event.setDescription(document.getString("description"));
        event.setStatus(document.getString("status"));
        event.setCreatedAt(document.getDate("createdAt"));
        event.setUpdatedAt(document.getDate("updatedAt"));
        event.setCreatedBy(document.getString("createdBy"));

        // Handle group restriction fields with backward compatibility
        Boolean isRestricted = document.getBoolean("isRestricted");
        event.setRestricted(isRestricted != null && isRestricted);

        List<String> allowedGroups = (List<String>) document.get("allowedGroups");
        event.setAllowedGroups(allowedGroups);

        // Handle logo with backward compatibility
        String logoBase64 = document.getString("logoBase64");
        event.setLogoBase64(logoBase64 != null ? logoBase64 : "");

        return event;
    }

}
