package com.example.ops.module.alarm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ops.common.constants.CommonConstants;
import com.example.ops.common.exception.BusinessException;
import com.example.ops.common.page.PageResult;
import com.example.ops.common.result.ResultCode;
import com.example.ops.module.alarm.dto.AlarmCloseDTO;
import com.example.ops.module.alarm.dto.AlarmRecordQueryDTO;
import com.example.ops.module.alarm.entity.AlarmRecord;
import com.example.ops.module.alarm.entity.AlarmRule;
import com.example.ops.module.alarm.enums.AlarmOperatorEnum;
import com.example.ops.module.alarm.enums.AlarmStatusEnum;
import com.example.ops.module.alarm.mapper.AlarmRecordMapper;
import com.example.ops.module.alarm.service.AlarmRecordService;
import com.example.ops.module.alarm.service.AlarmRuleService;
import com.example.ops.module.alarm.vo.AlarmRecordVO;
import com.example.ops.module.alarm.vo.AlarmRuleVO;
import com.example.ops.module.device.entity.DeviceAsset;
import com.example.ops.module.device.mapper.DeviceAssetMapper;
import com.example.ops.module.device.service.DeviceAssetService;
import com.example.ops.module.knowledge.dto.AskQuestionDTO;
import com.example.ops.module.knowledge.service.KnowledgeService;
import com.example.ops.module.knowledge.vo.AiSuggestionVO;
import com.example.ops.module.metric.entity.DeviceMetric;
import com.example.ops.module.metric.mapper.DeviceMetricMapper;
import com.example.ops.module.user.entity.SysUser;
import com.example.ops.module.user.mapper.SysUserMapper;
import com.example.ops.common.util.BusinessNoGenerator;
import com.example.ops.common.event.EventTypes;
import com.example.ops.module.event.service.OutboxEventService;
import com.example.ops.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlarmRecordServiceImpl implements AlarmRecordService {

    private final AlarmRecordMapper alarmRecordMapper;
    private final AlarmRuleService alarmRuleService;
    private final DeviceAssetMapper deviceAssetMapper;
    private final DeviceMetricMapper deviceMetricMapper;
    private final SysUserMapper sysUserMapper;
    private final DeviceAssetService deviceAssetService;
    private final KnowledgeService knowledgeService;
    private final OutboxEventService outboxEventService;

    @Override
    public PageResult<AlarmRecordVO> page(AlarmRecordQueryDTO query) {
        LambdaQueryWrapper<AlarmRecord> wrapper = new LambdaQueryWrapper<>();
        if (query.getDeviceId() != null) wrapper.eq(AlarmRecord::getDeviceId, query.getDeviceId());
        if (query.getRuleId() != null) wrapper.eq(AlarmRecord::getRuleId, query.getRuleId());
        if (query.getAlarmLevel() != null && !query.getAlarmLevel().isBlank())
            wrapper.eq(AlarmRecord::getAlarmLevel, query.getAlarmLevel());
        if (query.getStatus() != null && !query.getStatus().isBlank())
            wrapper.eq(AlarmRecord::getStatus, query.getStatus());
        if (query.getStartTime() != null) wrapper.ge(AlarmRecord::getCreatedAt, query.getStartTime());
        if (query.getEndTime() != null) wrapper.le(AlarmRecord::getCreatedAt, query.getEndTime());
        wrapper.orderByDesc(AlarmRecord::getCreatedAt);

        Page<AlarmRecord> page = new Page<>(query.getPage(), query.getSize());
        Page<AlarmRecord> result = alarmRecordMapper.selectPage(page, wrapper);
        List<AlarmRecordVO> records = result.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        enrich(records);
        return new PageResult<>(records, result.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public AlarmRecordVO get(Long id) {
        AlarmRecord record = alarmRecordMapper.selectById(id);
        if (record == null) throw new BusinessException(ResultCode.NOT_FOUND, "告警不存在");
        AlarmRecordVO vo = toVO(record);
        enrich(Collections.singletonList(vo));
        return vo;
    }

    @Override
    @Transactional
    public void handle(Long id) {
        AlarmRecord record = alarmRecordMapper.selectById(id);
        if (record == null) throw new BusinessException(ResultCode.NOT_FOUND, "告警不存在");
        if (!AlarmStatusEnum.UNHANDLED.equals(record.getStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "仅未处理告警可标记处理中");
        }
        record.setStatus(AlarmStatusEnum.PROCESSING);
        record.setHandledBy(SecurityUtils.currentUserId());
        record.setHandledAt(LocalDateTime.now());
        alarmRecordMapper.updateById(record);
        appendAlarmEvent(EventTypes.ALARM_STATUS_CHANGED, record);
    }

    @Override
    @Transactional
    public void close(Long id, AlarmCloseDTO dto) {
        AlarmRecord record = alarmRecordMapper.selectById(id);
        if (record == null) throw new BusinessException(ResultCode.NOT_FOUND, "告警不存在");
        if (AlarmStatusEnum.CLOSED.equals(record.getStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "告警已关闭");
        }
        record.setStatus(AlarmStatusEnum.CLOSED);
        record.setCloseReason(dto.getCloseReason());
        if (record.getHandledBy() == null) {
            record.setHandledBy(SecurityUtils.currentUserId());
            record.setHandledAt(LocalDateTime.now());
        }
        alarmRecordMapper.updateById(record);
        appendAlarmEvent(EventTypes.ALARM_STATUS_CHANGED, record);

        // 关闭后检查设备是否还有未关闭告警,没有则恢复正常
        Long active = alarmRecordMapper.countActiveByDevice(record.getDeviceId());
        if (active == null || active == 0) {
            DeviceAsset device = deviceAssetMapper.selectById(record.getDeviceId());
            if (device != null && "ALARM".equals(device.getStatus())) {
                deviceAssetService.updateStatus(device.getId(), "NORMAL");
                log.info("设备 {} 所有告警已关闭,状态恢复正常", device.getDeviceCode());
            }
        }
    }

    @Override
    @Transactional
    public int scanAlarms() {
        List<AlarmRule> rules = alarmRuleService.listEnabledRules();
        if (rules.isEmpty()) return 0;
        int created = 0;
        for (AlarmRule rule : rules) {
            AlarmOperatorEnum op;
            try {
                op = AlarmOperatorEnum.fromSymbol(rule.getOperator());
            } catch (Exception e) {
                log.warn("规则 {} 运算符非法: {}", rule.getId(), rule.getOperator());
                continue;
            }
            List<DeviceAsset> devices = deviceAssetMapper.selectList(
                    new LambdaQueryWrapper<DeviceAsset>()
                            .eq(DeviceAsset::getDeviceType, rule.getDeviceType())
                            .ne(DeviceAsset::getStatus, "DISABLED"));
            for (DeviceAsset device : devices) {
                DeviceMetric latest = deviceMetricMapper.selectOne(
                        new LambdaQueryWrapper<DeviceMetric>()
                                .eq(DeviceMetric::getDeviceId, device.getId())
                                .eq(DeviceMetric::getMetricType, rule.getMetricType())
                                .orderByDesc(DeviceMetric::getCollectTime)
                                .last("LIMIT 1"));
                if (latest == null) continue;
                if (!op.match(latest.getMetricValue(), rule.getThreshold())) continue;

                Long active = alarmRecordMapper.countActiveByDeviceAndRule(device.getId(), rule.getId());
                if (active != null && active > 0) continue;

                try {
                    createAlarm(device, rule, latest);
                    created++;
                } catch (DataIntegrityViolationException duplicate) {
                    log.debug("并发扫描命中数据库告警去重约束: deviceId={}, ruleId={}",
                            device.getId(), rule.getId());
                }
            }
        }
        if (created > 0) log.info("[告警扫描] 新增告警 {} 条", created);
        return created;
    }

    private void createAlarm(DeviceAsset device, AlarmRule rule, DeviceMetric metric) {
        AlarmRecord record = new AlarmRecord();
        record.setAlarmNo(BusinessNoGenerator.generate(CommonConstants.ALARM_NO_PREFIX));
        record.setDeviceId(device.getId());
        record.setRuleId(rule.getId());
        record.setAlarmLevel(rule.getAlarmLevel());
        record.setMetricType(rule.getMetricType());
        record.setMetricValue(metric.getMetricValue());
        record.setStatus(AlarmStatusEnum.UNHANDLED);
        record.setAlarmContent(String.format("设备 %s %s 当前值 %s%s,触发规则「%s」(%s %s%s)",
                device.getDeviceCode(), rule.getMetricType(), metric.getMetricValue(),
                metric.getUnit() == null ? "" : metric.getUnit(),
                rule.getRuleName(), rule.getOperator(), rule.getThreshold(),
                metric.getUnit() == null ? "" : metric.getUnit()));
        alarmRecordMapper.insert(record);
        appendAlarmEvent(EventTypes.ALARM_CREATED, record);
        // 更新设备状态为告警
        if (!"ALARM".equals(device.getStatus())) {
            deviceAssetService.updateStatus(device.getId(), "ALARM");
        }
    }

    private void appendAlarmEvent(String eventType, AlarmRecord record) {
        outboxEventService.append(eventType, "AlarmRecord", record.getId(), Map.of(
                "alarmNo", record.getAlarmNo(),
                "deviceId", record.getDeviceId(),
                "ruleId", record.getRuleId(),
                "status", record.getStatus()));
    }

    @Override
    public List<Map<String, Object>> levelStats7d() {
        return alarmRecordMapper.levelStats7d();
    }

    @Override
    public List<Map<String, Object>> statusStats() {
        return alarmRecordMapper.statusStats();
    }

    @Override
    public List<Map<String, Object>> siteAlarmRanking() {
        return alarmRecordMapper.siteAlarmRanking();
    }

    @Override
    public Long countToday() {
        return alarmRecordMapper.selectCount(new LambdaQueryWrapper<AlarmRecord>()
                .ge(AlarmRecord::getCreatedAt, LocalDateTime.now().toLocalDate().atStartOfDay()));
    }

    @Override
    public Long countUnhandled() {
        return alarmRecordMapper.selectCount(new LambdaQueryWrapper<AlarmRecord>()
                .in(AlarmRecord::getStatus, AlarmStatusEnum.UNHANDLED, AlarmStatusEnum.PROCESSING));
    }

    @Override
    public AiSuggestionVO getAiSuggestion(Long id) {
        AlarmRecord record = alarmRecordMapper.selectById(id);
        if (record == null) throw new BusinessException(ResultCode.NOT_FOUND, "告警不存在");
        DeviceAsset device = deviceAssetMapper.selectById(record.getDeviceId());
        String deviceName = device == null ? "未知" : device.getDeviceName();
        String deviceCode = device == null ? "未知" : device.getDeviceCode();
        String deviceType = device == null ? "未知" : device.getDeviceType();

        String ruleName = "";
        String ruleDesc = "";
        if (record.getRuleId() != null) {
            AlarmRuleVO rule = alarmRuleService.get(record.getRuleId());
            if (rule != null) {
                ruleName = rule.getRuleName();
                ruleDesc = String.format("%s %s%s", rule.getOperator(), rule.getThreshold(),
                        record.getMetricType() == null ? "" : "");
            }
        }

        StringBuilder ctx = new StringBuilder();
        ctx.append("告警编号: ").append(record.getAlarmNo()).append("\n");
        ctx.append("设备: ").append(deviceName).append(" (").append(deviceCode).append(", 类型: ").append(deviceType).append(")\n");
        ctx.append("告警等级: ").append(record.getAlarmLevel()).append("\n");
        ctx.append("指标: ").append(record.getMetricType()).append(" 当前值 ").append(record.getMetricValue()).append("\n");
        if (!ruleName.isEmpty()) ctx.append("触发规则: ").append(ruleName).append(" (").append(ruleDesc).append(")\n");
        ctx.append("告警内容: ").append(record.getAlarmContent());

        AskQuestionDTO req = new AskQuestionDTO();
        req.setQuestion(String.format("设备类型为 %s 的设备出现 %s 告警,应如何排查处理?", deviceType, record.getMetricType()));
        req.setContext(ctx.toString());
        req.setTopK(5);
        return knowledgeService.ask(req);
    }

    private AlarmRecordVO toVO(AlarmRecord record) {
        AlarmRecordVO vo = new AlarmRecordVO();
        BeanUtils.copyProperties(record, vo);
        return vo;
    }

    private void enrich(List<AlarmRecordVO> records) {
        if (records.isEmpty()) return;
        Set<Long> deviceIds = records.stream().map(AlarmRecordVO::getDeviceId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> ruleIds = records.stream().map(AlarmRecordVO::getRuleId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> userIds = records.stream().map(AlarmRecordVO::getHandledBy).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, DeviceAsset> deviceMap = deviceIds.isEmpty() ? Collections.emptyMap()
                : deviceAssetMapper.selectBatchIds(deviceIds).stream().collect(Collectors.toMap(DeviceAsset::getId, d -> d));
        Map<Long, String> ruleMap = ruleIds.isEmpty() ? Collections.emptyMap()
                : ruleIds.stream().collect(Collectors.toMap(rid -> rid, rid -> {
                    AlarmRuleVO r = alarmRuleService.get(rid);
                    return r == null ? "" : r.getRuleName();
                }));
        Map<Long, String> userMap = userIds.isEmpty() ? Collections.emptyMap()
                : sysUserMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(SysUser::getId, SysUser::getRealName));
        for (AlarmRecordVO vo : records) {
            DeviceAsset d = deviceMap.get(vo.getDeviceId());
            if (d != null) {
                vo.setDeviceName(d.getDeviceName());
                vo.setDeviceCode(d.getDeviceCode());
            }
            if (vo.getRuleId() != null) vo.setRuleName(ruleMap.getOrDefault(vo.getRuleId(), ""));
            if (vo.getHandledBy() != null) vo.setHandledByName(userMap.get(vo.getHandledBy()));
        }
    }
}
