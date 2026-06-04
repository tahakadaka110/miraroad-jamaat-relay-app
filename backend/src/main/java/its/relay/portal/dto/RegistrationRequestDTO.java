package its.relay.portal.dto;

import java.util.Date;

/**
 * DTO for user registration requests
 */
public class RegistrationRequestDTO {
    private String requestId;
    private String itsNumber;
    private String name;
    private String phone;
    private String reason;
    private String status; // "pending", "approved", "rejected"
    private Date requestedAt;
    private Date reviewedAt;
    private String reviewedBy;
    private String rejectionReason;

    public RegistrationRequestDTO() {
    }

    public RegistrationRequestDTO(String requestId, String itsNumber, String name, String phone,
                                 String reason, String status, Date requestedAt, Date reviewedAt,
                                 String reviewedBy, String rejectionReason) {
        this.requestId = requestId;
        this.itsNumber = itsNumber;
        this.name = name;
        this.phone = phone;
        this.reason = reason;
        this.status = status;
        this.requestedAt = requestedAt;
        this.reviewedAt = reviewedAt;
        this.reviewedBy = reviewedBy;
        this.rejectionReason = rejectionReason;
    }

    // Getters and Setters
    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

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

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Date getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(Date requestedAt) {
        this.requestedAt = requestedAt;
    }

    public Date getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(Date reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public String getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(String reviewedBy) {
        this.reviewedBy = reviewedBy;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }
}
