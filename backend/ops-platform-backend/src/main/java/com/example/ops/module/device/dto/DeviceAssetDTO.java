package com.example.ops.module.device.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class DeviceAssetDTO {
    @NotBlank(message = "设备编号不能为空")
    @Size(max = 64)
    private String deviceCode;

    @NotBlank(message = "设备名称不能为空")
    @Size(max = 128)
    private String deviceName;

    @NotBlank(message = "设备类型不能为空")
    private String deviceType;

    @NotNull(message = "所属站点不能为空")
    private Long siteId;

    private String status;
    private String manufacturer;
    private String model;
    private LocalDate purchaseDate;
    private Long responsibleUserId;
}
