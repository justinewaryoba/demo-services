package com.nmb.bancassurance.customers.constants;

public abstract class AppConstants {
    private AppConstants(){}

    public static final String FARAJA_CODE = "BAP0003";

    public static final int ADULT_AGE = 18;
    public static final int FOREIGNER_MIN_AGE = 3;
    public static final String PHONE_NUMBER_PATTERN = "^\\+?255[678]\\d{8}$";
    public static final String INTERNATIONAL_PHONE_PATTERN = "^\\+?\\d{10,15}$";
    public static final String EMAIL_PATTERN = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    public static final String TIN_PATTERN = "^\\d{9}$";

    public static final String EXCEL_MEDIA_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
}
