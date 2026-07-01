package com.example.ops.module.audit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ops.common.page.PageResult;
import com.example.ops.module.audit.dto.SysOperationLogQueryDTO;
import com.example.ops.module.audit.entity.SysOperationLog;
import com.example.ops.module.audit.mapper.SysOperationLogMapper;
import com.example.ops.module.audit.service.SysOperationLogService;
import com.example.ops.module.audit.vo.SysOperationLogVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysOperationLogServiceImpl implements SysOperationLogService {

    private final SysOperationLogMapper sysOperationLogMapper;

    @Override
    public PageResult<SysOperationLogVO> page(SysOperationLogQueryDTO query) {
        LambdaQueryWrapper<SysOperationLog> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getOperatorName())) {
            wrapper.like(SysOperationLog::getOperatorName, query.getOperatorName());
        }
        if (StringUtils.hasText(query.getModuleName())) {
            wrapper.eq(SysOperationLog::getModuleName, query.getModuleName());
        }
        if (StringUtils.hasText(query.getResultStatus())) {
            wrapper.eq(SysOperationLog::getResultStatus, query.getResultStatus());
        }
        if (query.getStartTime() != null) wrapper.ge(SysOperationLog::getCreatedAt, query.getStartTime());
        if (query.getEndTime() != null) wrapper.le(SysOperationLog::getCreatedAt, query.getEndTime());
        wrapper.orderByDesc(SysOperationLog::getCreatedAt);

        Page<SysOperationLog> page = new Page<>(query.getPage(), query.getSize());
        Page<SysOperationLog> result = sysOperationLogMapper.selectPage(page, wrapper);
        List<SysOperationLogVO> records = result.getRecords().stream().map(l -> {
            SysOperationLogVO vo = new SysOperationLogVO();
            BeanUtils.copyProperties(l, vo);
            return vo;
        }).collect(Collectors.toList());
        return new PageResult<>(records, result.getTotal(), query.getPage(), query.getSize());
    }

    @Async
    @Override
    public void save(SysOperationLog log) {
        try {
            sysOperationLogMapper.insert(log);
        } catch (Exception ignored) {
        }
    }
}
