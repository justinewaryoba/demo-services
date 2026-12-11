package com.nmb.bancassurance.customers.dtos.response;

import java.util.List;

public record BranchBatchResponse(
        List<String> createdCodes,
        List<String> existingCodes) {
}
