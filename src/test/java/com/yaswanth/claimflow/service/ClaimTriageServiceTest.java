package com.yaswanth.claimflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.yaswanth.claimflow.dto.request.ClaimTriageRequest;
import java.time.LocalDate;
import java.util.List;

class ClaimTriageServiceTest {

    @Test
    void usesDeterministicAssessmentWhenNoProviderKeyIsConfigured() {
        ClaimTriageService service = new ClaimTriageService("", "", "");

        var result = service.evaluate(new ClaimTriageRequest(
                "AUTO",
                12_500.0,
                "claimant@example.com",
                "AUTO-1234",
                LocalDate.of(2026, 5, 1),
                "The vehicle was damaged in a collision and needs repair.",
                List.of("POLICE_REPORT", "REPAIR_ESTIMATE", "INCIDENT_PHOTOS")));

        assertEquals(100, result.completenessScore());
        assertEquals("HIGH", result.priority());
        assertEquals("deterministic", result.engine());
        assertEquals(0, result.missingFields().size());
    }

    @Test
    void reportsMissingDescriptionWithoutCallingAnExternalProvider() {
        ClaimTriageService service = new ClaimTriageService("", "", "");

        var result = service.evaluate(new ClaimTriageRequest(
                "AUTO", 400.0, "claimant@example.com", "AUTO-1234",
                LocalDate.of(2026, 5, 1), "Damage details provided for review.",
                List.of("POLICE_REPORT")));

        assertEquals(71, result.completenessScore());
        assertEquals("LOW", result.priority());
        assertEquals("document:REPAIR_ESTIMATE", result.missingFields().get(0));
    }
}
