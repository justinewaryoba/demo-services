package com.nmb.bancassurance.customers.utils;

public final class WebUtils {
    private WebUtils () {}

    public static String formatPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isEmpty()) {
            return phoneNumber;
        }
        // Remove all non-digit characters
        String digits = phoneNumber.replaceAll("\\D", "");

        if (digits.startsWith("0") && digits.length() == 10) {
            return "+255" + digits.substring(1);
        } else if (digits.startsWith("255") && digits.length() == 12) {
            return "+" + digits;
        } else if (digits.startsWith("+255") && digits.length() == 13) {
            return digits;
        } else if (digits.length() == 9) {
            return "+255" + digits;
        } else {
            // Return the original phone number if it doesn't match expected formats
            return phoneNumber;
        }
    }

    public static Integer resolveAgeFilter(String minAge) {
        if (minAge == null || minAge.isEmpty()) return null;
        try {
            return Integer.parseInt(minAge);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
