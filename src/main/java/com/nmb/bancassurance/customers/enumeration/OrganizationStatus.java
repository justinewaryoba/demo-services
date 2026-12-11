package com.nmb.bancassurance.customers.enumeration;

public enum OrganizationStatus {
    ACTIVE,
    INACTIVE,
    PENDING_BLACKLIST,
    BLACKLISTED,
    PENDING_WHITELIST;

    public static OrganizationStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        for (OrganizationStatus status : values()) {
            if (status.name().equalsIgnoreCase(value)) {
                return status;
            }
        }

        return null;
    }
}
