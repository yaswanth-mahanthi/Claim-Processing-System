package com.yaswanth.claimflow.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class ClaimPolicyRules {
    private static final Map<String, Terms> TERMS = Map.of(
            "AUTO", new Terms(new BigDecimal("500.00"), new BigDecimal("25000.00"),
                    List.of("POLICE_REPORT", "REPAIR_ESTIMATE", "INCIDENT_PHOTOS")),
            "HEALTH", new Terms(new BigDecimal("250.00"), new BigDecimal("50000.00"),
                    List.of("ITEMIZED_BILL", "MEDICAL_RECORD")),
            "PROPERTY", new Terms(new BigDecimal("1000.00"), new BigDecimal("100000.00"),
                    List.of("INCIDENT_PHOTOS", "REPAIR_ESTIMATE", "PROOF_OF_OWNERSHIP")));

    private ClaimPolicyRules() {
    }

    public static Terms forType(String claimType) {
        return TERMS.get(claimType);
    }

    public record Terms(BigDecimal deductible, BigDecimal coverageLimit, List<String> requiredDocuments) {
    }
}
