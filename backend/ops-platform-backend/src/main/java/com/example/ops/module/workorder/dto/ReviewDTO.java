package com.example.ops.module.workorder.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReviewDTO {
    @NotNull(message = "审核结果不能为空")
    private Boolean approved;
    private String remark;
}
