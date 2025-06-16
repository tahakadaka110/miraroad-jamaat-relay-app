package its.relay.portal.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class AdminLoginRequest {

    @JsonProperty("itsNumber")
    private String itsNumber;

    @JsonProperty("password")
    private String password;

    // Default constructor
    public AdminLoginRequest() {}

    // Constructor with parameters
    public AdminLoginRequest(String itsNumber, String password) {
        this.itsNumber = itsNumber;
        this.password = password;
    }

    // Getters and setters
    public String getItsNumber() {
        return itsNumber;
    }

    public void setItsNumber(String itsNumber) {
        this.itsNumber = itsNumber;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    @Override
    public String toString() {
        return "LoginRequest{" +
                "itsNumber='" + itsNumber + '\'' +
                ", password='[PROTECTED]'" +
                '}';
    }
}