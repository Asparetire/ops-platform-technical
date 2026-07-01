package com.example.ops.module.auth.service.impl;

import com.example.ops.common.exception.BusinessException;
import com.example.ops.common.result.ResultCode;
import com.example.ops.module.auth.dto.LoginDTO;
import com.example.ops.module.auth.service.AuthService;
import com.example.ops.module.auth.vo.LoginVO;
import com.example.ops.module.auth.vo.ProfileVO;
import com.example.ops.module.user.entity.SysRole;
import com.example.ops.module.user.entity.SysUser;
import com.example.ops.module.user.mapper.SysRoleMapper;
import com.example.ops.module.user.mapper.SysUserMapper;
import com.example.ops.security.JwtTokenProvider;
import com.example.ops.security.LoginUser;
import com.example.ops.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;

    @Override
    public LoginVO login(LoginDTO dto) {
        SysUser user = sysUserMapper.selectByUsername(dto.getUsername());
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已停用");
        }
        List<SysRole> roles = sysRoleMapper.selectRolesByUserId(user.getId());
        List<String> roleCodes = roles.stream().map(SysRole::getRoleCode).collect(Collectors.toList());
        String token = jwtTokenProvider.generate(user.getId(), user.getUsername());
        log.info("用户登录成功: {}", user.getUsername());
        return LoginVO.builder()
                .token(token)
                .userId(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .roles(roleCodes)
                .build();
    }

    @Override
    public ProfileVO profile() {
        LoginUser lu = SecurityUtils.current();
        SysUser user = sysUserMapper.selectById(lu.getId());
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return ProfileVO.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .roles(lu.getRoles())
                .permissions(lu.getPermissions())
                .build();
    }

    @Override
    public void logout() {
        // JWT 无状态,前端清除 token 即可;如需服务端失效可在此加入 Redis 黑名单
        log.info("用户登出: {}", SecurityUtils.currentUsername());
    }
}
