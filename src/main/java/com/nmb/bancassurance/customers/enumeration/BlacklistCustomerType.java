package com.nmb.bancassurance.customers.enumeration;

import java.util.Set;

public enum BlacklistCustomerType {
    INDIVIDUAL,
    NON_INDIVIDUAL,
    FOREIGNER,
    GROUP,
    ORGANIZATION;

    public static final Set<BlacklistCustomerType> CUSTOMER_TYPES = Set.of(INDIVIDUAL, NON_INDIVIDUAL, FOREIGNER);
    public static final Set<BlacklistCustomerType> GROUP_TYPES = Set.of(GROUP);
    public static final Set<BlacklistCustomerType> ORGANIZATION_TYPES = Set.of(ORGANIZATION);

    public Set<BlacklistCustomerType> typeGroup() {
        return switch (this) {
            case GROUP -> GROUP_TYPES;
            case ORGANIZATION -> ORGANIZATION_TYPES;
            case INDIVIDUAL, NON_INDIVIDUAL, FOREIGNER -> CUSTOMER_TYPES;
        };
    }
}
