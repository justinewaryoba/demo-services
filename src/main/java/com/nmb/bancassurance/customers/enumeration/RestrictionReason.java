package com.nmb.bancassurance.customers.enumeration;

import java.util.EnumSet;
import java.util.Set;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum RestrictionReason {
    FRAUD(EnumSet.of(BlacklistRequestType.BLACKLIST)),
    ILLEGAL_ACTIVITY(EnumSet.of(BlacklistRequestType.BLACKLIST)),
    REVIEW_COMPLETED(EnumSet.of(BlacklistRequestType.WHITELIST)),
    OTHER(EnumSet.of(BlacklistRequestType.BLACKLIST, BlacklistRequestType.WHITELIST));

    private final Set<BlacklistRequestType> applicableTypes;

    public boolean appliesTo(BlacklistRequestType requestType) {
        return applicableTypes.contains(requestType);
    }
}
