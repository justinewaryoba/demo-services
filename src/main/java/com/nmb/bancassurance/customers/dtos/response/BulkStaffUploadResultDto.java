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
public class BulkStaffUploadResultDto {
    private int totalRows;
    private int successCount;
    private int failureCount;
    private int restrictedCount;
    private List<String> skippedIdentifiers;
}
