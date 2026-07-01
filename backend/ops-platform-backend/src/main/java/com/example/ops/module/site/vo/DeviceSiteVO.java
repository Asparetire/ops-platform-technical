package com.example.ops.module.site.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DeviceSiteVO {
    private Long id;
    private String siteCode;
    private String siteName;
    private String region;
    private String address;
    private String managerName;
    private String managerPhone;
    private String status;
    private Long deviceCount;
    private LocalDateTime createdAt;
}
