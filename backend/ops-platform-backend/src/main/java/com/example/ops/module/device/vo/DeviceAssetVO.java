package com.example.ops.module.device.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class DeviceAssetVO {
    private Long id;
    private String deviceCode;
    private String deviceName;
    private String deviceType;
    private Long siteId;
    private String siteName;
    private String status;
    private String manufacturer;
    private String model;
    private LocalDate purchaseDate;
    private Long responsibleUserId;
    private String responsibleUserName;
    private LocalDateTime createdAt;
}
