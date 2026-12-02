package com.yaswanth.claimflow.domain;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum ClaimStatus {
    SUBMITTED,
    UNDER_REVIEW,
    APPROVED,
    PARTIALLY_APPROVED,
    REJECTED,
    PAID;

    private static final Map<ClaimStatus, Set<ClaimStatus>> TRANSITIONS = Map.of(
            SUBMITTED, EnumSet.of(UNDER_REVIEW),
            UNDER_REVIEW, EnumSet.of(APPROVED, PARTIALLY_APPROVED, REJECTED),
            APPROVED, EnumSet.of(PAID),
            PARTIALLY_APPROVED, EnumSet.of(PAID),
            REJECTED, EnumSet.noneOf(ClaimStatus.class),
            PAID, EnumSet.noneOf(ClaimStatus.class));

    public boolean canTransitionTo(ClaimStatus next) {
        return TRANSITIONS.get(this).contains(next);
    }
}
