package com.example.ops.module.workorder.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class WorkOrderLogVO {
    private Long id;
    private Long workOrderId;
    private Long operatorId;
    private String operatorName;
    private String fromStatus;
    private String toStatus;
    private String operation;
    private String remark;
    private LocalDateTime createdAt;
}
