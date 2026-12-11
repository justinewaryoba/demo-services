package com.nmb.bancassurance.customers.dtos.organization;

import com.nmb.bancassurance.customers.dtos.response.CustomerResponseDto;
import com.nmb.bancassurance.customers.enumeration.OrganizationRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationMemberDetailDto {
    private Long id;
    private Long orgId;
    private Long memberId;
    private OrganizationRole role;
    private String status;
    private String joinedAt;
    private String leftAt;
    private CustomerResponseDto customer;
}
