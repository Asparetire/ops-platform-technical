package com.example.ops.module.dashboard.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ops.module.alarm.service.AlarmRecordService;
import com.example.ops.module.dashboard.service.DashboardService;
import com.example.ops.module.dashboard.vo.SummaryVO;
import com.example.ops.module.device.entity.DeviceAsset;
import com.example.ops.module.device.mapper.DeviceAssetMapper;
import com.example.ops.module.workorder.service.WorkOrderService;
import com.example.ops.common.cache.CacheNames;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final DeviceAssetMapper deviceAssetMapper;
    private final AlarmRecordService alarmRecordService;
    private final WorkOrderService workOrderService;

    @Override
    @Cacheable(cacheNames = CacheNames.DASHBOARD_SUMMARY, key = "'all'", sync = true)
    public SummaryVO summary() {
        Long total = deviceAssetMapper.selectCount(null);
        Long normal = deviceAssetMapper.selectCount(new LambdaQueryWrapper<DeviceAsset>().eq(DeviceAsset::getStatus, "NORMAL"));
        Long alarm = deviceAssetMapper.selectCount(new LambdaQueryWrapper<DeviceAsset>().eq(DeviceAsset::getStatus, "ALARM"));
        Long repairing = deviceAssetMapper.selectCount(new LambdaQueryWrapper<DeviceAsset>().eq(DeviceAsset::getStatus, "REPAIRING"));
        Long todayAlarms = alarmRecordService.countToday();
        Long unhandledAlarms = alarmRecordService.countUnhandled();
        Long pendingOrders = workOrderService.countPending();
        Long finishedToday = workOrderService.countFinishedToday();
        return SummaryVO.builder()
                .deviceTotal(total == null ? 0 : total)
                .deviceNormal(normal == null ? 0 : normal)
                .deviceAlarm(alarm == null ? 0 : alarm)
                .deviceRepairing(repairing == null ? 0 : repairing)
                .todayAlarms(todayAlarms == null ? 0 : todayAlarms)
                .unhandledAlarms(unhandledAlarms == null ? 0 : unhandledAlarms)
                .pendingWorkOrders(pendingOrders == null ? 0 : pendingOrders)
                .finishedWorkOrdersToday(finishedToday == null ? 0 : finishedToday)
                .build();
    }

    @Override
    @Cacheable(cacheNames = CacheNames.DASHBOARD_ALARM_TREND, key = "'all'", sync = true)
    public List<Map<String, Object>> alarmTrend() {
        List<Map<String, Object>> raw = alarmRecordService.levelStats7d();
        return raw;
    }

    @Override
    @Cacheable(cacheNames = CacheNames.DASHBOARD_DEVICE_STATUS, key = "'all'", sync = true)
    public List<Map<String, Object>> deviceStatus() {
        return deviceAssetMapper.countByStatus();
    }

    @Override
    @Cacheable(cacheNames = CacheNames.DASHBOARD_DEVICE_TYPE, key = "'all'", sync = true)
    public List<Map<String, Object>> deviceType() {
        return deviceAssetMapper.countByType();
    }

    @Override
    @Cacheable(cacheNames = CacheNames.DASHBOARD_WORK_ORDER_STATUS, key = "'all'", sync = true)
    public List<Map<String, Object>> workOrderStatus() {
        return workOrderService.statusStats();
    }

    @Override
    @Cacheable(cacheNames = CacheNames.DASHBOARD_SITE_ALARM_RANKING, key = "'all'", sync = true)
    public List<Map<String, Object>> siteAlarmRanking() {
        return alarmRecordService.siteAlarmRanking();
    }
}
