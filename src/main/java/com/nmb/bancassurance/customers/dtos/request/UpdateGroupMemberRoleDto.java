package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.annotations.ValidEnum;
import com.nmb.bancassurance.customers.enumeration.GroupMemberRole;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateGroupMemberRoleDto {
    @NotNull(message = "Role must be provided")
    @ValidEnum(enumClass = GroupMemberRole.class, message = "Invalid group member role")
    private GroupMemberRole role;
}
