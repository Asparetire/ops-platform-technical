package com.example.ops.module.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ops.common.exception.BusinessException;
import com.example.ops.common.page.PageResult;
import com.example.ops.common.result.ResultCode;
import com.example.ops.module.user.dto.SysUserDTO;
import com.example.ops.module.user.dto.SysUserQueryDTO;
import com.example.ops.module.user.entity.SysRole;
import com.example.ops.module.user.entity.SysUser;
import com.example.ops.module.user.entity.SysUserRole;
import com.example.ops.module.user.mapper.SysRoleMapper;
import com.example.ops.module.user.mapper.SysUserMapper;
import com.example.ops.module.user.mapper.SysUserRoleMapper;
import com.example.ops.module.user.service.SysUserService;
import com.example.ops.module.user.vo.SysRoleVO;
import com.example.ops.module.user.vo.SysUserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysUserServiceImpl implements SysUserService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public PageResult<SysUserVO> page(SysUserQueryDTO query) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getUsername())) {
            wrapper.like(SysUser::getUsername, query.getUsername());
        }
        if (StringUtils.hasText(query.getRealName())) {
            wrapper.like(SysUser::getRealName, query.getRealName());
        }
        if (query.getStatus() != null) {
            wrapper.eq(SysUser::getStatus, query.getStatus());
        }
        if (StringUtils.hasText(query.getRoleCode())) {
            List<Long> userIds = sysRoleMapper.selectUserIdsByRoleCode(query.getRoleCode());
            if (CollectionUtils.isEmpty(userIds)) {
                return new PageResult<>(Collections.emptyList(), 0L, query.getPage(), query.getSize());
            }
            wrapper.in(SysUser::getId, userIds);
        }
        wrapper.orderByDesc(SysUser::getCreatedAt);

        Page<SysUser> page = new Page<>(query.getPage(), query.getSize());
        Page<SysUser> result = sysUserMapper.selectPage(page, wrapper);
        List<SysUserVO> records = result.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        return new PageResult<>(records, result.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public SysUserVO get(Long id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return toVO(user);
    }

    @Override
    @Transactional
    public SysUserVO create(SysUserDTO dto) {
        if (sysUserMapper.selectByUsername(dto.getUsername()) != null) {
            throw new BusinessException(ResultCode.CONFLICT, "用户名已存在");
        }
        SysUser user = new SysUser();
        BeanUtils.copyProperties(dto, user);
        String pwd = StringUtils.hasText(dto.getPassword()) ? dto.getPassword() : "123456";
        user.setPassword(passwordEncoder.encode(pwd));
        user.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        sysUserMapper.insert(user);
        replaceRoles(user.getId(), dto.getRoleIds());
        return get(user.getId());
    }

    @Override
    @Transactional
    public SysUserVO update(Long id, SysUserDTO dto) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        if (StringUtils.hasText(dto.getRealName())) user.setRealName(dto.getRealName());
        if (StringUtils.hasText(dto.getPhone())) user.setPhone(dto.getPhone());
        if (StringUtils.hasText(dto.getEmail())) user.setEmail(dto.getEmail());
        if (dto.getStatus() != null) user.setStatus(dto.getStatus());
        if (StringUtils.hasText(dto.getPassword())) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }
        sysUserMapper.updateById(user);
        if (dto.getRoleIds() != null) {
            replaceRoles(id, dto.getRoleIds());
        }
        return get(id);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        sysUserMapper.deleteById(id);
        sysUserRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
    }

    @Override
    public void toggleStatus(Long id, Integer status) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        user.setStatus(status);
        sysUserMapper.updateById(user);
    }

    @Override
    public void resetPassword(Long id, String newPassword) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        String pwd = StringUtils.hasText(newPassword) ? newPassword : "123456";
        user.setPassword(passwordEncoder.encode(pwd));
        sysUserMapper.updateById(user);
    }

    private void replaceRoles(Long userId, List<Long> roleIds) {
        sysUserRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        if (!CollectionUtils.isEmpty(roleIds)) {
            for (Long roleId : roleIds) {
                SysUserRole ur = new SysUserRole();
                ur.setUserId(userId);
                ur.setRoleId(roleId);
                sysUserRoleMapper.insert(ur);
            }
        }
    }

    private SysUserVO toVO(SysUser user) {
        SysUserVO vo = new SysUserVO();
        BeanUtils.copyProperties(user, vo);
        List<SysRole> roles = sysRoleMapper.selectRolesByUserId(user.getId());
        vo.setRoles(roles.stream().map(r -> {
            SysRoleVO rv = new SysRoleVO();
            BeanUtils.copyProperties(r, rv);
            return rv;
        }).collect(Collectors.toList()));
        return vo;
    }
}
