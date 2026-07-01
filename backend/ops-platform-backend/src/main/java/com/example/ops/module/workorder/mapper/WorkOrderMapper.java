package com.example.ops.module.workorder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ops.module.workorder.entity.WorkOrder;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface WorkOrderMapper extends BaseMapper<WorkOrder> {

    @Select("SELECT COUNT(*) FROM work_order " +
            "WHERE alarm_id = #{alarmId} AND status NOT IN ('CLOSED','CANCELLED')")
    Long countActiveByAlarm(@Param("alarmId") Long alarmId);
}
