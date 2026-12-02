package com.yaswanth.claimflow.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.yaswanth.claimflow.entity.ClaimAuditLog;

public interface ClaimAuditLogRepository extends JpaRepository<ClaimAuditLog, Long> {
    List<ClaimAuditLog> findByClaim_ClaimIdOrderByTimestampAscIdAsc(Long claimId);
}
