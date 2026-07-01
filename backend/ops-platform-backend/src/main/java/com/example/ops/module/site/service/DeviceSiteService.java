package com.example.ops.module.site.service;

import com.example.ops.common.page.PageResult;
import com.example.ops.module.site.dto.DeviceSiteDTO;
import com.example.ops.module.site.dto.DeviceSiteQueryDTO;
import com.example.ops.module.site.vo.DeviceSiteVO;

import java.util.List;

public interface DeviceSiteService {
    PageResult<DeviceSiteVO> page(DeviceSiteQueryDTO query);
    List<DeviceSiteVO> listAll();
    DeviceSiteVO get(Long id);
    DeviceSiteVO create(DeviceSiteDTO dto);
    DeviceSiteVO update(Long id, DeviceSiteDTO dto);
    void delete(Long id);
    void toggleStatus(Long id, String status);
}
