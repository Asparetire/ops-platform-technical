package com.example.ops.module.device.dto;

import com.example.ops.common.page.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class DeviceAssetQueryDTO extends PageParam {
    private String keyword;
    private String deviceType;
    private Long siteId;
    private String status;
}
