package com.example.ops.module.alarm.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class AlarmRecordVO {
    private Long id;
    private String alarmNo;
    private Long deviceId;
    private String deviceName;
    private String deviceCode;
    private Long ruleId;
    private String ruleName;
    private String alarmLevel;
    private String alarmContent;
    private String metricType;
    private BigDecimal metricValue;
    private String status;
    private Long handledBy;
    private String handledByName;
    private LocalDateTime handledAt;
    private String closeReason;
    private LocalDateTime createdAt;
}
