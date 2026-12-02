package com.yaswanth.claimflow.dto;

import java.util.Date;
import java.math.BigDecimal;
import java.time.LocalDate;

public class ClaimDTO {
    private Long claimId;
    private Long userId;
    private String emailId;
    private Date claimDate;
    private Double claimAmount;
    private String claimType;
    private String description;
    private String reviewNote;
    private String claimStatus;
    private Date lastUpdated;
    private String claimReference;
    private String policyNumber;
    private LocalDate incidentDate;
    private BigDecimal deductibleAmount;
    private BigDecimal coverageLimit;
    private BigDecimal approvedPayoutAmount;

    // Constructors, getters, and setters

    public ClaimDTO() {}

    public ClaimDTO(Long claimId, Long userId, Date claimDate, Double claimAmount, String claimType, String claimStatus, Date lastUpdated) {
        this.claimId = claimId;
        this.userId = userId;
        this.claimDate = claimDate;
        this.claimAmount = claimAmount;
        this.claimType = claimType;
        this.claimStatus = claimStatus;
        this.lastUpdated = lastUpdated;
    }

    public ClaimDTO(Long claimId, Long userId, String emailId, Date claimDate, Double claimAmount,
            String claimType, String description, String claimStatus, String reviewNote, Date lastUpdated) {
        this(claimId, userId, claimDate, claimAmount, claimType, claimStatus, lastUpdated);
        this.emailId = emailId;
        this.description = description;
        this.reviewNote = reviewNote;
    }

    // Getters and setters omitted for brevity
    
    // Getters
    public Long getClaimId() {
        return claimId;
    }

    public Long getUserId() {
        return userId;
    }

    public Date getClaimDate() {
        return claimDate;
    }

    public Double getClaimAmount() {
        return claimAmount;
    }

    public String getClaimType() {
        return claimType;
    }

    public String getDescription() {
        return description;
    }

    public String getReviewNote() {
        return reviewNote;
    }

    public String getClaimStatus() {
        return claimStatus;
    }
    public String getEmailId() {
        return emailId;
    }
    public Date getLastUpdated() {
        return lastUpdated;
    }
    public String getClaimReference() { return claimReference; }
    public String getPolicyNumber() { return policyNumber; }
    public LocalDate getIncidentDate() { return incidentDate; }
    public BigDecimal getDeductibleAmount() { return deductibleAmount; }
    public BigDecimal getCoverageLimit() { return coverageLimit; }
    public BigDecimal getApprovedPayoutAmount() { return approvedPayoutAmount; }

    // Setters
    public void setClaimId(Long claimId) {
        this.claimId = claimId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public void setClaimDate(Date claimDate) {
        this.claimDate = claimDate;
    }

    public void setClaimAmount(Double claimAmount) {
        this.claimAmount = claimAmount;
    }

    public void setClaimType(String claimType) {
        this.claimType = claimType;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setReviewNote(String reviewNote) {
        this.reviewNote = reviewNote;
    }

    public void setClaimStatus(String claimStatus) {
        this.claimStatus = claimStatus;
    }

    public void setLastUpdated(Date lastUpdated) {
        this.lastUpdated = lastUpdated;
    }
    public void setClaimReference(String claimReference) { this.claimReference = claimReference; }
    public void setPolicyNumber(String policyNumber) { this.policyNumber = policyNumber; }
    public void setIncidentDate(LocalDate incidentDate) { this.incidentDate = incidentDate; }
    public void setDeductibleAmount(BigDecimal deductibleAmount) { this.deductibleAmount = deductibleAmount; }
    public void setCoverageLimit(BigDecimal coverageLimit) { this.coverageLimit = coverageLimit; }
    public void setApprovedPayoutAmount(BigDecimal approvedPayoutAmount) { this.approvedPayoutAmount = approvedPayoutAmount; }
}
