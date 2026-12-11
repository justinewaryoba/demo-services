package com.nmb.bancassurance.customers.clients;

import com.nmb.bancassurance.customers.dtos.ClientResponse;
import com.nmb.bancassurance.customers.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class InternalGWClient {
    private final WebClient webClient;

    private static final String AUTH_API_PREFIX = "/api/v1/auth";
    private static final String MEDIA_API_PREFIX = "/api/v1/media";
    private static final String PAYMENTS_API_PREFIX = "/api/v1/payments";
    private static final String POLICIES_API_PREFIX = "/api/v1/policies";

    @Value("${app.config.services.auth.url}")
    private String authServiceUrl;

    @Value("${app.config.services.media.url}")
    private String mediaServiceUrl;

    @Value("${app.config.services.payments.url}")
    private String paymentsServiceUrl;

    @Value("${app.config.services.policies.url}")
    private String policiesServiceUrl;

    @Value("${app.config.services.auth-token}")
    private String apiToken;

    public <T> ClientResponse<T> get(String endPoint) {
        return webClient.get().uri(targetUrl(endPoint))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiToken).retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, clientResponse -> {
                    log.info("Client error while accessing endpoint: {}. Status code: {}", endPoint,
                            clientResponse.statusCode());
                    return Mono.error(new ResourceNotFoundException(
                            "Resource not found at endpoint: " + endPoint));
                }).bodyToMono(new ParameterizedTypeReference<ClientResponse<T>>() {}).block();
    }

    public <T> ClientResponse<T> postFormData(
            String endPoint,
            MultiValueMap<String, Object> body,
            ParameterizedTypeReference<ClientResponse<T>> type
    ) {
        return webClient.post()
                .uri(targetUrl(endPoint))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiToken)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .bodyValue(body)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, r -> {
                    log.info("Client error while posting to endpoint: {}. Status code: {}", endPoint,
                            r.statusCode());
                    return Mono.error(new ResourceNotFoundException("Resource not found at endpoint: " + endPoint));
                })
                .bodyToMono(type)
                .block();
    }

    private String targetUrl(String endPoint) {
        return resolveBaseUrl(endPoint) + endPoint;
    }

    private String resolveBaseUrl(String endPoint) {
        if (endPoint.startsWith(AUTH_API_PREFIX)) {
            return authServiceUrl;
        }
        if (endPoint.startsWith(MEDIA_API_PREFIX)) {
            return mediaServiceUrl;
        }
        if (endPoint.startsWith(PAYMENTS_API_PREFIX)) {
            return paymentsServiceUrl;
        }
        if (endPoint.startsWith(POLICIES_API_PREFIX)) {
            return policiesServiceUrl;
        }
        throw new IllegalArgumentException("Unsupported internal service endpoint: " + endPoint);
    }
}
