package com.example.ops.module.alarm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ops.module.alarm.entity.AlarmRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface AlarmRecordMapper extends BaseMapper<AlarmRecord> {

    @Select("SELECT COUNT(*) FROM alarm_record " +
            "WHERE device_id = #{deviceId} AND rule_id = #{ruleId} " +
            "AND status IN ('UNHANDLED','PROCESSING')")
    Long countActiveByDeviceAndRule(@Param("deviceId") Long deviceId, @Param("ruleId") Long ruleId);

    @Select("SELECT COUNT(*) FROM alarm_record " +
            "WHERE device_id = #{deviceId} AND status IN ('UNHANDLED','PROCESSING')")
    Long countActiveByDevice(@Param("deviceId") Long deviceId);

    @Select("SELECT alarm_level AS level, COUNT(*) AS cnt FROM alarm_record " +
            "WHERE created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY) " +
            "GROUP BY alarm_level")
    List<Map<String, Object>> levelStats7d();

    @Select("SELECT status, COUNT(*) AS cnt FROM alarm_record GROUP BY status")
    List<Map<String, Object>> statusStats();

    @Select("SELECT s.site_name AS siteName, COUNT(*) AS cnt " +
            "FROM alarm_record a " +
            "INNER JOIN device_asset d ON a.device_id = d.id " +
            "INNER JOIN device_site s ON d.site_id = s.id " +
            "GROUP BY s.id, s.site_name ORDER BY cnt DESC LIMIT 10")
    List<Map<String, Object>> siteAlarmRanking();
}
