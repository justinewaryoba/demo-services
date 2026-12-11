package com.nmb.bancassurance.customers.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GatewayXClientResponse<T> {
    private int statusCode;
    private String message;
    private T body;

    public boolean isSuccessful() { return statusCode == 600; }
}
