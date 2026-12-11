package com.nmb.bancassurance.customers.components;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.clients.InternalGWClient;
import com.nmb.bancassurance.customers.dtos.ClientResponse;
import com.nmb.bancassurance.customers.dtos.response.AccountCheckResponseDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentServiceClient {
    private final ObjectMapper objectMapper;
    private final InternalGWClient internalGWClient;

    public AccountCheckResponseDto checkAccountDeletable(String accountNumber) {
        try {
            String endpoint = "/api/v1/payments/standing-instructions/account-check/" + accountNumber;
            ClientResponse<AccountCheckResponseDto> accountCheckResponse = internalGWClient.get(endpoint);
            return objectMapper.convertValue(accountCheckResponse.getData(), AccountCheckResponseDto.class);
        } catch (Exception e) {
            log.info("Error checking if account with ID {} is deletable: {}", accountNumber, e.getMessage());
            return new AccountCheckResponseDto(false, "Unable to verify account deletability at this time.");
        }
    }

    public AccountCheckResponseDto checkAccountDeletableFromPolicy(String accountNumber) {
        try {
            String endpoint = "/api/v1/policies/customers/account/" + accountNumber + "/active";
            ClientResponse<AccountCheckResponseDto> accountCheckResponse = internalGWClient.get(endpoint);
            return objectMapper.convertValue(accountCheckResponse.getData(), AccountCheckResponseDto.class);
        } catch (Exception e) {
            log.info("Error checking if account with ID {} is deletable from policy: {}", accountNumber, e.getMessage());
            return new AccountCheckResponseDto(false, "Unable to verify account deletability from policy at this time.");
        }
    }
}
