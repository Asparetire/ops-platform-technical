package com.example.ops.module.site.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DeviceSiteDTO {
    @NotBlank(message = "站点编号不能为空")
    @Size(max = 64)
    private String siteCode;

    @NotBlank(message = "站点名称不能为空")
    @Size(max = 128)
    private String siteName;

    private String region;
    private String address;
    private String managerName;
    private String managerPhone;
    private String status;
}
