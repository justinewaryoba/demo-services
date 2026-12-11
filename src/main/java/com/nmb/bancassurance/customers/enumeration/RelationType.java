package com.nmb.bancassurance.customers.enumeration;

public enum RelationType {
    TOTO,
    VIFURUSHI,
    OTHER;

    public static RelationType fromString(String relationshipType) {
        if (relationshipType == null) return null;

        for (RelationType type : RelationType.values()) {
            if (type.name().equalsIgnoreCase(relationshipType)) {
                return type;
            }
        }
        return null;
    }
}
