package com.nmb.bancassurance.customers.enumeration;

public enum CustomerSegment {
    RESIDENTS,
    FOREIGNERS,
    INCOMPLETE_KYC,
    GROUPS,
    ORGANIZATIONS;

    public static CustomerSegment fromString(String value) {
        if (value == null) {
            return null;
        }
        for (CustomerSegment segment : CustomerSegment.values()) {
            if (segment.name().equalsIgnoreCase(value)) {
                return segment;
            }
        }
        return null;
    }
}
