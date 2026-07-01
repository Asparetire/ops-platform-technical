package com.example.ops.module.alarm.controller;

import com.example.ops.aspect.AuditLog;
import com.example.ops.common.result.Result;
import com.example.ops.module.alarm.dto.AlarmRuleDTO;
import com.example.ops.module.alarm.service.AlarmRuleService;
import com.example.ops.module.alarm.vo.AlarmRuleVO;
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

@Tag(name = "告警规则")
@RestController
@RequestMapping("/api/alarm/rules")
@RequiredArgsConstructor
public class AlarmRuleController {

    private final AlarmRuleService alarmRuleService;

    @Operation(summary = "规则列表")
    @GetMapping
    @PreAuthorize("hasAuthority('alarm:rule:list')")
    public Result<List<AlarmRuleVO>> list() {
        return Result.success(alarmRuleService.list());
    }

    @Operation(summary = "规则详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('alarm:rule:list')")
    public Result<AlarmRuleVO> get(@PathVariable Long id) {
        return Result.success(alarmRuleService.get(id));
    }

    @Operation(summary = "新增规则")
    @PostMapping
    @PreAuthorize("hasAuthority('alarm:rule:manage')")
    @AuditLog(module = "告警规则", action = "新增规则")
    public Result<AlarmRuleVO> create(@Valid @RequestBody AlarmRuleDTO dto) {
        return Result.success(alarmRuleService.create(dto));
    }

    @Operation(summary = "修改规则")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('alarm:rule:manage')")
    @AuditLog(module = "告警规则", action = "修改规则")
    public Result<AlarmRuleVO> update(@PathVariable Long id, @Valid @RequestBody AlarmRuleDTO dto) {
        return Result.success(alarmRuleService.update(id, dto));
    }

    @Operation(summary = "启用/停用规则")
    @PatchMapping("/{id}/enable")
    @PreAuthorize("hasAuthority('alarm:rule:manage')")
    @AuditLog(module = "告警规则", action = "修改规则状态")
    public Result<Void> toggleEnabled(@PathVariable Long id, @RequestParam Integer enabled) {
        alarmRuleService.toggleEnabled(id, enabled);
        return Result.success();
    }

    @Operation(summary = "删除规则")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('alarm:rule:manage')")
    @AuditLog(module = "告警规则", action = "删除规则")
    public Result<Void> delete(@PathVariable Long id) {
        alarmRuleService.delete(id);
        return Result.success();
    }
}
