package com.nmb.bancassurance.customers.events.consumers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.events.dtos.PolicyClaimEventEnvelope;
import com.nmb.bancassurance.customers.events.dtos.PolicyClaimEventPayload;
import com.nmb.bancassurance.customers.services.CustomerDeceasedStatusService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PolicyClaimDeceasedConsumer {
    private final ObjectMapper objectMapper;
    private final CustomerDeceasedStatusService deceasedStatusService;

    @KafkaListener(topics = "${app.config.kafka.topics.policy-claim-event}", groupId = "customers-service-group")
    private void onReceivePolicyClaimEvent(String message) {
        log.info("Received policy claim message: {}", message);
        try {
            PolicyClaimEventPayload payload = objectMapper.readValue(message, PolicyClaimEventEnvelope.class).payload();

            deceasedStatusService.markDeceasedFromEvent(payload);
        } catch (Exception e) {
            log.error("Error processing policy claim message: {}", e.getMessage(), e);
        }
    }
}
