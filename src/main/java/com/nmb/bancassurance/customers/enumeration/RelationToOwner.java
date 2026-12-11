package com.nmb.bancassurance.customers.enumeration;

public enum RelationToOwner {
    SPOUSE,
    CHILD,
    PARENT,
    SIBLING,
    GRANDPARENT,
    GRANDCHILD,
    AUNT_UNCLE,
    COUSIN,
    NIECE_NEPHEW,
    FATHER,
    MOTHER,
    SISTER,
    OTHER;

    public static RelationToOwner fromString(String relation) {
        if (relation == null) return null;

        try {
            return RelationToOwner.valueOf(relation.toUpperCase());
        } catch (IllegalArgumentException e) {
            return OTHER;
        }
    }
}
