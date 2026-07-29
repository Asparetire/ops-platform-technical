package com.example.ops.module.device.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ops.common.exception.BusinessException;
import com.example.ops.common.page.PageResult;
import com.example.ops.common.result.ResultCode;
import com.example.ops.module.device.dto.DeviceAssetDTO;
import com.example.ops.module.device.dto.DeviceAssetQueryDTO;
import com.example.ops.module.device.entity.DeviceAsset;
import com.example.ops.module.device.mapper.DeviceAssetMapper;
import com.example.ops.module.device.service.DeviceAssetService;
import com.example.ops.module.device.vo.DeviceAssetVO;
import com.example.ops.module.site.entity.DeviceSite;
import com.example.ops.module.site.mapper.DeviceSiteMapper;
import com.example.ops.module.user.entity.SysUser;
import com.example.ops.module.user.mapper.SysUserMapper;
import com.example.ops.common.event.EventTypes;
import com.example.ops.module.event.service.OutboxEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DeviceAssetServiceImpl implements DeviceAssetService {

    private final DeviceAssetMapper deviceAssetMapper;
    private final DeviceSiteMapper deviceSiteMapper;
    private final SysUserMapper sysUserMapper;
    private final OutboxEventService outboxEventService;

    @Override
    public PageResult<DeviceAssetVO> page(DeviceAssetQueryDTO query) {
        LambdaQueryWrapper<DeviceAsset> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.and(w -> w.like(DeviceAsset::getDeviceCode, query.getKeyword())
                    .or().like(DeviceAsset::getDeviceName, query.getKeyword()));
        }
        if (StringUtils.hasText(query.getDeviceType())) {
            wrapper.eq(DeviceAsset::getDeviceType, query.getDeviceType());
        }
        if (query.getSiteId() != null) {
            wrapper.eq(DeviceAsset::getSiteId, query.getSiteId());
        }
        if (StringUtils.hasText(query.getStatus())) {
            wrapper.eq(DeviceAsset::getStatus, query.getStatus());
        }
        wrapper.orderByDesc(DeviceAsset::getCreatedAt);

        Page<DeviceAsset> page = new Page<>(query.getPage(), query.getSize());
        Page<DeviceAsset> result = deviceAssetMapper.selectPage(page, wrapper);
        List<DeviceAssetVO> records = result.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        enrichWithSiteAndUser(records);
        return new PageResult<>(records, result.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public List<DeviceAssetVO> listAll() {
        List<DeviceAsset> devices = deviceAssetMapper.selectList(
                new LambdaQueryWrapper<DeviceAsset>().orderByDesc(DeviceAsset::getCreatedAt));
        List<DeviceAssetVO> list = devices.stream().map(this::toVO).collect(Collectors.toList());
        enrichWithSiteAndUser(list);
        return list;
    }

    @Override
    public DeviceAssetVO get(Long id) {
        DeviceAsset device = deviceAssetMapper.selectById(id);
        if (device == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "设备不存在");
        }
        DeviceAssetVO vo = toVO(device);
        enrichWithSiteAndUser(Collections.singletonList(vo));
        return vo;
    }

    @Override
    @Transactional
    public DeviceAssetVO create(DeviceAssetDTO dto) {
        if (existsByCode(dto.getDeviceCode(), null)) {
            throw new BusinessException(ResultCode.CONFLICT, "设备编号已存在");
        }
        DeviceAsset device = new DeviceAsset();
        BeanUtils.copyProperties(dto, device);
        if (!StringUtils.hasText(device.getStatus())) device.setStatus("NORMAL");
        deviceAssetMapper.insert(device);
        appendDeviceEvent(device, "CREATED");
        return get(device.getId());
    }

    @Override
    @Transactional
    public DeviceAssetVO update(Long id, DeviceAssetDTO dto) {
        DeviceAsset device = deviceAssetMapper.selectById(id);
        if (device == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "设备不存在");
        }
        if (!device.getDeviceCode().equals(dto.getDeviceCode()) && existsByCode(dto.getDeviceCode(), id)) {
            throw new BusinessException(ResultCode.CONFLICT, "设备编号已存在");
        }
        BeanUtils.copyProperties(dto, device);
        deviceAssetMapper.updateById(device);
        appendDeviceEvent(device, "UPDATED");
        return get(id);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        DeviceAsset device = deviceAssetMapper.selectById(id);
        if (device == null) throw new BusinessException(ResultCode.NOT_FOUND, "设备不存在");
        deviceAssetMapper.deleteById(id);
        appendDeviceEvent(device, "DELETED");
    }

    @Override
    @Transactional
    public void updateStatus(Long id, String status) {
        DeviceAsset device = deviceAssetMapper.selectById(id);
        if (device == null) throw new BusinessException(ResultCode.NOT_FOUND, "设备不存在");
        device.setStatus(status);
        deviceAssetMapper.updateById(device);
        appendDeviceEvent(device, "STATUS_CHANGED");
    }

    @Override
    public List<Map<String, Object>> statusStats() {
        return deviceAssetMapper.countByStatus();
    }

    @Override
    public List<Map<String, Object>> typeStats() {
        return deviceAssetMapper.countByType();
    }

    private boolean existsByCode(String code, Long excludeId) {
        LambdaQueryWrapper<DeviceAsset> w = new LambdaQueryWrapper<DeviceAsset>().eq(DeviceAsset::getDeviceCode, code);
        if (excludeId != null) w.ne(DeviceAsset::getId, excludeId);
        return deviceAssetMapper.selectCount(w) > 0;
    }

    private void appendDeviceEvent(DeviceAsset device, String operation) {
        outboxEventService.append(EventTypes.DEVICE_CHANGED, "DeviceAsset", device.getId(), Map.of(
                "deviceCode", device.getDeviceCode(),
                "status", device.getStatus(),
                "operation", operation));
    }

    private DeviceAssetVO toVO(DeviceAsset device) {
        DeviceAssetVO vo = new DeviceAssetVO();
        BeanUtils.copyProperties(device, vo);
        return vo;
    }

    private void enrichWithSiteAndUser(List<DeviceAssetVO> records) {
        if (records.isEmpty()) return;
        Set<Long> siteIds = records.stream().map(DeviceAssetVO::getSiteId).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Set<Long> userIds = records.stream().map(DeviceAssetVO::getResponsibleUserId).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> siteMap = siteIds.isEmpty() ? Collections.emptyMap()
                : deviceSiteMapper.selectBatchIds(siteIds).stream().collect(Collectors.toMap(DeviceSite::getId, DeviceSite::getSiteName));
        Map<Long, String> userMap = userIds.isEmpty() ? Collections.emptyMap()
                : sysUserMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(SysUser::getId, SysUser::getRealName));
        for (DeviceAssetVO vo : records) {
            if (vo.getSiteId() != null) vo.setSiteName(siteMap.get(vo.getSiteId()));
            if (vo.getResponsibleUserId() != null) vo.setResponsibleUserName(userMap.get(vo.getResponsibleUserId()));
        }
    }
}
