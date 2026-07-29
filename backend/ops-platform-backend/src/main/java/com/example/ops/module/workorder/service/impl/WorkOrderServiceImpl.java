package com.example.ops.module.workorder.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ops.common.constants.CommonConstants;
import com.example.ops.common.exception.BusinessException;
import com.example.ops.common.page.PageResult;
import com.example.ops.common.result.ResultCode;
import com.example.ops.module.alarm.dto.AlarmCloseDTO;
import com.example.ops.module.alarm.dto.CreateWorkOrderFromAlarmDTO;
import com.example.ops.module.alarm.entity.AlarmRecord;
import com.example.ops.module.alarm.enums.AlarmStatusEnum;
import com.example.ops.module.alarm.mapper.AlarmRecordMapper;
import com.example.ops.module.alarm.service.AlarmRecordService;
import com.example.ops.module.device.entity.DeviceAsset;
import com.example.ops.module.device.mapper.DeviceAssetMapper;
import com.example.ops.module.user.entity.SysUser;
import com.example.ops.module.user.mapper.SysUserMapper;
import com.example.ops.module.workorder.dto.AssignDTO;
import com.example.ops.module.workorder.dto.ReviewDTO;
import com.example.ops.module.workorder.dto.SubmitResultDTO;
import com.example.ops.module.workorder.dto.WorkOrderCreateDTO;
import com.example.ops.module.workorder.dto.WorkOrderQueryDTO;
import com.example.ops.module.workorder.entity.WorkOrder;
import com.example.ops.module.workorder.entity.WorkOrderLog;
import com.example.ops.module.workorder.enums.WorkOrderPriorityEnum;
import com.example.ops.module.workorder.enums.WorkOrderStatusEnum;
import com.example.ops.module.workorder.mapper.WorkOrderLogMapper;
import com.example.ops.module.workorder.mapper.WorkOrderMapper;
import com.example.ops.module.workorder.service.WorkOrderService;
import com.example.ops.module.workorder.vo.WorkOrderLogVO;
import com.example.ops.module.workorder.vo.WorkOrderVO;
import com.example.ops.common.util.BusinessNoGenerator;
import com.example.ops.common.event.EventTypes;
import com.example.ops.common.redis.RedisLockService;
import com.example.ops.module.event.service.OutboxEventService;
import com.example.ops.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkOrderServiceImpl implements WorkOrderService {

    private final WorkOrderMapper workOrderMapper;
    private final WorkOrderLogMapper workOrderLogMapper;
    private final AlarmRecordMapper alarmRecordMapper;
    private final AlarmRecordService alarmRecordService;
    private final DeviceAssetMapper deviceAssetMapper;
    private final SysUserMapper sysUserMapper;
    private final RedisLockService redisLockService;
    private final OutboxEventService outboxEventService;

    @Override
    public PageResult<WorkOrderVO> page(WorkOrderQueryDTO query) {
        LambdaQueryWrapper<WorkOrder> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.and(w -> w.like(WorkOrder::getOrderNo, query.getKeyword())
                    .or().like(WorkOrder::getTitle, query.getKeyword()));
        }
        if (StringUtils.hasText(query.getStatus())) wrapper.eq(WorkOrder::getStatus, query.getStatus());
        if (StringUtils.hasText(query.getPriority())) wrapper.eq(WorkOrder::getPriority, query.getPriority());
        if (query.getAssigneeId() != null) wrapper.eq(WorkOrder::getAssigneeId, query.getAssigneeId());
        if (query.getDeviceId() != null) wrapper.eq(WorkOrder::getDeviceId, query.getDeviceId());
        if (query.getAlarmId() != null) wrapper.eq(WorkOrder::getAlarmId, query.getAlarmId());
        if (Boolean.TRUE.equals(query.getMine())) wrapper.eq(WorkOrder::getAssigneeId, SecurityUtils.currentUserId());
        wrapper.orderByDesc(WorkOrder::getCreatedAt);

        Page<WorkOrder> page = new Page<>(query.getPage(), query.getSize());
        Page<WorkOrder> result = workOrderMapper.selectPage(page, wrapper);
        List<WorkOrderVO> records = result.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        enrich(records);
        return new PageResult<>(records, result.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public WorkOrderVO get(Long id) {
        WorkOrder wo = workOrderMapper.selectById(id);
        if (wo == null) throw new BusinessException(ResultCode.NOT_FOUND, "工单不存在");
        WorkOrderVO vo = toVO(wo);
        enrich(Collections.singletonList(vo));
        return vo;
    }

    @Override
    @Transactional
    public Long create(WorkOrderCreateDTO dto) {
        WorkOrder wo = new WorkOrder();
        wo.setOrderNo(genOrderNo());
        wo.setDeviceId(dto.getDeviceId());
        wo.setAlarmId(dto.getAlarmId());
        wo.setTitle(dto.getTitle());
        wo.setDescription(dto.getDescription());
        wo.setPriority(StringUtils.hasText(dto.getPriority()) ? dto.getPriority() : WorkOrderPriorityEnum.MEDIUM);
        wo.setStatus(WorkOrderStatusEnum.PENDING_ASSIGN.name());
        wo.setCreatorId(SecurityUtils.currentUserId());
        workOrderMapper.insert(wo);
        writeLog(wo.getId(), null, WorkOrderStatusEnum.PENDING_ASSIGN.name(), "创建工单", null);
        appendWorkOrderEvent(EventTypes.WORK_ORDER_CREATED, wo, null);
        return wo.getId();
    }

    @Override
    @Transactional
    public Long createFromAlarm(Long alarmId, CreateWorkOrderFromAlarmDTO dto) {
        RedisLockService.LockToken lock = redisLockService.tryLock(
                "ops:lock:alarm-work-order:" + alarmId, Duration.ofSeconds(15));
        if (lock == null) {
            throw new BusinessException(ResultCode.CONFLICT, "该告警正在创建工单,请勿重复提交");
        }
        try {
            AlarmRecord alarm = alarmRecordMapper.selectById(alarmId);
            if (alarm == null) throw new BusinessException(ResultCode.NOT_FOUND, "告警不存在");
            if (AlarmStatusEnum.CLOSED.equals(alarm.getStatus())) {
                throw new BusinessException(ResultCode.CONFLICT, "已关闭告警不能创建工单");
            }
            Long active = workOrderMapper.countActiveByAlarm(alarmId);
            if (active != null && active > 0) {
                throw new BusinessException(ResultCode.CONFLICT, "该告警已存在未关闭工单");
            }
            WorkOrder wo = new WorkOrder();
            wo.setOrderNo(genOrderNo());
            wo.setAlarmId(alarmId);
            wo.setDeviceId(alarm.getDeviceId());
            wo.setTitle(dto.getTitle());
            wo.setDescription(dto.getDescription());
            wo.setPriority(StringUtils.hasText(dto.getPriority()) ? dto.getPriority() : WorkOrderPriorityEnum.MEDIUM);
            wo.setStatus(WorkOrderStatusEnum.PENDING_ASSIGN.name());
            wo.setCreatorId(SecurityUtils.currentUserId());
            try {
                workOrderMapper.insert(wo);
            } catch (DataIntegrityViolationException duplicate) {
                throw new BusinessException(ResultCode.CONFLICT, "该告警已存在未关闭工单");
            }
            if (AlarmStatusEnum.UNHANDLED.equals(alarm.getStatus())) {
                alarm.setStatus(AlarmStatusEnum.PROCESSING);
                alarm.setHandledBy(SecurityUtils.currentUserId());
                alarm.setHandledAt(LocalDateTime.now());
                alarmRecordMapper.updateById(alarm);
                outboxEventService.append(EventTypes.ALARM_STATUS_CHANGED, "AlarmRecord", alarm.getId(), Map.of(
                        "alarmNo", alarm.getAlarmNo(), "deviceId", alarm.getDeviceId(), "status", alarm.getStatus()));
            }
            writeLog(wo.getId(), null, WorkOrderStatusEnum.PENDING_ASSIGN.name(), "创建工单",
                    "从告警 " + alarm.getAlarmNo() + " 创建");
            appendWorkOrderEvent(EventTypes.WORK_ORDER_CREATED, wo, null);
            return wo.getId();
        } finally {
            redisLockService.unlock(lock);
        }
    }

    @Override
    @Transactional
    public void assign(Long id, AssignDTO dto) {
        WorkOrder wo = getOrThrow(id);
        String from = wo.getStatus();
        transit(wo, WorkOrderStatusEnum.PROCESSING);
        wo.setAssigneeId(dto.getAssigneeId());
        workOrderMapper.updateById(wo);
        writeLog(id, from, WorkOrderStatusEnum.PROCESSING.name(), "派单", dto.getRemark());
        appendWorkOrderEvent(EventTypes.WORK_ORDER_STATUS_CHANGED, wo, from);
    }

    @Override
    @Transactional
    public void submitResult(Long id, SubmitResultDTO dto) {
        WorkOrder wo = getOrThrow(id);
        Long current = SecurityUtils.currentUserId();
        if (wo.getAssigneeId() == null || !wo.getAssigneeId().equals(current)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能提交本人负责的工单");
        }
        String from = wo.getStatus();
        transit(wo, WorkOrderStatusEnum.PENDING_REVIEW);
        wo.setProcessResult(dto.getProcessResult());
        workOrderMapper.updateById(wo);
        writeLog(id, from, WorkOrderStatusEnum.PENDING_REVIEW.name(), "提交处理结果", null);
        appendWorkOrderEvent(EventTypes.WORK_ORDER_STATUS_CHANGED, wo, from);
    }

    @Override
    @Transactional
    public void review(Long id, ReviewDTO dto) {
        WorkOrder wo = getOrThrow(id);
        String from = wo.getStatus();
        WorkOrderStatusEnum target = Boolean.TRUE.equals(dto.getApproved())
                ? WorkOrderStatusEnum.CLOSED : WorkOrderStatusEnum.PROCESSING;
        transit(wo, target);
        wo.setReviewUserId(SecurityUtils.currentUserId());
        if (target == WorkOrderStatusEnum.CLOSED) {
            wo.setFinishedAt(LocalDateTime.now());
        }
        workOrderMapper.updateById(wo);
        // 审核通过自动关闭关联告警,触发设备状态恢复闭环
        if (target == WorkOrderStatusEnum.CLOSED && wo.getAlarmId() != null) {
            closeLinkedAlarm(wo.getAlarmId(), wo.getOrderNo());
        }
        writeLog(id, from, target.name(),
                target == WorkOrderStatusEnum.CLOSED ? "审核通过" : "审核驳回", dto.getRemark());
        appendWorkOrderEvent(EventTypes.WORK_ORDER_STATUS_CHANGED, wo, from);
    }

    private void closeLinkedAlarm(Long alarmId, String orderNo) {
        AlarmRecord alarm = alarmRecordMapper.selectById(alarmId);
        if (alarm == null || AlarmStatusEnum.CLOSED.equals(alarm.getStatus())) return;
        AlarmCloseDTO closeDto = new AlarmCloseDTO();
        closeDto.setCloseReason("工单 " + orderNo + " 审核通过自动关闭");
        alarmRecordService.close(alarmId, closeDto);
    }

    @Override
    @Transactional
    public void cancel(Long id, String remark) {
        WorkOrder wo = getOrThrow(id);
        String from = wo.getStatus();
        transit(wo, WorkOrderStatusEnum.CANCELLED);
        workOrderMapper.updateById(wo);
        writeLog(id, from, WorkOrderStatusEnum.CANCELLED.name(), "取消工单", remark);
        appendWorkOrderEvent(EventTypes.WORK_ORDER_STATUS_CHANGED, wo, from);
    }

    @Override
    public List<WorkOrderLogVO> logs(Long id) {
        List<WorkOrderLog> logs = workOrderLogMapper.selectList(
                new LambdaQueryWrapper<WorkOrderLog>()
                        .eq(WorkOrderLog::getWorkOrderId, id)
                        .orderByAsc(WorkOrderLog::getCreatedAt));
        Set<Long> userIds = logs.stream().map(WorkOrderLog::getOperatorId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> userMap = userIds.isEmpty() ? Collections.emptyMap()
                : sysUserMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(SysUser::getId, SysUser::getRealName));
        return logs.stream().map(l -> {
            WorkOrderLogVO vo = new WorkOrderLogVO();
            BeanUtils.copyProperties(l, vo);
            vo.setOperatorName(userMap.get(l.getOperatorId()));
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> statusStats() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (WorkOrderStatusEnum s : WorkOrderStatusEnum.values()) {
            Long cnt = workOrderMapper.selectCount(new LambdaQueryWrapper<WorkOrder>().eq(WorkOrder::getStatus, s.name()));
            Map<String, Object> m = new HashMap<>();
            m.put("status", s.name());
            m.put("cnt", cnt == null ? 0 : cnt);
            result.add(m);
        }
        return result;
    }

    @Override
    public Long countPending() {
        return workOrderMapper.selectCount(new LambdaQueryWrapper<WorkOrder>()
                .in(WorkOrder::getStatus, WorkOrderStatusEnum.PENDING_ASSIGN.name(),
                        WorkOrderStatusEnum.PROCESSING.name(),
                        WorkOrderStatusEnum.PENDING_REVIEW.name()));
    }

    @Override
    public Long countFinishedToday() {
        return workOrderMapper.selectCount(new LambdaQueryWrapper<WorkOrder>()
                .eq(WorkOrder::getStatus, WorkOrderStatusEnum.CLOSED.name())
                .ge(WorkOrder::getFinishedAt, LocalDateTime.now().toLocalDate().atStartOfDay()));
    }

    private WorkOrder getOrThrow(Long id) {
        WorkOrder wo = workOrderMapper.selectById(id);
        if (wo == null) throw new BusinessException(ResultCode.NOT_FOUND, "工单不存在");
        return wo;
    }

    private void transit(WorkOrder wo, WorkOrderStatusEnum target) {
        WorkOrderStatusEnum from = WorkOrderStatusEnum.valueOf(wo.getStatus());
        if (!from.canTransitTo(target)) {
            throw new BusinessException(ResultCode.CONFLICT,
                    String.format("非法状态流转: %s -> %s", from.name(), target.name()));
        }
        wo.setStatus(target.name());
    }

    private void writeLog(Long workOrderId, String from, String to, String operation, String remark) {
        WorkOrderLog logEntry = new WorkOrderLog();
        logEntry.setWorkOrderId(workOrderId);
        logEntry.setOperatorId(SecurityUtils.currentUserId());
        logEntry.setFromStatus(from);
        logEntry.setToStatus(to);
        logEntry.setOperation(operation);
        logEntry.setRemark(remark);
        workOrderLogMapper.insert(logEntry);
    }

    private String genOrderNo() {
        return BusinessNoGenerator.generate(CommonConstants.WORK_ORDER_NO_PREFIX);
    }

    private void appendWorkOrderEvent(String eventType, WorkOrder wo, String fromStatus) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("orderNo", wo.getOrderNo());
        payload.put("deviceId", wo.getDeviceId());
        payload.put("alarmId", wo.getAlarmId());
        payload.put("fromStatus", fromStatus);
        payload.put("status", wo.getStatus());
        outboxEventService.append(eventType, "WorkOrder", wo.getId(), payload);
    }

    private WorkOrderVO toVO(WorkOrder wo) {
        WorkOrderVO vo = new WorkOrderVO();
        BeanUtils.copyProperties(wo, vo);
        return vo;
    }

    private void enrich(List<WorkOrderVO> records) {
        if (records.isEmpty()) return;
        Set<Long> deviceIds = records.stream().map(WorkOrderVO::getDeviceId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> alarmIds = records.stream().map(WorkOrderVO::getAlarmId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> userIds = new HashSet<>();
        records.forEach(vo -> {
            if (vo.getCreatorId() != null) userIds.add(vo.getCreatorId());
            if (vo.getAssigneeId() != null) userIds.add(vo.getAssigneeId());
            if (vo.getReviewUserId() != null) userIds.add(vo.getReviewUserId());
        });
        Map<Long, DeviceAsset> deviceMap = deviceIds.isEmpty() ? Collections.emptyMap()
                : deviceAssetMapper.selectBatchIds(deviceIds).stream().collect(Collectors.toMap(DeviceAsset::getId, d -> d));
        Map<Long, String> alarmMap = alarmIds.isEmpty() ? Collections.emptyMap()
                : alarmRecordMapper.selectBatchIds(alarmIds).stream().collect(Collectors.toMap(AlarmRecord::getId, AlarmRecord::getAlarmNo));
        Map<Long, String> userMap = userIds.isEmpty() ? Collections.emptyMap()
                : sysUserMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(SysUser::getId, SysUser::getRealName));
        for (WorkOrderVO vo : records) {
            DeviceAsset d = deviceMap.get(vo.getDeviceId());
            if (d != null) {
                vo.setDeviceName(d.getDeviceName());
                vo.setDeviceCode(d.getDeviceCode());
            }
            if (vo.getAlarmId() != null) vo.setAlarmNo(alarmMap.get(vo.getAlarmId()));
            if (vo.getCreatorId() != null) vo.setCreatorName(userMap.get(vo.getCreatorId()));
            if (vo.getAssigneeId() != null) vo.setAssigneeName(userMap.get(vo.getAssigneeId()));
            if (vo.getReviewUserId() != null) vo.setReviewUserName(userMap.get(vo.getReviewUserId()));
        }
    }
}
