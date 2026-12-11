package com.nmb.bancassurance.customers.dtos.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NmbCustomerBatchRequest {
    private UUID pipelineRunId;

    @NotEmpty(message = "Customers cannot be empty")
    private List<@Valid CreateNMBCustomerReq> customers;
}
