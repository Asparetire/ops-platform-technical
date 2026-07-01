package com.example.ops.module.user.controller;

import com.example.ops.common.result.Result;
import com.example.ops.module.user.service.SysRoleService;
import com.example.ops.module.user.vo.SysRoleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "角色管理")
@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
public class SysRoleController {

    private final SysRoleService sysRoleService;

    @Operation(summary = "角色列表")
    @GetMapping
    public Result<List<SysRoleVO>> list() {
        return Result.success(sysRoleService.list());
    }
}
