package com.nmb.bancassurance.customers.dtos.request.organization;

import com.nmb.bancassurance.customers.annotations.ValidEnum;
import com.nmb.bancassurance.customers.enumeration.OrganizationRole;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateOrganizationMemberRoleDto {
    @NotNull(message = "Role must be provided")
    @ValidEnum(enumClass = OrganizationRole.class, message = "Invalid organization role")
    private OrganizationRole role;
}
