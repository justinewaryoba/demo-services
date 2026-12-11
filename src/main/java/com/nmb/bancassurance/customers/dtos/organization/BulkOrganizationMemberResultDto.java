package com.nmb.bancassurance.customers.dtos.organization;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkOrganizationMemberResultDto {
    private int totalRows;
    private int successCount;
    private int reusedCount;
    private int restrictedCount;
    private List<OrganizationMemberDto> members;
}
