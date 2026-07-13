package com.volunteer.web.controller;

import com.volunteer.common.core.domain.R;
import com.volunteer.web.domain.entity.SmartLightConfigEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiResponse;
import io.swagger.annotations.ApiResponses;
import org.springframework.web.bind.annotation.*;
import com.volunteer.web.util.PageParams;
import com.volunteer.web.service.SmartLightConfigService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;

/**
 * 灯光配置参数表
 *
 * @author zhongzheng
 * @since 2026-04-02 09:48:22
 */
@RestController
@RequestMapping("/api/smartLightConfig")
@Api(tags = "灯光配置参数表控制器")
public class SmartLightConfigController {

    @Autowired
    private SmartLightConfigService smartLightConfigService;

    /**
     * 分页查询
     *
     * @param params
     * @return
     */
    @ApiOperation(value = "分页查询",notes = "分页查询",produces = "application/json")
    @ApiResponses({@ApiResponse(code = 200, message = "查询成功")})
    @PostMapping("/findPage")
    public R<Page<SmartLightConfigEntity>> findPage(@RequestBody PageParams<SmartLightConfigEntity> params) {
        Page<SmartLightConfigEntity> result = smartLightConfigService.findPage(params);
        return R.ok(result);
    }

    /**
     * 列表查询
     *
     * @param params
     * @return
     */
    @ApiOperation(value = "列表查询",notes = "列表查询",produces = "application/json")
    @ApiResponses({@ApiResponse(code = 200, message = "查询成功")})
    @PostMapping("/findList")
    public R<List<SmartLightConfigEntity>> findList(@RequestBody SmartLightConfigEntity params) {
        List<SmartLightConfigEntity> result = smartLightConfigService.findList(params);
        return R.ok(result);
    }

    /**
     * 查询
     *
     * @param id
     * @return
     */
    @ApiOperation(value = "查询", notes = "查询详情")
    @ApiResponses({@ApiResponse(code = 200, message = "查询成功")})
    @GetMapping("/findById")
    public R<SmartLightConfigEntity> findById(@RequestParam("id") Long id) {
        SmartLightConfigEntity smartLightConfig = smartLightConfigService.findById(id);
        return R.ok(smartLightConfig);
    }

    /**
     * 新增
     *
     * @param smartLightConfig
     * @return
     */
    @ApiOperation(value = "新增", notes = "新增数据")
    @ApiResponses({@ApiResponse(code = 200, message = "操作成功")})
    @PostMapping("/add")
    public R<Boolean> add(@RequestBody SmartLightConfigEntity smartLightConfig) {
        boolean result = smartLightConfigService.add(smartLightConfig);
        return R.ok(result);
    }

    /**
     * 批量新增
     *
     * @param smartLightConfigList
     * @return
     */
    @ApiOperation(value = "批量新增", notes = "批量新增数据")
    @ApiResponses({@ApiResponse(code = 200, message = "操作成功")})
    @PostMapping("/insertBatch")
    public R<Boolean> insertBatch(@RequestBody List<SmartLightConfigEntity> smartLightConfigList) {
        smartLightConfigService.insertBatch(smartLightConfigList);
        return R.ok(true);
    }

    /**
     * 修改
     *
     * @param smartLightConfig
     * @return
     */
    @ApiOperation(value = "修改", notes = "修改数据")
    @ApiResponses({@ApiResponse(code = 200, message = "操作成功")})
    @PutMapping("/update")
    public R<Boolean> update(@RequestBody SmartLightConfigEntity smartLightConfig) {
        boolean result = smartLightConfigService.update(smartLightConfig);
        return R.ok(result);
    }

    /**
     * 批量修改
     *
     * @param smartLightConfigList
     * @return
     */
    @ApiOperation(value = "批量修改", notes = "批量修改数据")
    @ApiResponses({@ApiResponse(code = 200, message = "操作成功")})
    @PutMapping("/updateBatch")
    public R<Boolean> updateBatch(@RequestBody List<SmartLightConfigEntity> smartLightConfigList) {
        smartLightConfigService.updateBatch(smartLightConfigList);
        return R.ok(true);
    }

    /**
     * 删除
     *
     * @param id
     * @return
     */
    @ApiOperation(value = "删除", notes = "删除数据")
    @GetMapping("/deleteById")
    public R<Boolean> deleteById(@RequestParam("id") Long id) {
        boolean result = smartLightConfigService.deleteById(id);
        return R.ok(result);
    }

}