package com.example.ops.security;

import com.example.ops.common.exception.BusinessException;
import com.example.ops.common.result.ResultCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {}

    public static LoginUser current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof LoginUser)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return (LoginUser) auth.getPrincipal();
    }

    public static Long currentUserId() {
        return current().getId();
    }

    public static String currentUsername() {
        return current().getUsername();
    }

    public static boolean hasRole(String roleCode) {
        LoginUser user = current();
        return user.getRoles().contains(roleCode);
    }

    public static boolean hasPermission(String permission) {
        LoginUser user = current();
        return user.getPermissions().contains(permission);
    }
}
