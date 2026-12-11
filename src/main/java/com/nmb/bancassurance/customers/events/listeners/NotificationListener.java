package com.nmb.bancassurance.customers.events.listeners;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.events.dto.SendInAppEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationListener {

    private final ObjectMapper objectMapper;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${app.config.kafka.topics.in-app-notification}")
    private String inAppTopic;

    @EventListener
    public void handleInAppNotificationEvent(SendInAppEvent event) {
        log.info("[NOTIFICATION] Received in-app notification event for userId={}", event.userId());
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("type", event.type());
            payload.put("userId", event.userId());
            payload.put("title", event.title());
            payload.put("message", event.message());
            payload.put("metadata", event.metadata());

            Map<String, Object> kafkaEvent = toKafkaMessageEvent(payload);
            String eventMessage = objectMapper.writeValueAsString(kafkaEvent);
            kafkaTemplate.send(inAppTopic, eventMessage);
            log.info("[NOTIFICATION] In-app notification sent via topic: {}", inAppTopic);
        } catch (Exception e) {
            log.error("[NOTIFICATION] Failed to send in-app notification. Error: {}", e.getMessage());
        }
    }

    private Map<String, Object> toKafkaMessageEvent(@NonNull Object event) {
        return Map.of(
                "eventSource", "BANCASSURANCE_CUSTOMERS_SERVICE",
                "correlationId", UUID.randomUUID(),
                "eventType", "IN_APP_NOTIFICATION",
                "payload", event
        );
    }
}
