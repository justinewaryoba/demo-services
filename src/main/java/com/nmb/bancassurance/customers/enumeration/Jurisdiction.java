package com.nmb.bancassurance.customers.enumeration;

import java.util.Set;

public enum Jurisdiction {
    TANZANIA_MAINLAND,
    ZANZIBAR;

    private static final Set<String> ZANZIBAR_REGIONS = Set.of(
     "kaskazini unguja",
     "kusini unguja",
     "mjini magharibi",
     "kaskazini pemba",
     "kusini pemba"
    );

    public static Jurisdiction fromRegion(String region) {
        if (region == null || region.isBlank()) {
            return null;
        }
        return ZANZIBAR_REGIONS.contains(region.trim().toLowerCase()) ? ZANZIBAR : TANZANIA_MAINLAND;
    }
}
