package com.example.ops.module.metric.service;

import com.example.ops.common.page.PageResult;
import com.example.ops.module.metric.dto.DeviceMetricQueryDTO;
import com.example.ops.module.metric.vo.DeviceMetricVO;

import java.util.List;

public interface DeviceMetricService {
    PageResult<DeviceMetricVO> page(DeviceMetricQueryDTO query);
    List<DeviceMetricVO> latestByDevice(Long deviceId);
    int generateOneRound();
}
