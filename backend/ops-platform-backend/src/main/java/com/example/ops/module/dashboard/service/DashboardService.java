package com.example.ops.module.dashboard.service;

import com.example.ops.module.dashboard.vo.SummaryVO;

import java.util.List;
import java.util.Map;

public interface DashboardService {
    SummaryVO summary();
    List<Map<String, Object>> alarmTrend();
    List<Map<String, Object>> deviceStatus();
    List<Map<String, Object>> deviceType();
    List<Map<String, Object>> workOrderStatus();
    List<Map<String, Object>> siteAlarmRanking();
}
