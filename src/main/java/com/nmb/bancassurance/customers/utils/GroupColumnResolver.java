package com.nmb.bancassurance.customers.utils;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class GroupColumnResolver {

    private GroupColumnResolver() {}

    private static final Map<String, List<String>> ALIASES = Map.of(
            "FIRST_NAME",    List.of("first name", "firstname", "fname", "given name", "first", "jina la kwanza", "jina"),
            "MIDDLE_NAME",   List.of("middle name", "middlename", "mname", "jina la kati"),
            "LAST_NAME",     List.of("last name", "lastname", "lname", "surname", "family name", "jina la ukoo", "jina la mwisho"),
            "GENDER",        List.of("gender", "sex", "jinsia"),
            "ID_TYPE",       List.of("id type", "idtype", "identification type", "aina ya kitambulisho"),
            "ID_NUMBER",     List.of("id number", "idnumber", "id no", "namba ya kitambulisho"),
            "DATE_OF_BIRTH", List.of("date of birth", "dob", "birth date", "birthdate", "tarehe ya kuzaliwa", "birthday"),
            "PHONE",         List.of("phone", "phone number", "phonenumber", "mobile", "telephone", "namba ya simu", "simu"),
            "EMAIL",         List.of("email", "email address", "emailaddress", "barua pepe")
    );

    private static final Map<String, String> ALIAS_LOOKUP = buildLookup();

    private static Map<String, String> buildLookup() {
        Map<String, String> lookup = new HashMap<>();
        ALIASES.forEach((canonical, aliases) ->
                aliases.forEach(alias -> lookup.put(normalise(alias), canonical)));
        return lookup;
    }

    /**
     * Reads the header row and returns a map of canonical column name → actual column index.
     * Unrecognised headers are ignored. Missing columns are absent from the map;
     * callers should use {@code getOrDefault("FIELD", -1)} to get a safe fallback.
     */
    public static Map<String, Integer> resolveColumns(Row headerRow) {
        Map<String, Integer> result = new HashMap<>();
        if (headerRow == null) return result;
        for (int i = 0; i < headerRow.getLastCellNum(); i++) {
            Cell cell = headerRow.getCell(i);
            if (cell == null) continue;
            String raw = cell.getStringCellValue();
            String canonical = raw.isBlank() ? null : ALIAS_LOOKUP.get(normalise(raw));
            if (canonical != null) result.put(canonical, i);
        }
        return result;
    }

    private static String normalise(String raw) {
        return raw.trim().toLowerCase().replaceAll("[_\\-]+", " ").replaceAll("\\s+", " ");
    }
}
