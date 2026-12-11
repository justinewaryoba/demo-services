package com.nmb.bancassurance.customers.repository.projections;

public interface SegmentTrendStatsProjection {
    long getTotalCustomers();
    long getTotalCustomersAddedThisMonth();
    long getTotalCustomersAddedThisQuarter();
}
