package com.nmb.bancassurance.customers.components;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.clients.HttpClient;
import com.nmb.bancassurance.customers.dtos.request.NidaVerificationRequest;
import com.nmb.bancassurance.customers.exceptions.GatewayXException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class GatewayXClient {
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public  <T> T requestNidaVerification(NidaVerificationRequest request, Class<T> responseType) {

        // https://gwx-api-uat.nmbtz.com/nida-adapter/v1.0/nida-biometric
        String nidaUrl = "/nmb-gateway-x/nida-adapter/v1.0/nida-biometric";
        log.info("Requesting NIDA verification with request: {}", request);
        try {
            var response = httpClient.post(nidaUrl, request, responseType);
            log.info("Received response from NIDA verification: {}", response);
            log.info("Response status code: {}", response.getStatusCode());
            log.info("Response Headers: {}", response.getHeaders());
            if (response.getStatusCode() != HttpStatus.OK) {
                log.error("NIDA verification request failed with status: {}", response.getStatusCode());
                return null;
            }
            log.info("NIDA verification response: {}", response);
            return objectMapper.convertValue(response.getBody(), responseType);
        } catch (Exception e) {
            log.error("Error during NIDA verification request", e);
            return null;
        }
    }

    public <T> T verifyAccountNumber(Object request, Class<T> responseType) {
        // POST https://gwx-api-uat.nmbtz.com/eteller-transactions-service/v1.0/customer/finger/verification
        String endPoint = "/nmb-gateway-x/eteller-transactions-service/v1.0/customer/finger/verification";
        log.info("Requesting GatewayX account verification with request: {}", request);
        try {
            var response = httpClient.post(endPoint, request, responseType);
            log.info("Received response from GatewayX account verification: {}", response);
            log.info("status code: {}", response.getStatusCode());
            log.info("Headers: {}", response.getHeaders());
            if (response.getStatusCode() != HttpStatus.OK) {
                log.error("GatewayX account verification request failed with status: {}", response.getStatusCode());
                return null;
            }
            log.info("GatewayX account verification response: {}", response);
            return objectMapper.convertValue(response.getBody(), responseType);
        } catch (Exception e) {
            log.error("Error during account number verification request", e);
            return null;
        }
    }

    public <T> ResponseEntity<T> getNmbAccountDetails(Object request, Class<T> responseType) {
        // https://gwx-api-uat.nmbtz.com/account-details-service/v2
        String endPoint = "/nmb-gateway-x/account-details-service/v2";
        log.info("Fetching NMB account details for account number: {}", request);
        try {
            var response = httpClient.post(endPoint, request, responseType);
            log.info("Received response from NMB account details: {}", response);
            if (response.getStatusCode() != HttpStatus.OK) {
                log.error("NMB account details request failed with status: {}", response.getStatusCode());
            }
            return ResponseEntity.status(response.getStatusCode())
                    .headers(response.getHeaders())
                    .body(objectMapper.convertValue(response.getBody(), responseType));
        } catch (RestClientResponseException e) {
            log.error("NMB account details request failed with HTTP status: {}", e.getStatusCode());
            ResponseEntity.BodyBuilder responseBuilder = ResponseEntity.status(e.getStatusCode());
            if (e.getResponseHeaders() != null) {
                responseBuilder.headers(e.getResponseHeaders());
            }
            return responseBuilder.body(readGatewayErrorBody(e.getResponseBodyAsString(), responseType));
        } catch (Exception e) {
            log.error("Error fetching NMB account details {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
        }
    }

    private <T> T readGatewayErrorBody(String responseBody, Class<T> responseType) {
        if (responseBody == null || responseBody.isBlank()) {
            return null;
        }

        try {
            return objectMapper.readValue(responseBody, responseType);
        } catch (IOException ex) {
            log.warn("Failed to parse NMB account details error body: {}", ex.getMessage());
            return null;
        }
    }

    public <T> T getNmbAuthCodeDetails(Object request, Class<T> responseType) {
        // https://gwx-api-uat.nmbtz.com/generic-billing-adapter/v2.0/get-mini-app-user-info
        String endPoint = "/nmb-gateway-x/generic-billing-adapter/v2.0/get-mini-app-user-info";
        log.info("Fetching NMB auth code details with request: {}", request);
        try {
            var response = httpClient.post(endPoint, request, responseType);
            log.info("Received response from NMB auth code details: {}", response);
            if (response.getStatusCode() != HttpStatus.OK) {
                log.error("NMB auth code details request failed with status: {}", response.getStatusCode());
                return null;
            }
            return objectMapper.convertValue(response.getBody(), responseType);
        } catch (Exception e) {
            log.error("Error fetching NMB auth code details {}", e.getMessage());
            throw new GatewayXException("Failed to fetch NMB auth code details");
        }
    }

    public <T> T getTotoRelationships(Class<T> responseType) {
        // https://gwx-api-uat.nmbtz.com/nhif-adapter/api/v1.0/toto/relationships
        String endPoint = "/nmb-gateway-x/nhif-adapter/api/v1.0/toto/relationships";
        log.info("Fetching Toto relationships to GatewayX");
        try {
            var response = httpClient.get(endPoint, responseType);
            log.info("Received response from Toto relationships: {}", response);
            if (response.getStatusCode() != HttpStatus.OK) {
                log.error("Toto relationships request failed with status: {}", response.getStatusCode());
                return null;
            }
            return objectMapper.convertValue(response.getBody(), responseType);
        } catch (Exception e) {
            log.error("Error fetching Toto relationships {}", e.getMessage());
            return null;
        }
    }

    public <T> T getVifurushiRelationships(Class<T> responseType) {
        // https://gwx-api-uat.nmbtz.com/nhif-adapter/api/v1.0/vifurushi/relationships
        String endPoint = "/nmb-gateway-x/nhif-adapter/api/v1.0/vifurushi/relationships";
        log.info("Fetching Vifurushi relationships to GatewayX");
        try {
            var response = httpClient.get(endPoint, responseType);
            log.info("Received response from Vifurushi relationships: {}", response);
            if (response.getStatusCode() != HttpStatus.OK) {
                log.error("Vifurushi relationships request failed with status: {}", response.getStatusCode());
                return null;
            }
            return objectMapper.convertValue(response.getBody(), responseType);
        } catch (Exception e) {
            log.error("Error fetching Vifurushi relationships {}", e.getMessage());
            return null;
        }
    }
}
