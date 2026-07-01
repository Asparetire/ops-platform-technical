package com.example.ops.common.constants;

public final class CommonConstants {
    private CommonConstants() {}

    public static final String API_PREFIX = "/api";
    public static final String AUTH_HEADER = "Authorization";
    public static final String TOKEN_PREFIX = "Bearer ";
    public static final String TOKEN_CLAIM_USER_ID = "uid";
    public static final String TOKEN_CLAIM_USERNAME = "username";

    public static final String REDIS_DASHBOARD_SUMMARY = "dashboard:summary";
    public static final String REDIS_DASHBOARD_ALARM_TREND = "dashboard:alarm_trend:7d";

    public static final String ALARM_NO_PREFIX = "ALM-";
    public static final String WORK_ORDER_NO_PREFIX = "WO-";

    public static final String DATE_PATTERN = "yyyyMMdd";
}
