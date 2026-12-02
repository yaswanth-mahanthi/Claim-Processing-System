package com.yaswanth.claimflow.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.yaswanth.claimflow.dto.ClaimDTO;
import com.yaswanth.claimflow.dto.request.ClaimTriageRequest;
import com.yaswanth.claimflow.dto.request.CreateClaimRequest;
import com.yaswanth.claimflow.dto.request.ReviewClaimRequest;
import com.yaswanth.claimflow.dto.response.ClaimTriageResponse;
import com.yaswanth.claimflow.dto.response.ClaimAuditDTO;
import com.yaswanth.claimflow.service.ClaimService;
import com.yaswanth.claimflow.service.ClaimTriageService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/claims")
public class ClaimsController {

    private final ClaimService claimService;
    private final ClaimTriageService claimTriageService;

    public ClaimsController(ClaimService claimService, ClaimTriageService claimTriageService) {
        this.claimService = claimService;
        this.claimTriageService = claimTriageService;
    }

    @PostMapping
    public ResponseEntity<ClaimDTO> createClaim(
            @Valid @RequestBody CreateClaimRequest request, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(claimService.createClaim(authentication.getName(), request));
    }

    @GetMapping
    public List<ClaimDTO> listClaims(
            @RequestParam(required = false) String status, Authentication authentication) {
        return claimService.listClaims(authentication.getName(), roleOf(authentication), status);
    }

    @GetMapping("/{claimId}")
    public ClaimDTO getClaim(@PathVariable Long claimId, Authentication authentication) {
        return claimService.getClaim(claimId, authentication.getName(), roleOf(authentication));
    }

    @GetMapping("/{claimId}/status")
    public String getClaimStatus(@PathVariable Long claimId, Authentication authentication) {
        return claimService.getClaim(claimId, authentication.getName(), roleOf(authentication)).getClaimStatus();
    }

    @PostMapping("/{claimId}/review")
    @PreAuthorize("hasAnyRole('ADJUSTER', 'ADMIN')")
    public ClaimDTO reviewClaim(
            @PathVariable Long claimId, @Valid @RequestBody ReviewClaimRequest request, Authentication authentication) {
        return claimService.reviewClaim(claimId, authentication.getName(), roleOf(authentication), request);
    }

    @GetMapping("/{claimId}/history")
    public List<ClaimAuditDTO> history(@PathVariable Long claimId, Authentication authentication) {
        return claimService.getHistory(claimId, authentication.getName(), roleOf(authentication));
    }

    @PostMapping("/triage")
    public ClaimTriageResponse triage(@Valid @RequestBody ClaimTriageRequest request) {
        return claimTriageService.evaluate(request);
    }

    private String roleOf(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .findFirst()
                .map(authority -> authority.getAuthority().replaceFirst("^ROLE_", ""))
                .orElse("POLICYHOLDER");
    }
}
