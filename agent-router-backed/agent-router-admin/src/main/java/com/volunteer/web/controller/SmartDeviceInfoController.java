package com.volunteer.web.controller;

import com.volunteer.common.core.domain.R;
import com.volunteer.web.domain.entity.SmartDeviceInfoEntity;
import com.volunteer.web.service.SmartDeviceInfoService;
import com.volunteer.web.util.PageParams;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;

/**
 * 设备基础信息表
 *
 * @author zhongzheng
 * @since 2026-04-13 10:52:08
 */
@RestController
@RequestMapping("/api/smartDeviceInfo")
public class SmartDeviceInfoController {

    @Autowired
    private SmartDeviceInfoService smartDeviceInfoService;

    /**
     * 分页查询
     *
     * @param params
     * @return
     */
    @PostMapping("/findPage")
    public R<Page<SmartDeviceInfoEntity>> findPage(@RequestBody PageParams<SmartDeviceInfoEntity> params) {
        Page<SmartDeviceInfoEntity> result = smartDeviceInfoService.findPage(params);
        return R.ok(result);
    }

    /**
     * 列表查询
     *
     * @param params
     * @return
     */
    @PostMapping("/findList")
    public R<List<SmartDeviceInfoEntity>> findList(@RequestBody SmartDeviceInfoEntity params) {
        List<SmartDeviceInfoEntity> result = smartDeviceInfoService.findList(params);
        return R.ok(result);
    }

    /**
     * 查询
     *
     * @param id
     * @return
     */
    @GetMapping("/{id}")
    public R<SmartDeviceInfoEntity> findById(@PathVariable("id") Long id) {
        SmartDeviceInfoEntity smartDeviceInfo = smartDeviceInfoService.findById(id);
        return R.ok(smartDeviceInfo);
    }

    /**
     * 新增
     *
     * @param smartDeviceInfo
     * @param request
     * @return
     */
    @PostMapping("/add")
    public R<Boolean> add(@RequestBody SmartDeviceInfoEntity smartDeviceInfo, HttpServletRequest request) {
        Object smartUserId = request.getAttribute("smartUserId");
        if (smartUserId != null) {
            smartDeviceInfo.setUserId(smartUserId.toString());
        }
        boolean result = smartDeviceInfoService.add(smartDeviceInfo);
        return R.ok(result);
    }

    /**
     * 批量新增
     *
     * @param smartDeviceInfoList
     * @return
     */
    @PostMapping("/insertBatch")
    public R<Boolean> insertBatch(@RequestBody List<SmartDeviceInfoEntity> smartDeviceInfoList) {
        smartDeviceInfoService.insertBatch(smartDeviceInfoList);
        return R.ok(true);
    }

    /**
     * 修改
     *
     * @param smartDeviceInfo
     * @return
     */
    @PutMapping("/update")
    public R<Boolean> update(@RequestBody SmartDeviceInfoEntity smartDeviceInfo) {
        boolean result = smartDeviceInfoService.update(smartDeviceInfo);
        return R.ok(result);
    }

    /**
     * 批量修改
     *
     * @param smartDeviceInfoList
     * @return
     */
    @PutMapping("/updateBatch")
    public R<Boolean> updateBatch(@RequestBody List<SmartDeviceInfoEntity> smartDeviceInfoList) {
        smartDeviceInfoService.updateBatch(smartDeviceInfoList);
        return R.ok(true);
    }

}
