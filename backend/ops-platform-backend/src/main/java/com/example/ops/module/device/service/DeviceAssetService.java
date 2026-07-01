package com.example.ops.module.device.service;

import com.example.ops.common.page.PageResult;
import com.example.ops.module.device.dto.DeviceAssetDTO;
import com.example.ops.module.device.dto.DeviceAssetQueryDTO;
import com.example.ops.module.device.vo.DeviceAssetVO;

import java.util.List;
import java.util.Map;

public interface DeviceAssetService {
    PageResult<DeviceAssetVO> page(DeviceAssetQueryDTO query);
    List<DeviceAssetVO> listAll();
    DeviceAssetVO get(Long id);
    DeviceAssetVO create(DeviceAssetDTO dto);
    DeviceAssetVO update(Long id, DeviceAssetDTO dto);
    void delete(Long id);
    void updateStatus(Long id, String status);
    List<Map<String, Object>> statusStats();
    List<Map<String, Object>> typeStats();
}
