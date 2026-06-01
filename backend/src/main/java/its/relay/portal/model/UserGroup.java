package its.relay.portal.model;

import java.util.Date;

/**
 * Model representing a user group for event access control
 */
public class UserGroup {

    private String groupId;
    private String name;
    private String description;
    private boolean isDefault;     // Is this the default group?
    private Date createdAt;
    private String createdBy;      // Admin ITS number who created this group
    private int memberCount;       // Cached count of members

    // Default constructor
    public UserGroup() {
    }

    // Constructor with essential fields
    public UserGroup(String name, String description, boolean isDefault) {
        this.name = name;
        this.description = description;
        this.isDefault = isDefault;
        this.memberCount = 0;
    }

    // Getters and Setters

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isDefault() {
        return isDefault;
    }

    public void setDefault(boolean isDefault) {
        this.isDefault = isDefault;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public int getMemberCount() {
        return memberCount;
    }

    public void setMemberCount(int memberCount) {
        this.memberCount = memberCount;
    }

    @Override
    public String toString() {
        return "UserGroup{" +
                "groupId='" + groupId + '\'' +
                ", name='" + name + '\'' +
                ", isDefault=" + isDefault +
                ", memberCount=" + memberCount +
                '}';
    }
}
