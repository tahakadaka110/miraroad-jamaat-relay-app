package its.relay.portal.model;

import java.util.List;

public class BulkUserRequest {
    private String itsNumbers; // Comma-separated

    public String getItsNumbers() {
        return itsNumbers;
    }

    public void setItsNumbers(String itsNumbers) {
        this.itsNumbers = itsNumbers;
    }
}
