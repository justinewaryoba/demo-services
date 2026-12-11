package com.nmb.bancassurance.customers.enumeration;

public enum Gender {
    MALE,
    FEMALE;

    public static Gender fromString(String gender) {
        if (gender == null) return null;

        for (Gender gv : Gender.values()) {
            if (gv.name().equalsIgnoreCase(gender)) {
                return gv;
            }
        }

        return (gender.toUpperCase().contains("F")) ? FEMALE : MALE;
    }
}
