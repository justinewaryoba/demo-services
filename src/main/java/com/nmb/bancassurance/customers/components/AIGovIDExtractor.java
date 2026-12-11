package com.nmb.bancassurance.customers.components;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.nmb.bancassurance.customers.dtos.GovIDExtractResultDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
public class AIGovIDExtractor {
    public static final String CONSTANT_CONTENT = "content";

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Value("${app.config.openai.model}")
    private String apiModel;

    @Value("${app.config.openai.api-endpoint}")
    private String apiEndPoint;

    @Value("${app.config.openai.api-key}")
    private String apiKey;

    public GovIDExtractResultDto extractDetailsFromIdAsDto(String dataUrl) {
        if (dataUrl == null || dataUrl.isBlank()) {
            throw new IllegalArgumentException("dataUrl cannot be null or blank");
        }

        String json = extractFileBase64(dataUrl);
        if (json == null) {
            return null;
        }

        return parseJsonToDto(json);
    }

    public String extractFileBase64(String dataUrl) {
        if (dataUrl == null || dataUrl.isBlank()) {
            log.warn("Data URL is null or blank");
            return null;
        }

        String payload = buildRequestPayloadWithDataUrl(dataUrl);
        if (payload == null) {
            log.info("Failed to build OpenAI request payload");
            return null;
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(apiEndPoint))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();

        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            log.error("OpenAI API request interrupted", e);
            Thread.currentThread().interrupt(); // Restore the interrupted status
            // Don't throw an exception here, return a graceful failure instead
            return null;
        } catch (IOException e) {
            log.error("OpenAI API request failed with I/O error", e);
            // Don't propagate the exception, return a graceful failure instead
            return null;
        }

        log.info("OpenAI API request sent: {}", request);

        if (response.statusCode() != 200) {
            log.error("OpenAI API request failed with status code: {}", response.statusCode());
            return null;
        }

        log.info("OpenAI response: {}", response);
        log.info("OpenAI response body: {}", response.body());

        try {
            var responseJson = objectMapper.readTree(response.body());
            return responseJson
                    .path("choices")
                    .path(0)
                    .path("message")
                    .path(CONSTANT_CONTENT)
                    .asText();
        } catch (Exception e) {
            log.error("Failed to parse OpenAI response", e);
            return null;
        }
    }

    private String buildRequestPayloadWithDataUrl(String dataUrl) {
        try {
            ObjectNode rootNode = objectMapper.createObjectNode();
            rootNode.put("model", apiModel);
            rootNode.put("temperature", 0);

            ArrayNode messagesNode = rootNode.putArray("messages");

            ObjectNode systemMessage = messagesNode.addObject();
            systemMessage.put("role", "system");
            systemMessage.put(CONSTANT_CONTENT, "You are a JSON extractor for a government-issued ID. " +
                    "Extract precisely the following keys from the image: " +
                    "full_name, date_of_birth (YYYY-MM-DD), id_number, address, nationality, " +
                    "expiry_date (YYYY-MM-DD or null), issuing_country. " +
                    "Return exactly one JSON object containing those keys (even if a value is missing—use null). " +
                    "Do NOT output any explanation, markdown, or extra text—only the JSON object.");

            ObjectNode userMessage = messagesNode.addObject();
            userMessage.put("role", "user");

            ArrayNode contentArray = objectMapper.createArrayNode();
            ObjectNode imageObject = contentArray.addObject();
            imageObject.put("type", "image_url");

            ObjectNode imageUrlObject = imageObject.putObject("image_url");
            imageUrlObject.put("url", dataUrl);

            userMessage.set(CONSTANT_CONTENT, contentArray);

            return objectMapper.writeValueAsString(rootNode);
        } catch (Exception e) {
            log.error("Failed to build OpenAI request payload", e);
            return null;
        }
    }

    private GovIDExtractResultDto parseJsonToDto(String json) {
        try {
            JsonNode node = objectMapper.readTree(json);
            return GovIDExtractResultDto.builder()
                    .fullName(node.path("full_name").asText(null))
                    .dateOfBirth(node.path("date_of_birth").asText(null))
                    .idNumber(node.path("id_number").asText(null))
                    .address(node.path("address").asText(null))
                    .nationality(node.path("nationality").asText(null))
                    .expiryDate(node.path("expiry_date").asText(null))
                    .issuingCountry(node.path("issuing_country").asText(null))
                    .build();
        } catch (Exception e) {
            log.error("Failed to parse OpenAI JSON response", e);
            return null;
        }
    }
}
