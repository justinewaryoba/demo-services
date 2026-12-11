package com.nmb.bancassurance.customers.enumeration;

public enum DeceasedStatusAction {
    MARK_DECEASED(true),
    REVERSE_DECEASED(false);

    private final boolean deceased;

    DeceasedStatusAction(boolean deceased) {
        this.deceased = deceased;
    }

    public boolean resultingDeceasedStatus() {
        return deceased;
    }

    public boolean requiresCurrentDeceasedStatus() {
        return !deceased;
    }
}
