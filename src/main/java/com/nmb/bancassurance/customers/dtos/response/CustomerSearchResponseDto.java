package com.nmb.bancassurance.customers.dtos.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CustomerSearchResponseDto {
    private Long id;
    private String userNumber;
    private String fullName;
    private String status;
    private Integer totalPolicies;
    private String idNumber;

}
