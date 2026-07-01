package com.example.ops.module.user.controller;

import com.example.ops.aspect.AuditLog;
import com.example.ops.common.page.PageResult;
import com.example.ops.common.result.Result;
import com.example.ops.module.user.dto.SysUserDTO;
import com.example.ops.module.user.dto.SysUserQueryDTO;
import com.example.ops.module.user.service.SysUserService;
import com.example.ops.module.user.vo.SysUserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "用户管理")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class SysUserController {

    private final SysUserService sysUserService;

    @Operation(summary = "用户分页")
    @GetMapping
    @PreAuthorize("hasAuthority('user:list')")
    public Result<PageResult<SysUserVO>> page(SysUserQueryDTO query) {
        return Result.success(sysUserService.page(query));
    }

    @Operation(summary = "用户详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('user:list')")
    public Result<SysUserVO> get(@PathVariable Long id) {
        return Result.success(sysUserService.get(id));
    }

    @Operation(summary = "新增用户")
    @PostMapping
    @PreAuthorize("hasAuthority('user:manage')")
    @AuditLog(module = "用户管理", action = "新增用户")
    public Result<SysUserVO> create(@Valid @RequestBody SysUserDTO dto) {
        return Result.success(sysUserService.create(dto));
    }

    @Operation(summary = "修改用户")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('user:manage')")
    @AuditLog(module = "用户管理", action = "修改用户")
    public Result<SysUserVO> update(@PathVariable Long id, @Valid @RequestBody SysUserDTO dto) {
        return Result.success(sysUserService.update(id, dto));
    }

    @Operation(summary = "删除用户")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('user:manage')")
    @AuditLog(module = "用户管理", action = "删除用户")
    public Result<Void> delete(@PathVariable Long id) {
        sysUserService.delete(id);
        return Result.success();
    }

    @Operation(summary = "启用/停用")
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('user:manage')")
    @AuditLog(module = "用户管理", action = "修改用户状态")
    public Result<Void> toggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        sysUserService.toggleStatus(id, status);
        return Result.success();
    }

    @Operation(summary = "重置密码")
    @PatchMapping("/{id}/password")
    @PreAuthorize("hasAuthority('user:manage')")
    @AuditLog(module = "用户管理", action = "重置密码")
    public Result<Void> resetPassword(@PathVariable Long id, @RequestParam(required = false) String newPassword) {
        sysUserService.resetPassword(id, newPassword);
        return Result.success();
    }
}
