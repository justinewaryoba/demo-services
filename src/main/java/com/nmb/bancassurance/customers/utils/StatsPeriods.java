package com.nmb.bancassurance.customers.utils;

import com.nmb.bancassurance.shared.utilities.BusinessTime;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;

public final class StatsPeriods {
    public static final String THIS_MONTH = "THIS_MONTH";
    public static final String THIS_QUARTER = "THIS_QUARTER";

    private StatsPeriods() {
    }

    public static LocalDateTime startOfCurrentMonth() {
        return LocalDate.now(BusinessTime.BUSINESS_ZONE).withDayOfMonth(1).atStartOfDay();
    }

    public static LocalDateTime startOfCurrentQuarter() {
        LocalDate today = LocalDate.now(BusinessTime.BUSINESS_ZONE);
        Month firstMonthOfQuarter = today.getMonth().firstMonthOfQuarter();
        return LocalDate.of(today.getYear(), firstMonthOfQuarter, 1).atStartOfDay();
    }

    /**
     * Resolves the inclusive lower bound for an "added period" filter.
     * Returns the epoch (no lower bound) when no recognised period is supplied, so the
     * bound is always a non-null, typed timestamp — required for the {@code createdAt >= :addedPeriodStart}
     * filter to bind correctly on PostgreSQL.
     */
    public static LocalDateTime resolveAddedPeriodStart(String addedPeriod) {
        if (THIS_MONTH.equalsIgnoreCase(addedPeriod)) {
            return startOfCurrentMonth();
        }
        if (THIS_QUARTER.equalsIgnoreCase(addedPeriod)) {
            return startOfCurrentQuarter();
        }
        return LocalDate.EPOCH.atStartOfDay();
    }
}
