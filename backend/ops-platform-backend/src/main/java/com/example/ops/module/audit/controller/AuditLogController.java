package com.example.ops.module.audit.controller;

import com.example.ops.common.page.PageResult;
import com.example.ops.common.result.Result;
import com.example.ops.module.audit.dto.SysOperationLogQueryDTO;
import com.example.ops.module.audit.service.SysOperationLogService;
import com.example.ops.module.audit.vo.SysOperationLogVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "操作审计")
@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final SysOperationLogService sysOperationLogService;

    @Operation(summary = "操作日志分页")
    @GetMapping
    @PreAuthorize("hasAuthority('audit:view')")
    public Result<PageResult<SysOperationLogVO>> page(SysOperationLogQueryDTO query) {
        return Result.success(sysOperationLogService.page(query));
    }
}
