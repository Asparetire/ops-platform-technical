package com.example.ops.module.alarm.service;

import com.example.ops.module.alarm.dto.AlarmRuleDTO;
import com.example.ops.module.alarm.entity.AlarmRule;
import com.example.ops.module.alarm.vo.AlarmRuleVO;

import java.util.List;

public interface AlarmRuleService {
    List<AlarmRuleVO> list();
    AlarmRuleVO get(Long id);
    AlarmRuleVO create(AlarmRuleDTO dto);
    AlarmRuleVO update(Long id, AlarmRuleDTO dto);
    void toggleEnabled(Long id, Integer enabled);
    void delete(Long id);
    List<AlarmRule> listEnabledRules();
}
