package com.example.ops.module.site.dto;

import com.example.ops.common.page.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class DeviceSiteQueryDTO extends PageParam {
    private String siteName;
    private String region;
    private String status;
}
