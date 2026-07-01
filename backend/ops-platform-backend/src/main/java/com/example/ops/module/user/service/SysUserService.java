package com.example.ops.module.user.service;

import com.example.ops.common.page.PageResult;
import com.example.ops.module.user.dto.SysUserDTO;
import com.example.ops.module.user.dto.SysUserQueryDTO;
import com.example.ops.module.user.vo.SysUserVO;

public interface SysUserService {
    PageResult<SysUserVO> page(SysUserQueryDTO query);
    SysUserVO get(Long id);
    SysUserVO create(SysUserDTO dto);
    SysUserVO update(Long id, SysUserDTO dto);
    void delete(Long id);
    void toggleStatus(Long id, Integer status);
    void resetPassword(Long id, String newPassword);
}
