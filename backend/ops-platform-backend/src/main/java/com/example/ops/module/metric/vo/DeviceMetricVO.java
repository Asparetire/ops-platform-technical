package com.example.ops.module.metric.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class DeviceMetricVO {
    private Long id;
    private Long deviceId;
    private String deviceName;
    private String metricType;
    private BigDecimal metricValue;
    private String unit;
    private LocalDateTime collectTime;
}
