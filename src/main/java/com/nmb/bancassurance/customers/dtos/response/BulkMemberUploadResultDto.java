package com.nmb.bancassurance.customers.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkMemberUploadResultDto {
    private int totalRows;
    private int successCount;
    private int failureCount;
    private int reusedCount;
    private int restrictedCount;
    private List<Long> memberIds;
    private List<MemberGroupsDto> membersInOtherGroups;
}
