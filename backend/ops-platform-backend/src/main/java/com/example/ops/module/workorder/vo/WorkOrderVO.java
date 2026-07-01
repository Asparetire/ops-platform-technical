package com.example.ops.module.workorder.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class WorkOrderVO {
    private Long id;
    private String orderNo;
    private Long alarmId;
    private String alarmNo;
    private Long deviceId;
    private String deviceName;
    private String deviceCode;
    private String title;
    private String description;
    private String priority;
    private String status;
    private Long creatorId;
    private String creatorName;
    private Long assigneeId;
    private String assigneeName;
    private Long reviewUserId;
    private String reviewUserName;
    private String processResult;
    private LocalDateTime finishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
