package com.example.ops.module.alarm.dto;

import com.example.ops.common.page.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class AlarmRecordQueryDTO extends PageParam {
    private Long deviceId;
    private Long ruleId;
    private String alarmLevel;
    private String status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
