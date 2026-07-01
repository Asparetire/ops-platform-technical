package com.example.ops.module.metric.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ops.common.page.PageResult;
import com.example.ops.module.device.entity.DeviceAsset;
import com.example.ops.module.device.mapper.DeviceAssetMapper;
import com.example.ops.module.metric.dto.DeviceMetricQueryDTO;
import com.example.ops.module.metric.entity.DeviceMetric;
import com.example.ops.module.metric.mapper.DeviceMetricMapper;
import com.example.ops.module.metric.service.DeviceMetricService;
import com.example.ops.module.metric.vo.DeviceMetricVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceMetricServiceImpl implements DeviceMetricService {

    private final DeviceMetricMapper deviceMetricMapper;
    private final DeviceAssetMapper deviceAssetMapper;

    private static final Map<String, String[]> METRICS_BY_TYPE = Map.of(
            "SERVER",  new String[]{"cpu_usage", "memory_usage", "disk_usage", "temperature"},
            "SWITCH",  new String[]{"packet_loss"},
            "SENSOR",  new String[]{"temperature"},
            "POWER",   new String[]{"voltage"},
            "NETWORK", new String[]{"packet_loss"}
    );

    private static final Map<String, String> UNIT_BY_TYPE = Map.of(
            "cpu_usage", "%", "memory_usage", "%", "disk_usage", "%",
            "temperature", "C", "voltage", "V", "packet_loss", "%"
    );

    @Override
    public PageResult<DeviceMetricVO> page(DeviceMetricQueryDTO query) {
        LambdaQueryWrapper<DeviceMetric> wrapper = new LambdaQueryWrapper<>();
        if (query.getDeviceId() != null) wrapper.eq(DeviceMetric::getDeviceId, query.getDeviceId());
        if (query.getMetricType() != null && !query.getMetricType().isBlank())
            wrapper.eq(DeviceMetric::getMetricType, query.getMetricType());
        if (query.getStartTime() != null) wrapper.ge(DeviceMetric::getCollectTime, query.getStartTime());
        if (query.getEndTime() != null) wrapper.le(DeviceMetric::getCollectTime, query.getEndTime());
        wrapper.orderByDesc(DeviceMetric::getCollectTime);

        Page<DeviceMetric> page = new Page<>(query.getPage(), query.getSize());
        Page<DeviceMetric> result = deviceMetricMapper.selectPage(page, wrapper);
        List<Long> deviceIds = result.getRecords().stream().map(DeviceMetric::getDeviceId).distinct().collect(Collectors.toList());
        Map<Long, String> nameMap = deviceIds.isEmpty() ? Collections.emptyMap()
                : deviceAssetMapper.selectBatchIds(deviceIds).stream().collect(Collectors.toMap(DeviceAsset::getId, DeviceAsset::getDeviceName));
        List<DeviceMetricVO> records = result.getRecords().stream().map(m -> {
            DeviceMetricVO vo = new DeviceMetricVO();
            BeanUtils.copyProperties(m, vo);
            vo.setDeviceName(nameMap.get(m.getDeviceId()));
            return vo;
        }).collect(Collectors.toList());
        return new PageResult<>(records, result.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public List<DeviceMetricVO> latestByDevice(Long deviceId) {
        List<DeviceMetric> metrics = deviceMetricMapper.selectLatestByDevice(deviceId);
        return metrics.stream().map(m -> {
            DeviceMetricVO vo = new DeviceMetricVO();
            BeanUtils.copyProperties(m, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public int generateOneRound() {
        List<DeviceAsset> devices = deviceAssetMapper.selectList(
                new LambdaQueryWrapper<DeviceAsset>()
                        .ne(DeviceAsset::getStatus, "DISABLED"));
        int count = 0;
        LocalDateTime now = LocalDateTime.now();
        for (DeviceAsset device : devices) {
            String[] types = METRICS_BY_TYPE.getOrDefault(device.getDeviceType(), new String[]{"cpu_usage"});
            int n = 1 + ThreadLocalRandom.current().nextInt(Math.min(3, types.length));
            Set<String> picked = new HashSet<>();
            for (int i = 0; i < n; i++) picked.add(types[ThreadLocalRandom.current().nextInt(types.length)]);
            for (String metricType : picked) {
                DeviceMetric m = new DeviceMetric();
                m.setDeviceId(device.getId());
                m.setMetricType(metricType);
                m.setMetricValue(mockValue(metricType));
                m.setUnit(UNIT_BY_TYPE.get(metricType));
                m.setCollectTime(now);
                deviceMetricMapper.insert(m);
                count++;
            }
        }
        log.info("监控数据生成完成: 设备 {} 台,新增指标 {} 条", devices.size(), count);
        return count;
    }

    private BigDecimal mockValue(String metricType) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        boolean abnormal = r.nextDouble() < 0.15;
        double v = switch (metricType) {
            case "cpu_usage"    -> abnormal ? 86 + r.nextDouble() * 9 : 20 + r.nextDouble() * 60;
            case "memory_usage" -> abnormal ? 91 + r.nextDouble() * 5 : 30 + r.nextDouble() * 55;
            case "disk_usage"   -> abnormal ? 89 + r.nextDouble() * 6 : 30 + r.nextDouble() * 55;
            case "temperature"  -> abnormal ? 76 + r.nextDouble() * 9 : 30 + r.nextDouble() * 35;
            case "packet_loss"  -> abnormal ? 6 + r.nextDouble() * 6 : r.nextDouble() * 3;
            case "voltage"       -> abnormal ? 180 + r.nextDouble() * 9 : 220 + r.nextDouble() * 15;
            default             -> r.nextDouble() * 100;
        };
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
    }
}
