package com.nmb.bancassurance.customers.events.dto;

import com.nmb.bancassurance.customers.enumeration.InAppNotificationType;

import java.io.Serializable;
import java.util.Map;

public record SendInAppEvent(
        String userId, String title,
        String message,
        InAppNotificationType type,
        Map<String, Object> metadata
) implements Serializable {}
