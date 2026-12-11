package com.nmb.bancassurance.customers.enumeration;

public enum ClientTitle {
    MR,
    MRS,
    MS,
    MISS,
    DR,
    PROF,
    REV,
    SHEIKH,
    HON,
    THE;

    public static ClientTitle fromString(String title) {
        for (ClientTitle ct : ClientTitle.values()) {
            if (ct.name().equalsIgnoreCase(title)) {
                return ct;
            }
        }
        return null;
    }
}
