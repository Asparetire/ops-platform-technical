package com.example.ops.module.workorder.service;

import com.example.ops.common.page.PageResult;
import com.example.ops.module.alarm.dto.CreateWorkOrderFromAlarmDTO;
import com.example.ops.module.workorder.dto.AssignDTO;
import com.example.ops.module.workorder.dto.ReviewDTO;
import com.example.ops.module.workorder.dto.SubmitResultDTO;
import com.example.ops.module.workorder.dto.WorkOrderCreateDTO;
import com.example.ops.module.workorder.dto.WorkOrderQueryDTO;
import com.example.ops.module.workorder.vo.WorkOrderLogVO;
import com.example.ops.module.workorder.vo.WorkOrderVO;

import java.util.List;
import java.util.Map;

public interface WorkOrderService {
    PageResult<WorkOrderVO> page(WorkOrderQueryDTO query);
    WorkOrderVO get(Long id);
    Long create(WorkOrderCreateDTO dto);
    Long createFromAlarm(Long alarmId, CreateWorkOrderFromAlarmDTO dto);
    void assign(Long id, AssignDTO dto);
    void submitResult(Long id, SubmitResultDTO dto);
    void review(Long id, ReviewDTO dto);
    void cancel(Long id, String remark);
    List<WorkOrderLogVO> logs(Long id);
    List<Map<String, Object>> statusStats();
    Long countPending();
    Long countFinishedToday();
}
