package com.example.ops.module.workorder.controller;

import com.example.ops.aspect.AuditLog;
import com.example.ops.common.page.PageResult;
import com.example.ops.common.result.Result;
import com.example.ops.module.workorder.dto.AssignDTO;
import com.example.ops.module.workorder.dto.ReviewDTO;
import com.example.ops.module.workorder.dto.SubmitResultDTO;
import com.example.ops.module.workorder.dto.WorkOrderCreateDTO;
import com.example.ops.module.workorder.dto.WorkOrderQueryDTO;
import com.example.ops.module.workorder.service.WorkOrderService;
import com.example.ops.module.workorder.vo.WorkOrderLogVO;
import com.example.ops.module.workorder.vo.WorkOrderVO;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "工单管理")
@RestController
@RequestMapping("/api/work-orders")
@RequiredArgsConstructor
public class WorkOrderController {

    private final WorkOrderService workOrderService;

    @Operation(summary = "工单分页")
    @GetMapping
    @PreAuthorize("hasAuthority('workorder:list')")
    public Result<PageResult<WorkOrderVO>> page(WorkOrderQueryDTO query) {
        return Result.success(workOrderService.page(query));
    }

    @Operation(summary = "工单详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('workorder:list')")
    public Result<WorkOrderVO> get(@PathVariable Long id) {
        return Result.success(workOrderService.get(id));
    }

    @Operation(summary = "创建工单")
    @PostMapping
    @PreAuthorize("hasAuthority('workorder:create')")
    @AuditLog(module = "工单管理", action = "创建工单")
    public Result<Long> create(@Valid @RequestBody WorkOrderCreateDTO dto) {
        return Result.success(workOrderService.create(dto));
    }

    @Operation(summary = "派单")
    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAuthority('workorder:assign')")
    @AuditLog(module = "工单管理", action = "派单")
    public Result<Void> assign(@PathVariable Long id, @Valid @RequestBody AssignDTO dto) {
        workOrderService.assign(id, dto);
        return Result.success();
    }

    @Operation(summary = "提交处理结果")
    @PostMapping("/{id}/submit-result")
    @PreAuthorize("hasAuthority('workorder:process')")
    @AuditLog(module = "工单管理", action = "提交处理结果")
    public Result<Void> submitResult(@PathVariable Long id, @Valid @RequestBody SubmitResultDTO dto) {
        workOrderService.submitResult(id, dto);
        return Result.success();
    }

    @Operation(summary = "审核工单")
    @PostMapping("/{id}/review")
    @PreAuthorize("hasAuthority('workorder:audit')")
    @AuditLog(module = "工单管理", action = "审核工单")
    public Result<Void> review(@PathVariable Long id, @Valid @RequestBody ReviewDTO dto) {
        workOrderService.review(id, dto);
        return Result.success();
    }

    @Operation(summary = "取消工单")
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('workorder:assign')")
    @AuditLog(module = "工单管理", action = "取消工单")
    public Result<Void> cancel(@PathVariable Long id, @RequestParam(required = false) String remark) {
        workOrderService.cancel(id, remark);
        return Result.success();
    }

    @Operation(summary = "工单流转日志")
    @GetMapping("/{id}/logs")
    @PreAuthorize("hasAuthority('workorder:list')")
    public Result<List<WorkOrderLogVO>> logs(@PathVariable Long id) {
        return Result.success(workOrderService.logs(id));
    }
}
