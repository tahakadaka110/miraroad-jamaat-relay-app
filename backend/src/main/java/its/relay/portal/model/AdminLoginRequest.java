package its.relay.portal.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class AdminLoginRequest {

    @NotBlank(message = "ITS Number is required")
    @Pattern(regexp = "^[0-9]{8}$", message = "ITS Number must be 8 digits")
    @JsonProperty("itsNumber")
    private String itsNumber;

    @NotBlank(message = "Password is required")
    @Size(min = 6, message = "Password must be at least 6 characters")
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