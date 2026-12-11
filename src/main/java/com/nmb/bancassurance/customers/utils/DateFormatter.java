package com.nmb.bancassurance.customers.utils;

import com.nmb.bancassurance.shared.utilities.BusinessTime;

import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date;

@SuppressWarnings({"unused"})
public final class DateFormatter {
    private static final String DATE_FORMAT = "yyyy-MM-dd";
    private static final String DATE_FORMAT_2 = "yyyyMMdd";

    private DateFormatter() {}

    public static String formatToDate(Date date) {
        return date == null ? null : BusinessTime.formatBusinessDate(
                date.toInstant().atZone(BusinessTime.BUSINESS_ZONE).toLocalDate());
    }

    public static String formatToDate(LocalDateTime dateTime) {
        return dateTime == null ? null : BusinessTime.formatBusinessDate(dateTime.toLocalDate());
    }

    public static String formatToDateTime(Date date) {
        return date == null ? null : BusinessTime.formatBusinessDateTime(date.toInstant());
    }

    public static String formatToDateTime(LocalDateTime dateTime) {
        return dateTime == null ? null : BusinessTime.formatBusinessDateTime(dateTime);
    }

    public static String formatToDateTimeWithoutMillis(Date date) {
        return date == null ? null : BusinessTime.formatBusinessDateTimeWithoutMillis(
                date.toInstant().atZone(BusinessTime.BUSINESS_ZONE).toLocalDateTime());
    }

    public static String parseDateToString(String date) {
        return formatToDate(parseDate(date));
    }

    public static Date parseDate(String dateString) {
        if (dateString == null) return null;

        String s = dateString.trim();
        try {
            // yyyyMMdd (e.g., 19870426)
            if (s.matches("\\d{8}")) {
                LocalDate ld = LocalDate.parse(s, DateTimeFormatter.BASIC_ISO_DATE);
                return Date.from(ld.atStartOfDay(BusinessTime.BUSINESS_ZONE).toInstant());
            }

            // ISO instant or offset date-time with timezone
            Date instant = getInstantDate(s);
            if (instant != null) return instant;

            // yyyy-MM-dd
            Date ld = getLocalDate(s);
            if (ld != null) return ld;

            // Fallback to legacy parser
            return new SimpleDateFormat(DATE_FORMAT).parse(s);
        } catch (Exception e) {
            return null;
        }
    }

    private static Date getLocalDate(String s) {
        try {
            LocalDate ld = LocalDate.parse(s, DateTimeFormatter.ISO_LOCAL_DATE);
            return Date.from(ld.atStartOfDay(BusinessTime.BUSINESS_ZONE).toInstant());
        } catch (DateTimeParseException ignored) {
            // Continue to legacy parser
        }
        return null;
    }

    private static Date getInstantDate(String s) {
        if (s.contains("T")) {
            try {
                Instant instant = Instant.parse(s);
                return Date.from(instant);
            } catch (DateTimeParseException ex1) {
                try {
                    OffsetDateTime odt = OffsetDateTime.parse(s);
                    return Date.from(odt.toInstant());
                } catch (DateTimeParseException ignored) {
                    // Continue to legacy parser
                }
            }
        }
        return null;
    }

    public static int calculateAgeFromDate(Date dateOfBirth) {
        if (dateOfBirth == null) {
            return 0;
        }

        LocalDate birthDate = dateOfBirth.toInstant()
                .atZone(BusinessTime.BUSINESS_ZONE)
                .toLocalDate();
        return BusinessTime.ageInYears(birthDate);
    }
}
