package com.example.ops.module.user.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class SysUserVO {
    private Long id;
    private String username;
    private String realName;
    private String phone;
    private String email;
    private Integer status;
    private List<SysRoleVO> roles;
    private LocalDateTime createdAt;
}
