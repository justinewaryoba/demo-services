package com.nmb.bancassurance.customers.components;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.clients.InternalGWClient;
import com.nmb.bancassurance.customers.dtos.ClientResponse;
import com.nmb.bancassurance.customers.dtos.response.AccountDetailDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthServiceClient {
    private final ObjectMapper objectMapper;
    private final InternalGWClient internalGWClient;

    public AccountDetailDto getInsurerAccountDetails(String email) {
        try {
            String endpoint = "/api/v1/auth/users/email/" + email;
            ClientResponse<AccountDetailDto> accountCheckResponse = internalGWClient.get(endpoint);
            log.info("Received response from Auth Service: {}", accountCheckResponse);
            return objectMapper.convertValue(accountCheckResponse.getData(), AccountDetailDto.class);
        } catch (Exception e) {
            log.info("Error fetching insurer account details with ID {} : {}", email, e.getMessage());
            return null;
        }
    }

    public List<AccountDetailDto> getInsurerAccountDetailsList(List<String> userEmails) {
        if (userEmails.isEmpty())
            return List.of();

        return userEmails.stream()
                .map(this::getInsurerAccountDetails)
                .filter(Objects::nonNull)
                .toList();
    }
}
