package com.nmb.bancassurance.customers.dtos.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@SuppressWarnings({"unused"})
public class NmbRequestDto {
    private String service;
    private String clientID;
    private String customerAccount;
    private String transactionReference;

    public Map<String, Object> toAccountDetailsRequest() {
        Map<String, String> requestPayload = Map.of(
            "clientID", clientID,
            "transactionReference", transactionReference,
            "customerAccount", customerAccount
        );

        return Map.of(
            "service", service,
            "payload", requestPayload
        );
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response{
        private String message;
        private int statusCode;
        private Map<String, Object> body;
    }
}
