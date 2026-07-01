package com.example.ops.module.device.controller;

import com.example.ops.aspect.AuditLog;
import com.example.ops.common.page.PageResult;
import com.example.ops.common.result.Result;
import com.example.ops.module.device.dto.DeviceAssetDTO;
import com.example.ops.module.device.dto.DeviceAssetQueryDTO;
import com.example.ops.module.device.service.DeviceAssetService;
import com.example.ops.module.device.vo.DeviceAssetVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "设备资产")
@RestController
@RequestMapping("/api/devices")
@RequiredArgsConstructor
public class DeviceAssetController {

    private final DeviceAssetService deviceAssetService;

    @Operation(summary = "设备分页")
    @GetMapping
    @PreAuthorize("hasAuthority('device:list')")
    public Result<PageResult<DeviceAssetVO>> page(DeviceAssetQueryDTO query) {
        return Result.success(deviceAssetService.page(query));
    }

    @Operation(summary = "设备列表(全部)")
    @GetMapping("/all")
    @PreAuthorize("hasAuthority('device:list')")
    public Result<List<DeviceAssetVO>> listAll() {
        return Result.success(deviceAssetService.listAll());
    }

    @Operation(summary = "设备详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('device:list')")
    public Result<DeviceAssetVO> get(@PathVariable Long id) {
        return Result.success(deviceAssetService.get(id));
    }

    @Operation(summary = "新增设备")
    @PostMapping
    @PreAuthorize("hasAuthority('device:create')")
    @AuditLog(module = "设备管理", action = "新增设备")
    public Result<DeviceAssetVO> create(@Valid @RequestBody DeviceAssetDTO dto) {
        return Result.success(deviceAssetService.create(dto));
    }

    @Operation(summary = "修改设备")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('device:update')")
    @AuditLog(module = "设备管理", action = "修改设备")
    public Result<DeviceAssetVO> update(@PathVariable Long id, @Valid @RequestBody DeviceAssetDTO dto) {
        return Result.success(deviceAssetService.update(id, dto));
    }

    @Operation(summary = "删除设备")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('device:delete')")
    @AuditLog(module = "设备管理", action = "删除设备")
    public Result<Void> delete(@PathVariable Long id) {
        deviceAssetService.delete(id);
        return Result.success();
    }
}
