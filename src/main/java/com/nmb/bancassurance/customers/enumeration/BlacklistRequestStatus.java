package com.nmb.bancassurance.customers.enumeration;

import java.util.Set;

public enum BlacklistRequestStatus {
    PENDING,
    REVISION_REQUESTED,
    APPROVED,
    REJECTED;

    public static final Set<BlacklistRequestStatus> OPEN_STATUSES = Set.of(PENDING, REVISION_REQUESTED);
}
