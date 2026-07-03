package com.example.ops.module.alarm.service;

import com.example.ops.common.page.PageResult;
import com.example.ops.module.alarm.dto.AlarmCloseDTO;
import com.example.ops.module.alarm.dto.AlarmRecordQueryDTO;
import com.example.ops.module.alarm.vo.AlarmRecordVO;
import com.example.ops.module.knowledge.vo.AiSuggestionVO;

import java.util.List;
import java.util.Map;

public interface AlarmRecordService {
    PageResult<AlarmRecordVO> page(AlarmRecordQueryDTO query);
    AlarmRecordVO get(Long id);
    void handle(Long id);
    void close(Long id, AlarmCloseDTO dto);
    int scanAlarms();
    List<Map<String, Object>> levelStats7d();
    List<Map<String, Object>> statusStats();
    List<Map<String, Object>> siteAlarmRanking();
    Long countToday();
    Long countUnhandled();
    AiSuggestionVO getAiSuggestion(Long id);
}
