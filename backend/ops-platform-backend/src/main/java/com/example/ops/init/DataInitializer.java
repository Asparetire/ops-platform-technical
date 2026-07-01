package com.example.ops.init;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ops.module.user.entity.SysRole;
import com.example.ops.module.user.entity.SysUser;
import com.example.ops.module.user.entity.SysUserRole;
import com.example.ops.module.user.mapper.SysRoleMapper;
import com.example.ops.module.user.mapper.SysUserMapper;
import com.example.ops.module.user.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Order(1)
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final PasswordEncoder passwordEncoder;

    private static final String[][] DEMO_USERS = {
            {"admin",    "系统管理员", "ADMIN"},
            {"manager",  "运维主管",   "MANAGER"},
            {"engineer", "运维工程师", "ENGINEER"},
            {"viewer",   "只读用户",   "VIEWER"}
    };

    @Override
    @Transactional
    public void run(String... args) {
        Long count = sysUserMapper.selectCount(null);
        if (count != null && count > 0) {
            log.info("用户数据已存在,跳过演示账号初始化");
            return;
        }
        String encoded = passwordEncoder.encode("123456");
        for (String[] u : DEMO_USERS) {
            createDemoUser(u[0], u[1], u[2], encoded);
        }
        log.info("演示账号初始化完成: admin / manager / engineer / viewer,密码 123456");
    }

    private void createDemoUser(String username, String realName, String roleCode, String encodedPwd) {
        SysRole role = sysRoleMapper.selectOne(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, roleCode));
        if (role == null) {
            log.warn("角色 {} 不存在,跳过创建用户 {}", roleCode, username);
            return;
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(encodedPwd);
        user.setRealName(realName);
        user.setStatus(1);
        sysUserMapper.insert(user);

        SysUserRole ur = new SysUserRole();
        ur.setUserId(user.getId());
        ur.setRoleId(role.getId());
        sysUserRoleMapper.insert(ur);
    }
}
