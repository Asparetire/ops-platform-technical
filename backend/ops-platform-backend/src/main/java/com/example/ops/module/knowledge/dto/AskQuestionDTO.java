package com.example.ops.module.knowledge.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AskQuestionDTO {
    @NotBlank(message = "问题不能为空")
    private String question;

    private String context;

    private Integer topK = 5;
}
