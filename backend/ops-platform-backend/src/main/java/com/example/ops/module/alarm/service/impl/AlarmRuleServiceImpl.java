package com.example.ops.module.alarm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ops.common.exception.BusinessException;
import com.example.ops.common.result.ResultCode;
import com.example.ops.module.alarm.dto.AlarmRuleDTO;
import com.example.ops.module.alarm.entity.AlarmRule;
import com.example.ops.module.alarm.mapper.AlarmRuleMapper;
import com.example.ops.module.alarm.service.AlarmRuleService;
import com.example.ops.module.alarm.vo.AlarmRuleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AlarmRuleServiceImpl implements AlarmRuleService {

    private final AlarmRuleMapper alarmRuleMapper;

    @Override
    public List<AlarmRuleVO> list() {
        List<AlarmRule> rules = alarmRuleMapper.selectList(
                new LambdaQueryWrapper<AlarmRule>().orderByDesc(AlarmRule::getCreatedAt));
        return rules.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public AlarmRuleVO get(Long id) {
        AlarmRule rule = alarmRuleMapper.selectById(id);
        if (rule == null) throw new BusinessException(ResultCode.NOT_FOUND, "规则不存在");
        return toVO(rule);
    }

    @Override
    public AlarmRuleVO create(AlarmRuleDTO dto) {
        AlarmRule rule = new AlarmRule();
        BeanUtils.copyProperties(dto, rule);
        rule.setEnabled(dto.getEnabled() == null ? 1 : dto.getEnabled());
        alarmRuleMapper.insert(rule);
        return get(rule.getId());
    }

    @Override
    public AlarmRuleVO update(Long id, AlarmRuleDTO dto) {
        AlarmRule rule = alarmRuleMapper.selectById(id);
        if (rule == null) throw new BusinessException(ResultCode.NOT_FOUND, "规则不存在");
        BeanUtils.copyProperties(dto, rule);
        alarmRuleMapper.updateById(rule);
        return get(id);
    }

    @Override
    public void toggleEnabled(Long id, Integer enabled) {
        AlarmRule rule = alarmRuleMapper.selectById(id);
        if (rule == null) throw new BusinessException(ResultCode.NOT_FOUND, "规则不存在");
        rule.setEnabled(enabled);
        alarmRuleMapper.updateById(rule);
    }

    @Override
    public void delete(Long id) {
        AlarmRule rule = alarmRuleMapper.selectById(id);
        if (rule == null) throw new BusinessException(ResultCode.NOT_FOUND, "规则不存在");
        alarmRuleMapper.deleteById(id);
    }

    @Override
    public List<AlarmRule> listEnabledRules() {
        return alarmRuleMapper.selectList(
                new LambdaQueryWrapper<AlarmRule>().eq(AlarmRule::getEnabled, 1));
    }

    private AlarmRuleVO toVO(AlarmRule rule) {
        AlarmRuleVO vo = new AlarmRuleVO();
        BeanUtils.copyProperties(rule, vo);
        return vo;
    }
}
