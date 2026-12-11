package com.nmb.bancassurance.customers.dtos.request.organization;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.nmb.bancassurance.customers.annotations.ValidEnum;
import com.nmb.bancassurance.customers.dtos.request.CreateGroupMemberDto;
import com.nmb.bancassurance.customers.enumeration.OrganizationRole;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrganizationMemberDto {
    @Valid
    @NotNull(message = "Member details are required")
    @JsonUnwrapped
    private CreateGroupMemberDto member;

    @ValidEnum(enumClass = OrganizationRole.class, message = "Invalid organization role")
    @Builder.Default
    private OrganizationRole role = OrganizationRole.STAFF;
}
