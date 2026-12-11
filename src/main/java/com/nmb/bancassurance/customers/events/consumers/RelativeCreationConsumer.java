package com.nmb.bancassurance.customers.events.consumers;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.events.dtos.CustomerNHIFUpdateEvent;
import com.nmb.bancassurance.customers.events.dtos.RelativeRequestDto;
import com.nmb.bancassurance.customers.services.RelativeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RelativeCreationConsumer {
    private final ObjectMapper objectMapper;
    private final RelativeService relativeService;

    @KafkaListener(topics = "${app.config.kafka.topics.relative-creation}", groupId = "customers-service-group")
    private void onReceiveRelativeCreationEvent(String message) {
        log.info("Received relative creation message: {}", message);
        try {
            List<RelativeRequestDto> relativeRequestDto = objectMapper.readValue(message, new TypeReference<>() {});

            relativeService.createRelativeFromEvent(relativeRequestDto);
        } catch (Exception e) {
            log.error("Error processing relative creation message: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "${app.config.kafka.topics.dependent-creation}", groupId = "customers-service-group")
    private void onReceiveDependentCreationEvent(String message) {
        log.info("Received dependent creation message: {}", message);
        try {
            CustomerNHIFUpdateEvent relativeRequestDto = objectMapper.readValue(message, CustomerNHIFUpdateEvent.class);

            relativeService.createDependentFromEvent(relativeRequestDto);
        } catch (Exception e) {
            log.error("Error processing dependent creation message: {}", e.getMessage(), e);
        }
    }
}
