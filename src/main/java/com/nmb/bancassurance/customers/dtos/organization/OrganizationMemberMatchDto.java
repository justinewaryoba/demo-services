package com.nmb.bancassurance.customers.dtos.organization;

import com.nmb.bancassurance.customers.enumeration.IdType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationMemberMatchDto {
    private Long id;
    private IdType idType;
    private String fullName;
    private String idNumber;
    private String phoneNumber;
    private boolean alreadyInOrganization;
}
