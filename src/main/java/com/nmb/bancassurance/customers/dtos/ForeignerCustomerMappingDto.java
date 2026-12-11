package com.nmb.bancassurance.customers.dtos;

import com.nmb.bancassurance.customers.enumeration.ForeignerCustomerStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ForeignerCustomerMappingDto {
    private Long id;
    private Long customerId;
    private String durationOfStay;
    private String physicalAddress;
    private String localContactName;
    private String localContactPhone;
    private ForeignerCustomerStatus foreignerStatus;
}
