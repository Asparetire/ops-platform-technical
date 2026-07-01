package com.example.ops.module.metric.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ops.module.metric.entity.DeviceMetric;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface DeviceMetricMapper extends BaseMapper<DeviceMetric> {

    @Select("SELECT m.* FROM device_metric m " +
            "INNER JOIN (SELECT metric_type, MAX(collect_time) AS max_time " +
            "FROM device_metric WHERE device_id = #{deviceId} GROUP BY metric_type) t " +
            "ON m.metric_type = t.metric_type AND m.collect_time = t.max_time " +
            "WHERE m.device_id = #{deviceId}")
    List<DeviceMetric> selectLatestByDevice(@Param("deviceId") Long deviceId);

    @Select("SELECT DATE(created_at) AS day, alarm_level, COUNT(*) AS cnt " +
            "FROM alarm_record WHERE created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY) " +
            "GROUP BY DATE(created_at), alarm_level ORDER BY day")
    List<java.util.Map<String, Object>> alarmTrendLast7Days();
}
