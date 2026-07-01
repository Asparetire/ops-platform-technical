package com.example.ops.module.dashboard.controller;

import com.example.ops.common.result.Result;
import com.example.ops.module.dashboard.service.DashboardService;
import com.example.ops.module.dashboard.vo.SummaryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "首页看板")
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "汇总卡片")
    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public Result<SummaryVO> summary() {
        return Result.success(dashboardService.summary());
    }

    @Operation(summary = "近7日告警趋势")
    @GetMapping("/alarm-trend")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public Result<List<Map<String, Object>>> alarmTrend() {
        return Result.success(dashboardService.alarmTrend());
    }

    @Operation(summary = "设备状态分布")
    @GetMapping("/device-status")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public Result<List<Map<String, Object>>> deviceStatus() {
        return Result.success(dashboardService.deviceStatus());
    }

    @Operation(summary = "设备类型分布")
    @GetMapping("/device-type")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public Result<List<Map<String, Object>>> deviceType() {
        return Result.success(dashboardService.deviceType());
    }

    @Operation(summary = "工单状态分布")
    @GetMapping("/work-order-status")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public Result<List<Map<String, Object>>> workOrderStatus() {
        return Result.success(dashboardService.workOrderStatus());
    }

    @Operation(summary = "站点告警排行")
    @GetMapping("/site-alarm-ranking")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public Result<List<Map<String, Object>>> siteAlarmRanking() {
        return Result.success(dashboardService.siteAlarmRanking());
    }
}
