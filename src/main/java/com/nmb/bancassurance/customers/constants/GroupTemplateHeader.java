package com.nmb.bancassurance.customers.constants;

import java.util.List;

public final class GroupTemplateHeader {
    private GroupTemplateHeader() { }

    public static final String COL_FIRST_NAME   = "FIRST_NAME";
    public static final String COL_MIDDLE_NAME  = "MIDDLE_NAME";
    public static final String COL_LAST_NAME    = "LAST_NAME";
    public static final String COL_GENDER       =  "GENDER";
    public static final String COL_DATE_OF_BIRTH = "DATE_OF_BIRTH";
    public static final String COL_ID_TYPE     = "ID_TYPE";
    public static final String COL_ID_NUMBER    = "ID_NUMBER";
    public static final String COL_PHONE        = "PHONE";
    public static final String COL_EMAIL        = "EMAIL";

    public static final List<String> HEADER_WITH_ERROR = List.of(
            COL_FIRST_NAME, COL_MIDDLE_NAME, COL_LAST_NAME, COL_GENDER,
            COL_ID_TYPE, COL_ID_NUMBER,COL_DATE_OF_BIRTH, COL_PHONE, COL_EMAIL,
             "ERROR_REASON"
    );
}