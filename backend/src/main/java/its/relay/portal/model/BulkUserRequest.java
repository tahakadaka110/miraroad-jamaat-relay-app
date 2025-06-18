package its.relay.portal.model;

import java.util.List;

public class BulkUserRequest {
    private String itsNumbers;
    private String names;
    private String phones;// Comma-separated



    private String bulkUserData;

    public String getItsNumbers() {
        return itsNumbers;
    }

    public void setItsNumbers(String itsNumbers) {
        this.itsNumbers = itsNumbers;
    }

    public String getNames() {
        return names;
    }

    public void setNames(String names) {
        this.names = names;
    }

    public String getPhones() {
        return phones;
    }

    public void setPhones(String phones) {
        this.phones = phones;
    }

    public String getBulkUserData() {
        return bulkUserData;
    }

    public void setBulkUserData(String bulkUserData) {
        this.bulkUserData = bulkUserData;
    }
}
