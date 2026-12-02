package com.yaswanth.claimflow.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.PastOrPresent;
import java.time.LocalDate;

public record CreateClaimRequest(
        @NotBlank @Pattern(regexp = "AUTO|HEALTH|PROPERTY") String claimType,
        @NotNull @DecimalMin(value = "0.01") @Digits(integer = 10, fraction = 2) Double claimAmount,
        @NotBlank @Email @Size(max = 254) String emailId,
        @NotBlank @Size(min = 20, max = 2000) String description,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9-]{4,40}") String policyNumber,
        @NotNull @PastOrPresent LocalDate incidentDate) {
}
