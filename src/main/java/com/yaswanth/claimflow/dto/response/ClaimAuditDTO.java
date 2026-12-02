package com.yaswanth.claimflow.dto.response;

import java.time.LocalDateTime;

public record ClaimAuditDTO(
        String fromStatus,
        String toStatus,
        String actorUsername,
        String remarks,
        LocalDateTime timestamp) {
}
