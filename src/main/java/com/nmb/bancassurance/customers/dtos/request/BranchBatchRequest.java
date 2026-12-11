package com.nmb.bancassurance.customers.dtos.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BranchBatchRequest(
        @NotEmpty(message = "Branches cannot be empty")
        @Size(max = 1000, message = "Branches batch size cannot exceed 1000")
        List<@NotNull(message = "Branch item is required") @Valid BranchBatchItemRequest> branches) {
}
