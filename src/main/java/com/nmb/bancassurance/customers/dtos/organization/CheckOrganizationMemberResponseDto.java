package com.nmb.bancassurance.customers.dtos.organization;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckOrganizationMemberResponseDto {
    private boolean phoneMatch;
    private boolean idMatch;
    private Boolean isSamePerson;
    private OrganizationMemberMatchDto phoneMember;
    private OrganizationMemberMatchDto idMember;
}
