package com.nmb.bancassurance.customers.enumeration;

public enum ClientType {
    INDIVIDUAL,
    CORPORATE,
    NON_INDIVIDUAL;

    public static ClientType fromString(String value) {
        for (ClientType type : ClientType.values()) {
            if (type.name().equalsIgnoreCase(value)) {
                return type;
            }
        }
        return null;
    }
}
