package com.nmb.bancassurance.customers.components;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.clients.InternalGWClient;
import com.nmb.bancassurance.customers.dtos.ClientResponse;
import com.nmb.bancassurance.customers.dtos.response.MediaUploadResponse;
import com.nmb.bancassurance.customers.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class MediaServiceClient {
    private final ObjectMapper objectMapper;
    private final InternalGWClient internalGWClient;

    public MediaUploadResponse getMediaById(long fileId) {
        String endpoint = "/api/v1/media/" + fileId;

        try {
            ClientResponse<MediaUploadResponse> body = internalGWClient.get(endpoint);
            return objectMapper.convertValue(body.getData(), new TypeReference<>() {});
        } catch (Exception e) {
            log.error("Error fetching media with ID {}: {}", fileId, e.getMessage());
            throw new ResourceNotFoundException("Media not found with ID: " + fileId);
        }
    }

    public MediaUploadResponse uploadExcel(byte[] fileBytes, String fileName) {
        ByteArrayResource fileResource = new ByteArrayResource(fileBytes) {
            @Override
            public String getFilename() { return fileName; }
        };
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", fileResource);
        body.add("visibility", "PUBLIC");
        ClientResponse<MediaUploadResponse> response = internalGWClient.postFormData(
                "/api/v1/media/upload",
                body,
                new ParameterizedTypeReference<>() {}
        );
        return objectMapper.convertValue(response.getData(), new TypeReference<>() {});
    }
}
