package its.relay.portal.service;

import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.*;
import its.relay.portal.constants.FirestoreConstants;
import its.relay.portal.model.UserGroup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

@Service
public class GroupService {

    private static final Logger logger = LoggerFactory.getLogger(GroupService.class);

    private final Firestore firestore;
    private static final String DEFAULT_GROUP_NAME = "Default Users";

    @Autowired
    public GroupService(Firestore firestore) {
        this.firestore = firestore;
    }

    /**
     * Generate group ID from name (lowercase with underscores)
     */
    private String generateGroupId(String name) {
        return name.toLowerCase().trim().replaceAll("\\s+", "_");
    }

    /**
     * Get the default group ID
     */
    public String getDefaultGroupId() {
        return generateGroupId(DEFAULT_GROUP_NAME);
    }

    /**
     * Create a new custom group
     */
    public String createGroup(UserGroup group, String adminItsNumber) {
        try {
            // Generate group ID from name
            String groupId = generateGroupId(group.getName());

            // Validate that group ID doesn't already exist
            DocumentSnapshot existingDoc = firestore.collection(FirestoreConstants.COLLECTION_GROUPS)
                    .document(groupId)
                    .get()
                    .get();

            if (existingDoc.exists()) {
                throw new IllegalArgumentException("Group with name '" + group.getName() + "' already exists");
            }

            // Create new group
            group.setGroupId(groupId);
            group.setDefault(false);
            group.setCreatedAt(new Date());
            group.setCreatedBy(adminItsNumber);
            group.setMemberCount(0);

            Map<String, Object> groupData = new HashMap<>();
            groupData.put("name", group.getName());
            groupData.put("description", group.getDescription());
            groupData.put("isDefault", group.isDefault());
            groupData.put("createdAt", group.getCreatedAt());
            groupData.put("createdBy", group.getCreatedBy());
            groupData.put("memberCount", group.getMemberCount());

            firestore.collection(FirestoreConstants.COLLECTION_GROUPS).document(groupId).set(groupData).get();
            logger.info("Group created successfully with ID: {}", groupId);

            return groupId;

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Error creating group", e);
            throw new RuntimeException("Failed to create group", e);
        }
    }

    /**
     * Get all groups ordered by name
     */
    public List<UserGroup> getAllGroups() {
        try {
            ApiFuture<QuerySnapshot> querySnapshot = firestore.collection(FirestoreConstants.COLLECTION_GROUPS)
                    .orderBy("name")
                    .get();

            List<QueryDocumentSnapshot> documents = querySnapshot.get().getDocuments();

            return documents.stream()
                    .map(this::documentToUserGroup)
                    .collect(Collectors.toList());

        } catch (Exception e) {
            logger.error("Error getting all groups", e);
            throw new RuntimeException("Failed to get all groups", e);
        }
    }

    /**
     * Get group by ID
     */
    public UserGroup getGroupById(String groupId) {
        try {
            DocumentSnapshot document = firestore.collection(FirestoreConstants.COLLECTION_GROUPS)
                    .document(groupId)
                    .get()
                    .get();

            if (!document.exists()) {
                throw new IllegalArgumentException("Group not found: " + groupId);
            }

            return documentToUserGroup(document);

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Error getting group by ID", e);
            throw new RuntimeException("Failed to get group", e);
        }
    }

    /**
     * Update group
     */
    public void updateGroup(String groupId, UserGroup group) {
        try {
            DocumentReference docRef = firestore.collection(FirestoreConstants.COLLECTION_GROUPS).document(groupId);
            DocumentSnapshot document = docRef.get().get();

            if (!document.exists()) {
                throw new IllegalArgumentException("Group not found: " + groupId);
            }

            // Check if it's the default group
            Boolean isDefault = document.getBoolean("isDefault");
            if (isDefault != null && isDefault) {
                throw new IllegalArgumentException("Cannot modify default group");
            }

            // Cannot change group name (since ID is based on name)
            String currentName = document.getString("name");
            if (!currentName.equals(group.getName())) {
                throw new IllegalArgumentException("Cannot change group name. Create a new group instead.");
            }

            // Only update description
            Map<String, Object> updates = new HashMap<>();
            updates.put("description", group.getDescription());
            updates.put("updatedAt", new Date());

            docRef.update(updates).get();
            logger.info("Group updated successfully: {}", groupId);

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Error updating group", e);
            throw new RuntimeException("Failed to update group", e);
        }
    }

    /**
     * Delete group
     */
    public void deleteGroup(String groupId) {
        try {
            DocumentReference docRef = firestore.collection(FirestoreConstants.COLLECTION_GROUPS).document(groupId);
            DocumentSnapshot document = docRef.get().get();

            if (!document.exists()) {
                throw new IllegalArgumentException("Group not found: " + groupId);
            }

            // Cannot delete default group
            Boolean isDefault = document.getBoolean("isDefault");
            if (isDefault != null && isDefault) {
                throw new IllegalArgumentException("Cannot delete default group");
            }

            // Check if group has members
            Long memberCount = document.getLong("memberCount");
            if (memberCount != null && memberCount > 0) {
                throw new IllegalArgumentException("Cannot delete group with members. Please remove all members first.");
            }

            docRef.delete().get();
            logger.info("Group deleted successfully: {}", groupId);

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Error deleting group", e);
            throw new RuntimeException("Failed to delete group", e);
        }
    }

    /**
     * Add user to group
     */
    public void addUserToGroup(String itsNumber, String groupId) {
        try {
            // Verify group exists
            DocumentSnapshot groupDoc = firestore.collection(FirestoreConstants.COLLECTION_GROUPS)
                    .document(groupId)
                    .get()
                    .get();

            if (!groupDoc.exists()) {
                throw new IllegalArgumentException("Group not found: " + groupId);
            }

            // Get user document
            Query query = firestore.collection(FirestoreConstants.COLLECTION_USERS)
                    .whereEqualTo("itsNumber", itsNumber)
                    .limit(1);

            List<QueryDocumentSnapshot> userDocs = query.get().get().getDocuments();

            if (userDocs.isEmpty()) {
                throw new IllegalArgumentException("User not found: " + itsNumber);
            }

            DocumentSnapshot userDoc = userDocs.get(0);
            List<String> groups = (List<String>) userDoc.get(FirestoreConstants.COLLECTION_GROUPS);

            if (groups == null) {
                groups = new ArrayList<>();
            }

            // Add group if not already present
            if (!groups.contains(groupId)) {
                groups.add(groupId);

                Map<String, Object> updates = new HashMap<>();
                updates.put(FirestoreConstants.COLLECTION_GROUPS, groups);
                updates.put("updatedAt", new Date());

                firestore.collection(FirestoreConstants.COLLECTION_USERS)
                        .document(userDoc.getId())
                        .update(updates)
                        .get();

                // Increment group member count
                Long memberCount = groupDoc.getLong("memberCount");
                long newCount = (memberCount != null ? memberCount : 0) + 1;

                firestore.collection(FirestoreConstants.COLLECTION_GROUPS)
                        .document(groupId)
                        .update("memberCount", newCount)
                        .get();

                logger.info("User {} added to group {}", itsNumber, groupId);
            }

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Error adding user to group", e);
            throw new RuntimeException("Failed to add user to group", e);
        }
    }

    /**
     * Remove user from group
     */
    public void removeUserFromGroup(String itsNumber, String groupId) {
        try {
            // Verify group exists
            DocumentSnapshot groupDoc = firestore.collection(FirestoreConstants.COLLECTION_GROUPS)
                    .document(groupId)
                    .get()
                    .get();

            if (!groupDoc.exists()) {
                throw new IllegalArgumentException("Group not found: " + groupId);
            }

            // Get user document
            Query query = firestore.collection(FirestoreConstants.COLLECTION_USERS)
                    .whereEqualTo("itsNumber", itsNumber)
                    .limit(1);

            List<QueryDocumentSnapshot> userDocs = query.get().get().getDocuments();

            if (userDocs.isEmpty()) {
                throw new IllegalArgumentException("User not found: " + itsNumber);
            }

            DocumentSnapshot userDoc = userDocs.get(0);
            List<String> groups = (List<String>) userDoc.get(FirestoreConstants.COLLECTION_GROUPS);

            if (groups == null || !groups.contains(groupId)) {
                logger.warn("User {} is not in group {}", itsNumber, groupId);
                return;
            }

            // Cannot remove from default group if it's the last group
            Boolean isDefault = groupDoc.getBoolean("isDefault");
            if (isDefault != null && isDefault && groups.size() == 1) {
                throw new IllegalArgumentException("Cannot remove user from default group when it's their only group");
            }

            groups.remove(groupId);

            Map<String, Object> updates = new HashMap<>();
            updates.put(FirestoreConstants.COLLECTION_GROUPS, groups);
            updates.put("updatedAt", new Date());

            firestore.collection(FirestoreConstants.COLLECTION_USERS)
                    .document(userDoc.getId())
                    .update(updates)
                    .get();

            // Decrement group member count
            Long memberCount = groupDoc.getLong("memberCount");
            long newCount = Math.max(0, (memberCount != null ? memberCount : 0) - 1);

            firestore.collection(FirestoreConstants.COLLECTION_GROUPS)
                    .document(groupId)
                    .update("memberCount", newCount)
                    .get();

            logger.info("User {} removed from group {}", itsNumber, groupId);

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Error removing user from group", e);
            throw new RuntimeException("Failed to remove user from group", e);
        }
    }

    /**
     * Get user's groups
     */
    public List<String> getUserGroups(String itsNumber) {
        try {
            Query query = firestore.collection(FirestoreConstants.COLLECTION_USERS)
                    .whereEqualTo("itsNumber", itsNumber)
                    .limit(1);

            List<QueryDocumentSnapshot> userDocs = query.get().get().getDocuments();

            if (userDocs.isEmpty()) {
                logger.warn("User not found: {}, returning empty groups list", itsNumber);
                return new ArrayList<>();  // Return empty list instead of throwing exception
            }

            List<String> groups = (List<String>) userDocs.get(0).get(FirestoreConstants.COLLECTION_GROUPS);
            return groups != null ? groups : new ArrayList<>();

        } catch (Exception e) {
            logger.error("Error getting user groups for {}", itsNumber, e);
            return new ArrayList<>();  // Return empty list on error to prevent cascade failures
        }
    }

    /**
     * Get group members
     */
    public List<String> getGroupMembers(String groupId) {
        try {
            // Verify group exists
            DocumentSnapshot groupDoc = firestore.collection(FirestoreConstants.COLLECTION_GROUPS)
                    .document(groupId)
                    .get()
                    .get();

            if (!groupDoc.exists()) {
                throw new IllegalArgumentException("Group not found: " + groupId);
            }

            Query query = firestore.collection(FirestoreConstants.COLLECTION_USERS)
                    .whereArrayContains(FirestoreConstants.COLLECTION_GROUPS, groupId);

            List<QueryDocumentSnapshot> userDocs = query.get().get().getDocuments();

            return userDocs.stream()
                    .map(doc -> doc.getString("itsNumber"))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Error getting group members", e);
            throw new RuntimeException("Failed to get group members", e);
        }
    }

    /**
     * Get group members with details (name, phone)
     */
    public List<Map<String, Object>> getGroupMembersWithDetails(String groupId) {
        try {
            // Verify group exists
            DocumentSnapshot groupDoc = firestore.collection(FirestoreConstants.COLLECTION_GROUPS)
                    .document(groupId)
                    .get()
                    .get();

            if (!groupDoc.exists()) {
                throw new IllegalArgumentException("Group not found: " + groupId);
            }

            Query query = firestore.collection(FirestoreConstants.COLLECTION_USERS)
                    .whereArrayContains(FirestoreConstants.COLLECTION_GROUPS, groupId);

            List<QueryDocumentSnapshot> userDocs = query.get().get().getDocuments();

            return userDocs.stream()
                    .map(doc -> {
                        Map<String, Object> member = new HashMap<>();
                        member.put("itsNumber", doc.getString("itsNumber"));
                        member.put("name", doc.getString("name"));
                        member.put("phone", doc.getString("phone"));
                        return member;
                    })
                    .collect(Collectors.toList());

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Error getting group members with details", e);
            throw new RuntimeException("Failed to get group members with details", e);
        }
    }


    /**
     * Convert Firestore document to UserGroup object
     */
    private UserGroup documentToUserGroup(DocumentSnapshot document) {
        UserGroup group = new UserGroup();
        group.setGroupId(document.getId());
        group.setName(document.getString("name"));
        group.setDescription(document.getString("description"));

        Boolean isDefault = document.getBoolean("isDefault");
        group.setDefault(isDefault != null && isDefault);

        Date createdAt = document.getDate("createdAt");
        group.setCreatedAt(createdAt);

        group.setCreatedBy(document.getString("createdBy"));

        Long memberCount = document.getLong("memberCount");
        group.setMemberCount(memberCount != null ? memberCount.intValue() : 0);

        return group;
    }

    /**
     * Associate all users to a specific group
     */
    public int associateAllUsersToGroup(String groupId) throws ExecutionException, InterruptedException {
        logger.info("Associating all users to group: {}", groupId);

        // Validate group exists
        getGroupById(groupId);

        // Get all users
        ApiFuture<QuerySnapshot> usersQuery = firestore.collection(FirestoreConstants.COLLECTION_USERS).get();
        List<QueryDocumentSnapshot> userDocs = usersQuery.get().getDocuments();

        int associatedCount = 0;

        // Associate each user to the group
        for (QueryDocumentSnapshot userDoc : userDocs) {
            String itsNumber = userDoc.getId();

            // Get user's current groups
            Object groupsObj = userDoc.get(FirestoreConstants.FIELD_GROUPS);
            List<String> groups = new ArrayList<>();

            if (groupsObj instanceof List) {
                groups = new ArrayList<>((List<String>) groupsObj);
            }

            // Add group if not already present
            if (!groups.contains(groupId)) {
                groups.add(groupId);

                // Update user's groups
                firestore.collection(FirestoreConstants.COLLECTION_USERS)
                        .document(itsNumber)
                        .update(FirestoreConstants.FIELD_GROUPS, groups)
                        .get();

                associatedCount++;
            }
        }

        // Update group member count
        firestore.collection(FirestoreConstants.COLLECTION_GROUPS)
                .document(groupId)
                .update("memberCount", associatedCount)
                .get();

        logger.info("Associated {} users to group {}", associatedCount, groupId);
        return associatedCount;
    }

    /**
     * Disassociate all users from a specific group
     */
    public int disassociateAllUsersFromGroup(String groupId) throws ExecutionException, InterruptedException {
        logger.info("Disassociating all users from group: {}", groupId);

        // Validate group exists
        getGroupById(groupId);

        // Get all users
        ApiFuture<QuerySnapshot> usersQuery = firestore.collection(FirestoreConstants.COLLECTION_USERS).get();
        List<QueryDocumentSnapshot> userDocs = usersQuery.get().getDocuments();

        int disassociatedCount = 0;

        // Remove group from each user
        for (QueryDocumentSnapshot userDoc : userDocs) {
            String itsNumber = userDoc.getId();

            // Get user's current groups
            Object groupsObj = userDoc.get(FirestoreConstants.FIELD_GROUPS);
            List<String> groups = new ArrayList<>();

            if (groupsObj instanceof List) {
                groups = new ArrayList<>((List<String>) groupsObj);
            }

            // Remove group if present
            if (groups.contains(groupId)) {
                groups.remove(groupId);

                // Update user's groups
                firestore.collection(FirestoreConstants.COLLECTION_USERS)
                        .document(itsNumber)
                        .update(FirestoreConstants.FIELD_GROUPS, groups)
                        .get();

                disassociatedCount++;
            }
        }

        // Update group member count to 0
        firestore.collection(FirestoreConstants.COLLECTION_GROUPS)
                .document(groupId)
                .update("memberCount", 0)
                .get();

        logger.info("Disassociated {} users from group {}", disassociatedCount, groupId);
        return disassociatedCount;
    }
}
