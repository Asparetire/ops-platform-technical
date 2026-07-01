package com.example.ops.module.alarm.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class AlarmRuleVO {
    private Long id;
    private String ruleName;
    private String deviceType;
    private String metricType;
    private String operator;
    private BigDecimal threshold;
    private String alarmLevel;
    private Integer enabled;
    private String description;
    private LocalDateTime createdAt;
}
