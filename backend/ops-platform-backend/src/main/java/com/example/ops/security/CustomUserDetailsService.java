package com.example.ops.security;

import com.example.ops.module.user.entity.SysRole;
import com.example.ops.module.user.entity.SysUser;
import com.example.ops.module.user.mapper.SysPermissionMapper;
import com.example.ops.module.user.mapper.SysRoleMapper;
import com.example.ops.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysPermissionMapper sysPermissionMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = sysUserMapper.selectByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new UsernameNotFoundException("账号已停用");
        }
        List<SysRole> roles = sysRoleMapper.selectRolesByUserId(user.getId());
        List<String> roleCodes = roles.stream().map(SysRole::getRoleCode).collect(Collectors.toList());

        List<String> permissions;
        if (roleCodes.contains("ADMIN")) {
            permissions = sysPermissionMapper.selectAllCodes();
        } else {
            permissions = sysPermissionMapper.selectPermissionCodesByUserId(user.getId());
        }
        if (permissions == null) permissions = new ArrayList<>();

        return new LoginUser(user.getId(), user.getUsername(), user.getPassword(), user.getStatus(),
                roleCodes, permissions);
    }
}
