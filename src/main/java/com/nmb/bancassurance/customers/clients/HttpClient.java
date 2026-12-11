package com.nmb.bancassurance.customers.clients;

import com.nmb.bancassurance.securitylibrary.utilities.CustomTokenHelper;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Slf4j
@Getter
@Component
@SuppressWarnings({"unused"})
public class HttpClient {
    private final RestTemplate restTemplate;
    private Consumer<HttpHeaders> headersCustomizer;

    @Value("${app.config.gateways.external.url}")
    private String gatewayXUrl;

    @Value("${app.config.gateways.x.username:bancassurance}")
    private String gatewayXUsername;

    public HttpClient(RestTemplate restTemplate, CustomTokenHelper customTokenHelper) {
        this.restTemplate = restTemplate;
        this.headersCustomizer = headers -> {
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setAccept(List.of(MediaType.APPLICATION_JSON));
            // Set JWT Auth Header if available
            String token = customTokenHelper.generateToken(gatewayXUsername);
            if (token != null) {
                headers.set("GWX-Authorization", "Bearer " + token);
            }
        };
    }

    public <T> ResponseEntity<T> exchange(String endPoint, HttpMethod method, Object requestBody,
            Class<T> responseType) {
        HttpHeaders headers = new HttpHeaders();
        String finalUrl = gatewayXUrl + endPoint;
        log.info("Requesting endpoint: {}, method: {}, requestBody: {}", finalUrl, method,
                requestBody);
        headersCustomizer.accept(headers);
        log.info("Headers: {}", headers);
        return restTemplate.exchange(finalUrl, method, new HttpEntity<>(requestBody, headers),
                responseType);
    }

    public <T> ResponseEntity<T> exchange(String endPoint, HttpMethod method, Object body,
            Class<T> responseType, Map<String, String> queryParams) {
        HttpEntity<?> requestEntity = buildRequestEntity(body);
        String finalUrl = buildUrl(endPoint, queryParams);

        return restTemplate.exchange(finalUrl, method, requestEntity, responseType);
    }

    public <T> ResponseEntity<T> exchange(String endPoint, HttpMethod method, Object body,
            ParameterizedTypeReference<T> responseType) {
        HttpEntity<?> requestEntity = buildRequestEntity(body);
        String finalUrl = gatewayXUrl + endPoint;
        return restTemplate.exchange(finalUrl, method, requestEntity, responseType);
    }

    private HttpEntity<?> buildRequestEntity(Object body) {
        HttpHeaders headers = new HttpHeaders();
        if (headersCustomizer != null) {
            headersCustomizer.accept(headers);
        }
        return new HttpEntity<>(body, headers);
    }

    private String buildUrl(String endPoint, Map<String, String> queryParams) {
        String finalUrl = gatewayXUrl + endPoint;
        if (queryParams.isEmpty()) {
            return finalUrl;
        }

        StringBuilder urlBuilder = new StringBuilder(finalUrl);
        urlBuilder.append('?');
        queryParams.forEach(
                (key, value) -> urlBuilder.append(key).append('=').append(value).append('&'));
        return urlBuilder.substring(0, urlBuilder.length() - 1);
    }

    public void setHeaderCustomizer(Consumer<HttpHeaders> headerCustomizer) {
        this.headersCustomizer = headerCustomizer;
    }

    public <T> ResponseEntity<T> get(String endPoint, Class<T> responseType) {
        return exchange(endPoint, HttpMethod.GET, null, responseType);
    }

    public <T> ResponseEntity<T> post(String endPoint, Object body, Class<T> responseType) {
        return exchange(endPoint, HttpMethod.POST, body, responseType);
    }

    public <T> ResponseEntity<T> put(String endPoint, Object body, Class<T> responseType) {
        return exchange(endPoint, HttpMethod.PUT, body, responseType);
    }

    public <T> ResponseEntity<T> delete(String endPoint, Class<T> responseType) {
        return exchange(endPoint, HttpMethod.DELETE, null, responseType);
    }
}
