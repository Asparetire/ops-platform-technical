package com.example.ops.module.alarm.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AlarmCloseDTO {
    @NotBlank(message = "关闭原因不能为空")
    private String closeReason;
}
