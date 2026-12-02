package com.yaswanth.claimflow.repository;

import java.util.Date;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.yaswanth.claimflow.entity.Claim;
import org.springframework.data.domain.Sort;
import java.time.LocalDate;

public interface ClaimRepository extends JpaRepository<Claim, Long> {
    List<Claim> findByUser_UserId(Long userId);
    List<Claim> findByUser_UserIdAndClaimStatusIgnoreCase(Long userId, String claimStatus, Sort sort);
    List<Claim> findByUser_UserId(Long userId, Sort sort);
    List<Claim> findByClaimStatusAndLastUpdatedBefore(String status, Date lastUpdated);
    boolean existsByPolicyNumberAndIncidentDateAndClaimTypeIgnoreCase(
            String policyNumber, LocalDate incidentDate, String claimType);

}