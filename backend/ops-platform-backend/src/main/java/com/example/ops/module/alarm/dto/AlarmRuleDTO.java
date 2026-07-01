package com.example.ops.module.alarm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AlarmRuleDTO {
    @NotBlank(message = "规则名称不能为空")
    private String ruleName;
    @NotBlank(message = "设备类型不能为空")
    private String deviceType;
    @NotBlank(message = "指标类型不能为空")
    private String metricType;
    @NotBlank(message = "运算符不能为空")
    private String operator;
    @NotNull(message = "阈值不能为空")
    private BigDecimal threshold;
    @NotBlank(message = "告警等级不能为空")
    private String alarmLevel;
    private Integer enabled;
    private String description;
}
