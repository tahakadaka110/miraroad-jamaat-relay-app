package its.relay.portal.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class LoginRequest {

    @NotBlank(message = "ITS Number is required")
    @Pattern(regexp = "^[0-9]{8}$", message = "ITS Number must be 8 digits")
    private String itsNumber;

    public String getItsNumber() {
        return itsNumber;
    }

    public void setItsNumber(String itsNumber) {
        this.itsNumber = itsNumber;
    }
}
