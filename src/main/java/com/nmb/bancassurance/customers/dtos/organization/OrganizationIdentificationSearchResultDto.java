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
public class OrganizationIdentificationSearchResultDto {
    private boolean exists;
    private IdType idType;
    private String idNumber;
    private String matchedBy;
    private Long organizationId;
    private String organizationName;
    private String organizationReference;
}
