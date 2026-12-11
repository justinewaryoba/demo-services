package com.nmb.bancassurance.customers.enumeration;

import java.util.List;

public enum CustomerStatus {
    ACTIVE,
    INACTIVE,
    SUSPENDED,
    PENDING,
    DELETED,
    PENDING_BLACKLIST,
    BLACKLISTED,
    PENDING_WHITELIST,
    PENDING_DECEASED,
    DECEASED;

    public static CustomerStatus fromString(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.isEmpty()) {
            return null;
        }
        for (CustomerStatus status : CustomerStatus.values()) {
            if (status.name().equalsIgnoreCase(normalized)) {
                return status;
            }
        }
        return null;
    }

    public static List<CustomerStatus> allExcept(CustomerStatus... excludedStatuses) {
        List<CustomerStatus> statuses = List.of(CustomerStatus.values());

        if (excludedStatuses == null) {
            return statuses;
        }

        for (CustomerStatus excluded : excludedStatuses) {
            statuses = statuses.stream()
             .filter(status -> status != excluded)
             .toList();
        }
        return statuses;
    }

    public boolean isCoverRestriction() {
        return this == PENDING_BLACKLIST || this == BLACKLISTED || this == PENDING_WHITELIST
                || this == PENDING_DECEASED || this == DECEASED;
    }
}
