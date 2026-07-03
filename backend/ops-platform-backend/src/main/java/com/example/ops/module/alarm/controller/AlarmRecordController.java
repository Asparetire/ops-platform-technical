package com.example.ops.module.alarm.controller;

import com.example.ops.aspect.AuditLog;
import com.example.ops.common.page.PageResult;
import com.example.ops.common.result.Result;
import com.example.ops.module.alarm.dto.AlarmCloseDTO;
import com.example.ops.module.alarm.dto.AlarmRecordQueryDTO;
import com.example.ops.module.alarm.dto.CreateWorkOrderFromAlarmDTO;
import com.example.ops.module.alarm.service.AlarmRecordService;
import com.example.ops.module.alarm.vo.AlarmRecordVO;
import com.example.ops.module.knowledge.vo.AiSuggestionVO;
import com.example.ops.module.workorder.service.WorkOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "告警记录")
@RestController
@RequestMapping("/api/alarm/records")
@RequiredArgsConstructor
public class AlarmRecordController {

    private final AlarmRecordService alarmRecordService;
    private final WorkOrderService workOrderService;

    @Operation(summary = "告警分页")
    @GetMapping
    @PreAuthorize("hasAuthority('alarm:record:list')")
    public Result<PageResult<AlarmRecordVO>> page(AlarmRecordQueryDTO query) {
        return Result.success(alarmRecordService.page(query));
    }

    @Operation(summary = "告警详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('alarm:record:list')")
    public Result<AlarmRecordVO> get(@PathVariable Long id) {
        return Result.success(alarmRecordService.get(id));
    }

    @Operation(summary = "标记告警处理中")
    @PostMapping("/{id}/handle")
    @PreAuthorize("hasAuthority('alarm:record:handle')")
    @AuditLog(module = "告警处理", action = "标记告警处理中")
    public Result<Void> handle(@PathVariable Long id) {
        alarmRecordService.handle(id);
        return Result.success();
    }

    @Operation(summary = "关闭告警")
    @PostMapping("/{id}/close")
    @PreAuthorize("hasAuthority('alarm:record:handle')")
    @AuditLog(module = "告警处理", action = "关闭告警")
    public Result<Void> close(@PathVariable Long id, @Valid @RequestBody AlarmCloseDTO dto) {
        alarmRecordService.close(id, dto);
        return Result.success();
    }

    @Operation(summary = "从告警创建工单")
    @PostMapping("/{id}/create-work-order")
    @PreAuthorize("hasAuthority('workorder:create')")
    @AuditLog(module = "工单管理", action = "从告警创建工单")
    public Result<Long> createWorkOrder(@PathVariable Long id, @Valid @RequestBody CreateWorkOrderFromAlarmDTO dto) {
        return Result.success(workOrderService.createFromAlarm(id, dto));
    }

    @Operation(summary = "AI 故障处理建议")
    @GetMapping("/{id}/ai-suggestion")
    @PreAuthorize("hasAuthority('alarm:record:list')")
    @AuditLog(module = "告警处理", action = "AI 故障处理建议")
    public Result<AiSuggestionVO> aiSuggestion(@PathVariable Long id) {
        return Result.success(alarmRecordService.getAiSuggestion(id));
    }
}
