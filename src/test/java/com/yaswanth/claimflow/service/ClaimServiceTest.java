package com.yaswanth.claimflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.yaswanth.claimflow.dto.request.CreateClaimRequest;
import com.yaswanth.claimflow.dto.request.ReviewClaimRequest;
import com.yaswanth.claimflow.entity.Claim;
import com.yaswanth.claimflow.entity.User;
import com.yaswanth.claimflow.repository.ClaimAuditLogRepository;
import com.yaswanth.claimflow.repository.ClaimRepository;
import com.yaswanth.claimflow.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class ClaimServiceTest {

    @Mock private ClaimRepository claimRepository;
    @Mock private ClaimAuditLogRepository auditLogRepository;
    @Mock private UserRepository userRepository;

    private ClaimService claimService;

    @BeforeEach
    void setUp() {
        claimService = new ClaimService(claimRepository, auditLogRepository, userRepository);
    }

    @Test
    void createClaimAssignsReferenceAndRecordsInitialAudit() {
        User user = new User();
        user.setUserId(8L);
        user.setUsername("policyholder1");
        when(userRepository.findByUsername("policyholder1")).thenReturn(user);
        when(claimRepository.saveAndFlush(any(Claim.class))).thenAnswer(invocation -> {
            Claim claim = invocation.getArgument(0);
            claim.setClaimId(27L);
            return claim;
        });
        when(claimRepository.save(any(Claim.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = claimService.createClaim("policyholder1",
                new CreateClaimRequest("auto", 1200.0, "person@example.com",
                        "A detailed account of the damage to my vehicle.", "auto-12345",
                        LocalDate.of(2026, 5, 1)));

        assertEquals(8L, result.getUserId());
        assertEquals("SUBMITTED", result.getClaimStatus());
        assertEquals("CLM-2026-0027", result.getClaimReference());
        assertEquals(new BigDecimal("500.00"), result.getDeductibleAmount());
        verify(auditLogRepository).save(any());
    }

    @Test
    void duplicatePolicyIncidentAndTypeReturnsConflict() {
        when(userRepository.findByUsername("policyholder1")).thenReturn(new User());
        when(claimRepository.existsByPolicyNumberAndIncidentDateAndClaimTypeIgnoreCase(
                "AUTO-12345", LocalDate.of(2026, 5, 1), "AUTO")).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> claimService.createClaim("policyholder1",
                        new CreateClaimRequest("AUTO", 1200.0, "person@example.com",
                                "A detailed account of the damage to my vehicle.", "AUTO-12345",
                                LocalDate.of(2026, 5, 1))));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void policyholderCannotReadAnotherUsersClaim() {
        User owner = new User();
        owner.setUsername("owner");
        Claim claim = new Claim();
        claim.setUser(owner);
        when(claimRepository.findById(4L)).thenReturn(Optional.of(claim));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> claimService.getClaim(4L, "other-user", "POLICYHOLDER"));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    @Test
    void onlyAdjustersCanChangeClaimDecisions() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> claimService.reviewClaim(4L, "policyholder1", "POLICYHOLDER",
                        new ReviewClaimRequest("APPROVED", "Looks good", null)));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    @Test
    void invalidTransitionReturnsConflict() {
        Claim claim = claim("SUBMITTED", 4000, 500, 25000);
        when(claimRepository.findById(4L)).thenReturn(Optional.of(claim));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> claimService.reviewClaim(4L, "adjuster1", "ADJUSTER",
                        new ReviewClaimRequest("APPROVED", "Skipping review", null)));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void approvedPayoutIsCappedAfterDeductible() {
        Claim claim = claim("UNDER_REVIEW", 30000, 500, 25000);
        when(claimRepository.findById(4L)).thenReturn(Optional.of(claim));
        when(claimRepository.save(claim)).thenReturn(claim);

        var result = claimService.reviewClaim(4L, "adjuster1", "ADJUSTER",
                new ReviewClaimRequest("APPROVED", "Policy limit applies", null));

        assertEquals("APPROVED", result.getClaimStatus());
        assertEquals(new BigDecimal("25000.00"), result.getApprovedPayoutAmount());
        verify(auditLogRepository).save(any());
    }

    @Test
    void partialApprovalCannotExceedCalculatedPayout() {
        Claim claim = claim("UNDER_REVIEW", 4000, 500, 25000);
        when(claimRepository.findById(4L)).thenReturn(Optional.of(claim));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> claimService.reviewClaim(4L, "adjuster1", "ADJUSTER",
                        new ReviewClaimRequest("PARTIALLY_APPROVED", "Partial reimbursement",
                                new BigDecimal("4000.00"))));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    private Claim claim(String status, double amount, double deductible, double coverageLimit) {
        Claim claim = new Claim();
        claim.setClaimId(4L);
        claim.setClaimStatus(status);
        claim.setClaimAmount(amount);
        claim.setDeductibleAmount(BigDecimal.valueOf(deductible));
        claim.setCoverageLimit(BigDecimal.valueOf(coverageLimit));
        return claim;
    }
}
