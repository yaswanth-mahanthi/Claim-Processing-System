package com.yaswanth.claimflow.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record ClaimTriageRequest(
        @NotBlank @Pattern(regexp = "AUTO|HEALTH|PROPERTY") String claimType,
        @NotNull @DecimalMin(value = "0.01") Double claimAmount,
        @NotBlank @Email String emailId,
        @NotBlank @Size(max = 40) String policyNumber,
        @NotNull @PastOrPresent LocalDate incidentDate,
        @NotBlank @Size(min = 20, max = 2000) String description,
        @NotEmpty List<@NotBlank String> documentTypes) {
}
