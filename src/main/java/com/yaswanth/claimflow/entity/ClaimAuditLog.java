package com.yaswanth.claimflow.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "claim_audit_log")
public class ClaimAuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "claim_id", nullable = false)
    private Claim claim;

    @Column(name = "from_status", length = 30)
    private String fromStatus;

    @Column(name = "to_status", nullable = false, length = 30)
    private String toStatus;

    @Column(name = "actor_username", nullable = false, length = 50)
    private String actorUsername;

    @Column(length = 2000)
    private String remarks;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime timestamp;

    protected ClaimAuditLog() {
    }

    public ClaimAuditLog(Claim claim, String fromStatus, String toStatus, String actorUsername,
            String remarks, LocalDateTime timestamp) {
        this.claim = claim;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.actorUsername = actorUsername;
        this.remarks = remarks;
        this.timestamp = timestamp;
    }

    public Long getId() { return id; }
    public Claim getClaim() { return claim; }
    public String getFromStatus() { return fromStatus; }
    public String getToStatus() { return toStatus; }
    public String getActorUsername() { return actorUsername; }
    public String getRemarks() { return remarks; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
