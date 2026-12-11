package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.enumeration.OrganizationMemberRole;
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
    private OrganizationMemberRole role;
}
