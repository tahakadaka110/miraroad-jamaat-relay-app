package its.relay.portal.model;

import java.util.Date;
import java.util.List;

/**
 * Model representing a user
 */
public class User {

    private String itsNumber;
    private String name;
    private String phone;
    private String enable;        // "Y" or "N"
    private String active;        // "Y" or "N"
    private String token;
    private Date lastActivity;
    private List<String> groups;  // List of group IDs
    private Date updatedAt;

    // Default constructor
    public User() {
    }

    // Constructor with essential fields
    public User(String itsNumber, String name, String phone, String enable) {
        this.itsNumber = itsNumber;
        this.name = name;
        this.phone = phone;
        this.enable = enable;
        this.active = "N";
    }

    // Getters and Setters

    public String getItsNumber() {
        return itsNumber;
    }

    public void setItsNumber(String itsNumber) {
        this.itsNumber = itsNumber;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEnable() {
        return enable;
    }

    public void setEnable(String enable) {
        this.enable = enable;
    }

    public String getActive() {
        return active;
    }

    public void setActive(String active) {
        this.active = active;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public Date getLastActivity() {
        return lastActivity;
    }

    public void setLastActivity(Date lastActivity) {
        this.lastActivity = lastActivity;
    }

    public List<String> getGroups() {
        return groups;
    }

    public void setGroups(List<String> groups) {
        this.groups = groups;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public String toString() {
        return "User{" +
                "itsNumber='" + itsNumber + '\'' +
                ", name='" + name + '\'' +
                ", phone='" + phone + '\'' +
                ", enable='" + enable + '\'' +
                ", active='" + active + '\'' +
                ", groups=" + groups +
                '}';
    }
}
