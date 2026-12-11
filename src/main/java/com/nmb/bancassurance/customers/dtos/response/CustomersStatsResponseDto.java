package com.nmb.bancassurance.customers.dtos.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CustomersStatsResponseDto {
    private CustomerTypeStatsDto residents;
    private CustomerTypeStatsDto foreigners;
    private CustomerTypeStatsDto incompleteKyc;
    private CustomerTypeStatsDto groups;
    private CustomerTypeStatsDto organizations;

    @Data
    @Builder
    public static class CustomerTypeStatsDto {
        private long totalCustomers;
        private long totalCustomersAddedThisMonth;
        private long totalCustomersAddedThisQuarter;
    }
}
