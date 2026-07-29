package com.example.ops.common.cache;

public final class CacheNames {
    public static final String DASHBOARD_SUMMARY = "dashboard:summary";
    public static final String DASHBOARD_ALARM_TREND = "dashboard:alarm-trend";
    public static final String DASHBOARD_DEVICE_STATUS = "dashboard:device-status";
    public static final String DASHBOARD_DEVICE_TYPE = "dashboard:device-type";
    public static final String DASHBOARD_WORK_ORDER_STATUS = "dashboard:work-order-status";
    public static final String DASHBOARD_SITE_ALARM_RANKING = "dashboard:site-alarm-ranking";

    public static final String[] DASHBOARD_CACHES = {
            DASHBOARD_SUMMARY,
            DASHBOARD_ALARM_TREND,
            DASHBOARD_DEVICE_STATUS,
            DASHBOARD_DEVICE_TYPE,
            DASHBOARD_WORK_ORDER_STATUS,
            DASHBOARD_SITE_ALARM_RANKING
    };

    private CacheNames() {
    }
}
