package com.yaswanth.claimflow.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.yaswanth.claimflow.domain.ClaimStatus;
import com.yaswanth.claimflow.domain.ClaimPolicyRules;
import com.yaswanth.claimflow.dto.ClaimDTO;
import com.yaswanth.claimflow.dto.request.CreateClaimRequest;
import com.yaswanth.claimflow.dto.request.ReviewClaimRequest;
import com.yaswanth.claimflow.dto.response.ClaimAuditDTO;
import com.yaswanth.claimflow.entity.Claim;
import com.yaswanth.claimflow.entity.ClaimAuditLog;
import com.yaswanth.claimflow.entity.User;
import com.yaswanth.claimflow.repository.ClaimAuditLogRepository;
import com.yaswanth.claimflow.repository.ClaimRepository;
import com.yaswanth.claimflow.repository.UserRepository;

@Service
public class ClaimService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "claimDate");
    private final ClaimRepository claimRepository;
    private final ClaimAuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public ClaimService(
            ClaimRepository claimRepository,
            ClaimAuditLogRepository auditLogRepository,
            UserRepository userRepository) {
        this.claimRepository = claimRepository;
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ClaimDTO createClaim(String username, CreateClaimRequest request) {
        User user = userRepository.findByUsername(username);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }

        String claimType = request.claimType().trim().toUpperCase(Locale.ROOT);
        String policyNumber = request.policyNumber().trim().toUpperCase(Locale.ROOT);
        if (claimRepository.existsByPolicyNumberAndIncidentDateAndClaimTypeIgnoreCase(
                policyNumber, request.incidentDate(), claimType)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A claim already exists for this policy, incident date, and claim type");
        }

        ClaimPolicyRules.Terms terms = ClaimPolicyRules.forType(claimType);
        Date now = new Date();
        Claim claim = new Claim();
        claim.setUser(user);
        claim.setEmailId(request.emailId().trim().toLowerCase());
        claim.setClaimType(claimType);
        claim.setClaimAmount(request.claimAmount());
        claim.setDescription(request.description().trim());
        claim.setPolicyNumber(policyNumber);
        claim.setIncidentDate(request.incidentDate());
        claim.setDeductibleAmount(terms.deductible());
        claim.setCoverageLimit(terms.coverageLimit());
        claim.setClaimStatus(ClaimStatus.SUBMITTED.name());
        claim.setClaimDate(now);
        claim.setLastUpdated(now);
        try {
            claim = claimRepository.saveAndFlush(claim);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A claim already exists for this policy, incident date, and claim type", exception);
        }
        claim.setClaimReference(String.format("CLM-%d-%04d", request.incidentDate().getYear(), claim.getClaimId()));
        claim = claimRepository.save(claim);
        recordAudit(claim, null, ClaimStatus.SUBMITTED, username, "Claim submitted");
        return convertToDTO(claim);
    }

    @Transactional(readOnly = true)
    public List<ClaimDTO> listClaims(String username, String role, String status) {
        List<Claim> claims;
        if ("POLICYHOLDER".equals(role)) {
            User user = userRepository.findByUsername(username);
            if (user == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
            }
            claims = claimRepository.findByUser_UserId(user.getUserId(), NEWEST_FIRST);
        } else {
            claims = claimRepository.findAll(NEWEST_FIRST);
        }

        return claims.stream()
                .filter(claim -> status == null || status.isBlank()
                        || claim.getClaimStatus().equalsIgnoreCase(status))
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ClaimDTO getClaim(Long claimId, String username, String role) {
        Claim claim = findClaimById(claimId);
        verifyOwnership(claim, username, role);
        return convertToDTO(claim);
    }

    @Transactional(readOnly = true)
    public List<ClaimAuditDTO> getHistory(Long claimId, String username, String role) {
        Claim claim = findClaimById(claimId);
        verifyOwnership(claim, username, role);
        return auditLogRepository.findByClaim_ClaimIdOrderByTimestampAscIdAsc(claimId).stream()
                .map(entry -> new ClaimAuditDTO(
                        entry.getFromStatus(),
                        entry.getToStatus(),
                        entry.getActorUsername(),
                        entry.getRemarks(),
                        entry.getTimestamp()))
                .collect(Collectors.toList());
    }

    @Transactional
    public ClaimDTO reviewClaim(Long claimId, String username, String role, ReviewClaimRequest request) {
        if (!"ADJUSTER".equals(role) && !"ADMIN".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only adjusters can review claims");
        }

        Claim claim = findClaimById(claimId);
        ClaimStatus current = parseStatus(claim.getClaimStatus());
        ClaimStatus next = parseStatus(request.status());
        if (!current.canTransitionTo(next)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Claim cannot transition from " + current + " to " + next);
        }

        if (next == ClaimStatus.APPROVED || next == ClaimStatus.PARTIALLY_APPROVED) {
            BigDecimal maximumPayout = calculateMaximumPayout(claim);
            BigDecimal approvedPayout;
            try {
                approvedPayout = next == ClaimStatus.APPROVED
                        ? maximumPayout
                        : normalizeMoney(request.approvedPayoutAmount());
            } catch (ArithmeticException exception) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Approved payout must have no more than two decimal places");
            }
            if (approvedPayout == null
                    || (next == ClaimStatus.PARTIALLY_APPROVED && approvedPayout.signum() <= 0)
                    || approvedPayout.compareTo(maximumPayout) > 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Approved payout must be greater than zero and cannot exceed the policy payout");
            }
            claim.setApprovedPayoutAmount(approvedPayout);
        } else if (request.approvedPayoutAmount() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A payout can only be set when approving a claim");
        }

        claim.setClaimStatus(next.name());
        claim.setReviewNote(request.reviewNote() == null ? null : request.reviewNote().trim());
        claim.setLastUpdated(new Date());
        claim = claimRepository.save(claim);
        recordAudit(claim, current, next, username, request.reviewNote());
        return convertToDTO(claim);
    }

    @Transactional(readOnly = true)
    public Claim findClaimById(Long claimId) {
        return claimRepository.findById(claimId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Claim not found"));
    }

    @Transactional(readOnly = true)
    public String getClaimStatus(Long claimId) {
        return findClaimById(claimId).getClaimStatus();
    }

    public ClaimDTO convertToDTO(Claim claim) {
        ClaimDTO result = new ClaimDTO(
                claim.getClaimId(),
                claim.getUser() == null ? null : claim.getUser().getUserId(),
                claim.getEmailId(),
                claim.getClaimDate(),
                claim.getClaimAmount(),
                claim.getClaimType(),
                claim.getDescription(),
                claim.getClaimStatus(),
                claim.getReviewNote(),
                claim.getLastUpdated());
        result.setClaimReference(claim.getClaimReference());
        result.setPolicyNumber(claim.getPolicyNumber());
        result.setIncidentDate(claim.getIncidentDate());
        result.setDeductibleAmount(claim.getDeductibleAmount());
        result.setCoverageLimit(claim.getCoverageLimit());
        result.setApprovedPayoutAmount(claim.getApprovedPayoutAmount());
        return result;
    }

    private BigDecimal calculateMaximumPayout(Claim claim) {
        BigDecimal netOfDeductible = BigDecimal.valueOf(claim.getClaimAmount())
                .subtract(claim.getDeductibleAmount())
                .max(BigDecimal.ZERO);
        return netOfDeductible.min(claim.getCoverageLimit()).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal normalizeMoney(BigDecimal amount) {
        return amount == null ? null : amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    private ClaimStatus parseStatus(String status) {
        try {
            return ClaimStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown claim status");
        }
    }

    private void recordAudit(Claim claim, ClaimStatus from, ClaimStatus to, String actor, String remarks) {
        auditLogRepository.save(new ClaimAuditLog(
                claim, from == null ? null : from.name(), to.name(), actor,
                remarks == null || remarks.isBlank() ? null : remarks.trim(), LocalDateTime.now()));
    }

    private void verifyOwnership(Claim claim, String username, String role) {
        if (!"ADJUSTER".equals(role) && !"ADMIN".equals(role)
                && (claim.getUser() == null || !claim.getUser().getUsername().equals(username))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access this claim");
        }
    }

}
