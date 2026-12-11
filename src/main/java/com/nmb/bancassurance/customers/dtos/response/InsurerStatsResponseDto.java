package com.nmb.bancassurance.customers.dtos.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class InsurerStatsResponseDto {
    private Long claimsProcessed;
    private Long policiesIssued;
    private Long premiumsCollected;
}
