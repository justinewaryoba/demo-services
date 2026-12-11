package com.nmb.bancassurance.customers.dtos.organization;

import com.nmb.bancassurance.customers.enumeration.CustomerStatus;
import com.nmb.bancassurance.customers.enumeration.OrganizationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationListItemDto {
    private Long id;
    private String organizationName;
    private String reference;
    private OrganizationStatus status;
    private boolean eligibleForCover;
    private CustomerStatus coverRestriction;
}
