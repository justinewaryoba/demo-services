package com.nmb.bancassurance.customers.enumeration;

import java.util.Set;

public enum DeceasedStatusRequestStatus {
    PENDING,
    REVISION_REQUESTED,
    APPROVED,
    REJECTED;

    public static final Set<DeceasedStatusRequestStatus> OPEN_STATUSES = Set.of(PENDING, REVISION_REQUESTED);
}
