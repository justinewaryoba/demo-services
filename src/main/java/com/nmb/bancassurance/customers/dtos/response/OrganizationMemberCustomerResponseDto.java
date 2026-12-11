package com.nmb.bancassurance.customers.dtos.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.nmb.bancassurance.customers.enumeration.OrganizationMemberRole;
import com.nmb.bancassurance.customers.enumeration.OrganizationMemberStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.Date;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class OrganizationMemberCustomerResponseDto extends CustomerResponseDto {
    private OrganizationMemberRole organizationRole;
    private OrganizationMemberStatus organizationMemberStatus;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
    private Date joinedAt;
}
