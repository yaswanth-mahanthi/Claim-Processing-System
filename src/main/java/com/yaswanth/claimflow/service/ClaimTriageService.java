package com.yaswanth.claimflow.service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.JsonNode;
import com.yaswanth.claimflow.domain.ClaimPolicyRules;
import com.yaswanth.claimflow.dto.request.ClaimTriageRequest;
import com.yaswanth.claimflow.dto.response.ClaimTriageResponse;

@Service
public class ClaimTriageService {

    private final String apiKey;
    private final String endpoint;
    private final String model;
    private final RestClient restClient;

    public ClaimTriageService(
            @Value("${app.triage.api-key:}") String apiKey,
            @Value("${app.triage.endpoint:https://api.openai.com/v1/chat/completions}") String endpoint,
            @Value("${app.triage.model:gpt-4o-mini}") String model) {
        this.apiKey = apiKey;
        this.endpoint = endpoint;
        this.model = model;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(15));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    public ClaimTriageResponse evaluate(ClaimTriageRequest request) {
        String claimType = request.claimType().trim().toUpperCase(Locale.ROOT);
        ClaimPolicyRules.Terms policy = ClaimPolicyRules.forType(claimType);
        if (policy == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported claim type");
        }

        List<String> missing = missingInformation(request, policy.requiredDocuments());
        int components = 4 + policy.requiredDocuments().size();
        int completeness = (components - missing.size()) * 100 / components;
        String priority = priorityFor(request, policy.deductible());
        String rationale = deterministicRationale(priority, missing);
        if (!apiKey.isBlank()) {
            rationale = enrichRationale(request, missing, priority);
        }
        return new ClaimTriageResponse(completeness, missing, priority, rationale,
                apiKey.isBlank() ? "deterministic" : "rules-plus-ai");
    }

    private List<String> missingInformation(ClaimTriageRequest request, List<String> requiredDocuments) {
        List<String> missing = new ArrayList<>();
        if (request.policyNumber() == null || request.policyNumber().isBlank()) {
            missing.add("policyNumber");
        }
        if (request.incidentDate() == null || request.incidentDate().isAfter(LocalDate.now())) {
            missing.add("incidentDate");
        }
        if (request.emailId() == null || request.emailId().isBlank()) {
            missing.add("emailId");
        }
        if (request.description() == null || request.description().trim().length() < 20) {
            missing.add("description");
        }

        Set<String> provided = request.documentTypes() == null ? Set.of()
                : request.documentTypes().stream()
                        .map(type -> type.trim().toUpperCase(Locale.ROOT))
                        .collect(Collectors.toSet());
        requiredDocuments.stream()
                .filter(document -> !provided.contains(document))
                .map(document -> "document:" + document)
                .forEach(missing::add);
        return missing;
    }

    private String priorityFor(ClaimTriageRequest request, java.math.BigDecimal deductible) {
        java.math.BigDecimal amount = java.math.BigDecimal.valueOf(request.claimAmount());
        if (amount.compareTo(deductible) <= 0) {
            return "LOW";
        }
        String details = request.description().toLowerCase(Locale.ROOT);
        if (amount.compareTo(new java.math.BigDecimal("10000")) >= 0
                || (request.claimType().equalsIgnoreCase("HEALTH")
                        && (details.contains("emergency") || details.contains("urgent")))) {
            return "HIGH";
        }
        return amount.compareTo(new java.math.BigDecimal("2500")) >= 0 ? "MEDIUM" : "LOW";
    }

    private String deterministicRationale(String priority, List<String> missing) {
        if (!missing.isEmpty()) {
            return "Collect the missing policy, incident, or claim-type documents before review.";
        }
        if (priority.equals("LOW")) {
            return "The amount is at or near the applicable deductible.";
        }
        if (priority.equals("HIGH")) {
            return "High-value or urgent health claims should be reviewed promptly.";
        }
        return "The claim exceeds the deductible and is ready for standard review.";
    }

    private String enrichRationale(ClaimTriageRequest request, List<String> missing, String priority) {
        String prompt = "Write one brief intake note using the deterministic priority " + priority
                + ". Do not change priority or decide coverage. Claim type: " + request.claimType()
                + "; amount: " + request.claimAmount() + "; incident: " + request.incidentDate()
                + "; missing: " + String.join(", ", missing) + ".";
        try {
            JsonNode response = restClient.post()
                    .uri(endpoint)
                    .header("Authorization", "Bearer " + apiKey)
                    .body(Map.of(
                            "model", model,
                            "messages", List.of(
                                    Map.of("role", "system", "content", "You assist with insurance claim intake."),
                                    Map.of("role", "user", "content", prompt)),
                            "temperature", 0))
                    .retrieve()
                    .body(JsonNode.class);
            JsonNode content = response == null ? null : response.at("/choices/0/message/content");
            if (content == null || content.isMissingNode() || !content.isTextual()
                    || content.asText().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI triage returned an empty response");
            }
            return content.asText().trim();
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI triage provider is unavailable", exception);
        }
    }
}
