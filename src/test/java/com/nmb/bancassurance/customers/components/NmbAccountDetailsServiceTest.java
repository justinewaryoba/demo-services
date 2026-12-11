package com.nmb.bancassurance.customers.components;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.dtos.response.NmbAccountResponse;
import com.nmb.bancassurance.customers.exceptions.InterServiceException;
import com.nmb.bancassurance.customers.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NmbAccountDetailsServiceTest {

    @Test
    void getAccountDetailsRequest_returnsSuccessfulLookup_whenGatewayResponseHasData() {
        NmbAccountResponse.NmbCustomerData customerData = NmbAccountResponse.NmbCustomerData.builder()
                .accountNumber("1234567890")
                .build();
        NmbAccountResponse response = NmbAccountResponse.builder()
                .statusCode(600)
                .message("Success")
                .body(customerData)
                .build();

        NmbAccountDetailsService service = serviceWithResponse(ResponseEntity.ok(response));

        NmbAccountResponse.NmbCustomerData result = service.getAccountDetailsRequest("1234567890");

        assertSame(customerData, result);
    }

    @Test
    void getAccountDetailsRequest_mapsUnavailableAccountCodeToNotFound() {
        NmbAccountResponse response = NmbAccountResponse.builder()
                .statusCode(611)
                .message("Account details not available")
                .build();

        NmbAccountDetailsService service = serviceWithResponse(ResponseEntity.ok(response));

        ResourceNotFoundException result = assertThrows(
                ResourceNotFoundException.class,
                () -> service.getAccountDetailsRequest("1234567890")
        );

        assertEquals("Account not found", result.getMessage());
    }

    @Test
    void getAccountDetailsRequest_mapsOtherLookupFailuresToInterServiceException() {
        NmbAccountResponse response = NmbAccountResponse.builder()
                .statusCode(500)
                .message("Gateway timeout")
                .build();

        NmbAccountDetailsService service = serviceWithResponse(ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(response));

        InterServiceException result = assertThrows(
                InterServiceException.class,
                () -> service.getAccountDetailsRequest("1234567890")
        );

        assertEquals("Gateway timeout", result.getMessage());
    }

    private NmbAccountDetailsService serviceWithResponse(ResponseEntity<NmbAccountResponse> response) {
        NmbAccountDetailsService service = new NmbAccountDetailsService(new FakeGatewayXClient(response));
        ReflectionTestUtils.setField(service, "service", "account-details");
        ReflectionTestUtils.setField(service, "clientID", "client-id");
        ReflectionTestUtils.setField(service, "transactionReference", "transaction-reference");
        return service;
    }

    private static class FakeGatewayXClient extends GatewayXClient {
        private final ResponseEntity<NmbAccountResponse> response;

        FakeGatewayXClient(ResponseEntity<NmbAccountResponse> response) {
            super(new ObjectMapper(), null);
            this.response = response;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> ResponseEntity<T> getNmbAccountDetails(Object request, Class<T> responseType) {
            return (ResponseEntity<T>) response;
        }
    }
}
