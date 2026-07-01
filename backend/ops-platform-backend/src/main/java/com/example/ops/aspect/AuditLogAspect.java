package com.example.ops.aspect;

import com.example.ops.module.audit.entity.SysOperationLog;
import com.example.ops.module.audit.service.SysOperationLogService;
import com.example.ops.security.LoginUser;
import com.example.ops.security.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Arrays;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditLogAspect {

    private final SysOperationLogService sysOperationLogService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${ops.audit.enabled:true}")
    private boolean auditEnabled;

    @Around("@annotation(auditLog)")
    public Object around(ProceedingJoinPoint joinPoint, AuditLog auditLog) throws Throwable {
        if (!auditEnabled) {
            return joinPoint.proceed();
        }
        SysOperationLog log = new SysOperationLog();
        log.setModuleName(auditLog.module());
        log.setActionName(auditLog.action());

        try {
            LoginUser user = SecurityUtils.current();
            log.setOperatorId(user.getId());
            log.setOperatorName(user.getUsername());
        } catch (Exception ignored) {
            // 未登录场景(如登录接口本身)
        }

        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest request = attrs.getRequest();
            log.setRequestMethod(request.getMethod());
            log.setRequestUri(request.getRequestURI());
            log.setIpAddress(resolveIp(request));
        }

        if (auditLog.logParams()) {
            try {
                String params = objectMapper.writeValueAsString(
                        Arrays.stream(joinPoint.getArgs())
                                .filter(a -> !(a instanceof HttpServletRequest))
                                .toList());
                log.setRequestParams(SensitiveDataUtil.mask(params));
            } catch (Exception e) {
                log.setRequestParams("[serialize failed]");
            }
        }

        Object result;
        try {
            result = joinPoint.proceed();
            log.setResultStatus("SUCCESS");
        } catch (Throwable ex) {
            log.setResultStatus("FAIL");
            String msg = ex.getMessage();
            if (msg != null && msg.length() > 500) msg = msg.substring(0, 500);
            log.setErrorMessage(msg);
            sysOperationLogService.save(log);
            throw ex;
        }
        sysOperationLogService.save(log);
        return result;
    }

    private String resolveIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
