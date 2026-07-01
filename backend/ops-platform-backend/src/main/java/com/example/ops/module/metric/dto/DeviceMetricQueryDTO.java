package com.example.ops.module.metric.dto;

import com.example.ops.common.page.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class DeviceMetricQueryDTO extends PageParam {
    private Long deviceId;
    private String metricType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
