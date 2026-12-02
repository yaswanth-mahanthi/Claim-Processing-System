package com.yaswanth.claimflow.dto.response;

import java.util.List;

public record ClaimTriageResponse(
        int completenessScore,
        List<String> missingFields,
        String priority,
        String rationale,
        String engine) {
}
