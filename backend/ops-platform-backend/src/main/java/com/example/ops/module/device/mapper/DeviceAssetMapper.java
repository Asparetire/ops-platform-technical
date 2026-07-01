package com.example.ops.module.device.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ops.module.device.entity.DeviceAsset;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface DeviceAssetMapper extends BaseMapper<DeviceAsset> {

    @Select("SELECT status, COUNT(*) AS cnt FROM device_asset WHERE deleted = 0 GROUP BY status")
    List<Map<String, Object>> countByStatus();

    @Select("SELECT device_type AS deviceType, COUNT(*) AS cnt FROM device_asset WHERE deleted = 0 GROUP BY device_type")
    List<Map<String, Object>> countByType();

    @Select("SELECT COUNT(*) FROM device_asset WHERE status = 'ALARM' AND deleted = 0")
    Long countAlarmDevices();
}
