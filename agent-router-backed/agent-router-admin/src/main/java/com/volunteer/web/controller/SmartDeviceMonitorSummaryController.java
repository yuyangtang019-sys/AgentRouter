package com.volunteer.web.controller;

import com.volunteer.common.core.domain.R;
import com.volunteer.web.domain.entity.SmartDeviceMonitorSummaryEntity;
import com.volunteer.web.service.SmartDeviceMonitorSummaryService;
import com.volunteer.web.util.PageParams;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;

/**
 * 设备监控指标汇总表（按日统计）
 *
 * @author zhongzheng
 * @since 2026-04-13 10:56:48
 */
@RestController
@RequestMapping("/api/smartDeviceMonitorSummary")
public class SmartDeviceMonitorSummaryController {

    @Autowired
    private SmartDeviceMonitorSummaryService smartDeviceMonitorSummaryService;

    /**
     * 分页查询
     *
     * @param params
     * @return
     */
    @PostMapping("/findPage")
    public R<Page<SmartDeviceMonitorSummaryEntity>> findPage(@RequestBody PageParams<SmartDeviceMonitorSummaryEntity> params) {
        Page<SmartDeviceMonitorSummaryEntity> result = smartDeviceMonitorSummaryService.findPage(params);
        return R.ok(result);
    }

    /**
     * 列表查询
     *
     * @param params
     * @return
     */
    @PostMapping("/findList")
    public R<List<SmartDeviceMonitorSummaryEntity>> findList(@RequestBody SmartDeviceMonitorSummaryEntity params) {
        List<SmartDeviceMonitorSummaryEntity> result = smartDeviceMonitorSummaryService.findList(params);
        return R.ok(result);
    }

    /**
     * 查询
     *
     * @param id
     * @return
     */
    @GetMapping("/{id}")
    public R<SmartDeviceMonitorSummaryEntity> findById(@PathVariable("id") Long id) {
        SmartDeviceMonitorSummaryEntity smartDeviceMonitorSummary = smartDeviceMonitorSummaryService.findById(id);
        return R.ok(smartDeviceMonitorSummary);
    }

    /**
     * 新增
     *
     * @param smartDeviceMonitorSummary
     * @return
     */
    @PostMapping("/add")
    public R<Boolean> add(@RequestBody SmartDeviceMonitorSummaryEntity smartDeviceMonitorSummary) {
        boolean result = smartDeviceMonitorSummaryService.add(smartDeviceMonitorSummary);
        return R.ok(result);
    }

    /**
     * 批量新增
     *
     * @param smartDeviceMonitorSummaryList
     * @return
     */
    @PostMapping("/insertBatch")
    public R<Boolean> insertBatch(@RequestBody List<SmartDeviceMonitorSummaryEntity> smartDeviceMonitorSummaryList) {
        smartDeviceMonitorSummaryService.insertBatch(smartDeviceMonitorSummaryList);
        return R.ok(true);
    }

    /**
     * 修改
     *
     * @param smartDeviceMonitorSummary
     * @return
     */
    @PutMapping("/update")
    public R<Boolean> update(@RequestBody SmartDeviceMonitorSummaryEntity smartDeviceMonitorSummary) {
        boolean result = smartDeviceMonitorSummaryService.update(smartDeviceMonitorSummary);
        return R.ok(result);
    }

    /**
     * 批量修改
     *
     * @param smartDeviceMonitorSummaryList
     * @return
     */
    @PutMapping("/updateBatch")
    public R<Boolean> updateBatch(@RequestBody List<SmartDeviceMonitorSummaryEntity> smartDeviceMonitorSummaryList) {
        smartDeviceMonitorSummaryService.updateBatch(smartDeviceMonitorSummaryList);
        return R.ok(true);
    }

}
