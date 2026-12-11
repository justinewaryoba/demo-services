package com.nmb.bancassurance.customers.dtos.response;

import com.nmb.bancassurance.customers.dtos.CustomerDTO;
import lombok.Builder;

@Builder
public record NmbCustomerBatchItemResponse(
        int index,
        int statusCode,
        String message,
        boolean created,
        CustomerDTO customer) {
}
