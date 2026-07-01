package com.example.ops.module.audit.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysOperationLogVO {
    private Long id;
    private Long operatorId;
    private String operatorName;
    private String moduleName;
    private String actionName;
    private String requestMethod;
    private String requestUri;
    private String requestParams;
    private String ipAddress;
    private String resultStatus;
    private String errorMessage;
    private LocalDateTime createdAt;
}
