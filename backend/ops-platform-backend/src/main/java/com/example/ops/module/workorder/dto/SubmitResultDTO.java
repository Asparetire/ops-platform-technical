package com.example.ops.module.workorder.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SubmitResultDTO {
    @NotBlank(message = "处理结果不能为空")
    private String processResult;
}
