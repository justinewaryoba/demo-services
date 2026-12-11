package com.nmb.bancassurance.customers.dtos.response;

import com.nmb.bancassurance.customers.enumeration.CustomerStatus;
import com.nmb.bancassurance.customers.enumeration.ForeignerCustomerStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ForeignerCustomerStatusResponseDto {
    private Long id;
    private String customerId;
    private String fullName;
    private String durationOfStay;
    private CustomerStatus status;
    private boolean eligibleForCover;
    private CustomerStatus coverRestriction;
    private ForeignerCustomerStatus foreignerStatus;
}
