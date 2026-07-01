package com.example.ops.module.audit.dto;

import com.example.ops.common.page.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class SysOperationLogQueryDTO extends PageParam {
    private String operatorName;
    private String moduleName;
    private String resultStatus;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
