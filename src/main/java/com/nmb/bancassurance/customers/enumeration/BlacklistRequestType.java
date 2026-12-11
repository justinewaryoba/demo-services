package com.nmb.bancassurance.customers.enumeration;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public enum BlacklistRequestType {
    BLACKLIST,
    WHITELIST;

    // Matches no request, so a listing branch bound to it is inert while the bound list stays non empty.
    public static final List<String> NO_BLACKLIST_STATES = List.of("");

    private static final String STATE_SEPARATOR = ":";

    private static final List<String> ALL_BLACKLIST_STATES = blacklistStates(
     List.of(CustomerStatus.values()).stream().filter(CustomerStatus::isCoverRestriction).toList());

    public Optional<CustomerStatus> restrictionAt(BlacklistRequestStatus status) {
        if (BLACKLIST.equals(this)) {
            return switch (status) {
                case PENDING, REVISION_REQUESTED -> Optional.of(CustomerStatus.PENDING_BLACKLIST);
                case APPROVED -> Optional.of(CustomerStatus.BLACKLISTED);
                case REJECTED -> Optional.empty();
            };
        }
        return switch (status) {
            case PENDING, REVISION_REQUESTED -> Optional.of(CustomerStatus.PENDING_WHITELIST);
            case APPROVED -> Optional.empty();
            case REJECTED -> Optional.of(CustomerStatus.BLACKLISTED);
        };
    }

    public static List<String> blacklistStates(Collection<CustomerStatus> statuses) {
        List<String> states = new ArrayList<>();
        for (BlacklistRequestType requestType : values()) {
            for (BlacklistRequestStatus requestStatus : BlacklistRequestStatus.values()) {
                requestType.restrictionAt(requestStatus)
                 .filter(statuses::contains)
                 .ifPresent(status -> states.add(requestType.name() + STATE_SEPARATOR + requestStatus.name()));
            }
        }
        return states.isEmpty() ? NO_BLACKLIST_STATES : states;
    }

    public static List<String> allBlacklistStates() {
        return ALL_BLACKLIST_STATES;
    }

    public Optional<CustomerStatus> requiredRestrictionToInitiate() {
        return WHITELIST.equals(this) ? Optional.of(CustomerStatus.BLACKLISTED) : Optional.empty();
    }
}
