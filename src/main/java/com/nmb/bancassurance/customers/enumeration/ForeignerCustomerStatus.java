package com.nmb.bancassurance.customers.enumeration;

import java.util.Arrays;
import java.util.List;

public enum ForeignerCustomerStatus {
    ACTIVE,
    INACTIVE,
    DELETED;

    public static ForeignerCustomerStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        for (ForeignerCustomerStatus status : values()) {
            if (status.name().equalsIgnoreCase(value)) {
                return status;
            }
        }

        return null;
    }

    public static List<ForeignerCustomerStatus> allExcept(ForeignerCustomerStatus excluded) {
        return Arrays.stream(values())
                .filter(status -> status != excluded)
                .toList();
    }
}
