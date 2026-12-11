package com.nmb.bancassurance.customers.components;

import com.nmb.bancassurance.customers.dtos.request.NmbRequestDto;
import com.nmb.bancassurance.customers.dtos.response.NmbAccountResponse;
import com.nmb.bancassurance.customers.exceptions.InterServiceException;
import com.nmb.bancassurance.customers.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class NmbAccountDetailsService {
    private static final int ACCOUNT_DETAIL_NOT_AVAILABLE_CODE = 611;

    private final GatewayXClient gatewayXClient;

    @Value("${nmb.account.details.service}")
    private String service;
    @Value("${nmb.account.details.client-id}")
    private String clientID;
    @Value("${nmb.account.details.transaction-reference}")
    private String transactionReference;

    public NmbAccountResponse.NmbCustomerData getAccountDetailsRequest(String customerAccount) {
        NmbRequestDto nmbRequestDto = NmbRequestDto.builder()
                .clientID(clientID)
                .service(service)
                .transactionReference(transactionReference)
                .customerAccount(customerAccount)
                .build();

        Map<String, Object> requestPayload = nmbRequestDto.toAccountDetailsRequest();

        var response = gatewayXClient.getNmbAccountDetails(requestPayload, NmbAccountResponse.class);

        log.info("Response from NMB account details service: {}", response);

        if (response == null) {
            throw new InterServiceException("No response received from account details lookup, try again later");
        }

        NmbAccountResponse responseBody = response.getBody();
        if (!response.getStatusCode().is2xxSuccessful()) {
            log.error("NMB account details lookup failed with HTTP status: {}", response.getStatusCode());
            throw new InterServiceException(failureMessage(responseBody, "Account details lookup failed, try again later"));
        }

        if (responseBody == null) {
            log.error("No response body found in NMB account details response");
            throw new InterServiceException("No response body found in account details lookup response, try again later");
        }

        if (!responseBody.isSuccessful()) {
            log.error("Failed to retrieve account details: {}", responseBody.getMessage());
            if (responseBody.getStatusCode() == ACCOUNT_DETAIL_NOT_AVAILABLE_CODE) {
                throw new ResourceNotFoundException("Account not found");
            }
            throw new InterServiceException(failureMessage(responseBody, "Account details lookup failed, try again later"));
        }

        if (responseBody.getBody() == null) {
            log.error("No data found in NMB account details response");
            throw new InterServiceException("No data found in account details lookup response, try again later");
        }

        return responseBody.getBody();
    }

    private String failureMessage(NmbAccountResponse response, String fallback) {
        if (response == null) {
            return fallback;
        }
        return StringUtils.defaultIfBlank(response.getMessage(), fallback);
    }
}
