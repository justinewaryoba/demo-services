package com.nmb.bancassurance.customers.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BranchBatchItemRequest(
        @NotBlank(message = "Branch code is required")
        @Size(min = 2, max = 4, message = "Branch code must be between 2 and 4 characters")
        String code,
        @NotBlank(message = "Branch name is required")
        @Size(min = 3, max = 100, message = "Branch name must be between 3 and 100 characters")
        String name) {

    public BranchBatchItemRequest {
        code = code == null ? null : code.trim();
        name = name == null ? null : name.trim();
    }
}
