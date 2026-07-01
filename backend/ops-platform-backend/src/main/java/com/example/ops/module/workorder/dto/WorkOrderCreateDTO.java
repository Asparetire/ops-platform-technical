package com.example.ops.module.workorder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class WorkOrderCreateDTO {
    @NotNull(message = "设备不能为空")
    private Long deviceId;
    @NotBlank(message = "标题不能为空")
    private String title;
    private String description;
    private String priority;
    private Long alarmId;
}
