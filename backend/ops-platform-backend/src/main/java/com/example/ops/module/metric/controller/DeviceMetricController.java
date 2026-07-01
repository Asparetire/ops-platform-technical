package com.example.ops.module.metric.controller;

import com.example.ops.aspect.AuditLog;
import com.example.ops.common.page.PageResult;
import com.example.ops.common.result.Result;
import com.example.ops.module.metric.dto.DeviceMetricQueryDTO;
import com.example.ops.module.metric.service.DeviceMetricService;
import com.example.ops.module.metric.vo.DeviceMetricVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "监控数据")
@RestController
@RequestMapping("/api/metrics")
@RequiredArgsConstructor
public class DeviceMetricController {

    private final DeviceMetricService deviceMetricService;

    @Operation(summary = "监控数据分页")
    @GetMapping
    @PreAuthorize("hasAuthority('metric:list')")
    public Result<PageResult<DeviceMetricVO>> page(DeviceMetricQueryDTO query) {
        return Result.success(deviceMetricService.page(query));
    }

    @Operation(summary = "设备最新指标")
    @GetMapping("/devices/{deviceId}/latest")
    @PreAuthorize("hasAuthority('metric:list')")
    public Result<List<DeviceMetricVO>> latestByDevice(@PathVariable Long deviceId) {
        return Result.success(deviceMetricService.latestByDevice(deviceId));
    }

    @Operation(summary = "手动生成一轮监控数据")
    @PostMapping("/generate")
    @PreAuthorize("hasAuthority('metric:generate')")
    @AuditLog(module = "监控数据", action = "手动生成监控数据")
    public Result<Map<String, Object>> generate() {
        int count = deviceMetricService.generateOneRound();
        return Result.success(Map.of("generated", count));
    }
}
