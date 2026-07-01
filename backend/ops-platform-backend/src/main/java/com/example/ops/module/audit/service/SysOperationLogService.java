package com.example.ops.module.audit.service;

import com.example.ops.common.page.PageResult;
import com.example.ops.module.audit.dto.SysOperationLogQueryDTO;
import com.example.ops.module.audit.entity.SysOperationLog;
import com.example.ops.module.audit.vo.SysOperationLogVO;

public interface SysOperationLogService {
    PageResult<SysOperationLogVO> page(SysOperationLogQueryDTO query);
    void save(SysOperationLog log);
}
