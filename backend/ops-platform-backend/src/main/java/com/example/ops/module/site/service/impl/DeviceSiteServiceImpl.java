package com.example.ops.module.site.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ops.common.exception.BusinessException;
import com.example.ops.common.page.PageResult;
import com.example.ops.common.result.ResultCode;
import com.example.ops.module.device.mapper.DeviceAssetMapper;
import com.example.ops.module.site.dto.DeviceSiteDTO;
import com.example.ops.module.site.dto.DeviceSiteQueryDTO;
import com.example.ops.module.site.entity.DeviceSite;
import com.example.ops.module.site.mapper.DeviceSiteMapper;
import com.example.ops.module.site.service.DeviceSiteService;
import com.example.ops.module.site.vo.DeviceSiteVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DeviceSiteServiceImpl implements DeviceSiteService {

    private final DeviceSiteMapper deviceSiteMapper;
    private final DeviceAssetMapper deviceAssetMapper;

    @Override
    public PageResult<DeviceSiteVO> page(DeviceSiteQueryDTO query) {
        LambdaQueryWrapper<DeviceSite> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getSiteName())) {
            wrapper.like(DeviceSite::getSiteName, query.getSiteName());
        }
        if (StringUtils.hasText(query.getRegion())) {
            wrapper.eq(DeviceSite::getRegion, query.getRegion());
        }
        if (StringUtils.hasText(query.getStatus())) {
            wrapper.eq(DeviceSite::getStatus, query.getStatus());
        }
        wrapper.orderByDesc(DeviceSite::getCreatedAt);

        Page<DeviceSite> page = new Page<>(query.getPage(), query.getSize());
        Page<DeviceSite> result = deviceSiteMapper.selectPage(page, wrapper);
        List<DeviceSiteVO> records = result.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        return new PageResult<>(records, result.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public List<DeviceSiteVO> listAll() {
        List<DeviceSite> sites = deviceSiteMapper.selectList(
                new LambdaQueryWrapper<DeviceSite>()
                        .eq(DeviceSite::getStatus, "ACTIVE")
                        .orderByAsc(DeviceSite::getSiteName));
        return sites.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public DeviceSiteVO get(Long id) {
        DeviceSite site = deviceSiteMapper.selectById(id);
        if (site == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "站点不存在");
        }
        return toVO(site);
    }

    @Override
    public DeviceSiteVO create(DeviceSiteDTO dto) {
        DeviceSite exists = deviceSiteMapper.selectOne(
                new LambdaQueryWrapper<DeviceSite>().eq(DeviceSite::getSiteCode, dto.getSiteCode()));
        if (exists != null) {
            throw new BusinessException(ResultCode.CONFLICT, "站点编号已存在");
        }
        DeviceSite site = new DeviceSite();
        BeanUtils.copyProperties(dto, site);
        if (!StringUtils.hasText(site.getStatus())) site.setStatus("ACTIVE");
        deviceSiteMapper.insert(site);
        return get(site.getId());
    }

    @Override
    public DeviceSiteVO update(Long id, DeviceSiteDTO dto) {
        DeviceSite site = deviceSiteMapper.selectById(id);
        if (site == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "站点不存在");
        }
        if (!site.getSiteCode().equals(dto.getSiteCode())) {
            DeviceSite dup = deviceSiteMapper.selectOne(
                    new LambdaQueryWrapper<DeviceSite>().eq(DeviceSite::getSiteCode, dto.getSiteCode()));
            if (dup != null) throw new BusinessException(ResultCode.CONFLICT, "站点编号已存在");
        }
        BeanUtils.copyProperties(dto, site);
        deviceSiteMapper.updateById(site);
        return get(id);
    }

    @Override
    public void delete(Long id) {
        DeviceSite site = deviceSiteMapper.selectById(id);
        if (site == null) throw new BusinessException(ResultCode.NOT_FOUND, "站点不存在");
        Long deviceCount = deviceAssetMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.example.ops.module.device.entity.DeviceAsset>()
                        .eq(com.example.ops.module.device.entity.DeviceAsset::getSiteId, id));
        if (deviceCount != null && deviceCount > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "站点下存在设备,无法删除");
        }
        deviceSiteMapper.deleteById(id);
    }

    @Override
    public void toggleStatus(Long id, String status) {
        DeviceSite site = deviceSiteMapper.selectById(id);
        if (site == null) throw new BusinessException(ResultCode.NOT_FOUND, "站点不存在");
        site.setStatus(status);
        deviceSiteMapper.updateById(site);
    }

    private DeviceSiteVO toVO(DeviceSite site) {
        DeviceSiteVO vo = new DeviceSiteVO();
        BeanUtils.copyProperties(site, vo);
        Long count = deviceAssetMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.example.ops.module.device.entity.DeviceAsset>()
                        .eq(com.example.ops.module.device.entity.DeviceAsset::getSiteId, site.getId()));
        vo.setDeviceCount(count == null ? 0L : count);
        return vo;
    }
}
