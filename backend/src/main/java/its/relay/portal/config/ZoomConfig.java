package its.relay.portal.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ZoomConfig {

    @Value("${zoom.sdk.key}")
    private String sdkKey;

    @Value("${zoom.sdk.secret}")
    private String sdkSecret;

    @Value("${zoom.meeting.number}")
    private String meetingNumber;

    @Value("${zoom.meeting.password}")
    private String password;

    @Value("${zoom.meeting.role}")
    private int role;

    // Getters & Setters
    public String getSdkKey() {
        return sdkKey;
    }

    public void setSdkKey(String sdkKey) {
        this.sdkKey = sdkKey;
    }

    public String getSdkSecret() {
        return sdkSecret;
    }

    public void setSdkSecret(String sdkSecret) {
        this.sdkSecret = sdkSecret;
    }

    public String getMeetingNumber() {
        return meetingNumber;
    }

    public void setMeetingNumber(String meetingNumber) {
        this.meetingNumber = meetingNumber;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public int getRole() {
        return role;
    }

    public void setRole(int role) {
        this.role = role;
    }
}
