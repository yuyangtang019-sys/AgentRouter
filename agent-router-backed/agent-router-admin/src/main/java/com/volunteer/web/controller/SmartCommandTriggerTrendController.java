package com.volunteer.web.controller;

import com.volunteer.common.core.domain.R;
import com.volunteer.web.domain.entity.SmartCommandTriggerTrendEntity;
import com.volunteer.web.service.SmartCommandTriggerTrendService;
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
 * 设备指令触发趋势表（按日统计）
 *
 * @author zhongzheng
 * @since 2026-04-13 11:02:18
 */
@RestController
@RequestMapping("/api/smartCommandTriggerTrend")
public class SmartCommandTriggerTrendController {

    @Autowired
    private SmartCommandTriggerTrendService smartCommandTriggerTrendService;

    /**
     * 分页查询
     *
     * @param params
     * @return
     */
    @PostMapping("/findPage")
    public R<Page<SmartCommandTriggerTrendEntity>> findPage(@RequestBody PageParams<SmartCommandTriggerTrendEntity> params) {
        Page<SmartCommandTriggerTrendEntity> result = smartCommandTriggerTrendService.findPage(params);
        return R.ok(result);
    }

    /**
     * 列表查询
     *
     * @param params
     * @return
     */
    @PostMapping("/findList")
    public R<List<SmartCommandTriggerTrendEntity>> findList(@RequestBody SmartCommandTriggerTrendEntity params) {
        List<SmartCommandTriggerTrendEntity> result = smartCommandTriggerTrendService.findList(params);
        return R.ok(result);
    }

    /**
     * 查询
     *
     * @param id
     * @return
     */
    @GetMapping("/{id}")
    public R<SmartCommandTriggerTrendEntity> findById(@PathVariable("id") Long id) {
        SmartCommandTriggerTrendEntity smartCommandTriggerTrend = smartCommandTriggerTrendService.findById(id);
        return R.ok(smartCommandTriggerTrend);
    }

    /**
     * 新增
     *
     * @param smartCommandTriggerTrend
     * @return
     */
    @PostMapping("/add")
    public R<Boolean> add(@RequestBody SmartCommandTriggerTrendEntity smartCommandTriggerTrend) {
        boolean result = smartCommandTriggerTrendService.add(smartCommandTriggerTrend);
        return R.ok(result);
    }

    /**
     * 批量新增
     *
     * @param smartCommandTriggerTrendList
     * @return
     */
    @PostMapping("/insertBatch")
    public R<Boolean> insertBatch(@RequestBody List<SmartCommandTriggerTrendEntity> smartCommandTriggerTrendList) {
        smartCommandTriggerTrendService.insertBatch(smartCommandTriggerTrendList);
        return R.ok(true);
    }

    /**
     * 修改
     *
     * @param smartCommandTriggerTrend
     * @return
     */
    @PutMapping("/update")
    public R<Boolean> update(@RequestBody SmartCommandTriggerTrendEntity smartCommandTriggerTrend) {
        boolean result = smartCommandTriggerTrendService.update(smartCommandTriggerTrend);
        return R.ok(result);
    }

    /**
     * 批量修改
     *
     * @param smartCommandTriggerTrendList
     * @return
     */
    @PutMapping("/updateBatch")
    public R<Boolean> updateBatch(@RequestBody List<SmartCommandTriggerTrendEntity> smartCommandTriggerTrendList) {
        smartCommandTriggerTrendService.updateBatch(smartCommandTriggerTrendList);
        return R.ok(true);
    }

}
