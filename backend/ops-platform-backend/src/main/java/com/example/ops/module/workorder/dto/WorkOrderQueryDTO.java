package com.example.ops.module.workorder.dto;

import com.example.ops.common.page.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class WorkOrderQueryDTO extends PageParam {
    private String keyword;
    private String status;
    private String priority;
    private Long assigneeId;
    private Long deviceId;
    private Long alarmId;
    private Boolean mine;
}
