package com.example.ops.module.user.dto;

import com.example.ops.common.page.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class SysUserQueryDTO extends PageParam {
    private String username;
    private String realName;
    private Integer status;
    private String roleCode;
}
