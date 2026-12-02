package com.yaswanth.claimflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import jakarta.validation.constraints.Digits;

public record ReviewClaimRequest(
        @NotBlank @Pattern(regexp = "UNDER_REVIEW|APPROVED|PARTIALLY_APPROVED|REJECTED|PAID") String status,
        @Size(max = 2000) String reviewNote,
        @Digits(integer = 10, fraction = 2) BigDecimal approvedPayoutAmount) {
}
