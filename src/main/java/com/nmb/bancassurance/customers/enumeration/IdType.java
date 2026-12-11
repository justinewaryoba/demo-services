package com.nmb.bancassurance.customers.enumeration;

public enum IdType {
    TIN,
    OTHER,
    PASSPORT,
    VISA,
    RESIDENCE_PERMIT,
    WORK_PERMIT,
    VOTER_ID,
    NATIONAL_ID,
    ZANZIBAR_ID,
    DRIVERS_LICENSE,
    BUSINESS_LICENSE,
    BIRTH_CERTIFICATE,
    COMPANY_INCORPORATION_CERTIFICATE;

    public static IdType fromString(String value) {
        if (value == null || value.isBlank()) return null;

        for (IdType type : IdType.values()) {
            if (value.equalsIgnoreCase(type.name())) {
                return type;
            }
        }
        return OTHER;
    }
}
