package its.relay.portal.model;

public class JamaatSettings {
    private String name;
    private String phone;
    private String email;
    private String logoBase64; // Logo stored as base64 string

    public JamaatSettings() {
    }

    public JamaatSettings(String name, String phone, String email, String logoBase64) {
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.logoBase64 = logoBase64;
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

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getLogoBase64() {
        return logoBase64;
    }

    public void setLogoBase64(String logoBase64) {
        this.logoBase64 = logoBase64;
    }
}
