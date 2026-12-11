package com.nmb.bancassurance.customers.enumeration;

public enum MaritalStatus {
    SINGLE,
    MARRIED,
    DIVORCED,
    WIDOWED;

    public static MaritalStatus fromString(String maritalStatus) {
        for (MaritalStatus ms : MaritalStatus.values()) {
            if (ms.name().equalsIgnoreCase(maritalStatus)) {
                return ms;
            }
        }
        return null;
    }
}
