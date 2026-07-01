package com.example.ops.module.alarm.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateWorkOrderFromAlarmDTO {
    @NotBlank(message = "工单标题不能为空")
    private String title;
    private String priority;
    private String description;
}
