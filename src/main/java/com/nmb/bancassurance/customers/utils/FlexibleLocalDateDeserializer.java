package com.nmb.bancassurance.customers.utils;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;

import java.io.IOException;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Accepts both date-only values (yyyy-MM-dd) and ISO offset datetime values, producing a LocalDate.
 */
public class FlexibleLocalDateDeserializer extends JsonDeserializer<LocalDate> {
    @Override
    public LocalDate deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        if (parser.currentToken() == JsonToken.VALUE_NULL) {
            return null;
        }

        String raw = parser.getValueAsString();
        if (raw == null || raw.isBlank()) {
            return null;
        }

        String value = raw.trim();
        try {
            if (value.length() == 10 && value.charAt(4) == '-' && value.charAt(7) == '-') {
                return LocalDate.parse(value);
            }

            return OffsetDateTime.parse(value).toLocalDate();
        } catch (Exception ex) {
            throw InvalidFormatException.from(parser, "Date must be in yyyy-MM-dd or ISO-8601 datetime format", value, LocalDate.class);
        }
    }
}