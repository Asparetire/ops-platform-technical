package com.example.ops.module.site.controller;

import com.example.ops.aspect.AuditLog;
import com.example.ops.common.page.PageResult;
import com.example.ops.common.result.Result;
import com.example.ops.module.site.dto.DeviceSiteDTO;
import com.example.ops.module.site.dto.DeviceSiteQueryDTO;
import com.example.ops.module.site.service.DeviceSiteService;
import com.example.ops.module.site.vo.DeviceSiteVO;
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

import java.util.List;

@Tag(name = "站点管理")
@RestController
@RequestMapping("/api/sites")
@RequiredArgsConstructor
public class DeviceSiteController {

    private final DeviceSiteService deviceSiteService;

    @Operation(summary = "站点分页")
    @GetMapping
    @PreAuthorize("hasAuthority('site:list')")
    public Result<PageResult<DeviceSiteVO>> page(DeviceSiteQueryDTO query) {
        return Result.success(deviceSiteService.page(query));
    }

    @Operation(summary = "站点列表(下拉)")
    @GetMapping("/all")
    @PreAuthorize("hasAuthority('site:list')")
    public Result<List<DeviceSiteVO>> listAll() {
        return Result.success(deviceSiteService.listAll());
    }

    @Operation(summary = "站点详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('site:list')")
    public Result<DeviceSiteVO> get(@PathVariable Long id) {
        return Result.success(deviceSiteService.get(id));
    }

    @Operation(summary = "新增站点")
    @PostMapping
    @PreAuthorize("hasAuthority('site:create')")
    @AuditLog(module = "站点管理", action = "新增站点")
    public Result<DeviceSiteVO> create(@Valid @RequestBody DeviceSiteDTO dto) {
        return Result.success(deviceSiteService.create(dto));
    }

    @Operation(summary = "修改站点")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('site:update')")
    @AuditLog(module = "站点管理", action = "修改站点")
    public Result<DeviceSiteVO> update(@PathVariable Long id, @Valid @RequestBody DeviceSiteDTO dto) {
        return Result.success(deviceSiteService.update(id, dto));
    }

    @Operation(summary = "删除站点")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('site:delete')")
    @AuditLog(module = "站点管理", action = "删除站点")
    public Result<Void> delete(@PathVariable Long id) {
        deviceSiteService.delete(id);
        return Result.success();
    }

    @Operation(summary = "启用/停用")
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('site:update')")
    @AuditLog(module = "站点管理", action = "修改站点状态")
    public Result<Void> toggleStatus(@PathVariable Long id, @RequestParam String status) {
        deviceSiteService.toggleStatus(id, status);
        return Result.success();
    }
}
