package com.nmb.bancassurance.customers.enumeration;

public enum GroupStatus {
    ACTIVE,
    INACTIVE,
    PENDING_BLACKLIST,
    BLACKLISTED,
    PENDING_WHITELIST;

    public static GroupStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        for (GroupStatus status : values()) {
            if (status.name().equalsIgnoreCase(value)) {
                return status;
            }
        }

        return null;
    }
}
