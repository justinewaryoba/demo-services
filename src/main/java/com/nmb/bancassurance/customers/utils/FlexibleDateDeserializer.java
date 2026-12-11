package com.nmb.bancassurance.customers.utils;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.nmb.bancassurance.shared.utilities.BusinessTime;

import java.io.IOException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Date;

/**
 * Accepts both date-only values (yyyy-MM-dd) and ISO offset datetime values.
 */
public class FlexibleDateDeserializer extends JsonDeserializer<Date> {
    @Override
    public Date deserialize(JsonParser parser, DeserializationContext context) throws IOException {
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
                LocalDate localDate = LocalDate.parse(value);
                return Date.from(localDate.atStartOfDay(BusinessTime.BUSINESS_ZONE).toInstant());
            }

            return Date.from(OffsetDateTime.parse(value).toInstant());
        } catch (Exception ex) {
            throw InvalidFormatException.from(parser, "Date must be in yyyy-MM-dd or ISO-8601 datetime format", value, Date.class);
        }
    }
}
